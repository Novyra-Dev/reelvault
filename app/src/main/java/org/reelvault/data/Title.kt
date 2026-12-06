package org.reelvault.data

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
    val addedAt: Long = System.currentTimeMillis()
)

fun typeLabel(type: String): String = if (type == TYPE_MOVIE) "Movie" else "Series"

fun statusLabel(status: String): String = when (status) {
    STATUS_COMPLETED -> "Completed"
    STATUS_PLAN -> "Plan to watch"
    STATUS_DROPPED -> "Dropped"
    else -> "Watching"
}
