@file:OptIn(ExperimentalMaterial3Api::class)

package org.reelvault.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.foundation.layout.Box
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import org.reelvault.data.progressText
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.draw.shadow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.reelvault.MainViewModel
import org.reelvault.data.STATUS_COMPLETED
import org.reelvault.data.STATUS_DROPPED
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.STATUS_WATCHING
import org.reelvault.data.TYPE_ANIME
import org.reelvault.data.parseTags
import org.reelvault.data.TYPE_BOOK
import org.reelvault.data.TYPE_GAME
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.isSingleEntry
import org.reelvault.data.Title
import org.reelvault.data.statusLabelFor
import org.reelvault.data.inCustomOrder
import org.reelvault.data.typeLabel

@Composable
fun ReelvaultApp() {
    val vm: MainViewModel = viewModel()
    val titles by vm.titles.collectAsStateWithLifecycle()

    // null = no editor, 0 = adding a new title, other = editing that title id
    var openId by rememberSaveable { mutableStateOf<Long?>(null) }
    var page by rememberSaveable { mutableStateOf("HOME") }
    var startType by rememberSaveable { mutableStateOf("ALL") }
    var startList by rememberSaveable { mutableStateOf<String?>(null) }
    var startSearch by rememberSaveable { mutableStateOf(false) }
    var visit by rememberSaveable { mutableStateOf(0) }
    fun goLibrary(type: String, list: String?, search: Boolean) {
        startType = type
        startList = list
        startSearch = search
        visit++
        page = "LIBRARY"
    }
    val existing = titles.find { it.id == openId }
    val logs by remember(openId) { vm.logsFor(openId ?: -1L) }
        .collectAsStateWithLifecycle(initialValue = emptyList())

    // Remembers scroll position and filters of each page while you are elsewhere.
    val pages = rememberSaveableStateHolder()
    val pending by vm.pendingDelete.collectAsStateWithLifecycle()
    val snackbarState = remember { SnackbarHostState() }
    LaunchedEffect(pending) {
        val deleted = pending ?: return@LaunchedEffect
        val result = snackbarState.showSnackbar(
            message = "Deleted \"${deleted.title.name}\"",
            actionLabel = "Undo",
            duration = SnackbarDuration.Short
        )
        if (result == SnackbarResult.ActionPerformed) vm.undoDelete()
    }

    BackHandler(enabled = openId == null && page != "HOME") { page = "HOME" }
    BackHandler(enabled = openId != null) { openId = null }

    if (openId != null && (openId == 0L || existing != null)) {
        EditorScreen(
            existing = existing,
            logs = logs,
            onSave = { vm.save(it); openId = null },
            onDelete = { vm.delete(it); openId = null },
            onRewatch = { vm.rewatch(it); openId = null },
            onBack = { openId = null }
        )
    } else {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarState) },
            bottomBar = {
                FloatingBar(
                    titles,
                    onHome = { page = "HOME" },
                    onOpen = { openId = it },
                    onSearch = { goLibrary("ALL", null, true) }
                )
            }
        ) { pad ->
            val bottom = pad.calculateBottomPadding()
            // Home and Library scroll behind the floating bar; the other pages stop above it.
            val behindBar = page == "HOME" || page == "LIBRARY"
            Box(
                modifier = Modifier
                    .padding(top = pad.calculateTopPadding(), bottom = if (behindBar) 0.dp else bottom)
                    .fillMaxSize()
            ) {
                CompositionLocalProvider(LocalBottomSpace provides bottom) {
                    pages.SaveableStateProvider(if (page == "LIBRARY") "LIBRARY$visit" else page) {
                when (page) {
                    "STATS" -> StatsScreen(titles, vm.allLogs)
                    "SETTINGS" -> SettingsScreen(
                        onExport = { vm.exportBackup(it) },
                        onExportCsv = { vm.exportCsv() },
                        onImport = { vm.importBackup(it) },
                        onDeleteAll = { vm.deleteAll() }
                    )
                    "LIBRARY" -> {
                        LibraryScreen(
                            titles = titles,
                            onOpen = { openId = it },
                            onAdd = { openId = 0L },
                            onQuick = { t, n -> vm.quickWatch(t, n) },
                            onMove = { t, d -> vm.moveInCustomOrder(t, d) },
                            initialType = startType,
                            initialList = startList,
                            focusSearch = startSearch
                        )
                    }
                    else -> HomeScreen(
                        titles = titles,
                        onOpen = { openId = it },
                        onAdd = { openId = 0L },
                        onLibrary = { type, list -> goLibrary(type, list, false) },
                        onStats = { page = "STATS" },
                        onSettings = { page = "SETTINGS" }
                    )
                }
                    }
                }
            }
        }
    }
}

private val FILTERS = listOf(
    "ALL" to "All",
    STATUS_WATCHING to "Watching",
    STATUS_COMPLETED to "Completed",
    STATUS_PLAN to "Plan",
    STATUS_DROPPED to "Dropped"
)

private val SORTS = listOf(
    "RECENT" to "Recently watched",
    "RATING" to "Top rated",
    "NAME" to "A\u2013Z",
    "ADDED" to "Newest added",
    "CUSTOM" to "Custom order"
)

@Composable
fun LibraryScreen(
    titles: List<Title>,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onQuick: (Title, Int) -> Unit,
    onMove: (Title, Int) -> Unit,
    initialType: String,
    initialList: String?,
    focusSearch: Boolean
) {
    val searchFocus = remember { FocusRequester() }
    var focused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        if (focusSearch && !focused) {
            focused = true
            searchFocus.requestFocus()
        }
    }
    var query by rememberSaveable { mutableStateOf("") }
    var filter by rememberSaveable { mutableStateOf("ALL") }
    var typeFilter by rememberSaveable { mutableStateOf(initialType) }
    var minRating by rememberSaveable { mutableStateOf(0) }
    var listFilter by rememberSaveable { mutableStateOf(initialList) }
    val allLists = remember(titles) { titles.flatMap { parseTags(it.tags) }.distinct().sortedBy { it.lowercase() } }

    var sort by rememberSaveable { mutableStateOf("RECENT") }
    val isCustom = sort == "CUSTOM"
    val shown = remember(titles, query, filter, typeFilter, minRating, sort, listFilter) {
        if (isCustom) {
            titles.inCustomOrder()
        } else {
            val comparator: Comparator<Title> = when (sort) {
                "RATING" -> compareByDescending<Title> { it.rating }.thenByDescending { it.lastWatchedAt }
                "NAME" -> compareBy<Title> { it.name.lowercase() }
                "ADDED" -> compareByDescending<Title> { it.addedAt }
                else -> compareByDescending<Title> { it.lastWatchedAt }.thenByDescending { it.addedAt }
            }
            val q = query.trim()
            titles
                .filter {
                    (filter == "ALL" || it.status == filter) &&
                        (typeFilter == "ALL" || it.type == typeFilter) &&
                        (listFilter == null || listFilter in parseTags(it.tags)) &&
                        it.rating >= minRating &&
                        (q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.notes.contains(q, ignoreCase = true))
                }
                .sortedWith(comparator)
        }
    }
    val completed = remember(titles) { titles.count { it.status == STATUS_COMPLETED } }

    val bottomSpace = LocalBottomSpace.current
    Scaffold(
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            FloatingActionButton(onClick = onAdd, modifier = Modifier.padding(bottom = bottomSpace)) {
                Icon(Icons.Default.Add, contentDescription = "Add title")
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize()) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).focusRequester(searchFocus),
                    placeholder = { Text("Search titles and notes") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true
                )
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 88.dp + bottomSpace),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        "Reelvault",
                        style = MaterialTheme.typography.headlineLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        "${titles.size} titles \u00B7 $completed completed \u00B7 stays on this phone",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FILTERS.forEach { (key, label) ->
                        FilterChip(
                            selected = filter == key,
                            onClick = { filter = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
            if (allLists.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Lists",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        allLists.forEach { name ->
                            FilterChip(
                                selected = listFilter == name,
                                onClick = { listFilter = if (listFilter == name) null else name },
                                label = { Text(name) }
                            )
                        }
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Type",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf("ALL" to "All", TYPE_SERIES to "Series", TYPE_ANIME to "Anime", TYPE_MOVIE to "Movies", TYPE_GAME to "Games", TYPE_BOOK to "Books").forEach { (key, label) ->
                        FilterChip(
                            selected = typeFilter == key,
                            onClick = { typeFilter = key },
                            label = { Text(label) }
                        )
                    }
                    Text(
                        "Rating",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(0 to "Any", 5 to "5+", 7 to "7+", 8 to "8+").forEach { (value, label) ->
                        FilterChip(
                            selected = minRating == value,
                            onClick = { minRating = value },
                            label = { Text(label) }
                        )
                    }
                }
            }
            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Sort",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    SORTS.forEach { (key, label) ->
                        FilterChip(
                            selected = sort == key,
                            onClick = { sort = key },
                            label = { Text(label) }
                        )
                    }
                }
            }
            if (isCustom) {
                item {
                    Text(
                        "Custom order: use Up and Down to reorder. Search and filters are paused in this view.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            if (shown.isEmpty()) {
                item {
                    Text(
                        if (titles.isEmpty()) "Nothing here yet. Tap + to add your first title."
                        else "No titles match.",
                        modifier = Modifier.padding(vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            items(shown, key = { it.id }) { t ->
                TitleCard(
                    t,
                    onOpen = { onOpen(t.id) },
                    onQuick = { onQuick(t, 1) },
                    onLongQuick = { if (t.type == TYPE_BOOK) onQuick(t, 10) else onOpen(t.id) },
                    showMove = isCustom,
                    onMoveUp = { onMove(t, -1) },
                    onMoveDown = { onMove(t, 1) }
                )
            }
        }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TitleCard(
    t: Title,
    onOpen: () -> Unit,
    onQuick: () -> Unit,
    onLongQuick: () -> Unit,
    showMove: Boolean = false,
    onMoveUp: () -> Unit = {},
    onMoveDown: () -> Unit = {}
) {
    val isMovie = isSingleEntry(t.type)
    // Share of the title done, when the total is known (episodes, pages, or a movie). -1 = no bar.
    val fraction = if (t.totalEpisodes > 0) (t.watchedEpisodes.toFloat() / t.totalEpisodes).coerceIn(0f, 1f) else -1f
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (t.posterPath.isNotEmpty()) {
                PosterImage(
                    t.posterPath,
                    Modifier.width(60.dp).height(90.dp)
                        .shadow(4.dp, RoundedCornerShape(8.dp))
                        .clip(RoundedCornerShape(8.dp))
                )
                Spacer(Modifier.width(14.dp))
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    t.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${typeLabel(t.type)} \u00B7 ${statusLabelFor(t.type, t.status)}" +
                        (if (t.type == TYPE_GAME && t.hoursPlayed > 0) " \u00B7 ${t.hoursPlayed} h" else "") +
                        (if (t.type == TYPE_GAME && t.platform.isNotEmpty()) " \u00B7 ${t.platform}" else "") +
                        (if (t.timesWatched > 1) " \u00B7 seen ${t.timesWatched} times" else ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (fraction >= 0f) {
                    LinearProgressIndicator(
                        progress = { fraction },
                        modifier = Modifier.fillMaxWidth().height(4.dp),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
                if (!isMovie) {
                    Text(
                        progressText(t),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    if (t.totalEpisodes > 0) {
                        LinearProgressIndicator(
                            progress = { (t.watchedEpisodes.toFloat() / t.totalEpisodes).coerceIn(0f, 1f) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (t.rating > 0) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(" ${t.rating}/10", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.width(12.dp))
                    }
                    if (t.lastWatchedAt > 0) {
                        Text(
                            "Watched ${formatDate(t.lastWatchedAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (showMove) {
                Spacer(Modifier.width(4.dp))
                Column {
                    TextButton(onClick = onMoveUp) { Text("Up") }
                    TextButton(onClick = onMoveDown) { Text("Down") }
                }
            }
            if (t.status != STATUS_COMPLETED) {
                Spacer(Modifier.width(12.dp))
                // Tap: one step. Long press: ten pages for a book, or open the title to edit it.
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer)
                        .combinedClickable(onClick = onQuick, onLongClick = onLongQuick),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isMovie) Icons.Default.Check else Icons.Default.Add,
                        contentDescription = when {
                            t.type == TYPE_GAME -> "Mark as finished"
                            t.type == TYPE_BOOK -> "Add one page, hold to add ten"
                            isMovie -> "Mark as watched"
                            else -> "Watched one more episode, hold to open"
                        },
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }
        }
    }
}
