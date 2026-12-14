package com.jfeng2048.memorandum.feature.transfer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jfeng2048.memorandum.domain.repository.Backup
import com.jfeng2048.memorandum.domain.repository.BackupRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import java.security.SecureRandom
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BackupUiState(
    val backups: List<Backup> = emptyList(),
    val status: String = "",
    val busy: Boolean = false,
    val devices: List<PairedDevice>? = null,
    val outgoing: Backup? = null,
    val receivingCode: Int? = null,
    val percent: Int? = null,
    val transferring: Boolean = false,
)

@HiltViewModel
class BackupViewModel @Inject constructor(
    private val backups: BackupRepository,
    private val bluetooth: BluetoothMigration,
) : ViewModel() {
    private val state = MutableStateFlow(BackupUiState())
    val uiState = state.asStateFlow()
    private var job: Job? = null

    init { runTask("", "无法读取备份") { "" } }

    private fun runTask(label: String, failure: String, action: suspend () -> String) {
        if (state.value.busy) return
        state.update { it.copy(busy = true, status = label, devices = null) }
        job = viewModelScope.launch {
            val result = try {
                action()
            } catch (_: TimeoutCancellationException) {
                "连接超时，请重新选择设备"
            } catch (e: CancellationException) {
                state.update { BackupUiState(backups = it.backups, status = "已取消迁移") }
                throw e
            } catch (_: SecurityException) {
                "需要附近设备权限，请在系统设置中允许"
            } catch (_: Exception) { failure }
            val list = backups.list()
            state.update { it.copy(backups = list, busy = false, status = result, receivingCode = null,
                transferring = false, percent = null) }
        }
    }

    fun create() = runTask("正在备份…", "备份失败，请检查可用空间") {
        backups.create()
        "已保存在本机"
    }

    fun restore(backup: Backup) = runTask("正在恢复…", "恢复失败，本机记录未替换") {
        backups.restore(backup)
        "已恢复，原记录已另存为备份"
    }

    fun delete(backup: Backup) = runTask("正在删除…", "删除失败") {
        backups.delete(backup)
        "已删除备份"
    }

    fun select(backup: Backup?) { state.update { it.copy(outgoing = backup, devices = null, status = "") } }
    fun permissionDenied() { state.update { it.copy(status = "附近设备权限未开启，仍可使用本机备份") } }

    fun devices() = runTask("正在读取已配对设备…", "请确认本机支持蓝牙且已开启") {
        val paired = bluetooth.devices()
        state.update { it.copy(devices = paired) }
        ""
    }

    fun start(peer: PairedDevice, pin: String) {
        val backup = state.value.outgoing
        val code = if (backup == null) SecureRandom().nextInt(900000) + 100000 else pin.toIntOrNull() ?: return
        runTask(if (backup == null) "等待旧手机连接…" else "正在连接新手机…", "迁移中断，请检查设备、验证码和存储空间") {
            state.update { it.copy(transferring = true, receivingCode = code.takeIf { backup == null }) }
            bluetooth.migrate(peer, code, backup) { percent ->
                state.update { it.copy(percent = percent, status = if (percent < 100) "正在传输 $percent%" else "正在校验…") }
            }
            if (backup == null) "已收到备份，本机记录未改变" else "新手机已收到备份"
        }
    }

    fun cancel() { if (state.value.transferring) job?.cancel() }
}
