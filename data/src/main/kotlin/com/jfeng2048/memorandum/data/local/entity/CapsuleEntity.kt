package com.jfeng2048.memorandum.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "capsule")
data class CapsuleEntity(
    @PrimaryKey(autoGenerate = true) @ColumnInfo(name = "capsule_id") val id: Long = 0,
    val title: String,
    val body: String,
    @ColumnInfo(name = "opens_on") val opens: Int,
    @ColumnInfo(name = "created_at") val createdAt: Long,
)
