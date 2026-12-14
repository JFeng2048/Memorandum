package com.jfeng2048.memorandum.core.designsystem.component

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.jfeng2048.memorandum.core.designsystem.theme.Canvas
import com.jfeng2048.memorandum.core.designsystem.theme.Ink
import com.jfeng2048.memorandum.core.designsystem.theme.SurfaceMuted
import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

val LocalPhotos = staticCompositionLocalOf<EntryPhotos> { error("缺少照片仓库") }

@Composable
fun EntryPhoto(
    modifier: Modifier,
    id: Long? = null,
    bytes: ByteArray? = null,
    sample: Int = 4,
    fit: Boolean = false,
) = key(id, bytes, sample) {
    val photos = LocalPhotos.current
    val image by produceState<ImageBitmap?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val data = bytes ?: photos.load(checkNotNull(id))
                val options = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeByteArray(data, 0, data.size, options)?.asImageBitmap()
            }.getOrNull()
        }
    }
    Box(modifier.clip(RoundedCornerShape(8.dp)).background(SurfaceMuted)) {
        image?.let {
            Image(it, "词条照片", Modifier.fillMaxSize(), contentScale = if (fit) ContentScale.Fit else ContentScale.Crop)
        }
    }
}

@Composable
fun PhotoViewer(count: Int, initial: Int, onClose: () -> Unit, photo: @Composable (Int) -> Unit) {
    if (count == 0) return
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val pager = rememberPagerState(initialPage = initial.coerceIn(0, count - 1)) { count }
        Box(Modifier.fillMaxSize().background(Canvas)) {
            HorizontalPager(pager, Modifier.fillMaxSize()) { index ->
                Box(Modifier.fillMaxWidth().clickable(onClick = onClose)) { photo(index) }
            }
            Text("${pager.currentPage + 1} / $count", Modifier.padding(20.dp), color = Ink)
            Text("关闭", Modifier.align(Alignment.TopEnd).clickable(onClick = onClose).padding(20.dp), color = Ink)
        }
    }
}
