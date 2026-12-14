package com.jfeng2048.memorandum.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.jfeng2048.memorandum.data.local.dao.EntryDao
import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.ByteArrayOutputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class LocalEntryPhotos @Inject constructor(
    @ApplicationContext context: Context,
    private val dao: EntryDao,
) : EntryPhotos {
    private val resolver = context.contentResolver

    override suspend fun load(id: Long) = checkNotNull(dao.photo(id)) { "照片已不存在" }

    override suspend fun prepare(uri: String): ByteArray = withContext(Dispatchers.IO) {
        val source = Uri.parse(uri)
        require(source.scheme == "content")
        fun open() = checkNotNull(resolver.openInputStream(source))
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open().use { BitmapFactory.decodeStream(it, null, options) }
        val edge = maxOf(options.outHeight, options.outWidth)
        require(edge in 1..65536)
        options.inJustDecodeBounds = false
        options.inSampleSize = 1
        while (edge / options.inSampleSize > EntryPhotos.MAX_EDGE * 3 / 2) options.inSampleSize *= 2
        val orientation = runCatching {
            open().use { ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, 1) }
        }.getOrDefault(1)
        val original = checkNotNull(open().use { BitmapFactory.decodeStream(it, null, options) })
        val scale = (EntryPhotos.MAX_EDGE.toFloat() / maxOf(original.width, original.height)).coerceAtMost(1f)
        val matrix = Matrix().apply {
            setScale(if (orientation in listOf(2, 4, 5, 7)) -scale else scale, scale)
            postRotate(when (orientation) {
                3, 4 -> 180f
                5, 8 -> -90f
                6, 7 -> 90f
                else -> 0f
            })
        }
        val bitmap = Bitmap.createBitmap(original, 0, 0, original.width, original.height, matrix, true)
        if (bitmap !== original) original.recycle()
        // 重新编码，不携带原图定位等 EXIF 信息。每张图单独一行，限制 CursorWindow 占用。
        try {
            val out = ByteArrayOutputStream()
            for (quality in listOf(88, 75, 60, 45, 30, 18)) {
                out.reset()
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out))
                if (out.size() <= EntryPhotos.MAX_BYTES) return@withContext out.toByteArray()
            }
            error("照片过大")
        } finally {
            bitmap.recycle()
        }
    }

    override fun validateIncoming(jpeg: ByteArray) {
        require(jpeg.size in 1..EntryPhotos.MAX_BYTES)
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size, options)
        require(options.outMimeType == "image/jpeg" && options.outWidth in 1..EntryPhotos.MAX_EDGE &&
            options.outHeight in 1..EntryPhotos.MAX_EDGE)
        checkNotNull(BitmapFactory.decodeByteArray(jpeg, 0, jpeg.size)).recycle()
    }
}
