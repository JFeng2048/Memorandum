package com.jfeng2048.memorandum.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.jfeng2048.memorandum.data.local.entity.CapsuleEntity
import com.jfeng2048.memorandum.data.local.entity.MoodEntity
import com.jfeng2048.memorandum.domain.repository.Capsule
import kotlinx.coroutines.flow.Flow

@Dao
interface JournalDao {
    @Query("SELECT * FROM mood ORDER BY mood_id DESC")
    fun moods(): Flow<List<MoodEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun record(value: MoodEntity)

    @Query("DELETE FROM mood WHERE mood_id = :day")
    suspend fun clearMood(day: Int)

    @Query("SELECT capsule_id AS id, title, opens_on AS opens FROM capsule ORDER BY opens_on, capsule_id DESC")
    fun capsules(): Flow<List<Capsule>>

    @Insert
    suspend fun seal(value: CapsuleEntity)

    @Query("SELECT body FROM capsule WHERE capsule_id = :id AND opens_on <= :today")
    suspend fun read(id: Long, today: Int): String?

    @Query("DELETE FROM capsule WHERE capsule_id = :id")
    suspend fun remove(id: Long)
}
