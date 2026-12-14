package com.jfeng2048.memorandum.feature.transfer

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import com.jfeng2048.memorandum.domain.repository.Backup
import com.jfeng2048.memorandum.domain.repository.BackupRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.Closeable
import java.io.DataInputStream
import java.io.DataOutputStream
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

data class PairedDevice(val name: String, val address: String)

@SuppressLint("MissingPermission") // 只从已请求 CONNECT 的备份页面进入；撤销权限由 ViewModel 处理。
class BluetoothMigration @Inject constructor(
    @ApplicationContext private val context: Context,
    private val repository: BackupRepository,
) {
    private val service = UUID.fromString("767cbf51-4ac7-4ca4-a75b-c99d7aee68b5")
    private val adapter: BluetoothAdapter get() = checkNotNull(context.getSystemService(BluetoothManager::class.java)?.adapter)

    suspend fun devices() = withContext(Dispatchers.IO) {
        check(adapter.isEnabled)
        adapter.bondedDevices.map { PairedDevice(it.name ?: "未命名设备", it.address) }.sortedBy { it.name }
    }

    // RFCOMM 的 accept、connect 和 read 都会阻塞；协程取消必须从另一个线程关闭句柄。
    private suspend fun <T : Closeable, R> T.connected(block: suspend (T) -> R): R = coroutineScope {
        val closer = launch(Dispatchers.IO, start = CoroutineStart.UNDISPATCHED) {
            try { awaitCancellation() } finally { runCatching { this@connected.close() } }
        }
        try { block(this@connected) } finally { closer.cancel() }
    }

    suspend fun migrate(peer: PairedDevice, code: Int, outgoing: Backup?, progress: (Int) -> Unit) =
        withContext(Dispatchers.IO) {
            withTimeout(30 * 60_000L) {
                val device = adapter.bondedDevices.first { it.address == peer.address }
                if (outgoing == null) {
                    adapter.listenUsingRfcommWithServiceRecord("Memorandum", service).connected { server ->
                        server.accept(120_000).connected { socket ->
                            require(socket.remoteDevice == device)
                            val output = DataOutputStream(socket.outputStream)
                            output.writeInt(code)
                            output.flush()
                            repository.receive(socket.inputStream, progress)
                            output.writeInt(ACK)
                            output.flush()
                        }
                    }
                } else {
                    device.createRfcommSocketToServiceRecord(service).connected { socket ->
                        socket.connect()
                        val input = DataInputStream(socket.inputStream)
                        require(input.readInt() == code)
                        repository.transmit(outgoing, socket.outputStream, progress)
                        check(input.readInt() == ACK)
                    }
                }
            }
        }

    private companion object { const val ACK = 0x4D424F4B }
}
