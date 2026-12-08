package org.reelvault.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.util.Locale
import org.reelvault.data.STATUS_COMPLETED
import org.reelvault.data.STATUS_DROPPED
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.STATUS_WATCHING
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.TYPE_SERIES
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
    val top: List<Title>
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
        episodes = titles.filter { it.type == TYPE_SERIES }.sumOf { it.watchedEpisodes },
        movies = titles.count { it.type == TYPE_MOVIE && it.status == STATUS_COMPLETED },
        last30 = titles.count { it.lastWatchedAt >= monthAgo },
        avg = if (rated.isEmpty()) "-" else String.format(Locale.ENGLISH, "%.1f", rated.map { it.rating }.average()),
        counts = counts,
        maxCount = maxOf(1, counts.maxOrNull() ?: 0),
        top = rated.sortedByDescending { it.rating }.take(5)
    )
}

@Composable
fun StatsScreen(titles: List<Title>) {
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
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Titles", "${s.titles}", Modifier.weight(1f))
            StatCard("Completed", "${s.completed}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Episodes watched", "${s.episodes}", Modifier.weight(1f))
            StatCard("Movies watched", "${s.movies}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Average rating", s.avg, Modifier.weight(1f))
            StatCard("Active, last 30 days", "${s.last30}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Watching", "${s.watching}", Modifier.weight(1f))
            StatCard("Plan / Dropped", "${s.plan} / ${s.dropped}", Modifier.weight(1f))
        }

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
