package org.reelvault.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import kotlinx.coroutines.flow.Flow
import org.reelvault.data.WatchLog
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import org.reelvault.data.STATUS_COMPLETED
import org.reelvault.data.STATUS_DROPPED
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.STATUS_WATCHING
import org.reelvault.data.TYPE_ANIME
import org.reelvault.data.TYPE_BOOK
import org.reelvault.data.TYPE_GAME
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.isSingleEntry
import org.reelvault.data.Title

// All the numbers the Stats screen shows, worked out in one pass over the library.
private class Summary(
    val titles: Int,
    val completed: Int,
    val watching: Int,
    val plan: Int,
    val dropped: Int,
    val episodes: Int,
    val movies: Int,
    val last30: Int,
    val avg: String,
    val counts: List<Int>,
    val maxCount: Int,
    val top: List<Title>,
    val hours: Int,
    val games: Int,
    val booksFinished: Int,
    val pagesRead: Int
) {
    val rated: Int get() = counts.sum()
}

private fun summarize(titles: List<Title>, now: Long): Summary {
    val monthAgo = now - 30L * 24 * 60 * 60 * 1000
    val rated = titles.filter { it.rating > 0 }
    val byRating = rated.groupingBy { it.rating }.eachCount()
    val counts = (1..10).map { byRating[it] ?: 0 }
    val byStatus = titles.groupingBy { it.status }.eachCount()
    return Summary(
        titles = titles.size,
        completed = byStatus[STATUS_COMPLETED] ?: 0,
        watching = byStatus[STATUS_WATCHING] ?: 0,
        plan = byStatus[STATUS_PLAN] ?: 0,
        dropped = byStatus[STATUS_DROPPED] ?: 0,
        episodes = titles.filter { it.type == TYPE_SERIES || it.type == TYPE_ANIME }.sumOf { it.watchedEpisodes },
        movies = titles.count { isSingleEntry(it.type) && it.status == STATUS_COMPLETED },
        last30 = titles.count { it.lastWatchedAt >= monthAgo },
        avg = if (rated.isEmpty()) "-" else String.format(Locale.ENGLISH, "%.1f", rated.map { it.rating }.average()),
        counts = counts,
        maxCount = maxOf(1, counts.maxOrNull() ?: 0),
        top = rated.sortedByDescending { it.rating }.take(5),
        hours = titles.filter { it.type == TYPE_GAME }.sumOf { it.hoursPlayed },
        games = titles.count { it.type == TYPE_GAME },
        booksFinished = titles.count { it.type == TYPE_BOOK && it.status == STATUS_COMPLETED },
        pagesRead = titles.filter { it.type == TYPE_BOOK }.sumOf { it.watchedEpisodes }
    )
}

@Composable
fun StatsScreen(titles: List<Title>, allLogs: Flow<List<WatchLog>>) {
    val logs by allLogs.collectAsState(initial = emptyList())
    val s = remember(titles) { summarize(titles, System.currentTimeMillis()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "Stats",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        YearCard(titles, logs)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Titles", "${s.titles}", Modifier.weight(1f))
            StatCard("Completed", "${s.completed}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Episodes watched", "${s.episodes}", Modifier.weight(1f))
            StatCard("Movies & games finished", "${s.movies}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Average rating", s.avg, Modifier.weight(1f))
            StatCard("Active, last 30 days", "${s.last30}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Watching", "${s.watching}", Modifier.weight(1f))
            StatCard("Plan / Dropped", "${s.plan} / ${s.dropped}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Games", "${s.games}", Modifier.weight(1f))
            StatCard("Hours played", "${s.hours}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Books finished", "${s.booksFinished}", Modifier.weight(1f))
            StatCard("Pages read", "${s.pagesRead}", Modifier.weight(1f))
        }

        Text("Last 12 months", style = MaterialTheme.typography.titleMedium)
        MonthlyChart(titles)

        Text("Your ratings", style = MaterialTheme.typography.titleMedium)
        if (s.rated == 0) {
            Text("Rate a title to see this chart.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            for (r in 10 downTo 1) {
                val count = s.counts[r - 1]
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$r", modifier = Modifier.width(28.dp), style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { count.toFloat() / s.maxCount },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "$count",
                        modifier = Modifier.width(32.dp).padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (s.top.isNotEmpty()) {
            Text("Top rated", style = MaterialTheme.typography.titleMedium)
            s.top.forEach { t ->
                Text("${t.rating}/10  \u00B7  ${t.name}", style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}


// Titles last watched in each of the last 12 months, oldest first. Returns (label, count) pairs.
private fun monthlyCounts(titles: List<Title>, today: LocalDate): List<Pair<String, Int>> {
    val zone = ZoneId.systemDefault()
    val startMonth = today.withDayOfMonth(1).minusMonths(11)
    val counts = IntArray(12)
    titles.forEach { t ->
        if (t.lastWatchedAt > 0) {
            val d = java.time.Instant.ofEpochMilli(t.lastWatchedAt).atZone(zone).toLocalDate()
            val idx = (d.year * 12 + d.monthValue) - (startMonth.year * 12 + startMonth.monthValue)
            if (idx in 0..11) counts[idx]++
        }
    }
    return (0 until 12).map { i ->
        val m = startMonth.plusMonths(i.toLong())
        m.month.getDisplayName(TextStyle.SHORT, Locale.ENGLISH) to counts[i]
    }
}

@Composable
private fun MonthlyChart(titles: List<Title>) {
    val data = remember(titles) { monthlyCounts(titles, LocalDate.now()) }
    val max = maxOf(1, data.maxOf { it.second })
    val barColor = MaterialTheme.colorScheme.primary
    val labelColor = MaterialTheme.colorScheme.onSurfaceVariant
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Canvas(modifier = Modifier.fillMaxWidth().height(140.dp)) {
            val slot = size.width / data.size
            val barW = slot * 0.6f
            data.forEachIndexed { i, (_, count) ->
                val h = size.height * (count.toFloat() / max)
                if (count > 0) {
                    drawRect(
                        color = barColor,
                        topLeft = Offset(i * slot + (slot - barW) / 2, size.height - h),
                        size = Size(barW, h)
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            data.forEachIndexed { i, (label, _) ->
                Text(
                    if (i % 2 == 0) label else "",
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.labelSmall,
                    color = labelColor
                )
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
