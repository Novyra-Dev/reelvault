@file:OptIn(ExperimentalMaterial3Api::class)

package org.reelvault.ui

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import org.reelvault.data.STATUS_COMPLETED
import org.reelvault.data.STATUS_DROPPED
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.STATUS_WATCHING
import org.reelvault.data.TYPE_ANIME
import org.reelvault.data.TYPE_BOOK
import org.reelvault.data.TYPE_GAME
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.isSingleEntry
import org.reelvault.data.Title
import org.reelvault.data.WatchLog
import org.reelvault.data.deletePosterFile
import org.reelvault.data.joinTags
import org.reelvault.data.parseSeasons
import org.reelvault.data.parseTags
import org.reelvault.data.savePoster
import org.reelvault.data.seasonPosition
import org.reelvault.data.statusLabelFor
import org.reelvault.data.typeLabel

private val STATUSES = listOf(STATUS_WATCHING, STATUS_COMPLETED, STATUS_PLAN, STATUS_DROPPED)

@Composable
fun EditorScreen(
    existing: Title?,
    logs: List<WatchLog>,
    onSave: (Title) -> Unit,
    onDelete: (Title) -> Unit,
    onRewatch: (Title) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val base = remember(existing?.id) { existing ?: Title(name = "") }
    val startSeasons = remember(base.id) { parseSeasons(base.seasonEpisodes) }
    val startPos = remember(base.id) { seasonPosition(base.watchedEpisodes, startSeasons) }

    var name by rememberSaveable(base.id) { mutableStateOf(base.name) }
    var type by rememberSaveable(base.id) { mutableStateOf(base.type) }
    var total by rememberSaveable(base.id) {
        mutableStateOf(if (!isSingleEntry(base.type) && base.totalEpisodes > 0) base.totalEpisodes.toString() else "")
    }
    var watched by rememberSaveable(base.id) { mutableStateOf(base.watchedEpisodes.toString()) }
    var seasonText by rememberSaveable(base.id) { mutableStateOf(base.seasonEpisodes.replace(",", ", ")) }
    var curSeason by rememberSaveable(base.id) { mutableStateOf((startPos?.first ?: 1).toString()) }
    var curEp by rememberSaveable(base.id) { mutableStateOf((startPos?.second ?: 0).toString()) }
    var rating by rememberSaveable(base.id) { mutableStateOf(base.rating.toFloat()) }
    var status by rememberSaveable(base.id) { mutableStateOf(base.status) }
    var lastWatched by rememberSaveable(base.id) { mutableStateOf(base.lastWatchedAt) }
    var notes by rememberSaveable(base.id) { mutableStateOf(base.notes) }
    var hours by rememberSaveable(base.id) { mutableStateOf(if (base.hoursPlayed > 0) base.hoursPlayed.toString() else "") }
    var platform by rememberSaveable(base.id) { mutableStateOf(base.platform) }
    var listsText by rememberSaveable(base.id) { mutableStateOf(parseTags(base.tags).joinToString(", ")) }
    var poster by rememberSaveable(base.id) { mutableStateOf(base.posterPath) }

    var showDate by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val isMovie = isSingleEntry(type)
    val isBook = type == TYPE_BOOK
    val ratingInt = rating.roundToInt()
    val seasons = parseSeasons(seasonText)
    val hasSeasons = !isMovie && seasons.isNotEmpty()

    // Going back without saving: throw away a poster picked in this session.
    val leave = {
        if (poster != base.posterPath) deletePosterFile(poster)
        onBack()
    }
    BackHandler { leave() }

    val pickPoster = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val newPath = savePoster(context, uri)
                if (newPath != null) {
                    if (poster != base.posterPath) deletePosterFile(poster)
                    poster = newPath
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add title" else "Edit title") },
                navigationIcon = {
                    IconButton(onClick = { leave() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (existing != null) {
                        IconButton(onClick = { confirmDelete = true }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete")
                        }
                    }
                }
            )
        }
    ) { pad ->
        Column(
            modifier = Modifier
                .padding(pad)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                PosterImage(
                    poster,
                    Modifier.size(90.dp, 135.dp).clip(RoundedCornerShape(10.dp))
                )
                Spacer(Modifier.width(16.dp))
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    OutlinedButton(onClick = {
                        pickPoster.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }) { Text("Choose poster") }
                    if (poster.isNotEmpty()) {
                        TextButton(onClick = {
                            if (poster != base.posterPath) deletePosterFile(poster)
                            poster = ""
                        }) { Text("Remove poster") }
                    }
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                listOf(TYPE_SERIES, TYPE_ANIME, TYPE_MOVIE, TYPE_GAME, TYPE_BOOK).forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(typeLabel(t)) }
                    )
                }
            }

            if (type == TYPE_GAME) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = hours,
                        onValueChange = { hours = it.filter(Char::isDigit).take(6) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Hours played") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = platform,
                        onValueChange = { platform = it.take(30) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Platform") },
                        singleLine = true
                    )
                }
            }

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                STATUSES.forEach { s ->
                    FilterChip(
                        selected = status == s,
                        onClick = { status = s },
                        label = { Text(statusLabelFor(type, s)) }
                    )
                }
            }

            if (!isMovie) {
                if (!isBook) OutlinedTextField(
                    value = seasonText,
                    onValueChange = { s -> seasonText = s.filter { c -> c.isDigit() || c == ',' || c == ' ' }.take(80) },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Episodes per season (optional)") },
                    supportingText = { Text("Example: 10, 8, 12 means 3 seasons") },
                    singleLine = true
                )
                if (hasSeasons) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = curSeason,
                            onValueChange = { curSeason = it.filter(Char::isDigit).take(3) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Season") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = curEp,
                            onValueChange = { curEp = it.filter(Char::isDigit).take(4) },
                            modifier = Modifier.weight(1f),
                            label = { Text("Episode") },
                            supportingText = { Text("0 = not started") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                    Text(
                        "${seasons.size} seasons \u00B7 ${seasons.sum()} episodes in total",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = watched,
                            onValueChange = { watched = it.filter(Char::isDigit).take(4) },
                            modifier = Modifier.weight(1f),
                            label = { Text(if (isBook) "Pages read" else "Watched ep.") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                        OutlinedTextField(
                            value = total,
                            onValueChange = { total = it.filter(Char::isDigit).take(4) },
                            modifier = Modifier.weight(1f),
                            label = { Text(if (isBook) "Total pages" else "Total ep.") },
                            supportingText = { Text("Empty = unknown") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                        )
                    }
                }
            }

            Column {
                Text(if (ratingInt == 0) "Rating: not rated" else "Rating: $ratingInt / 10")
                Slider(
                    value = rating,
                    onValueChange = { rating = it },
                    valueRange = 0f..10f,
                    steps = 9
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedButton(onClick = { showDate = true }, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Default.DateRange, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Watched: ${formatDate(lastWatched)}")
                }
                TextButton(onClick = { lastWatched = System.currentTimeMillis() }) {
                    Text("Today")
                }
            }

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Notes") },
                minLines = 3
            )

            OutlinedTextField(
                value = listsText,
                onValueChange = { listsText = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Lists") },
                supportingText = { Text("Separate with commas. Example: family, travel") },
                singleLine = true
            )

            if (existing != null) {
                if (existing.timesWatched > 0) {
                    Text(
                        "Finished ${existing.timesWatched} time(s)",
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (existing.status == STATUS_COMPLETED) {
                    OutlinedButton(
                        onClick = { onRewatch(existing) },
                        modifier = Modifier.fillMaxWidth()
                    ) { Text("Watch again (start a new run)") }
                }
            }

            Button(
                onClick = {
                    val seasonsNorm = if (isMovie) emptyList<Int>() else seasons
                    val totalI: Int
                    var watchedI: Int
                    if (isMovie) {
                        totalI = 1
                        watchedI = if (status == STATUS_COMPLETED) 1 else 0
                    } else if (seasonsNorm.isNotEmpty()) {
                        totalI = seasonsNorm.sum()
                        val s = (curSeason.toIntOrNull() ?: 1).coerceIn(1, seasonsNorm.size)
                        val e = (curEp.toIntOrNull() ?: 0).coerceIn(0, seasonsNorm[s - 1])
                        watchedI = seasonsNorm.take(s - 1).sum() + e
                    } else {
                        totalI = total.toIntOrNull() ?: 0
                        val w = watched.toIntOrNull() ?: 0
                        watchedI = if (totalI > 0) w.coerceAtMost(totalI) else w
                    }
                    var finalStatus = status
                    if (!isMovie && totalI > 0) {
                        if (status == STATUS_COMPLETED) watchedI = totalI
                        if (watchedI >= totalI) finalStatus = STATUS_COMPLETED
                    }
                    val stamp = if (lastWatched == 0L && watchedI > 0) System.currentTimeMillis() else lastWatched
                    val finishedNow = finalStatus == STATUS_COMPLETED && base.status != STATUS_COMPLETED
                    onSave(
                        base.copy(
                            name = name.trim(),
                            type = type,
                            totalEpisodes = totalI,
                            watchedEpisodes = watchedI,
                            rating = ratingInt,
                            status = finalStatus,
                            lastWatchedAt = stamp,
                            notes = notes.trim(),
                            seasonEpisodes = seasonsNorm.joinToString(","),
                            posterPath = poster,
                            timesWatched = if (finishedNow) base.timesWatched + 1 else base.timesWatched,
                            hoursPlayed = if (type == TYPE_GAME) hours.toIntOrNull()?.coerceIn(0, 100_000) ?: 0 else 0,
                            tags = joinTags(listsText.split(",")),
                            platform = if (type == TYPE_GAME) platform.trim() else ""
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
            }

            if (existing != null) {
                Text("History", style = MaterialTheme.typography.titleMedium)
                if (logs.isEmpty()) {
                    Text(
                        "Nothing yet. Every episode you tick off will show up here with its date.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    logs.take(40).forEach { l ->
                        Text(
                            "${formatDate(l.watchedAt)}  \u00B7  ${l.label}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }
    }

    if (showDate) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = if (lastWatched > 0) localToPicker(lastWatched) else null
        )
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { lastWatched = pickerToLocal(it) }
                    showDate = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDate = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Delete this title?") },
            text = { Text("This removes it and its history from your library. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    if (poster != existing.posterPath) deletePosterFile(poster)
                    onDelete(existing)
                }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
