package com.jfeng2048.memorandum.feature.transfer

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.text.format.Formatter
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jfeng2048.memorandum.core.designsystem.component.PrimaryButton
import com.jfeng2048.memorandum.core.designsystem.component.SimpleTopBar
import com.jfeng2048.memorandum.core.designsystem.theme.*
import com.jfeng2048.memorandum.domain.repository.Backup
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun BackupScreen(onBack: () -> Unit, vm: BackupViewModel = hiltViewModel()) {
    val state by vm.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var confirm by remember { mutableStateOf<Backup?>(null) }
    var deleting by remember { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        if (it) vm.devices() else vm.permissionDenied()
    }
    fun choose(backup: Backup?) {
        vm.select(backup)
        if (Build.VERSION.SDK_INT >= 31) request.launch(Manifest.permission.BLUETOOTH_CONNECT) else vm.devices()
    }
    fun back() {
        if (state.transferring) vm.cancel() else if (!state.busy) onBack()
    }
    BackHandler(state.busy) { back() }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
        SimpleTopBar("设置", ::back)
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)) {
            item {
                Text("备份与恢复", style = MaterialTheme.typography.headlineMedium, color = Ink)
                Text("人物、关系、分类、词条、照片、音视频、对话、情绪和时间胶囊", Modifier.padding(vertical = 12.dp), color = TextSecondary)
                PrimaryButton("创建本机备份", !state.busy, vm::create)
                Text("卸载应用会同时删除本机备份。", Modifier.padding(top = 8.dp), color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ choose(null) }, enabled = !state.busy) { Text("从旧手机接收") }
                    TextButton({ context.startActivity(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }, enabled = !state.busy) { Text("蓝牙配对") }
                }
                if (state.status.isNotEmpty()) Text(state.status, Modifier.padding(vertical = 10.dp), color = TextBody)
                Spacer(Modifier.height(14.dp))
                Text("备份记录  ${state.backups.size}", style = MaterialTheme.typography.titleMedium, color = Ink)
            }
            items(state.backups, key = { it.id }) { backup ->
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Hairline)
                val source = when (backup.source) {
                    Backup.Source.LOCAL -> "本机备份"
                    Backup.Source.BLUETOOTH -> "蓝牙收到"
                    Backup.Source.BEFORE_RESTORE -> "恢复前快照"
                }
                Text("$source  ·  ${backup.date()}", style = MaterialTheme.typography.titleSmall, color = Ink)
                Text("${backup.people} 人 · ${backup.entries} 条词条 · ${backup.photos} 张照片 · ${backup.conversations} 段对话\n${backup.clips} 个音视频 · ${backup.moods} 天心情 · ${backup.capsules} 封胶囊",
                    color = TextSecondary, style = MaterialTheme.typography.bodySmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(Formatter.formatShortFileSize(context, backup.bytes), Modifier.weight(1f), color = Muted)
                    TextButton({ choose(backup) }, enabled = !state.busy) { Text("迁移到新手机") }
                    TextButton({ deleting = false; confirm = backup }, enabled = !state.busy) { Text("恢复") }
                    IconButton({ deleting = true; confirm = backup }, enabled = !state.busy) { Icon(Icons.Default.Delete, "删除备份", tint = Muted) }
                }
            }
        }
    }
    confirm?.let { backup ->
        AlertDialog(onDismissRequest = { confirm = null }, containerColor = Canvas,
            title = { Text(if (deleting) "删除这份备份？" else "替换本机全部记录？") },
            text = { Text("${backup.date()}\n" + if (deleting) "不会删除当前记录，备份删除后无法找回。" else
                "将恢复 ${backup.people} 人、${backup.entries} 条词条、${backup.photos} 张照片、${backup.conversations} 段对话、${backup.moods} 天心情和 ${backup.capsules} 封胶囊。不会合并，当前记录会先另存为快照。") },
            dismissButton = { TextButton({ confirm = null }) { Text("取消") } },
            confirmButton = { TextButton({ confirm = null; if (deleting) vm.delete(backup) else vm.restore(backup) }) {
                Text(if (deleting) "删除备份" else "确认替换", color = DangerRed)
            } },
        )
    }
    state.devices?.let { devices ->
        val sending = state.outgoing != null
        var selected by remember { mutableStateOf<PairedDevice?>(null) }
        var code by remember { mutableStateOf("") }
        AlertDialog(onDismissRequest = { vm.select(null) }, containerColor = Canvas,
            title = { Text(if (sending) "选择自己的新手机" else "选择自己的旧手机") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    if (devices.isEmpty()) Text("没有已配对设备，请先进行蓝牙配对。")
                    devices.forEach { device ->
                        TextButton({ selected = device }) {
                            RadioButton(selected == device, null)
                            Text("${device.name} · ${device.address.takeLast(5)}", Modifier.padding(start = 10.dp))
                        }
                    }
                    if (sending) {
                        Text("完整备份包含照片和原始对话，仅迁移到自己的设备。")
                        OutlinedTextField(code, { code = it.filter { digit -> digit in '0'..'9' }.take(6) },
                            label = { Text("新手机的 6 位验证码") }, singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    } else Text("仅接收备份，不会替换本机记录。")
                }
            },
            dismissButton = { TextButton({ vm.select(null) }) { Text("取消") } },
            confirmButton = { TextButton({ selected?.let { vm.start(it, code) } }, enabled = selected != null && (!sending || code.length == 6)) {
                Text(if (sending) "迁移备份" else "开始接收")
            } },
        )
    }
    if (state.transferring) AlertDialog(onDismissRequest = vm::cancel, containerColor = Canvas,
        title = { Text(state.status) },
        text = {
            Column {
                if (state.percent == null) state.receivingCode?.let {
                    Text("验证码 · 2 分钟内连接", color = TextSecondary)
                    Text(it.toString(), style = MaterialTheme.typography.displaySmall, color = Ink)
                }
                state.percent?.let { LinearProgressIndicator(progress = { it / 100f }) }
            }
        }, confirmButton = { TextButton(vm::cancel) { Text("取消迁移") } })
}

private fun Backup.date() = SimpleDateFormat("yyyy.MM.dd HH:mm:ss", Locale.CHINA).format(Date(createdAt))
