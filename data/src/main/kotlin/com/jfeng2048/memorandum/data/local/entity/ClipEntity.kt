package com.jfeng2048.memorandum.data.local.entity

import androidx.room.*

@Entity(tableName = "clip", indices = [Index("entry_id")], foreignKeys = [ForeignKey(
    entity = EntryEntity::class, parentColumns = ["entry_id"], childColumns = ["entry_id"], onDelete = ForeignKey.CASCADE,
)])
data class ClipEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "clip_id") val id: Long = 0,
    @ColumnInfo(name = "entry_id") val entryId: Long,
    val video: Boolean,
    val duration: Long,
    val bytes: Long,
)
