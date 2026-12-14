package com.jfeng2048.memorandum.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "photo",
    foreignKeys = [ForeignKey(
        entity = EntryEntity::class,
        parentColumns = ["entry_id"], childColumns = ["entry_id"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("entry_id")],
)
class PhotoEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "photo_id") val id: Long = 0,
    @ColumnInfo(name = "entry_id") val entryId: Long,
    val jpeg: ByteArray,
)
