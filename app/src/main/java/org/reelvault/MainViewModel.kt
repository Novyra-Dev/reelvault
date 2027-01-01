package org.reelvault

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.reelvault.data.AppDatabase
import org.reelvault.data.STATUS_COMPLETED
import org.reelvault.data.STATUS_DROPPED
import org.reelvault.data.STATUS_PLAN
import org.reelvault.data.STATUS_WATCHING
import org.reelvault.data.TYPE_ANIME
import org.reelvault.data.TYPE_BOOK
import org.reelvault.data.TYPE_GAME
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.isSingleEntry
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.Title
import org.reelvault.data.WatchLog
import org.reelvault.data.csvEscape
import org.reelvault.data.csvSafe
import org.reelvault.data.deleteAllPosters
import org.reelvault.data.deletePosterFile
import org.reelvault.data.inCustomOrder
import org.reelvault.data.readBackup
import org.reelvault.data.writeBackup
import org.reelvault.data.joinTags
import org.reelvault.data.moveTitle
import org.reelvault.data.parseSeasons
import org.reelvault.data.progressLabel
import org.reelvault.data.statusLabelFor
import org.reelvault.data.typeLabel

// A title you just deleted. It can be restored until the undo window closes.
data class PendingDelete(val title: Title, val logs: List<WatchLog>)

private const val UNDO_WINDOW_MS = 6_000L

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.titleDao()

    val titles: StateFlow<List<Title>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allLogs: Flow<List<WatchLog>> = dao.observeAllLogs()

    fun logsFor(titleId: Long): Flow<List<WatchLog>> = dao.observeLogs(titleId)

    private val _pendingDelete = MutableStateFlow<PendingDelete?>(null)
    val pendingDelete: StateFlow<PendingDelete?> = _pendingDelete.asStateFlow()

    // Waits for the undo window, then makes the delete final (removes the poster file).
    private var purgeJob: Job? = null

    fun save(title: Title) {
        viewModelScope.launch {
            db.withTransaction {
                val old = if (title.id != 0L) dao.getById(title.id) else null
                // New titles go to the bottom of the custom order; existing ones keep their place.
                val sortOrder = old?.sortOrder
                    ?: if (title.sortOrder > 0) title.sortOrder else dao.maxSortOrder() + 1
                val rowId = dao.upsert(title.copy(sortOrder = sortOrder))
                val id = if (title.id != 0L) title.id else rowId
                if (old != null && old.posterPath.isNotEmpty() && old.posterPath != title.posterPath) {
                    deletePosterFile(old.posterPath)
                }
                val progressed = title.watchedEpisodes > (old?.watchedEpisodes ?: 0) ||
                    (title.status == STATUS_COMPLETED && old?.status != STATUS_COMPLETED)
                if (progressed) {
                    val at = if (title.lastWatchedAt > 0) title.lastWatchedAt else System.currentTimeMillis()
                    logWatch(id, title, at)
                }
            }
        }
    }

    // Removes the title now, but keeps it so the user can undo for a few seconds.
    fun delete(title: Title) {
        viewModelScope.launch {
            purgeJob?.cancel()
            commitPendingDelete()
            val logs = dao.getLogsFor(title.id)
            db.withTransaction {
                dao.deleteLogsFor(title.id)
                dao.delete(title)
            }
            _pendingDelete.value = PendingDelete(title, logs)
            purgeJob = viewModelScope.launch {
                delay(UNDO_WINDOW_MS)
                commitPendingDelete()
            }
        }
    }

    fun undoDelete() {
        val pending = _pendingDelete.value ?: return
        purgeJob?.cancel()
        _pendingDelete.value = null
        viewModelScope.launch {
            db.withTransaction {
                dao.upsert(pending.title)
                pending.logs.forEach { dao.insertLog(it.copy(id = 0)) }
            }
        }
    }

    private suspend fun commitPendingDelete() {
        val pending = _pendingDelete.value ?: return
        _pendingDelete.value = null
        withContext(Dispatchers.IO) { deletePosterFile(pending.title.posterPath) }
    }

    fun deleteAll() {
        viewModelScope.launch {
            purgeJob?.cancel()
            _pendingDelete.value = null
            db.withTransaction {
                dao.deleteAllLogs()
                dao.deleteAll()
            }
            withContext(Dispatchers.IO) {
                deleteAllPosters(getApplication())
                // Shared summary pictures show title names, so they go too.
                File(getApplication<Application>().cacheDir, "share").deleteRecursively()
            }
        }
    }

    // Start a new run of a finished title.
    fun rewatch(title: Title) {
        viewModelScope.launch {
            dao.upsert(title.copy(watchedEpisodes = 0, status = STATUS_WATCHING))
        }
    }

    // One tap: movie -> watched, series -> one more episode. Also stamps "watched now".
    fun quickWatch(title: Title, pages: Int = 1) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isMovie = isSingleEntry(title.type)
            // A book moves one page per tap; episodes and seasons move one at a time.
            val next = when {
                isMovie -> 1
                title.type == TYPE_BOOK -> title.watchedEpisodes + pages
                else -> title.watchedEpisodes + 1
            }
            val capped = if (title.totalEpisodes > 0) minOf(next, title.totalEpisodes) else next
            val done = isMovie || (title.totalEpisodes in 1..capped)
            val updated = title.copy(
                watchedEpisodes = capped,
                status = if (done) STATUS_COMPLETED else STATUS_WATCHING,
                lastWatchedAt = now,
                timesWatched = if (done && title.status != STATUS_COMPLETED) title.timesWatched + 1 else title.timesWatched
            )
            db.withTransaction {
                dao.upsert(updated)
                logWatch(title.id, updated, now)
            }
        }
    }

    // Moves a title one step up or down in the custom order.
    fun moveInCustomOrder(title: Title, delta: Int) {
        viewModelScope.launch {
            val reordered = moveTitle(dao.getAll().inCustomOrder(), title.id, delta) ?: return@launch
            db.withTransaction {
                reordered.forEachIndexed { i, t ->
                    val order = i + 1L
                    if (t.sortOrder != order) dao.upsert(t.copy(sortOrder = order))
                }
            }
        }
    }

    private suspend fun logWatch(titleId: Long, title: Title, at: Long) {
        dao.insertLog(WatchLog(titleId = titleId, watchedAt = at, label = progressLabel(title)))
    }

    // Backup: plain JSON text you save wherever you like (poster images are not included).
    suspend fun exportJson(): String = withContext(Dispatchers.IO) {
        val logs = dao.getAllLogs().groupBy { it.titleId }
        val arr = JSONArray()
        dao.getAll().forEach { t ->
            val history = JSONArray()
            logs[t.id].orEmpty().forEach { l ->
                history.put(JSONObject().put("watchedAt", l.watchedAt).put("label", l.label))
            }
            arr.put(
                JSONObject()
                    .put("name", t.name)
                    .put("type", t.type)
                    .put("totalEpisodes", t.totalEpisodes)
                    .put("watchedEpisodes", t.watchedEpisodes)
                    .put("rating", t.rating)
                    .put("status", t.status)
                    .put("lastWatchedAt", t.lastWatchedAt)
                    .put("notes", t.notes)
                    .put("addedAt", t.addedAt)
                    .put("seasonEpisodes", t.seasonEpisodes)
                    .put("timesWatched", t.timesWatched)
                    .put("sortOrder", t.sortOrder)
                    .put("hoursPlayed", t.hoursPlayed)
                    .put("platform", t.platform)
                    .put("tags", t.tags)
                    .put("poster", if (t.posterPath.isEmpty()) "" else File(t.posterPath).name)
                    .put("history", history)
            )
        }
        JSONObject().put("app", "reelvault").put("version", 3).put("titles", arr).toString(2)
    }

    // Full backup: the JSON plus the poster pictures, in one zip.
    suspend fun exportBackup(out: OutputStream) = withContext(Dispatchers.IO) {
        val posters = dao.getAll().filter { it.posterPath.isNotEmpty() }.map { File(it.posterPath) }
        writeBackup(out, exportJson(), posters)
    }

    suspend fun importBackup(input: InputStream): Int = withContext(Dispatchers.IO) {
        val temp = File(getApplication<Application>().cacheDir, "import")
        temp.deleteRecursively()
        try {
            val backup = readBackup(input, temp)
            importJson(backup.json, backup.posters)
        } finally {
            temp.deleteRecursively()
        }
    }

    // CSV: one row per title, for spreadsheets. Dates are yyyy-MM-dd (empty if never set).
    suspend fun exportCsv(): String = withContext(Dispatchers.IO) {
        val fmt = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US)
        fun day(ms: Long): String = if (ms > 0) fmt.format(java.util.Date(ms)) else ""
        val sb = StringBuilder()
        sb.append("name,type,status,rating,total_episodes,watched_episodes,times_watched,last_watched,added,notes,hours_played,platform,lists\n")
        dao.getAll().forEach { t ->
            sb.append(
                listOf(
                    csvEscape(csvSafe(t.name)),
                    csvEscape(typeLabel(t.type)),
                    csvEscape(statusLabelFor(t.type, t.status)),
                    if (t.rating > 0) t.rating.toString() else "",
                    t.totalEpisodes.toString(),
                    t.watchedEpisodes.toString(),
                    t.timesWatched.toString(),
                    day(t.lastWatchedAt),
                    day(t.addedAt),
                    csvEscape(csvSafe(t.notes)),
                    t.hoursPlayed.toString(),
                    csvEscape(csvSafe(t.platform)),
                    csvEscape(csvSafe(t.tags))
                ).joinToString(",")
            ).append("\n")
        }
        sb.toString()
    }

    // Import adds titles that are not already there (same name + type). Returns how many were added.
    private suspend fun importJson(text: String, posters: Map<String, File>): Int = withContext(Dispatchers.IO) {
        val arr = JSONObject(text).getJSONArray("titles")
        db.withTransaction {
            val known = dao.getAll().map { it.name.lowercase() + "|" + it.type }.toMutableSet()
            val statuses = setOf(STATUS_WATCHING, STATUS_COMPLETED, STATUS_PLAN, STATUS_DROPPED)
            var nextOrder = dao.maxSortOrder()
            var added = 0
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val name = o.optString("name").trim()
                if (name.isEmpty()) continue
                val rawType = o.optString("type")
                val type = if (rawType in setOf(TYPE_MOVIE, TYPE_ANIME, TYPE_GAME, TYPE_BOOK)) rawType else TYPE_SERIES
                if (!known.add(name.lowercase() + "|" + type)) continue
                val status = o.optString("status")
                val posterPath = posters[o.optString("poster")]?.let { source ->
                    val dir = File(getApplication<Application>().filesDir, "posters").apply { mkdirs() }
                    val target = File(dir, "p_${System.currentTimeMillis()}_$i.jpg")
                    source.copyTo(target, overwrite = true)
                    target.absolutePath
                } ?: ""
                val newId = dao.upsert(
                    Title(
                        name = name,
                        posterPath = posterPath,
                        type = type,
                        totalEpisodes = o.optInt("totalEpisodes", 0).coerceAtLeast(0),
                        watchedEpisodes = o.optInt("watchedEpisodes", 0).coerceAtLeast(0),
                        rating = o.optInt("rating", 0).coerceIn(0, 10),
                        status = if (status in statuses) status else STATUS_WATCHING,
                        lastWatchedAt = o.optLong("lastWatchedAt", 0),
                        notes = o.optString("notes"),
                        addedAt = o.optLong("addedAt", System.currentTimeMillis()),
                        seasonEpisodes = parseSeasons(o.optString("seasonEpisodes")).joinToString(","),
                        timesWatched = o.optInt("timesWatched", 0).coerceAtLeast(0),
                        sortOrder = ++nextOrder,
                        hoursPlayed = o.optInt("hoursPlayed", 0).coerceIn(0, 100_000),
                        platform = o.optString("platform").trim().take(30),
                        tags = joinTags(o.optString("tags").split("|"))
                    )
                )
                val history = o.optJSONArray("history")
                if (history != null) {
                    for (j in 0 until history.length()) {
                        val e = history.getJSONObject(j)
                        dao.insertLog(
                            WatchLog(
                                titleId = newId,
                                watchedAt = e.optLong("watchedAt", 0),
                                label = e.optString("label")
                            )
                        )
                    }
                }
                added++
            }
            added
        }
    }
}
