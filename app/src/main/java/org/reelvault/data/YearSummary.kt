package org.reelvault.data

import java.time.Instant
import java.time.Month
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

data class YearSummary(
    val titles: Int,
    val episodes: Int,
    val movies: Int,
    val games: Int,
    val books: Int,
    val busiestMonth: String,
    val top: List<Title>
)

// Worked out from the watch history of one calendar year.
fun summarizeYear(titles: List<Title>, logs: List<WatchLog>, year: Int, zone: ZoneId): YearSummary {
    val byId = titles.associateBy { it.id }
    fun date(log: WatchLog) = Instant.ofEpochMilli(log.watchedAt).atZone(zone)
    val inYear = logs.filter { it.titleId in byId && date(it).year == year }
    val active = inYear.map { it.titleId }.distinct().mapNotNull { byId[it] }
    val finished = inYear
        .filter { it.label == "Watched" || it.label.endsWith("finished", ignoreCase = true) }
        .map { it.titleId }.distinct().mapNotNull { byId[it] }
    val month: Month? = inYear.groupingBy { date(it).month }.eachCount().maxByOrNull { it.value }?.key
    return YearSummary(
        titles = active.size,
        episodes = inYear.count {
            val type = byId[it.titleId]?.type
            type == TYPE_SERIES || type == TYPE_ANIME
        },
        movies = finished.count { it.type == TYPE_MOVIE },
        games = finished.count { it.type == TYPE_GAME },
        books = finished.count { it.type == TYPE_BOOK },
        busiestMonth = month?.getDisplayName(TextStyle.FULL, Locale.ENGLISH) ?: "-",
        top = active.filter { it.rating > 0 }.sortedByDescending { it.rating }.take(3)
    )
}
