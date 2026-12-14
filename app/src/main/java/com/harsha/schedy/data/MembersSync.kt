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
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * One congregation member, as added on the admin website.
 * [familyId] / [family] (the family's name) are empty when the member is not in a family; members with the same [familyId] are one family.
 */
data class Member(
    val id: String,
    val name: String,
    val role: String,
    val group: String,
    val familyId: String = "",
    val family: String = "",
)

/**
 * Members list, kept in sync with Firestore with the same version + change-log scheme as the schedules
 * ([ScheduleSync]), so opening the app costs 1 read when nothing changed.
 *
 *   meta_data/members_updates   { version, oldestVersion, changes:[{v, action: updated|deleted, memberId}] }
 *   members/{memberId}          { name, role, group, familyId?, family? }
 *
 * The saved version advances only after everything was downloaded, so an interrupted sync retries.
 */
object MembersSyncRepository {
    private const val TAG = "MembersSync"
    private const val PREFS = "members_sync"
    private const val K_VERSION = "version"
    private const val K_DATA = "data"

    private var store: SharedPreferences? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val lock = Mutex()

    /** Members sorted by name. Compose state. */
    var members by mutableStateOf<List<Member>>(emptyList())
        private set

    @Synchronized
    fun init(context: Context) {
        if (store != null) return
        store = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        members = parse(store!!.getString(K_DATA, null)).toMembers()
    }

    /** Fire-and-forget sync; errors go to Crashlytics and the cached list stays in use. */
    fun syncInBackground() {
        scope.launch { try { sync() } catch (e: Exception) { CrashReporter.record(TAG, e, "Sync failed") } }
    }

    suspend fun sync() { lock.withLock { syncLocked() } }

    private suspend fun syncLocked() {
        val sp = store ?: return
        val db = FirebaseFirestore.getInstance()
        val meta = db.collection("meta_data").document("members_updates").get().await()   // the 1 read on app open
        if (!meta.exists()) return
        val remote = meta.getLong("version") ?: 0L
        val oldest = meta.getLong("oldestVersion") ?: 0L
        val local = sp.getLong(K_VERSION, 0L)
        if (remote == local) return                                   // up to date

        val data = LinkedHashMap(parse(sp.getString(K_DATA, null)))
        val canReplay = local in 1 until remote && local + 1 >= oldest
        if (!canReplay) {
            data.clear()
            db.collection("members").get().await().documents.forEach { data[it.id] = json(it) }
        } else {
            val latest = LinkedHashMap<String, String>()              // member id -> last action
            parseChanges(meta.get("changes")).filter { it.v > local }.sortedBy { it.v }
                .forEach { latest[it.memberId] = it.action }
            for ((id, action) in latest) {
                if (action == "deleted") { data.remove(id); continue }
                val d = db.collection("members").document(id).get().await()
                if (d.exists()) data[id] = json(d) else data.remove(id)
            }
        }

        val arr = JSONArray(data.values.toList())
        sp.edit().putString(K_DATA, arr.toString()).putLong(K_VERSION, remote).commit()
        members = parse(arr.toString()).toMembers()
    }

    private fun json(d: DocumentSnapshot) = JSONObject(d.data ?: emptyMap<String, Any>()).put("id", d.id)

    private data class Change(val v: Long, val action: String, val memberId: String)

    private fun parseChanges(raw: Any?): List<Change> =
        (raw as? List<*>).orEmpty().mapNotNull { e ->
            val m = e as? Map<*, *> ?: return@mapNotNull null
            Change(
                v = (m["v"] as? Number)?.toLong() ?: return@mapNotNull null,
                action = m["action"] as? String ?: return@mapNotNull null,
                memberId = m["memberId"] as? String ?: return@mapNotNull null,
            )
        }

    private fun parse(json: String?): Map<String, JSONObject> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getJSONObject(it) }.associateBy { it.optString("id") }
        } catch (e: Exception) { CrashReporter.record(TAG, e, "Bad cached data"); emptyMap() }
    }

    private fun Map<String, JSONObject>.toMembers(): List<Member> =
        values.map { Member(it.optString("id"), it.str("name"), it.str("role"), it.str("group"), it.str("familyId"), it.str("family")) }
            .filter { it.name.isNotEmpty() }
            .sortedBy { it.name.lowercase() }

    private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { c ->
        addOnSuccessListener { c.resume(it) }
        addOnFailureListener { c.resumeWithException(it) }
    }
}
