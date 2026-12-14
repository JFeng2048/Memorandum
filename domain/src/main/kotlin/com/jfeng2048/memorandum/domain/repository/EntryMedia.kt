package com.jfeng2048.memorandum.domain.repository

import java.io.File

data class Clip(
    val id: Long,
    val video: Boolean,
    val duration: Long,
    val bytes: Long,
    val draft: String? = null,
) {
    val label get() = if (video) "视频" else "音频"
}

interface EntryMedia {
    suspend fun importUri(uri: String): Clip
    fun recording(): File
    suspend fun recorded(file: File): Clip
    fun discard(clip: Clip)
    suspend fun playback(clip: Clip): File

    companion object {
        const val LIMIT = 3
        const val MAX_BYTES = 100L * 1024 * 1024
        const val CHUNK = 256 * 1024
    }
}
