package com.jfeng2048.memorandum.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.jfeng2048.memorandum.data.local.entity.EntryEntity
import com.jfeng2048.memorandum.data.local.entity.PhotoEntity
import com.jfeng2048.memorandum.data.local.entity.ClipEntity
import com.jfeng2048.memorandum.data.local.entity.ClipPartEntity
import com.jfeng2048.memorandum.data.local.relation.EntryWithCategory

@Dao
interface EntryDao {
    @Insert suspend fun addClip(clip: ClipEntity): Long
    @Insert suspend fun addPart(part: ClipPartEntity)

    @Query("SELECT clip_id FROM clip WHERE entry_id = :entryId")
    suspend fun clipIds(entryId: Long): List<Long>

    @Query("DELETE FROM clip WHERE clip_id = :id")
    suspend fun deleteClip(id: Long)

    @Query("SELECT payload FROM clip_part WHERE clip_id = :id AND position = :position")
    suspend fun part(id: Long, position: Int): ByteArray?

    @Query("SELECT jpeg FROM photo WHERE photo_id = :id")
    suspend fun photo(id: Long): ByteArray?

    @Insert
    suspend fun insertPhotos(photos: List<PhotoEntity>)

    @Query("DELETE FROM photo WHERE entry_id = :entryId")
    suspend fun deletePhotos(entryId: Long)

    @Transaction
    @Query("SELECT * FROM entry WHERE entry_id = :entryId")
    suspend fun findWithCategoryById(entryId: Long): EntryWithCategory?

    @Query("SELECT * FROM entry WHERE entry_id = :entryId")
    suspend fun findById(entryId: Long): EntryEntity?

    @Query("SELECT COUNT(*) FROM entry WHERE category_id = :categoryId")
    suspend fun countByCategory(categoryId: Long): Int

    @Query("SELECT category_id AS categoryId, COUNT(*) AS count FROM entry GROUP BY category_id")
    fun observeCategoryUsageCounts(): kotlinx.coroutines.flow.Flow<List<CategoryUsageCount>>

    @Insert
    suspend fun insert(entry: EntryEntity): Long

    @Update
    suspend fun update(entry: EntryEntity)

    @Query("DELETE FROM entry WHERE entry_id = :entryId")
    suspend fun deleteById(entryId: Long)
}

data class CategoryUsageCount(
    val categoryId: Long,
    val count: Int,
)
