package com.jfeng2048.memorandum.data.backup

import com.jfeng2048.memorandum.data.backup.BackupFormat.Table
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import org.junit.Assert.*
import org.junit.Test

class BackupFormatTest {
    private val rows = mapOf<Table, Array<Any?>>(
        Table.RELATIONSHIP to arrayOf(1L, "家人", 0L, 0L, 35L),
        Table.CATEGORY to arrayOf(2L, "拾光", 1L, 1L, 42L),
        Table.PERSON to arrayOf(3L, "自己", null, "未知", "", 43L, 44L),
        Table.LINK to arrayOf(3L, 1L),
        Table.ENTRY to arrayOf(4L, 3L, "照片随记", 2L, null, 44L, 45L),
        Table.CONVERSATION to arrayOf(5L, 3L, "今天\n真好", "MANUAL", null, 46L),
        Table.PHOTO to arrayOf(6L, 4L, byteArrayOf(-1, 0, 1, 42)),
        Table.MOOD to arrayOf(20261214L, "CALM", "散步"),
        Table.CAPSULE to arrayOf(7L, "未来", "记得开心", 20271214L, 100L),
        Table.CLIP to arrayOf(8L, 4L, 1L, 5200L, 3L),
        Table.PART to arrayOf(9L, 8L, 0L, byteArrayOf(40, 41, 42)),
    )
    private val header = BackupFormat.Header(123456, Table.entries.associateWith { 1 })

    private fun encode(): ByteArray {
        val output = ByteArrayOutputStream()
        BackupFormat.write(output, header) { table, emit -> emit(rows.getValue(table)) }
        return output.toByteArray()
    }

    @Test fun roundTripEveryTableAndNullableField() {
        val seen = mutableSetOf<Table>()
        val decoded = BackupFormat.read(encode().inputStream()) { table, row ->
            assertTrue(rows.getValue(table).contentDeepEquals(row))
            assertEquals(row.size, table.columns.split(',').size)
            seen += table
        }
        assertEquals(header, decoded)
        assertEquals(rows.keys, seen)
    }

    @Test fun rejectsDamageAndTrailingBytes() {
        val valid = encode()
        for (invalid in listOf(valid.copyOf(9), valid.copyOf(valid.size - 1), valid + 0.toByte(),
            valid.clone().also { it[it.size - 34] = 99 }, valid.clone().also { it[3] = 0 })) {
            assertThrows(Exception::class.java) { BackupFormat.read(invalid.inputStream()) { _, _ -> } }
        }
    }

    @Test fun rejectsMissingOrMisorderedMediaEvenWithValidDigest() {
        for (size in listOf(2L, 4L, 800000000L)) {
            rows.getValue(Table.CLIP)[4] = size
            assertThrows(IllegalArgumentException::class.java) { BackupFormat.read(encode().inputStream()) { _, _ -> } }
        }
        rows.getValue(Table.CLIP)[4] = 3L
        rows.getValue(Table.PART)[2] = 1L
        assertThrows(IllegalArgumentException::class.java) { BackupFormat.read(encode().inputStream()) { _, _ -> } }
    }

    @Test fun legacyBackupsHaveNoJournal() {
        val payload = ByteBuffer.allocate(40).putInt(0x4D424B31).putLong(123456)
        repeat(7) { payload.putInt(if (it < 2) 1 else 0) }
        val data = ByteArrayOutputStream()
        val out = java.io.DataOutputStream(data)
        out.write(payload.array())
        repeat(2) {
            out.writeLong(1); out.writeInt(1); out.writeByte(65)
            repeat(3) { out.writeLong(0) }
        }
        val bytes = data.toByteArray()
        val sha = java.security.MessageDigest.getInstance("SHA-256").digest(bytes)
        val decoded = BackupFormat.read((bytes + sha).inputStream()) { _, _ -> }
        assertEquals(0, decoded.counts[Table.MOOD])
        assertEquals(0, decoded.counts[Table.CAPSULE])
    }

    @Test fun rejectsHugeCountsAndLengthsBeforeAllocation() {
        for (offset in listOf(12, 12 + Table.entries.size * 4 + 8)) {
            val invalid = encode()
            ByteBuffer.wrap(invalid).putInt(offset, Int.MAX_VALUE)
            assertThrows(IllegalArgumentException::class.java) { BackupFormat.read(invalid.inputStream()) { _, _ -> } }
        }
    }
}
