package com.file.transfer.document.babygames.model

import androidx.compose.ui.graphics.Color
import io.ktor.client.HttpClient
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.encodeURLParameter
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.contentOrNull

/** A cartoon/animation topic for the reels feed, with kid-sized facts read aloud on demand. */
enum class ReelTopic(
    val title: String,
    val emoji: String,
    val query: String,
    val color: Color,
    val facts: List<String>,
) {
    Planets(
        "Planets", "🪐", "solar system", Color(0xFF9B5DE5),
        listOf(
            "There are eight planets in our solar system.",
            "Jupiter is the biggest planet. More than a thousand Earths could fit inside it!",
            "Saturn has beautiful rings made of ice and rock.",
            "Mercury is the planet closest to the Sun.",
        ),
    ),
    Moon(
        "Moon", "🌙", "moon animation", Color(0xFF3D8BFF),
        listOf(
            "The Moon goes around the Earth about once a month.",
            "Astronauts left footprints on the Moon that are still there!",
            "The Moon has no air, so there is no wind and no sound.",
        ),
    ),
    Earth(
        "Earth", "🌍", "earth animation", Color(0xFF4ECDC4),
        listOf(
            "Earth is the only planet we know that has life.",
            "Most of the Earth is covered with water.",
            "The Earth spins around once every day. That's why we have day and night!",
        ),
    ),
    Mars(
        "Mars", "🔴", "mars rover", Color(0xFFFF6B6B),
        listOf(
            "Mars is called the Red Planet because its dust is red.",
            "Robots called rovers drive around on Mars and take pictures.",
            "Mars has the tallest volcano in the solar system.",
        ),
    ),
    Sun(
        "Sun", "☀️", "sun", Color(0xFFFF9F1C),
        listOf(
            "The Sun is a star. It's the closest star to us!",
            "The Sun gives us light and keeps us warm.",
            "Never look straight at the Sun. It can hurt your eyes!",
        ),
    ),
    Rockets(
        "Rockets", "🚀", "rocket launch", Color(0xFFFF70A6),
        listOf(
            "Rockets push fire downward so they can zoom up into space.",
            "Countdown! Ten, nine, eight... blast off!",
            "Rockets go faster than anything else people have built.",
        ),
    ),
    Astronauts(
        "Astronauts", "👩‍🚀", "astronaut spacewalk", Color(0xFF6BCB77),
        listOf(
            "Astronauts float in space because they are falling around the Earth.",
            "Astronauts live on the Space Station, high above our heads.",
            "A space suit is like a tiny spaceship that astronauts wear.",
        ),
    ),
    Stars(
        "Stars", "✨", "hubble", Color(0xFF5B5FD9),
        listOf(
            "Stars are giant balls of hot, glowing gas.",
            "There are more stars in space than grains of sand on all the beaches!",
            "A big group of stars is called a galaxy. We live in the Milky Way.",
        ),
    ),
}

data class Reel(
    val id: String,
    val title: String,
    val description: String,
    val collectionUrl: String,
    val topic: ReelTopic,
    val fact: String,
)

data class ReelPage(val reels: List<Reel>, val hasMore: Boolean)

/**
 * Educational animations from the public NASA Image and Video Library
 * (https://images.nasa.gov, no API key needed). All content is NASA-produced and kid-safe;
 * press events and grown-up briefings are filtered out.
 */
object NasaReelsApi {
    private const val SEARCH_URL = "https://images-api.nasa.gov/search"
    private const val PAGE_SIZE = 25

    private val json = Json { ignoreUnknownKeys = true }

    private val client by lazy {
        HttpClient {
            install(HttpTimeout) {
                requestTimeoutMillis = 20_000
                connectTimeoutMillis = 15_000
            }
        }
    }

    private val grownUpWords = listOf(
        "briefing", "conference", "interview", "press", "telecon", "town hall", "panel", "hearing",
        "q&a", "memorial", "funeral", "accident", "tribute", "budget", "media day", "live shot",
        "news", "awards", "ceremony", "speech", "remarks", "update", "teleconference",
    )

    // Cached per topic so the feed survives tab switches.
    private val cache = mutableMapOf<Pair<ReelTopic, Int>, ReelPage>()
    private val videoUrls = mutableMapOf<String, String>()

    suspend fun search(topic: ReelTopic, page: Int): ReelPage {
        cache[topic to page]?.let { return it }
        val url = "$SEARCH_URL?q=${topic.query.encodeURLParameter()}&media_type=video&page=$page&page_size=$PAGE_SIZE"
        val response = client.get(url)
        check(response.status.isSuccess()) { "NASA search failed: ${response.status}" }
        val root = json.parseToJsonElement(response.bodyAsText()).jsonObject
        val collection = root["collection"]?.jsonObject ?: return ReelPage(emptyList(), false)
        val items = collection["items"] as? JsonArray ?: JsonArray(emptyList())
        val totalHits = collection["metadata"]?.jsonObject?.get("total_hits")?.jsonPrimitive?.contentOrNull?.toIntOrNull() ?: 0

        val reels = items.mapIndexedNotNull { index, element ->
            val item = element as? JsonObject ?: return@mapIndexedNotNull null
            val href = item["href"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
            val data = (item["data"] as? JsonArray)?.firstOrNull()?.jsonObject ?: return@mapIndexedNotNull null
            val id = data["nasa_id"]?.jsonPrimitive?.contentOrNull ?: return@mapIndexedNotNull null
            val rawTitle = data["title"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val rawDescription = data["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
            val haystack = "$rawTitle $rawDescription".lowercase()
            if (grownUpWords.any { it in haystack }) return@mapIndexedNotNull null
            val description = cleanDescription(rawDescription)
            Reel(
                id = id,
                title = cleanTitle(rawTitle, description, topic),
                description = description,
                collectionUrl = secure(href),
                topic = topic,
                fact = topic.facts[(page * PAGE_SIZE + index) % topic.facts.size],
            )
        }.distinctBy { it.id }

        val result = ReelPage(reels, hasMore = page * PAGE_SIZE < totalHits && page < 8)
        cache[topic to page] = result
        return result
    }

    /** Picks a phone-friendly MP4 rendition from the item's asset manifest. */
    suspend fun videoUrl(reel: Reel): String {
        videoUrls[reel.id]?.let { return it }
        val response = client.get(reel.collectionUrl)
        check(response.status.isSuccess()) { "Asset lookup failed: ${response.status}" }
        val files = json.parseToJsonElement(response.bodyAsText()).jsonArray
            .mapNotNull { it.jsonPrimitive.contentOrNull }
        val preferred = listOf("~mobile.mp4", "~small.mp4", "~preview.mp4", "~medium.mp4", "~orig.mp4")
        val chosen = preferred.firstNotNullOfOrNull { suffix -> files.firstOrNull { it.endsWith(suffix) } }
            ?: files.firstOrNull { it.endsWith(".mp4") }
            ?: error("No playable video")
        return secure(chosen).also { videoUrls[reel.id] = it }
    }

    private fun secure(url: String) = url.replace("http://", "https://").replace(" ", "%20")

    private fun cleanDescription(raw: String): String {
        val text = raw
            .replace(Regex("<[^>]*>"), " ")
            .replace(Regex("(?i)credit[s]?:.*$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        val sentences = Regex("[^.!?]+[.!?]+").findAll(text).map { it.value.trim() }.toList()
        val short = buildString {
            for (s in sentences) {
                if (length + s.length > 220) break
                if (isNotEmpty()) append(' ')
                append(s)
            }
        }
        return short.ifEmpty { text.take(200) }
    }

    private fun cleanTitle(raw: String, description: String, topic: ReelTopic): String {
        var t = raw.replace('_', ' ').replace(Regex("\\s+"), " ").trim()
        // Strip archive codes such as "JPL-20201221-M2020f-0002-".
        t = t.replace(Regex("^[A-Za-z]{2,6}-\\d{8}-[A-Za-z0-9]+-\\d{4}-\\s*"), "")
        val looksLikeFileName = Regex("\\d{6,}").containsMatchIn(t) || !t.contains(' ') || t.length < 4
        if (looksLikeFileName) {
            t = description.substringBefore('.').take(60).ifBlank { "${topic.title} adventure" }
        }
        return if (t.length > 70) t.take(67).trimEnd() + "…" else t
    }
}
