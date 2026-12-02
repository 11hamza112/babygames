package com.file.transfer.document.babygames.model

import androidx.compose.ui.graphics.Color
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import io.ktor.http.encodeURLPathPart
import io.ktor.http.isSuccess
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Where a channel's videos come from. Both are free public APIs without keys. */
sealed interface CartoonSource {
    /**
     * Hand-picked public-domain cartoons from the Internet Archive (archive.org/metadata API).
     * Every id was reviewed to be suitable for small children.
     */
    data class Archive(val ids: List<String>) : CartoonSource

    /** Educational animations from the NASA Image and Video Library (images-api.nasa.gov). */
    data class Nasa(val query: String) : CartoonSource
}

enum class CartoonChannel(val title: String, val emoji: String, val color: Color, val source: CartoonSource) {
    Funny(
        "Funny Friends", "😂", Color(0xFFFF9F1C),
        CartoonSource.Archive(
            listOf(
                "felix_the_cat_the_goos_that_laid_the_golden_egg", "Felix_BoldKingCole", "FelixTheCatInComicalamities",
                "FLIP_FROG-FIDDLESTICKS", "woody_woodpecker_pantry_panic", "mighty_mouse_wolf_wolf",
                "noveltoon_naughty_but_nice", "noveltoon_the_stupidstitious_cat", "little_lulu_bargain_counter_attack",
                "gabby_alls_well", "hectors_hectic_life", "YheAirRace", "little_audry_goofy_goofy_gander",
                "the_talking_magpies", "the_big_bad_wolf", "the_cobweb_hotel",
            ),
        ),
    ),
    Popeye(
        "Popeye", "💪", Color(0xFF3D8BFF),
        CartoonSource.Archive(
            listOf(
                "popeye_big_bad_sinbad", "popeye_the_sailor_ancient_fantasy", "popeye_taxi-turvey",
                "popeye_shuteye_popeye", "popeye_i_dont_scare", "popeye_private_eye_popeye",
                "popeye_fright_to_the_finish", "popeye_patriotic_popeye",
            ),
        ),
    ),
    FairyTales(
        "Fairy Tales", "🧚", Color(0xFFFF70A6),
        CartoonSource.Archive(
            listOf(
                "mother_goose_little_miss_muffet", "Cinderella", "JackFrost_", "bb_parade_of_the_wooden_soldiers",
                "Betty_Boop_Mother_Goose_Land_1933", "noveltoon_casper_tfg_theres_good_boos_tonight",
            ),
        ),
    ),
    Heroes(
        "Superheroes", "🦸", Color(0xFFFF6B6B),
        CartoonSource.Archive(
            listOf(
                "superman_mechanical_monsters", "superman_electric_earthquake",
                "superman_underground_world", "superman_billion_dollar_limited",
            ),
        ),
    ),
    Holidays(
        "Holidays", "🎄", Color(0xFF6BCB77),
        CartoonSource.Archive(listOf("RudolphTheRed-nosedReindeer1948", "SantasSuprise")),
    ),
    Safety(
        "Safety", "🐻", Color(0xFFB5651D),
        CartoonSource.Archive(listOf("smokey-bear-matchsticks", "tosmyrtn-Smokey_Bear_-_Campfire")),
    ),
    Space(
        "Space", "🚀", Color(0xFF9B5DE5),
        CartoonSource.Nasa("planets animation"),
    ),
}

data class Reel(
    val id: String,
    val title: String,
    val description: String,
    val channel: CartoonChannel,
    val videoUrl: String,
)

data class ReelPage(val reels: List<Reel>, val hasMore: Boolean)

/**
 * Loads and caches cartoon pages. Requests are de-duplicated, so the startup prefetch and the
 * Cartoons tab share the same in-flight work and the tab opens with videos already resolved.
 */
object CartoonRepository {
    private const val ARCHIVE_PAGE = 6
    private const val NASA_PAGE = 10

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Mutex()
    private val pages = mutableMapOf<Pair<CartoonChannel, Int>, Deferred<ReelPage>>()

    private val client by lazy {
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 20_000
                connectTimeoutMillis = 15_000
            }
        }
    }

    /** Shuffled once per launch so the feed feels fresh, but stable while the app runs. */
    private val archiveOrder: Map<CartoonChannel, List<String>> by lazy {
        CartoonChannel.entries.mapNotNull { ch ->
            (ch.source as? CartoonSource.Archive)?.let { ch to it.ids.shuffled() }
        }.toMap()
    }

    suspend fun page(channel: CartoonChannel, page: Int): ReelPage {
        val deferred = lock.withLock {
            pages.getOrPut(channel to page) { scope.async { load(channel, page) } }
        }
        return try {
            deferred.await()
        } catch (e: Throwable) {
            // Forget failures so "Try again" really retries.
            lock.withLock { if (pages[channel to page] === deferred) pages.remove(channel to page) }
            throw e
        }
    }

    private suspend fun load(channel: CartoonChannel, page: Int): ReelPage = when (val source = channel.source) {
        is CartoonSource.Archive -> {
            val ids = archiveOrder.getValue(channel)
            val slice = ids.drop((page - 1) * ARCHIVE_PAGE).take(ARCHIVE_PAGE)
            val reels = coroutineScope {
                slice.map { id -> async { runCatching { archiveReel(channel, id) }.getOrNull() } }.awaitAll()
            }.filterNotNull()
            check(reels.isNotEmpty() || slice.isEmpty()) { "Could not load cartoons" }
            ReelPage(reels, hasMore = page * ARCHIVE_PAGE < ids.size)
        }

        is CartoonSource.Nasa -> nasaPage(channel, source.query, page)
    }

    private suspend fun getJson(url: String) = client.get(url).let { response ->
        check(response.status.isSuccess()) { "HTTP ${response.status} for $url" }
        json.parseToJsonElement(response.bodyAsText())
    }

    private suspend fun archiveReel(channel: CartoonChannel, id: String): Reel? {
        val root = getJson("https://archive.org/metadata/$id").jsonObject
        val metadata = root["metadata"] as? JsonObject
        val files = (root["files"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val mp4s = files.mapNotNull { f ->
            val name = f.string("name") ?: return@mapNotNull null
            if (!name.endsWith(".mp4", ignoreCase = true)) return@mapNotNull null
            name to (f.string("size")?.toLongOrNull() ?: Long.MAX_VALUE)
        }
        // The 512kb derivative is small and H.264, which plays everywhere; otherwise take the smallest.
        val file = mp4s.firstOrNull { it.first.endsWith("_512kb.mp4") }?.first
            ?: mp4s.filter { it.second > 500_000 }.minByOrNull { it.second }?.first
            ?: return null
        val title = metadata?.string("title")?.let(::cleanTitle) ?: id.replace('_', ' ')
        return Reel(
            id = "ia:$id",
            title = title,
            description = cleanDescription(metadata?.string("description").orEmpty()),
            channel = channel,
            videoUrl = "https://archive.org/download/$id/${file.encodeURLPathPart()}",
        )
    }

    private val grownUpWords = listOf(
        "briefing", "conference", "interview", "press", "telecon", "town hall", "panel", "hearing",
        "memorial", "funeral", "accident", "tribute", "budget", "media day", "news", "ceremony", "remarks",
    )

    private suspend fun nasaPage(channel: CartoonChannel, query: String, page: Int): ReelPage {
        val url = "https://images-api.nasa.gov/search?q=${query.encodeURLParameter()}&media_type=video&page=$page&page_size=$NASA_PAGE"
        val collection = getJson(url).jsonObject["collection"]?.jsonObject ?: return ReelPage(emptyList(), false)
        val items = (collection["items"] as? JsonArray).orEmpty().mapNotNull { it as? JsonObject }
        val total = collection["metadata"]?.jsonObject?.string("total_hits")?.toIntOrNull() ?: 0
        val reels = coroutineScope {
            items.map { item ->
                async {
                    runCatching {
                        val data = (item["data"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return@runCatching null
                        val id = data.string("nasa_id") ?: return@runCatching null
                        val rawTitle = data.string("title").orEmpty()
                        val rawDescription = data.string("description").orEmpty()
                        if (grownUpWords.any { it in "$rawTitle $rawDescription".lowercase() }) return@runCatching null
                        val href = item.string("href") ?: return@runCatching null
                        val files = getJson(secure(href)).jsonArray.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
                        val video = listOf("~mobile.mp4", "~small.mp4", "~preview.mp4", "~medium.mp4", "~orig.mp4")
                            .firstNotNullOfOrNull { s -> files.firstOrNull { it.endsWith(s) } } ?: return@runCatching null
                        val description = cleanDescription(rawDescription)
                        Reel("nasa:$id", nasaTitle(rawTitle, description), description, channel, secure(video))
                    }.getOrNull()
                }
            }.awaitAll()
        }.filterNotNull()
        return ReelPage(reels, hasMore = page * NASA_PAGE < total && page < 6)
    }

    private fun JsonObject.string(key: String): String? = when (val v = this[key]) {
        is JsonPrimitive -> v.contentOrNull
        is JsonArray -> (v.firstOrNull() as? JsonPrimitive)?.contentOrNull
        else -> null
    }

    private fun secure(url: String) = url.replace("http://", "https://").replace(" ", "%20")

    private fun cleanTitle(raw: String): String {
        val t = raw.replace('_', ' ').replace(Regex("\\s+"), " ").trim()
        return if (t.length > 70) t.take(67).trimEnd() + "…" else t
    }

    private fun nasaTitle(raw: String, description: String): String {
        var t = cleanTitle(raw).replace(Regex("^[A-Za-z]{2,6}-\\d{8}-[A-Za-z0-9]+-\\d{4}-\\s*"), "")
        if (Regex("\\d{6,}").containsMatchIn(t) || !t.contains(' ')) {
            t = description.substringBefore('.').take(60).ifBlank { "Space adventure" }
        }
        return t
    }

    private fun cleanDescription(raw: String): String {
        val text = raw
            .replace(Regex("<[^>]*>"), " ")
            .replace("&nbsp;", " ").replace("&amp;", "&").replace("&quot;", "\"").replace("&#39;", "'")
            .replace(Regex("(?i)credit[s]?:.*$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val sentences = Regex("[^.!?]+[.!?]+").findAll(text).map { it.value.trim() }.toList()
        val short = buildString {
            for (s in sentences) {
                if (length + s.length > 200) break
                if (isNotEmpty()) append(' ')
                append(s)
            }
        }
        return short.ifEmpty { text.take(180) }
    }
}
