package org.reelvault.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

@Dao
interface TitleDao {
    @Query("SELECT * FROM titles")
    fun observeAll(): Flow<List<Title>>

    @Query("SELECT * FROM titles")
    suspend fun getAll(): List<Title>

    @Query("SELECT * FROM titles WHERE id = :id")
    suspend fun getById(id: Long): Title?

    @Query("DELETE FROM titles")
    suspend fun deleteAll()

    // Insert a new title or update an existing one. Returns the new row id for inserts.
    @Upsert
    suspend fun upsert(title: Title): Long

    @Delete
    suspend fun delete(title: Title)

    @Query("SELECT COALESCE(MAX(sortOrder), 0) FROM titles")
    suspend fun maxSortOrder(): Long

    @Query("SELECT * FROM watch_log WHERE titleId = :titleId")
    suspend fun getLogsFor(titleId: Long): List<WatchLog>

    @Query("SELECT * FROM watch_log WHERE titleId = :titleId ORDER BY watchedAt DESC, id DESC")
    fun observeLogs(titleId: Long): Flow<List<WatchLog>>

    @Query("SELECT * FROM watch_log")
    suspend fun getAllLogs(): List<WatchLog>

    @Query("SELECT * FROM watch_log")
    fun observeAllLogs(): Flow<List<WatchLog>>

    @Insert
    suspend fun insertLog(log: WatchLog)

    @Query("DELETE FROM watch_log WHERE titleId = :titleId")
    suspend fun deleteLogsFor(titleId: Long)

    @Query("DELETE FROM watch_log")
    suspend fun deleteAllLogs()
}
