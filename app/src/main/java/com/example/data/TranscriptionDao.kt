package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TranscriptionDao {
    @Query("SELECT * FROM transcriptions ORDER BY lastPracticedAt DESC")
    fun getAll(): Flow<List<TranscriptionItem>>

    @Query("SELECT * FROM transcriptions")
    suspend fun getAllList(): List<TranscriptionItem>

    @Query("SELECT * FROM transcriptions WHERE id = :id LIMIT 1")
    fun getById(id: Long): Flow<TranscriptionItem?>

    @Query("SELECT COUNT(*) FROM transcriptions")
    suspend fun getCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: TranscriptionItem): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<TranscriptionItem>)

    @Update
    suspend fun update(item: TranscriptionItem)

    @Delete
    suspend fun delete(item: TranscriptionItem)

    @Query("DELETE FROM transcriptions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
