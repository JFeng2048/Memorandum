package com.jfeng2048.memorandum.data.backup

import android.content.Context
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jfeng2048.memorandum.data.backup.BackupFormat.Table
import com.jfeng2048.memorandum.data.local.AppDatabase
import com.jfeng2048.memorandum.domain.repository.Backup
import com.jfeng2048.memorandum.domain.repository.BackupRepository
import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class LocalBackups @Inject constructor(
    @ApplicationContext context: Context,
    private val database: AppDatabase,
    private val photos: EntryPhotos,
) : BackupRepository {
    private val dir = File(context.noBackupFilesDir, "backups").apply {
        mkdirs()
        listFiles()?.filter { it.extension == "part" }?.forEach { it.delete() }
    }

    private fun file(backup: Backup): File {
        require(backup.id == File(backup.id).name && backup.id.endsWith(".mbk"))
        return File(dir, backup.id)
    }

    private fun describe(file: File): Backup {
        val header = file.inputStream().buffered().use { BackupFormat.header(DataInputStream(it)) }
        return Backup(file.name, header.createdAt, header.counts.getValue(Table.PERSON),
            header.counts.getValue(Table.ENTRY), header.counts.getValue(Table.PHOTO),
            header.counts.getValue(Table.CONVERSATION), file.length(),
            Backup.Source.valueOf(file.name.substringBefore('-')),
            header.counts.getValue(Table.MOOD), header.counts.getValue(Table.CAPSULE), header.counts.getValue(Table.CLIP))
    }

    override suspend fun list() = withContext(Dispatchers.IO) {
        dir.listFiles().orEmpty().filter { it.extension == "mbk" }.sortedByDescending { it.lastModified() }
            .mapNotNull { runCatching { describe(it) }.getOrNull() }
    }

    override suspend fun delete(backup: Backup) = withContext(Dispatchers.IO) {
        check(file(backup).delete())
    }

    private suspend fun publish(source: Backup.Source, write: suspend (File) -> Unit): Backup {
        val temp = File.createTempFile("snapshot", ".part", dir)
        try {
            write(temp)
            currentCoroutineContext().ensureActive()
            val dest = File(dir, "${source.name}-${UUID.randomUUID()}.mbk")
            check(temp.renameTo(dest))
            return describe(dest)
        } finally {
            temp.delete()
        }
    }

    override suspend fun create() = database.withTransaction {
        snapshot(database.openHelper.writableDatabase, Backup.Source.LOCAL)
    }

    private suspend fun snapshot(db: SupportSQLiteDatabase, source: Backup.Source) = publish(source) { temp ->
        val context = currentCoroutineContext()
        val counts = Table.entries.associateWith { table ->
            db.query("SELECT count(*) FROM ${table.sqlName}").use { it.moveToFirst(); it.getInt(0) }
        }
        temp.outputStream().use { file ->
            BackupFormat.write(file.buffered(), BackupFormat.Header(System.currentTimeMillis(), counts)) { table, emit ->
                db.query("SELECT ${table.columns} FROM ${table.sqlName} ORDER BY 1").use { cursor ->
                    while (cursor.moveToNext()) {
                        context.ensureActive()
                        emit(Array(cursor.columnCount) { i ->
                            when {
                                cursor.isNull(i) -> null
                                table.types[i] == 'B' -> cursor.getBlob(i)
                                table.types[i] in "LN" -> cursor.getLong(i)
                                else -> cursor.getString(i)
                            }
                        })
                    }
                }
            }
            file.fd.sync()
        }
    }

    override suspend fun restore(backup: Backup) = database.withTransaction {
        val db = database.openHelper.writableDatabase
        // 同一个写事务内先保留现场，其他写入无法插入快照和替换之间。
        snapshot(db, Backup.Source.BEFORE_RESTORE)
        Table.entries.reversed().forEach { db.execSQL("DELETE FROM ${it.sqlName}") }
        val context = currentCoroutineContext()
        val inserts = Table.entries.associateWith { table ->
            val placeholders = table.types.map { "?" }.joinToString(",")
            "INSERT INTO ${table.sqlName} (${table.columns}) VALUES ($placeholders)"
        }
        file(backup).inputStream().buffered().use { input ->
            BackupFormat.read(input) { table, values ->
                context.ensureActive()
                db.execSQL(inserts.getValue(table), values)
            }
        }
        db.query("PRAGMA foreign_key_check").use { require(!it.moveToFirst()) }
        db.query("SELECT entry_id FROM clip GROUP BY entry_id HAVING COUNT(*) > 3").use { require(!it.moveToFirst()) }
        db.query("SELECT entry_id FROM photo GROUP BY entry_id HAVING COUNT(*) > ${EntryPhotos.LIMIT}").use {
            require(!it.moveToFirst())
        }
    }

    override suspend fun transmit(backup: Backup, output: OutputStream, progress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        val source = file(backup)
        require(source.length() == backup.bytes && backup.bytes in 1..BackupFormat.MAX_TRANSFER)
        DataOutputStream(output).writeLong(backup.bytes)
        source.inputStream().use { copy(it, output, backup.bytes, progress) }
        output.flush()
    }

    override suspend fun receive(input: InputStream, progress: (Int) -> Unit) = withContext(Dispatchers.IO) {
        publish(Backup.Source.BLUETOOTH) { temp ->
            val size = DataInputStream(input).readLong()
            require(size in 1..BackupFormat.MAX_TRANSFER && dir.usableSpace > size + 8_388_608)
            temp.outputStream().use { copy(input, it, size, progress); it.fd.sync() }
            val context = currentCoroutineContext()
            temp.inputStream().buffered().use { stream ->
                BackupFormat.read(stream) { table, row ->
                    context.ensureActive()
                    if (table == Table.PHOTO) photos.validateIncoming(row[2] as ByteArray)
                }
            }
        }
    }

    private suspend fun copy(input: InputStream, output: OutputStream, size: Long, progress: (Int) -> Unit) {
        val buffer = ByteArray(32768)
        var copied = 0L
        var last = -1
        while (copied < size) {
            currentCoroutineContext().ensureActive()
            val n = input.read(buffer, 0, minOf(size - copied, buffer.size.toLong()).toInt())
            check(n > 0)
            output.write(buffer, 0, n)
            copied += n
            val percent = (copied * 100 / size).toInt()
            if (last != percent) progress(percent)
            last = percent
        }
    }
}
