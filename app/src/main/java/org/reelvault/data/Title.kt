package org.reelvault.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

const val TYPE_MOVIE = "MOVIE"
const val TYPE_SERIES = "SERIES"

const val STATUS_WATCHING = "WATCHING"
const val STATUS_COMPLETED = "COMPLETED"
const val STATUS_PLAN = "PLAN"
const val STATUS_DROPPED = "DROPPED"

@Entity(tableName = "titles")
data class Title(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: String = TYPE_SERIES,
    val totalEpisodes: Int = 0,
    val watchedEpisodes: Int = 0,
    val rating: Int = 0,
    val status: String = STATUS_WATCHING,
    val lastWatchedAt: Long = 0,
    val notes: String = "",
    val addedAt: Long = System.currentTimeMillis(),
    // "10,8,12" = season 1 has 10 episodes, season 2 has 8, season 3 has 12
    @ColumnInfo(defaultValue = "''") val seasonEpisodes: String = "",
    // path of the poster image inside the app's private storage
    @ColumnInfo(defaultValue = "''") val posterPath: String = "",
    // how many times you finished it
    @ColumnInfo(defaultValue = "0") val timesWatched: Int = 0,
    // position in your custom order (lower = higher up)
    @ColumnInfo(defaultValue = "0") val sortOrder: Long = 0
)

fun typeLabel(type: String): String = if (type == TYPE_MOVIE) "Movie" else "Series"

fun statusLabel(status: String): String = when (status) {
    STATUS_COMPLETED -> "Completed"
    STATUS_PLAN -> "Plan to watch"
    STATUS_DROPPED -> "Dropped"
    else -> "Watching"
}

fun parseSeasons(text: String): List<Int> =
    text.split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it > 0 }

// Turns "episodes watched so far" into (season, episode). Null if nothing watched or no seasons.
fun seasonPosition(watched: Int, seasons: List<Int>): Pair<Int, Int>? {
    if (watched <= 0 || seasons.isEmpty()) return null
    var remaining = watched
    for ((i, n) in seasons.withIndex()) {
        if (remaining <= n) return Pair(i + 1, remaining)
        remaining -= n
    }
    return Pair(seasons.size, seasons.last())
}

fun progressText(t: Title): String {
    val pos = seasonPosition(t.watchedEpisodes, parseSeasons(t.seasonEpisodes))
    val total = if (t.totalEpisodes > 0) " of ${t.totalEpisodes}" else ""
    return if (pos != null) {
        "S${pos.first} E${pos.second} \u00B7 ${t.watchedEpisodes}$total ep."
    } else {
        "Episode ${t.watchedEpisodes}$total"
    }
}

// Short text saved in the watch history.
fun progressLabel(t: Title): String {
    if (t.type == TYPE_MOVIE) return "Watched"
    val pos = seasonPosition(t.watchedEpisodes, parseSeasons(t.seasonEpisodes))
    val base = when {
        pos != null -> "S${pos.first} E${pos.second}"
        t.watchedEpisodes > 0 -> "Episode ${t.watchedEpisodes}"
        else -> "Finished"
    }
    return if (t.status == STATUS_COMPLETED && t.watchedEpisodes > 0) "$base \u00B7 finished" else base
}
