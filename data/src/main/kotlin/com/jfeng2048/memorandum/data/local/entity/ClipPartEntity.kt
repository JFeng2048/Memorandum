package com.jfeng2048.memorandum.data.local.entity

import androidx.room.*

@Entity(tableName = "clip_part", indices = [Index("clip_id", "position", unique = true)], foreignKeys = [ForeignKey(
    entity = ClipEntity::class, parentColumns = ["clip_id"], childColumns = ["clip_id"], onDelete = ForeignKey.CASCADE,
)])
class ClipPartEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "clip_part_id") val id: Long = 0,
    @ColumnInfo(name = "clip_id") val clipId: Long,
    val position: Int,
    val payload: ByteArray,
)
