package com.jfeng2048.memorandum.domain.repository

import java.io.InputStream
import java.io.OutputStream

data class Backup(
    val id: String,
    val createdAt: Long,
    val people: Int,
    val entries: Int,
    val photos: Int,
    val conversations: Int,
    val bytes: Long,
    val source: Source,
    val moods: Int,
    val capsules: Int,
    val clips: Int,
) {
    enum class Source { LOCAL, BLUETOOTH, BEFORE_RESTORE }
}

interface BackupRepository {
    suspend fun list(): List<Backup>
    suspend fun create(): Backup
    suspend fun restore(backup: Backup)
    suspend fun delete(backup: Backup)
    suspend fun transmit(backup: Backup, output: OutputStream, progress: (Int) -> Unit)
    suspend fun receive(input: InputStream, progress: (Int) -> Unit): Backup
}
