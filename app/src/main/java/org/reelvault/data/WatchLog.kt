package org.reelvault.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "watch_log")
data class WatchLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val titleId: Long,
    val watchedAt: Long,
    val label: String
)
