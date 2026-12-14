package com.jfeng2048.memorandum.data.repository

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.jfeng2048.memorandum.data.local.dao.EntryDao
import com.jfeng2048.memorandum.data.local.entity.ClipEntity
import com.jfeng2048.memorandum.data.local.entity.ClipPartEntity
import com.jfeng2048.memorandum.domain.repository.Clip
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*

@Singleton
class LocalMedia @Inject constructor(@ApplicationContext context: Context, private val dao: EntryDao) : EntryMedia {
    private val resolver = context.contentResolver
    private val cache = File(context.cacheDir, "entry_media").apply {
        mkdirs()
        listFiles()?.forEach { it.delete() }
    }

    override fun recording(): File = File.createTempFile("record", ".m4a", cache)

    private fun draft(clip: Clip): File {
        val name = requireNotNull(clip.draft)
        require(clip.id == 0L && File(name).name == name && name != ".." && name != ".")
        return File(cache, name)
    }

    override fun discard(clip: Clip) { if (clip.draft != null) draft(clip).delete() }

    override suspend fun importUri(uri: String): Clip = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        require(source.scheme == "content" && source.authority != null)
        val temp = File.createTempFile("import", ".media", cache)
        try {
            requireNotNull(resolver.openInputStream(source)).use { input ->
                temp.outputStream().use { out ->
                    val block = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        ensureActive()
                        val size = input.read(block)
                        if (size == -1) break
                        total += size
                        require(total <= EntryMedia.MAX_BYTES) { "单个音视频不能超过 100 MB" }
                        out.write(block, 0, size)
                    }
                }
            }
            inspect(temp)
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }

    override suspend fun recorded(file: File) = withContext(Dispatchers.IO) {
        require(file.parentFile == cache && file.name.startsWith("record"))
        inspect(file)
    }

    private fun inspect(file: File): Clip {
        require(file.length() in 1..EntryMedia.MAX_BYTES)
        val reader = MediaMetadataRetriever()
        try {
            file.inputStream().use { reader.setDataSource(it.fd) }
            val duration = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val video = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
            val audio = reader.extractMetadata(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes"
            require(duration > 0 && (audio || video))
            return Clip(0, video, duration, file.length(), file.name)
        } finally { reader.release() }
    }

    // 与词条写入共用 Room 事务，编辑正文时不重写已有媒体。
    suspend fun sync(entryId: Long, clips: List<Clip>) {
        require(clips.size <= EntryMedia.LIMIT)
        val existing = dao.clipIds(entryId)
        val retained = clips.filter { it.draft == null }.map { it.id }
        require(existing.containsAll(retained))
        (existing - retained.toSet()).forEach { dao.deleteClip(it) }
        clips.filter { it.draft != null }.forEach { clip ->
            val source = draft(clip)
            check(source.length() == clip.bytes && clip.bytes in 1..EntryMedia.MAX_BYTES)
            val id = dao.addClip(ClipEntity(entryId = entryId, video = clip.video, duration = clip.duration, bytes = clip.bytes))
            source.inputStream().use { input ->
                var position = 0
                var remaining = clip.bytes
                val stream = java.io.DataInputStream(input)
                while (remaining > 0) {
                    val block = ByteArray(minOf(remaining, EntryMedia.CHUNK.toLong()).toInt())
                    stream.readFully(block)
                    dao.addPart(ClipPartEntity(clipId = id, position = position++, payload = block))
                    remaining -= block.size
                }
            }
        }
    }

    override suspend fun playback(clip: Clip): File = withContext(Dispatchers.IO) {
        if (clip.draft != null) return@withContext draft(clip)
        val temp = File.createTempFile("play", ".media", cache)
        try {
            temp.outputStream().use { out ->
                var position = 0
                var remaining = clip.bytes
                while (remaining > 0) {
                    val block = checkNotNull(dao.part(clip.id, position++))
                    check(block.size.toLong() == minOf(remaining, EntryMedia.CHUNK.toLong()))
                    out.write(block)
                    remaining -= block.size
                }
            }
            temp
        } catch (e: Exception) {
            temp.delete()
            throw e
        }
    }
}
