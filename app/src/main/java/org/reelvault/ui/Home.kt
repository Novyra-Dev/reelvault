package org.reelvault.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import org.reelvault.data.*

private val TileShape = RoundedCornerShape(22.dp)

// Height of the floating bar, so lists can scroll behind it and still reach their last item.
val LocalBottomSpace = compositionLocalOf { 0.dp }

private val BROWSE = listOf(
    Triple("Library", "ALL", "\uD83D\uDDC2\uFE0F"),
    Triple("Movies", TYPE_MOVIE, "\uD83C\uDFAC"),
    Triple("Series", TYPE_SERIES, "\uD83D\uDCFA"),
    Triple("Anime", TYPE_ANIME, "\uD83C\uDF8C"),
    Triple("Games", TYPE_GAME, "\uD83C\uDFAE"),
    Triple("Books", TYPE_BOOK, "\uD83D\uDCDA")
)

@Composable
private fun edge() = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

@Composable
private fun Heading(text: String) =
    Text(text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

@Composable
private fun Tile(label: String, count: Int?, onClick: () -> Unit, art: @Composable () -> Unit) {
    Column(Modifier.width(112.dp)) {
        Surface(
            onClick = onClick,
            modifier = Modifier.size(112.dp),
            shape = TileShape,
            color = MaterialTheme.colorScheme.surface,
            border = edge()
        ) { Box(contentAlignment = Alignment.Center) { art() } }
        Text(label, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (count != null) {
            Text("$count", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun HomeScreen(
    titles: List<Title>,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onLibrary: (type: String, list: String?) -> Unit,
    onStats: () -> Unit,
    onSettings: () -> Unit
) {
    val hour = LocalTime.now().hour
    val greeting = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Good afternoon"
        else -> "Good evening"
    }
    val watching = titles.filter { it.status == STATUS_WATCHING }.sortedByDescending { it.lastWatchedAt }.take(4)
    val lists = titles.flatMap { parseTags(it.tags) }.distinct().sortedBy { it.lowercase() }

    val bottom = LocalBottomSpace.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 16.dp + bottom),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(greeting, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
                Text("Reelvault", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            FilledTonalIconButton(onClick = onSettings) { Icon(Icons.Default.Settings, "Settings") }
        } }
        item { Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = onAdd, modifier = Modifier.weight(1f).height(56.dp)) { Text("+ Add title") }
            TonightPicker(titles, onOpen, Modifier.weight(1f).height(56.dp))
        } }

        item { Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { Heading("Continue watching") }
            IconButton(onClick = onAdd) { Icon(Icons.Default.Add, "Add title") }
        } }
        item { Surface(
            shape = TileShape,
            color = MaterialTheme.colorScheme.surface,
            border = edge(),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(vertical = 6.dp)) {
                if (watching.isEmpty()) {
                    Text("Nothing in progress yet.", Modifier.padding(16.dp))
                }
                watching.forEach { t ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onOpen(t.id) }.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        PosterImage(t.posterPath, Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)))
                        Spacer(Modifier.width(14.dp))
                        Column {
                            Text(t.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                "${typeLabel(t.type)} \u2022 ${progressText(t)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        } }

        if (lists.isNotEmpty()) {
            item { Heading("Your lists") }
            item { LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(lists) { name ->
                    val inList = titles.filter { name in parseTags(it.tags) }
                    Tile(name, inList.size, { onLibrary("ALL", name) }) {
                        PosterImage(
                            inList.firstOrNull { it.posterPath.isNotEmpty() }?.posterPath ?: "",
                            Modifier.fillMaxSize()
                        )
                    }
                }
            } }
        }

        item { Heading("Browse") }
        item { LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(BROWSE) { (label, type, emoji) ->
                val count = titles.count { type == "ALL" || it.type == type }
                Tile(label, count, { onLibrary(type, null) }) {
                    Text(emoji, style = MaterialTheme.typography.displayMedium)
                }
            }
            item {
                Tile("Stats", null, onStats) { Text("\uD83D\uDCCA", style = MaterialTheme.typography.displayMedium) }
            }
        } }
    }
}

// Floating bar: home, the last thing you watched, and search.
@Composable
fun FloatingBar(titles: List<Title>, onHome: () -> Unit, onOpen: (Long) -> Unit, onSearch: () -> Unit) {
    val last = titles.filter { it.lastWatchedAt > 0 }.maxByOrNull { it.lastWatchedAt }
    val solid = MaterialTheme.colorScheme.surfaceContainerHigh
    Row(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(onClick = onHome, shape = CircleShape, color = solid, border = edge(), modifier = Modifier.size(56.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Home, "Home") }
        }
        Box(Modifier.weight(1f)) {
            if (last != null) {
                Surface(
                    onClick = { onOpen(last.id) },
                    shape = CircleShape,
                    color = solid,
                    border = edge(),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Row(Modifier.padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        PosterImage(last.posterPath, Modifier.size(44.dp).clip(CircleShape))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(last.name, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(progressText(last), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                        }
                    }
                }
            }
        }
        Surface(onClick = onSearch, shape = CircleShape, color = solid, border = edge(), modifier = Modifier.size(56.dp)) {
            Box(contentAlignment = Alignment.Center) { Icon(Icons.Default.Search, "Search") }
        }
    }
}
