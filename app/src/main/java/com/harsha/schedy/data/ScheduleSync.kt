package com.harsha.schedy.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.harsha.schedy.telemetry.CrashReporter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** How a screen's date is matched to a downloaded item. */
enum class DateMatch {
    /** Same calendar date only (e.g. a field-service arrangement). */
    EXACT,
    /** Exact date first, otherwise any item in the same Monday-Sunday week (e.g. the midweek / Sunday meeting). */
    SAME_WEEK,
}

/**
 * Everything that differs between meeting types. The sync logic itself is shared ([ScheduleSync]).
 *
 *   meta_data/{metaDoc}                          { version, oldestVersion, changes:[{v,type,action,scheduleId,weekId?}] }
 *   {collection}/{scheduleId}                    { name, status, publishedAt, ... }
 *   {collection}/{scheduleId}/{itemsCollection}/{itemId}   { published, date, ...kind specific fields }
 */
data class ScheduleKind(
    val id: String,
    val collection: String,
    val itemsCollection: String,
    val metaDoc: String,
    val prefsFile: String,
    val match: DateMatch,
)

/** One downloaded, published item (a week, a Sunday meeting, a field-service day). [json] is the whole document. */
data class SyncedItem(val id: String, val date: String, val json: String)

data class SyncedSchedule(val id: String, val name: String, val items: List<SyncedItem>)

/**
 * Schedules of one [ScheduleKind], kept in sync with Firestore using a version + change log.
 * Opening the app costs 1 read when nothing changed; otherwise only the changed documents are read.
 * The saved version is advanced only after everything was downloaded, so an interrupted sync retries.
 * Call [init] once, then [sync] / [syncInBackground] (safe to call many times).
 */
open class ScheduleSync(val kind: ScheduleKind) {
    private val tag = "ScheduleSync/${kind.id}"
    private var store: SharedPreferences? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()

    /** Published schedules, newest first by first item date. Compose state. */
    var schedules by mutableStateOf<List<SyncedSchedule>>(emptyList())
        private set

    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        store = context.applicationContext.getSharedPreferences(kind.prefsFile, Context.MODE_PRIVATE)
        schedules = parse(store!!.getString(K_DATA, null)).toSchedules()
    }

    /** Fire-and-forget sync; errors go to Crashlytics and the cached data stays in use. */
    fun syncInBackground() {
        scope.launch { try { sync() } catch (e: Exception) { CrashReporter.record(tag, e, "Sync failed") } }
    }

    suspend fun sync() {
        lock.withLock { syncLocked() }
    }

    /** The downloaded item for [date], or null when nothing was downloaded for it. */
    fun find(date: LocalDate): SyncedItem? = findIn(schedules, date)

    fun findIn(list: List<SyncedSchedule>, date: LocalDate): SyncedItem? {
        val items = list.flatMap { it.items }
        items.firstOrNull { parseDate(it.date) == date }?.let { return it }
        if (kind.match == DateMatch.EXACT) return null
        val monday = mondayOf(date)
        return items.firstOrNull { parseDate(it.date)?.let(::mondayOf) == monday }
    }

    private suspend fun syncLocked() {
        val sp = store ?: return
        val db = FirebaseFirestore.getInstance()
        val meta = db.collection("meta_data").document(kind.metaDoc).get().await()
        if (!meta.exists()) return                                   // nothing published yet (1 read)
        val remote = meta.getLong("version") ?: 0L
        val oldest = meta.getLong("oldestVersion") ?: 0L
        val local = sp.getLong(K_VERSION, 0L)
        if (remote == local) return                                  // up to date (1 read)

        // schedule id -> (item id -> item JSON)
        val names = HashMap<String, String>()
        val data = LinkedHashMap<String, LinkedHashMap<String, JSONObject>>()
        parse(sp.getString(K_DATA, null)).let { old ->
            for ((sid, s) in old) { names[sid] = s.first; data[sid] = LinkedHashMap(s.second) }
        }

        val changes = parseChanges(meta.get("changes"))
        val canReplay = local in 1 until remote && local + 1 >= oldest
        if (!canReplay) fullDownload(db, names, data) else replay(db, changes.filter { it.v > local }, names, data)

        // Everything downloaded: save data and version together.
        val out = JSONObject()
        for ((sid, items) in data) {
            out.put(sid, JSONObject().put("name", names[sid] ?: "").put("weeks", JSONArray(items.values.toList())))
        }
        sp.edit().putString(K_DATA, out.toString()).putLong(K_VERSION, remote).commit()
        schedules = parse(out.toString()).toSchedules()
    }

    // ── full download (first install, or this phone is older than the change log) ──
    private suspend fun fullDownload(
        db: FirebaseFirestore, names: MutableMap<String, String>,
        data: MutableMap<String, LinkedHashMap<String, JSONObject>>,
    ) {
        names.clear(); data.clear()
        val snaps = db.collection(kind.collection).whereEqualTo("status", "published").get().await()
        for (s in snaps.documents) fetchSchedule(db, s, names, data)
    }

    private suspend fun fetchSchedule(
        db: FirebaseFirestore, s: DocumentSnapshot, names: MutableMap<String, String>,
        data: MutableMap<String, LinkedHashMap<String, JSONObject>>,
    ) {
        val items = db.collection(kind.collection).document(s.id).collection(kind.itemsCollection)
            .whereEqualTo("published", true).get().await()
        names[s.id] = s.getString("name") ?: ""
        data[s.id] = LinkedHashMap<String, JSONObject>().also { m ->
            items.documents.forEach { w -> m[w.id] = itemJson(w) }
        }
    }

    // ── replay only the entries newer than the saved version ──
    private suspend fun replay(
        db: FirebaseFirestore, changes: List<Change>, names: MutableMap<String, String>,
        data: MutableMap<String, LinkedHashMap<String, JSONObject>>,
    ) {
        val scheduleOps = LinkedHashMap<String, String>()                 // sid -> last schedule action
        val itemOps = LinkedHashMap<Pair<String, String>, String>()       // (sid, item id) -> last item action
        for (c in changes.sortedBy { it.v }) {
            if (c.type == "schedule") {
                scheduleOps[c.scheduleId] = c.action
                itemOps.keys.removeAll { it.first == c.scheduleId }       // a schedule-level entry supersedes older item entries
            } else if (c.weekId != null) itemOps[c.scheduleId to c.weekId] = c.action
        }
        for ((sid, action) in scheduleOps) {
            if (action == "published" || action == "updated") {
                val s = db.collection(kind.collection).document(sid).get().await()
                if (s.exists() && s.getString("status") == "published") fetchSchedule(db, s, names, data)
                else { names.remove(sid); data.remove(sid) }
            } else { names.remove(sid); data.remove(sid) }                // unpublished / deleted: drop it and all its items
        }
        for ((key, action) in itemOps) {
            val (sid, wid) = key
            val items = data[sid] ?: continue                             // schedule not on this phone: it arrives with its own "published" entry
            if (action == "deleted") { items.remove(wid); continue }
            val w = db.collection(kind.collection).document(sid).collection(kind.itemsCollection).document(wid).get().await()
            if (w.exists() && w.getBoolean("published") == true) items[wid] = itemJson(w) else items.remove(wid)
        }
    }

    // ── helpers ──
    private fun itemJson(w: DocumentSnapshot) = JSONObject(w.data ?: emptyMap<String, Any>()).put("id", w.id)

    private data class Change(val v: Long, val type: String, val action: String, val scheduleId: String, val weekId: String?)

    private fun parseChanges(raw: Any?): List<Change> =
        (raw as? List<*>).orEmpty().mapNotNull { e ->
            val m = e as? Map<*, *> ?: return@mapNotNull null
            Change(
                v = (m["v"] as? Number)?.toLong() ?: return@mapNotNull null,
                type = m["type"] as? String ?: return@mapNotNull null,
                action = m["action"] as? String ?: return@mapNotNull null,
                scheduleId = m["scheduleId"] as? String ?: return@mapNotNull null,
                weekId = m["weekId"] as? String,
            )
        }

    /** sid -> (name, items by id) */
    private fun parse(json: String?): Map<String, Pair<String, Map<String, JSONObject>>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            root.keys().asSequence().associateWith { sid ->
                val s = root.getJSONObject(sid)
                val arr = s.optJSONArray("weeks") ?: JSONArray()
                s.optString("name") to (0 until arr.length()).map { arr.getJSONObject(it) }.associateBy { it.optString("id") }
            }
        } catch (e: Exception) { CrashReporter.record(tag, e, "Bad cached data"); emptyMap() }
    }

    private fun Map<String, Pair<String, Map<String, JSONObject>>>.toSchedules(): List<SyncedSchedule> =
        map { (sid, s) ->
            SyncedSchedule(sid, s.first, s.second.values.map {
                SyncedItem(it.optString("id"), it.optString("date"), it.toString())
            }.sortedBy { it.date })
        }.sortedByDescending { it.items.firstOrNull()?.date ?: "" }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
    }

    private companion object {
        const val K_VERSION = "version"
        const val K_DATA = "data"
        fun parseDate(iso: String): LocalDate? = try { LocalDate.parse(iso) } catch (_: Exception) { null }
        fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
    }
}

/** Read helpers for the JSON of a [SyncedItem]; Firestore nulls and missing fields both read as blank / null. */
fun JSONObject.str(key: String): String = if (isNull(key)) "" else optString(key).trim()
fun JSONObject.int(key: String): Int? = if (isNull(key)) null else optInt(key).takeIf { it > 0 }
fun JSONObject.obj(key: String): JSONObject = optJSONObject(key) ?: JSONObject()
fun JSONObject.objs(key: String): List<JSONObject> {
    val a = optJSONArray(key) ?: return emptyList()
    return (0 until a.length()).mapNotNull { a.optJSONObject(it) }
}

// ── The three meeting types ──

object MidweekSyncRepository : ScheduleSync(
    ScheduleKind("midweek", "midweek_schedule", "weeks", "midweek_updates", "midweek_sync", DateMatch.SAME_WEEK),
)

object SundaySyncRepository : ScheduleSync(
    ScheduleKind("sunday", "sunday_schedule", "meetings", "sunday_updates", "sunday_sync", DateMatch.SAME_WEEK),
)

object FieldServiceSyncRepository : ScheduleSync(
    ScheduleKind("field_service", "field_service_schedule", "days", "field_service_updates", "field_service_sync", DateMatch.EXACT),
)
