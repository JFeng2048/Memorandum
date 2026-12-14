package com.jfeng2048.memorandum.domain.repository

interface EntryPhotos {
    suspend fun load(id: Long): ByteArray
    suspend fun prepare(uri: String): ByteArray
    fun validateIncoming(jpeg: ByteArray)

    companion object {
        const val LIMIT = 4
        const val MAX_BYTES = 512 * 1024
        const val MAX_EDGE = 1600
    }
}
