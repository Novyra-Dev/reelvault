@file:OptIn(ExperimentalMaterial3Api::class)

package org.reelvault.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import org.reelvault.data.STATUS_COMPLETED
import org.reelvault.data.STATUS_DROPPED
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.STATUS_WATCHING
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.Title
import org.reelvault.data.statusLabel
import org.reelvault.data.typeLabel

private val STATUSES = listOf(STATUS_WATCHING, STATUS_COMPLETED, STATUS_PLAN, STATUS_DROPPED)

@Composable
fun EditorScreen(
    existing: Title?,
    onSave: (Title) -> Unit,
    onDelete: (Title) -> Unit,
    onBack: () -> Unit
) {
    val base = remember(existing?.id) { existing ?: Title(name = "") }

    var name by rememberSaveable(base.id) { mutableStateOf(base.name) }
    var type by rememberSaveable(base.id) { mutableStateOf(base.type) }
    var total by rememberSaveable(base.id) {
        mutableStateOf(if (base.type == TYPE_SERIES && base.totalEpisodes > 0) base.totalEpisodes.toString() else "")
    }
    var watched by rememberSaveable(base.id) { mutableStateOf(base.watchedEpisodes.toString()) }
    var rating by rememberSaveable(base.id) { mutableStateOf(base.rating.toFloat()) }
    var status by rememberSaveable(base.id) { mutableStateOf(base.status) }
    var lastWatched by rememberSaveable(base.id) { mutableStateOf(base.lastWatchedAt) }
    var notes by rememberSaveable(base.id) { mutableStateOf(base.notes) }

    var showDate by rememberSaveable { mutableStateOf(false) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }

    val isMovie = type == TYPE_MOVIE
    val ratingInt = rating.roundToInt()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Add title" else "Edit title") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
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
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Title") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(TYPE_SERIES, TYPE_MOVIE).forEach { t ->
                    FilterChip(
                        selected = type == t,
                        onClick = { type = t },
                        label = { Text(typeLabel(t)) }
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
                        label = { Text(statusLabel(s)) }
                    )
                }
            }

            if (!isMovie) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = watched,
                        onValueChange = { watched = it.filter(Char::isDigit).take(4) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Watched ep.") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    OutlinedTextField(
                        value = total,
                        onValueChange = { total = it.filter(Char::isDigit).take(4) },
                        modifier = Modifier.weight(1f),
                        label = { Text("Total ep.") },
                        supportingText = { Text("Empty = unknown") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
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

            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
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

            Button(
                onClick = {
                    val totalI = if (isMovie) 1 else (total.toIntOrNull() ?: 0)
                    var watchedI = if (isMovie) {
                        if (status == STATUS_COMPLETED) 1 else 0
                    } else {
                        val w = watched.toIntOrNull() ?: 0
                        if (totalI > 0) w.coerceAtMost(totalI) else w
                    }
                    var finalStatus = status
                    if (!isMovie && totalI > 0) {
                        if (status == STATUS_COMPLETED) watchedI = totalI
                        if (watchedI >= totalI) finalStatus = STATUS_COMPLETED
                    }
                    val stamp = if (lastWatched == 0L && watchedI > 0) System.currentTimeMillis() else lastWatched
                    onSave(
                        base.copy(
                            name = name.trim(),
                            type = type,
                            totalEpisodes = totalI,
                            watchedEpisodes = watchedI,
                            rating = ratingInt,
                            status = finalStatus,
                            lastWatchedAt = stamp,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = name.isNotBlank(),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Save")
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
            text = { Text("This removes it from your library. It can't be undone.") },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(existing) }) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
            }
        )
    }
}
