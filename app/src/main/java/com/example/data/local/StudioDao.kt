package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface StudioDao {
    @Query("SELECT * FROM audio_history ORDER BY createdAt DESC")
    fun observeHistory(): Flow<List<AudioHistoryEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHistory(item: AudioHistoryEntity): Long

    @Query("UPDATE audio_history SET srtContent = :srtContent WHERE id = :id")
    suspend fun updateHistorySrt(id: Long, srtContent: String)

    @Query("DELETE FROM audio_history WHERE id = :id")
    suspend fun deleteHistoryById(id: Long)

    @Query("DELETE FROM audio_history")
    suspend fun clearAllHistory()

    @Query("SELECT * FROM custom_voice_samples ORDER BY createdAt DESC")
    fun observeCustomVoices(): Flow<List<CustomVoiceEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomVoice(sample: CustomVoiceEntity): Long

    @Query("DELETE FROM custom_voice_samples WHERE id = :id")
    suspend fun deleteCustomVoiceById(id: Long)
}
