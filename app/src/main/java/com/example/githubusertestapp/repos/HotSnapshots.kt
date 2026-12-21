package com.example.githubusertestapp.repos

import com.example.githubusertestapp.model.HotRepo
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.text.SimpleDateFormat
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

private const val DAY_MILLIS = 86_400_000L

/** One raw row of the snapshot history: date, full_name, stars, forks, pushed_at, owner_avatar_url. */
data class StarSnapshot(
    val date: String,
    val fullName: String,
    val stars: Int,
    val forks: Int,
    val pushedAt: String?,
    val ownerAvatarUrl: String?
)

/**
 * Parses the bundled snapshot store. Tolerant on purpose: the collector may add
 * fields over time, and older stores may be missing some, so unknown fields are
 * ignored and rows missing a field we require are skipped rather than failing
 * the whole load. A malformed or missing "snapshots" array yields an empty list.
 */
fun parseSnapshots(json: String): List<StarSnapshot> {
    val root = runCatching { JsonParser.parseString(json) }.getOrNull()?.asJsonObject
        ?: return emptyList()
    val array = root.getAsJsonArray("snapshots") ?: return emptyList()
    return array.mapNotNull { element ->
        val obj = runCatching { element.asJsonObject }.getOrNull() ?: return@mapNotNull null
        val fullName = jsonString(obj, "full_name")
        if (fullName.isNullOrBlank()) return@mapNotNull null
        val date = jsonString(obj, "date") ?: return@mapNotNull null
        StarSnapshot(
            date = date,
            fullName = fullName,
            stars = jsonNumber(obj, "stars") ?: 0,
            forks = jsonNumber(obj, "forks") ?: 0,
            pushedAt = jsonString(obj, "pushed_at"),
            ownerAvatarUrl = jsonString(obj, "owner_avatar_url")
        )
    }
}

private fun jsonString(obj: JsonObject, name: String): String? =
    obj.get(name)?.takeIf { it.isJsonPrimitive }?.asString

private fun jsonNumber(obj: JsonObject, name: String): Int? =
    obj.get(name)?.takeIf { it.isJsonPrimitive && it.asJsonPrimitive.isNumber }?.asInt

/**
 * Days since the Unix epoch for an ISO "yyyy-MM-dd" date, or null when the row
 * cannot be parsed. java.util is used (not java.time) because the project does
 * not enable core library desugaring and the minimum SDK is 24.
 */
private fun epochDay(iso: String): Long? = runCatching {
    val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }
    val calendar = GregorianCalendar(TimeZone.getTimeZone("UTC"))
    val parsedDate = parser.parse(iso) ?: return@runCatching null
    calendar.time = parsedDate
    calendar.timeInMillis / DAY_MILLIS
}.getOrNull()

/**
 * Computes the hot list for a [daysBack]-day window.
 *
 * For each repository with snapshots on at least two distinct days, velocity is
 * latest_stars minus the stars of the most recent snapshot on or before
 * (latest_day - daysBack). Repositories without that history, and
 * repositories whose stars did not increase, are excluded: a missing historical
 * snapshot must never be turned into invented growth. Results are ordered
 * deterministically by velocity (descending), then full name (ascending).
 */
fun computeHot(daysBack: Int, rows: List<StarSnapshot>): List<HotRepo> {
    val hot = mutableListOf<HotRepo>()
    for ((fullName, snapshots) in rows.groupBy { it.fullName }) {
        val byDay = mutableMapOf<Long, StarSnapshot>()
        for (snapshot in snapshots) {
            val day = epochDay(snapshot.date) ?: continue
            byDay[day] = snapshot // Same-day re-runs replace the old row; either value is current.
        }
        if (byDay.size < 2) continue
        val latestDay = byDay.keys.maxOrNull() ?: continue
        val targetDay = latestDay - daysBack
        val earlierDay = byDay.keys.filter { it <= targetDay }.maxOrNull() ?: continue
        val latest = byDay[latestDay]!!
        val earlier = byDay[earlierDay]!!
        val velocity = latest.stars - earlier.stars
        if (velocity <= 0) continue
        hot += HotRepo(
            fullName = fullName,
            ownerAvatarUrl = latest.ownerAvatarUrl,
            currentStars = latest.stars,
            velocity = velocity,
            forks = latest.forks,
            pushedAt = latest.pushedAt
        )
    }
    return hot.sortedWith(
        compareByDescending<HotRepo> { it.velocity }.thenBy { it.fullName }
    )
}