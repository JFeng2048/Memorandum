package com.jfeng2048.memorandum.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "mood")
data class MoodEntity(
    @PrimaryKey @ColumnInfo(name = "mood_id") val day: Int,
    val feeling: String,
    val note: String,
)
