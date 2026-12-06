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

@Composable
fun StatsScreen(titles: List<Title>) {
    val now = System.currentTimeMillis()
    val monthAgo = now - 30L * 24 * 60 * 60 * 1000
    val rated = titles.filter { it.rating > 0 }
    val avg = if (rated.isEmpty()) "-" else String.format(Locale.ENGLISH, "%.1f", rated.map { it.rating }.average())
    val episodes = titles.filter { it.type == TYPE_SERIES }.sumOf { it.watchedEpisodes }
    val movies = titles.count { it.type == TYPE_MOVIE && it.status == STATUS_COMPLETED }
    val last30 = titles.count { it.lastWatchedAt >= monthAgo }
    val counts = (1..10).map { r -> rated.count { it.rating == r } }
    val maxCount = maxOf(1, counts.max())
    val top = rated.sortedByDescending { it.rating }.take(5)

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
            StatCard("Titles", "${titles.size}", Modifier.weight(1f))
            StatCard("Completed", "${titles.count { it.status == STATUS_COMPLETED }}", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Episodes watched", "$episodes", Modifier.weight(1f))
            StatCard("Movies watched", "$movies", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Average rating", avg, Modifier.weight(1f))
            StatCard("Active, last 30 days", "$last30", Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Watching", "${titles.count { it.status == STATUS_WATCHING }}", Modifier.weight(1f))
            StatCard("Plan / Dropped", "${titles.count { it.status == STATUS_PLAN }} / ${titles.count { it.status == STATUS_DROPPED }}", Modifier.weight(1f))
        }

        Text("Your ratings", style = MaterialTheme.typography.titleMedium)
        if (rated.isEmpty()) {
            Text("Rate a title to see this chart.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            for (r in 10 downTo 1) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$r", modifier = Modifier.width(28.dp), style = MaterialTheme.typography.bodySmall)
                    LinearProgressIndicator(
                        progress = { counts[r - 1].toFloat() / maxCount },
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${counts[r - 1]}",
                        modifier = Modifier.width(32.dp).padding(start = 8.dp),
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        if (top.isNotEmpty()) {
            Text("Top rated", style = MaterialTheme.typography.titleMedium)
            top.forEach { t ->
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
