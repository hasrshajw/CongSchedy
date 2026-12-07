package com.harsha.schedy.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.android.gms.tasks.Task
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
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** One published week. [json] holds the whole week document (opening, treasures, ministry, living, closing...). */
data class MidweekWeek(val id: String, val date: String, val chapters: String, val json: String)

data class MidweekSchedule(val id: String, val name: String, val weeks: List<MidweekWeek>)

/**
 * Midweek schedules, kept in sync with Firestore using a version + change log:
 *
 *   meta_data/midweek_updates                      { version, oldestVersion, changes:[{v,type,action,scheduleId,weekId?}] }
 *   midweek_schedule/{scheduleId}                  { name, status, publishedAt }
 *   midweek_schedule/{scheduleId}/weeks/{weekId}   { published, date, chapters, ... }
 *
 * Opening the app costs 1 read when nothing changed. Otherwise only the changed documents are read.
 * The saved version is advanced only after everything was downloaded, so an interrupted sync retries.
 * Call [init] once, then [sync] (safe to call many times).
 */
object MidweekSyncRepository {
    private const val FILE = "midweek_sync"
    private const val K_VERSION = "version"
    private const val K_DATA = "data"
    private const val TAG = "MidweekSync"

    private var store: SharedPreferences? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()

    /** Published schedules, newest first by first week date. Compose state. */
    var schedules by mutableStateOf<List<MidweekSchedule>>(emptyList())
        private set

    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        store = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        schedules = parse(store!!.getString(K_DATA, null)).toSchedules()
    }

    /** Fire-and-forget sync; errors go to Crashlytics and the cached data stays in use. */
    fun syncInBackground() {
        scope.launch { try { sync() } catch (e: Exception) { CrashReporter.record(TAG, e, "Midweek sync failed") } }
    }

    suspend fun sync() {
        lock.withLock { syncLocked() }
    }

    private suspend fun syncLocked() {
        val sp = store ?: return
        val db = FirebaseFirestore.getInstance()
        val meta = db.collection("meta_data").document("midweek_updates").get().await()
        if (!meta.exists()) return                                   // nothing published yet (1 read)
        val remote = meta.getLong("version") ?: 0L
        val oldest = meta.getLong("oldestVersion") ?: 0L
        val local = sp.getLong(K_VERSION, 0L)
        if (remote == local) return                                  // up to date (1 read)

        // schedule id -> (week id -> week JSON)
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
        for ((sid, weeks) in data) {
            out.put(sid, JSONObject().put("name", names[sid] ?: "")
                .put("weeks", JSONArray(weeks.values.toList())))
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
        val snaps = db.collection("midweek_schedule").whereEqualTo("status", "published").get().await()
        for (s in snaps.documents) fetchSchedule(db, s, names, data)
    }

    private suspend fun fetchSchedule(
        db: FirebaseFirestore, s: DocumentSnapshot, names: MutableMap<String, String>,
        data: MutableMap<String, LinkedHashMap<String, JSONObject>>,
    ) {
        val weeks = db.collection("midweek_schedule").document(s.id).collection("weeks")
            .whereEqualTo("published", true).get().await()
        names[s.id] = s.getString("name") ?: ""
        data[s.id] = LinkedHashMap<String, JSONObject>().also { m ->
            weeks.documents.forEach { w -> m[w.id] = weekJson(w) }
        }
    }

    // ── replay only the entries newer than the saved version ──
    private suspend fun replay(
        db: FirebaseFirestore, changes: List<Change>, names: MutableMap<String, String>,
        data: MutableMap<String, LinkedHashMap<String, JSONObject>>,
    ) {
        val scheduleOps = LinkedHashMap<String, String>()                 // sid -> last schedule action
        val weekOps = LinkedHashMap<Pair<String, String>, String>()       // (sid, wid) -> last week action
        for (c in changes.sortedBy { it.v }) {
            if (c.type == "schedule") {
                scheduleOps[c.scheduleId] = c.action
                weekOps.keys.removeAll { it.first == c.scheduleId }       // a schedule-level entry supersedes older week entries
            } else if (c.weekId != null) weekOps[c.scheduleId to c.weekId] = c.action
        }
        for ((sid, action) in scheduleOps) {
            if (action == "published" || action == "updated") {
                val s = db.collection("midweek_schedule").document(sid).get().await()
                if (s.exists() && s.getString("status") == "published") fetchSchedule(db, s, names, data)
                else { names.remove(sid); data.remove(sid) }
            } else { names.remove(sid); data.remove(sid) }                // unpublished / deleted: drop it and all its weeks
        }
        for ((key, action) in weekOps) {
            val (sid, wid) = key
            val weeks = data[sid] ?: continue                             // schedule not on this phone: it arrives with its own "published" entry
            if (action == "deleted") { weeks.remove(wid); continue }
            val w = db.collection("midweek_schedule").document(sid).collection("weeks").document(wid).get().await()
            if (w.exists() && w.getBoolean("published") == true) weeks[wid] = weekJson(w)
            else weeks.remove(wid)
        }
    }

    // ── helpers ──
    private fun weekJson(w: DocumentSnapshot) = JSONObject(w.data ?: emptyMap<String, Any>()).put("id", w.id)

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

    /** sid -> (name, weeks by id) */
    private fun parse(json: String?): Map<String, Pair<String, Map<String, JSONObject>>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            root.keys().asSequence().associateWith { sid ->
                val s = root.getJSONObject(sid)
                val arr = s.optJSONArray("weeks") ?: JSONArray()
                s.optString("name") to (0 until arr.length()).map { arr.getJSONObject(it) }.associateBy { it.optString("id") }
            }
        } catch (e: Exception) { CrashReporter.record(TAG, e, "Bad cached midweek data"); emptyMap() }
    }

    private fun Map<String, Pair<String, Map<String, JSONObject>>>.toSchedules(): List<MidweekSchedule> =
        map { (sid, s) ->
            MidweekSchedule(sid, s.first, s.second.values.map {
                MidweekWeek(it.optString("id"), it.optString("date"), it.optString("chapters"), it.toString())
            }.sortedBy { it.date })
        }.sortedByDescending { it.weeks.firstOrNull()?.date ?: "" }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
    }
}
