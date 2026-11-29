package com.harsha.myapplication.data

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Random
import java.util.TimeZone
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** One article that can show up in "Recommended for today". Tags drive the personalisation. */
data class Article(
    val id: String,
    val title: String,
    val summary: String,
    val tags: List<String>,
    val url: String = "",
    /** Hero image shown on the card. */
    val image: String = "",
    /** Days since 1970-01-01 (UTC). Used for freshness. */
    val publishedDay: Long = 0L,
)

/** An article picked for the feed plus a short human reason ("Because you like Prophecy"). */
data class Pick(val article: Article, val reason: String, val liked: Boolean)

private data class ArticleStats(
    val impressions: Int = 0,
    val opens: Int = 0,
    val dwellMs: Long = 0L,
    val liked: Boolean = false,
    val dismissed: Boolean = false,
    val lastImpressionDay: Long = -1L,
)

private data class TagAffinity(val value: Double, val at: Long)

/**
 * "Instagram-style" feed, entirely on the device (nothing leaves the phone).
 *
 * What it does, same ideas as a big social feed but small enough to run locally:
 *  1. Implicit signals: opening, how long the user stays, liking, dismissing, and being shown
 *     something and ignoring it all change how much the user "likes" each topic (tag).
 *  2. Interests fade: every topic score halves every [HALF_LIFE_DAYS] days, so the feed follows
 *     what the user cares about now, not what they tapped months ago.
 *  3. Ranking: topic match + freshness + novelty - fatigue (shown but ignored) - already read.
 *  4. Diversity: the same topic can't fill the whole row.
 *  5. Exploration: one slot always tries a topic the user hasn't shown interest in yet, so the
 *     feed can discover new interests instead of getting stuck.
 *  6. Stable per day: the same picks all day (until the user gives feedback), different tomorrow.
 *
 * Call [init] once from MainActivity.onCreate. [version] is Compose state: read it inside
 * `remember(RecommendationRepository.version)` and the feed refreshes after any feedback.
 */
object RecommendationRepository {
    private const val FILE = "recommendation_prefs"
    private const val K_STATE = "state"
    private const val K_SEED = "seed"
    private const val ASSET = "articles.json"

    private const val HALF_LIFE_DAYS = 14.0
    private const val DAY_MS = 86_400_000L
    private const val MIN_READ_MS = 15_000L     // staying this long after opening = real reading
    private const val BOUNCE_MS = 5_000L        // coming straight back = not interesting

    private var store: SharedPreferences? = null
    private var articles: List<Article> = emptyList()
    private val stats = mutableMapOf<String, ArticleStats>()
    private val affinity = mutableMapOf<String, TagAffinity>()
    private var seed = 0L
    private var pendingOpen: Pair<String, Long>? = null

    /** Bumped on every change so Compose recomputes the feed. */
    var version by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        if (store != null) return
        val sp = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        store = sp
        seed = sp.getLong(K_SEED, 0L).takeIf { it != 0L }
            ?: Random().nextLong().also { sp.edit().putLong(K_SEED, it).apply() }
        articles = runCatching {
            context.assets.open(ASSET).bufferedReader().use { parseArticles(it.readText()) }
        }.getOrDefault(emptyList())
        runCatching { loadState(sp.getString(K_STATE, null)) }
    }

    // ───────────────────────── Signals (what the user does) ─────────────────────────

    /** Card was on screen for a moment. Counted once per article per day. */
    fun recordImpression(id: String, now: Long = System.currentTimeMillis()) {
        val today = now / DAY_MS
        val st = stats[id] ?: ArticleStats()
        if (st.lastImpressionDay == today) return
        stats[id] = st.copy(impressions = st.impressions + 1, lastImpressionDay = today)
        save()   // no version bump: seeing a card must not reshuffle the feed
    }

    fun recordOpen(id: String, now: Long = System.currentTimeMillis()) {
        val a = articles.firstOrNull { it.id == id } ?: return
        val st = stats[id] ?: ArticleStats()
        stats[id] = st.copy(opens = st.opens + 1)
        bump(a.tags, +1.0, now)
        pendingOpen = id to now
        save()
    }

    /** Call when the app comes back to the foreground: measures how long the user was reading. */
    fun recordReturn(now: Long = System.currentTimeMillis()) {
        val (id, openedAt) = pendingOpen ?: return
        pendingOpen = null
        val a = articles.firstOrNull { it.id == id } ?: return
        val elapsed = now - openedAt
        val st = stats[id] ?: ArticleStats()
        stats[id] = st.copy(dwellMs = st.dwellMs + elapsed)
        when {
            elapsed < BOUNCE_MS -> bump(a.tags, -0.5, now)
            elapsed >= MIN_READ_MS -> bump(a.tags, min(elapsed / 60_000.0, 3.0), now)
        }
        save()
    }

    fun toggleLike(id: String, now: Long = System.currentTimeMillis()) {
        val a = articles.firstOrNull { it.id == id } ?: return
        val st = stats[id] ?: ArticleStats()
        val liked = !st.liked
        stats[id] = st.copy(liked = liked)
        bump(a.tags, if (liked) +3.0 else -3.0, now)
        save()   // shapes future feeds; no version bump so the cards on screen don't reshuffle
    }

    fun dismiss(id: String, now: Long = System.currentTimeMillis()) {
        val a = articles.firstOrNull { it.id == id } ?: return
        val st = stats[id] ?: ArticleStats()
        stats[id] = st.copy(dismissed = true, liked = false)
        bump(a.tags, -2.5, now)
        changed()
    }

    /** Optional: seed the feed from topics the user picks (cold start). */
    fun setInterests(tags: Collection<String>, now: Long = System.currentTimeMillis()) {
        tags.forEach { affinity[it] = TagAffinity(max(affinityOf(it, now), 2.5), now) }
        changed()
    }

    // ───────────────────────── Ranking ─────────────────────────

    fun feed(count: Int = 5, now: Long = System.currentTimeMillis()): List<Pick> {
        val today = now / DAY_MS
        val pool = articles.filter { stats[it.id]?.dismissed != true }
        if (pool.isEmpty()) return emptyList()
        val n = min(count, pool.size)

        // Small daily, per-install jitter so equal scores don't always tie the same way.
        val scored = pool.map { it to score(it, now, today) + jitter(it.id, today) }
            .sortedByDescending { it.second }

        // Greedy pick with a diversity penalty for repeating the same main topic.
        val picked = mutableListOf<Article>()
        val remaining = scored.toMutableList()
        val exploreSlot = if (n >= 3) 1 else 0
        while (picked.size < n - exploreSlot && remaining.isNotEmpty()) {
            val best = remaining.maxByOrNull { (a, s) ->
                s - 0.6 * picked.count { p -> p.tags.firstOrNull() == a.tags.firstOrNull() }
            }!!
            picked += best.first
            remaining.remove(best)
        }

        // Exploration: a topic the user has shown little or no interest in yet.
        var exploredId: String? = null
        if (exploreSlot == 1 && remaining.isNotEmpty()) {
            val unexplored = remaining.filter { (a, _) -> a.tags.all { affinityOf(it, now) <= 0.5 } }
                .ifEmpty { remaining }
            val rnd = Random(seed xor today)
            val e = unexplored[rnd.nextInt(unexplored.size)].first
            exploredId = e.id
            picked.add(min(2, picked.size), e)
        }

        return picked.map { a ->
            Pick(a, reasonFor(a, now, a.id == exploredId, today), stats[a.id]?.liked == true)
        }
    }

    private fun score(a: Article, now: Long, today: Long): Double {
        val st = stats[a.id]
        val topic = a.tags.sumOf { affinityOf(it, now) } / sqrt(max(a.tags.size, 1).toDouble())
        val fresh = exp(-max(today - a.publishedDay, 0L) / 45.0)
        val novelty = if (st == null || st.impressions == 0) 0.5 else 0.0
        val ignored = max((st?.impressions ?: 0) - (st?.opens ?: 0) * 3, 0)
        val fatigue = min(ignored * 0.15, 1.5)       // shown again and again, never opened
        val alreadyRead = if ((st?.opens ?: 0) > 0) 1.5 else 0.0
        val liked = if (st?.liked == true) 0.5 else 0.0
        return topic + fresh + novelty + liked - fatigue - alreadyRead
    }

    private fun jitter(id: String, today: Long): Double =
        Random((id.hashCode().toLong() * 31 + today) xor seed).nextDouble() * 0.3

    private fun reasonFor(a: Article, now: Long, explored: Boolean, today: Long): String {
        if (explored) return "Something new to try"
        val top = a.tags.maxByOrNull { affinityOf(it, now) }
        if (top != null && affinityOf(top, now) >= 1.5) return "Because you like ${pretty(top)}"
        if (today - a.publishedDay <= 7) return "New this week"
        return "Picked for you"
    }

    private fun pretty(tag: String) = tag.replace('-', ' ').replaceFirstChar { it.uppercase() }

    // ───────────────────────── Affinity (interests that fade) ─────────────────────────

    private fun affinityOf(tag: String, now: Long): Double {
        val a = affinity[tag] ?: return 0.0
        val days = (now - a.at) / DAY_MS.toDouble()
        return a.value * 0.5.pow(days / HALF_LIFE_DAYS)
    }

    private fun bump(tags: List<String>, delta: Double, now: Long) {
        tags.forEach { t ->
            affinity[t] = TagAffinity((affinityOf(t, now) + delta).coerceIn(-6.0, 12.0), now)
        }
    }

    // ───────────────────────── Persistence ─────────────────────────

    private fun changed() { save(); version++ }

    private fun save() {
        val root = JSONObject()
        root.put("stats", JSONObject().also { o ->
            stats.forEach { (id, s) ->
                o.put(id, JSONObject()
                    .put("i", s.impressions).put("o", s.opens).put("d", s.dwellMs)
                    .put("l", s.liked).put("x", s.dismissed).put("day", s.lastImpressionDay))
            }
        })
        root.put("affinity", JSONObject().also { o ->
            affinity.forEach { (t, a) -> o.put(t, JSONObject().put("v", a.value).put("t", a.at)) }
        })
        store?.edit()?.putString(K_STATE, root.toString())?.apply()
    }

    private fun loadState(json: String?) {
        if (json.isNullOrBlank()) return
        val root = JSONObject(json)
        root.optJSONObject("stats")?.let { o ->
            o.keys().forEach { id ->
                val s = o.getJSONObject(id)
                stats[id] = ArticleStats(
                    impressions = s.optInt("i"), opens = s.optInt("o"), dwellMs = s.optLong("d"),
                    liked = s.optBoolean("l"), dismissed = s.optBoolean("x"),
                    lastImpressionDay = s.optLong("day", -1L),
                )
            }
        }
        root.optJSONObject("affinity")?.let { o ->
            o.keys().forEach { t ->
                val a = o.getJSONObject(t)
                affinity[t] = TagAffinity(a.optDouble("v"), a.optLong("t"))
            }
        }
    }

    private fun parseArticles(json: String): List<Article> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }
        val arr = JSONArray(json)
        return (0 until arr.length()).mapNotNull { i ->
            runCatching {
                val o = arr.getJSONObject(i)
                val tags = o.optJSONArray("tags")?.let { t -> (0 until t.length()).map { t.getString(it) } }.orEmpty()
                // A jw.org article only needs its "docid": the share link and the hero image
                // are derived from it. "url" / "image" can still be set to override either one.
                val docid = o.optString("docid")
                Article(
                    id = o.optString("id").ifBlank { "d$docid" },
                    title = o.getString("title"),
                    summary = o.optString("summary"),
                    tags = tags,
                    url = o.optString("url").ifBlank {
                        if (docid.isNotBlank()) "https://www.jw.org/finder?wtlocale=TU&docid=$docid&srcid=share" else ""
                    },
                    image = o.optString("image").ifBlank {
                        if (docid.isNotBlank()) "https://cms-imgp.jw-cdn.org/img/p/$docid/univ/art/${docid}_univ_lsr_lg.jpg" else ""
                    },
                    publishedDay = o.optString("published").takeIf { it.isNotBlank() }
                        ?.let { fmt.parse(it)?.time?.div(DAY_MS) } ?: 0L,
                )
            }.getOrNull()
        }
    }
}
