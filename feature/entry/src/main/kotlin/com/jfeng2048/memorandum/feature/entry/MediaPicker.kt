package com.jfeng2048.memorandum.feature.entry

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.jfeng2048.memorandum.core.designsystem.component.*
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import java.io.File
import kotlinx.coroutines.delay

@Composable
internal fun ImportTarget(people: List<Pair<Long, String>>, select: (Long) -> Unit) {
    var query by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Text("保存给谁？", style = MaterialTheme.typography.headlineMedium)
        if (people.isEmpty()) Text("还没有人物，请先新建档案。", color = TextSecondary)
        else SearchField(query, { query = it }, Modifier.padding(vertical = 14.dp), placeholder = "搜索人物")
        LazyColumn {
            items(people.filter { it.second.contains(query.trim(), ignoreCase = true) }, key = { it.first }) { (id, name) ->
                Text(name, Modifier.fillMaxWidth().clickable { select(id) }.padding(vertical = 16.dp), style = PersonNameTextStyle.copy(fontSize = MaterialTheme.typography.titleMedium.fontSize))
                HorizontalDivider(color = Hairline)
            }
        }
    }
}

private data class Recording(val recorder: MediaRecorder, val file: File, val started: Long)

@Suppress("DEPRECATION")
@Composable
internal fun MediaPicker(state: EntryFormUiState, vm: EntryFormViewModel) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val store = LocalMediaStore.current
    var active by remember { mutableStateOf<Recording?>(null) }
    var elapsed by remember { mutableLongStateOf(0L) }
    fun message(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
    fun stop() {
        val current = active ?: return
        active = null
        vm.recording(false)
        val ok = runCatching { current.recorder.stop() }.isSuccess
        current.recorder.release()
        if (ok) vm.recorded(current.file) else {
            current.file.delete()
            message("录音太短或已中断")
        }
    }
    fun start() {
        if (active != null || !owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) return
        var file: File? = null
        var recorder: MediaRecorder? = null
        try {
            val output = store.recording()
            file = output
            val device = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(context) else MediaRecorder()
            recorder = device
            device.setAudioSource(MediaRecorder.AudioSource.MIC)
            device.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            device.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            device.setAudioEncodingBitRate(96000)
            device.setAudioSamplingRate(44100)
            device.setOutputFile(output.path)
            device.prepare()
            device.start()
            active = Recording(device, output, SystemClock.elapsedRealtime())
            vm.recording(true)
        } catch (_: Exception) {
            recorder?.release()
            file?.delete()
            message("麦克风不可用，请检查权限或其他录音应用")
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) start() else message("未授权麦克风，仍可导入已有文件")
    }
    val audio = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { vm.onEvent(EntryFormEvent.ImportClip(it.toString())) }
    }
    val video = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        uri?.let { vm.onEvent(EntryFormEvent.ImportClip(it.toString())) }
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_STOP) stop() }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            active?.let { it.recorder.release(); it.file.delete(); vm.recording(false) }
        }
    }
    LaunchedEffect(active) {
        val session = active ?: return@LaunchedEffect
        while (true) {
            elapsed = SystemClock.elapsedRealtime() - session.started
            if (elapsed >= 1800000) { stop(); break }
            delay(400L)
        }
    }
    val available = !state.preparing && !state.isSaving && state.clips.size < EntryMedia.LIMIT
    Spacer(Modifier.height(16.dp))
    SectionLabel("音视频  ${state.clips.size} / ${EntryMedia.LIMIT}  ·  单个 ≤ 100 MB")
    Row(Modifier.horizontalScroll(rememberScrollState()), verticalAlignment = Alignment.CenterVertically) {
        if (active != null) {
            Text("正在录音  ${mediaTime(elapsed)}", color = DangerRed)
            TextButton({ stop() }) { Text("停止录音") }
        } else if (state.preparing) {
            Text("正在处理附件…", Modifier.padding(vertical = 12.dp), color = Muted)
        } else if (available) {
            TextButton({
                if (context.checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) start()
                else permission.launch(Manifest.permission.RECORD_AUDIO)
            }) { Text("录音") }
            TextButton({ audio.launch(arrayOf("audio/*")) }) { Text("选音频") }
            TextButton({ video.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)) }) { Text("选视频") }
        }
    }
    if (active == null) state.clips.forEach { clip ->
        key(clip) { MediaClip(clip) { vm.onEvent(EntryFormEvent.RemoveClip(clip)) } }
    }
}
