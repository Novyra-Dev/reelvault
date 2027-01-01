package org.reelvault.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.TYPE_ANIME
import org.reelvault.data.TYPE_BOOK
import org.reelvault.data.TYPE_GAME
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.Title
import org.reelvault.data.typeLabel

// Picks a random title from Plan / Backlog.
@Composable
fun TonightPicker(titles: List<Title>, onOpen: (Long) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(false) }
    var type by rememberSaveable { mutableStateOf("ALL") }
    var pickedId by rememberSaveable { mutableStateOf(0L) }
    val planned = remember(titles) { titles.filter { it.status == STATUS_PLAN } }

    // Avoids giving the same title twice in a row when there is another choice.
    fun roll(forType: String) {
        val pool = planned.filter { forType == "ALL" || it.type == forType }
        val others = pool.filter { it.id != pickedId }
        pickedId = others.ifEmpty { pool }.randomOrNull()?.id ?: 0L
    }

    OutlinedButton(onClick = { open = true; roll(type) }, modifier = modifier) {
        Text("Tonight")
    }

    if (!open) return
    val picked = planned.firstOrNull { it.id == pickedId && (type == "ALL" || it.type == type) }

    AlertDialog(
        onDismissRequest = { open = false },
        title = { Text("Tonight") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL", TYPE_MOVIE, TYPE_SERIES, TYPE_ANIME, TYPE_GAME, TYPE_BOOK).forEach { key ->
                        FilterChip(
                            selected = type == key,
                            onClick = { type = key; roll(key) },
                            label = { Text(if (key == "ALL") "All" else typeLabel(key)) }
                        )
                    }
                }
                if (picked == null) {
                    Text("Nothing of this type in your plan.")
                } else {
                    Text(picked.name, style = MaterialTheme.typography.headlineSmall)
                    Text(typeLabel(picked.type), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
        confirmButton = {
            if (picked != null) {
                TextButton(onClick = { open = false; onOpen(picked.id) }) { Text("Open") }
            }
        },
        dismissButton = {
            TextButton(onClick = { roll(type) }, enabled = picked != null) { Text("Another") }
        }
    )
}
