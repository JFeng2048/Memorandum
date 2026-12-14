package com.jfeng2048.memorandum.core.designsystem.component

import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.domain.repository.Clip
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import java.io.File
import java.util.Locale

val LocalMediaStore = staticCompositionLocalOf<EntryMedia> { error("缺少音视频仓库") }

fun mediaTime(ms: Long) = String.format(Locale.ROOT, "%02d:%02d", ms / 60000, ms / 1000 % 60)

@Composable
fun MediaClip(clip: Clip, remove: (() -> Unit)? = null) {
    var playing by remember(clip) { mutableStateOf(false) }
    Row(Modifier.padding(top = 8.dp).fillMaxWidth().clip(RoundedCornerShape(8.dp)).background(SurfaceMuted)
        .clickable { playing = true }.heightIn(min = 48.dp).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Outlined.PlayArrow, "播放${clip.label}", tint = AppAccent)
        Text("${clip.label}   ${mediaTime(clip.duration)}", Modifier.weight(1f).padding(start = 8.dp), color = TextBody)
        if (remove != null) IconButton(remove) { Icon(Icons.Outlined.Close, "移除${clip.label}", tint = TextSecondary) }
    }
    if (!playing) return
    val store = LocalMediaStore.current
    var file by remember(clip) { mutableStateOf<File?>(null) }
    var error by remember(clip) { mutableStateOf(false) }
    var player by remember(clip) { mutableStateOf<VideoView?>(null) }
    LaunchedEffect(clip) {
        runCatching { store.playback(clip) }.onSuccess { file = it }.onFailure { error = true }
    }
    DisposableEffect(clip) {
        onDispose {
            player?.stopPlayback()
            if (clip.draft == null) file?.delete()
        }
    }
    Dialog(onDismissRequest = { playing = false }) {
        Column(Modifier.fillMaxWidth().background(Canvas, RoundedCornerShape(12.dp)).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("${clip.label}   ${mediaTime(clip.duration)}", Modifier.weight(1f), color = Ink)
                IconButton({ playing = false }) { Icon(Icons.Outlined.Close, "关闭播放") }
            }
            val source = file
            when {
                error -> Text("此设备无法播放该文件", color = DangerRed)
                source == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                else -> AndroidView(factory = { context ->
                    VideoView(context).apply {
                        player = this
                        val controller = MediaController(context)
                        setMediaController(controller)
                        setOnPreparedListener { start(); controller.show(if (clip.video) 3000 else 0) }
                        setOnErrorListener { _, _, _ -> error = true; true }
                        setVideoPath(source.path)
                    }
                }, modifier = Modifier.fillMaxWidth().height(if (clip.video) 296.dp else 108.dp))
            }
        }
    }
}
