package org.reelvault.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TitleDao {
    @Query("SELECT * FROM titles")
    fun observeAll(): Flow<List<Title>>

    @Query("SELECT * FROM titles")
    suspend fun getAll(): List<Title>

    @Query("DELETE FROM titles")
    suspend fun deleteAll()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(title: Title): Long

    @Delete
    suspend fun delete(title: Title)
}
