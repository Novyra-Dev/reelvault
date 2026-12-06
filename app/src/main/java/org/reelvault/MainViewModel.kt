package org.reelvault

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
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
import org.reelvault.data.TYPE_MOVIE
import org.reelvault.data.TYPE_SERIES
import org.reelvault.data.Title
import org.reelvault.data.WatchLog
import org.reelvault.data.deleteAllPosters
import org.reelvault.data.deletePosterFile
import org.reelvault.data.parseSeasons
import org.reelvault.data.progressLabel

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = AppDatabase.get(app).titleDao()

    val titles: StateFlow<List<Title>> = dao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun logsFor(titleId: Long): Flow<List<WatchLog>> = dao.observeLogs(titleId)

    fun save(title: Title) {
        viewModelScope.launch {
            val old = if (title.id != 0L) dao.getById(title.id) else null
            val rowId = dao.upsert(title)
            val id = if (title.id != 0L) title.id else rowId
            if (old != null && old.posterPath.isNotEmpty() && old.posterPath != title.posterPath) {
                deletePosterFile(old.posterPath)
            }
            val progressed = title.watchedEpisodes > (old?.watchedEpisodes ?: 0) ||
                (title.status == STATUS_COMPLETED && old?.status != STATUS_COMPLETED)
            if (progressed) {
                val whenWatched = if (title.lastWatchedAt > 0) title.lastWatchedAt else System.currentTimeMillis()
                dao.insertLog(WatchLog(titleId = id, watchedAt = whenWatched, label = progressLabel(title)))
            }
        }
    }

    fun delete(title: Title) {
        viewModelScope.launch {
            dao.deleteLogsFor(title.id)
            dao.delete(title)
            deletePosterFile(title.posterPath)
        }
    }

    fun deleteAll() {
        viewModelScope.launch {
            dao.deleteAllLogs()
            dao.deleteAll()
            deleteAllPosters(getApplication())
        }
    }

    // Start a new run of a finished title.
    fun rewatch(title: Title) {
        viewModelScope.launch {
            dao.upsert(title.copy(watchedEpisodes = 0, status = STATUS_WATCHING))
        }
    }

    // One tap: movie -> watched, series -> one more episode. Also stamps "watched now".
    fun quickWatch(title: Title) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val isMovie = title.type == TYPE_MOVIE
            val next = if (isMovie) 1 else title.watchedEpisodes + 1
            val capped = if (title.totalEpisodes > 0) minOf(next, title.totalEpisodes) else next
            val done = isMovie || (title.totalEpisodes in 1..capped)
            val updated = title.copy(
                watchedEpisodes = capped,
                status = if (done) STATUS_COMPLETED else STATUS_WATCHING,
                lastWatchedAt = now,
                timesWatched = if (done && title.status != STATUS_COMPLETED) title.timesWatched + 1 else title.timesWatched
            )
            dao.upsert(updated)
            dao.insertLog(WatchLog(titleId = title.id, watchedAt = now, label = progressLabel(updated)))
        }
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
                    .put("history", history)
            )
        }
        JSONObject().put("app", "reelvault").put("version", 2).put("titles", arr).toString(2)
    }

    // Import adds titles that are not already there (same name + type). Returns how many were added.
    suspend fun importJson(text: String): Int = withContext(Dispatchers.IO) {
        val arr = JSONObject(text).getJSONArray("titles")
        val known = dao.getAll().map { it.name.lowercase() + "|" + it.type }.toMutableSet()
        val statuses = setOf(STATUS_WATCHING, STATUS_COMPLETED, STATUS_PLAN, STATUS_DROPPED)
        var added = 0
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            val type = if (o.optString("type") == TYPE_MOVIE) TYPE_MOVIE else TYPE_SERIES
            if (!known.add(name.lowercase() + "|" + type)) continue
            val status = o.optString("status")
            val newId = dao.upsert(
                Title(
                    name = name,
                    type = type,
                    totalEpisodes = o.optInt("totalEpisodes", 0).coerceAtLeast(0),
                    watchedEpisodes = o.optInt("watchedEpisodes", 0).coerceAtLeast(0),
                    rating = o.optInt("rating", 0).coerceIn(0, 10),
                    status = if (status in statuses) status else STATUS_WATCHING,
                    lastWatchedAt = o.optLong("lastWatchedAt", 0),
                    notes = o.optString("notes"),
                    addedAt = o.optLong("addedAt", System.currentTimeMillis()),
                    seasonEpisodes = parseSeasons(o.optString("seasonEpisodes")).joinToString(","),
                    timesWatched = o.optInt("timesWatched", 0).coerceAtLeast(0)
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
