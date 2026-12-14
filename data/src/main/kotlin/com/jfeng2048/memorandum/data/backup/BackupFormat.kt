package com.jfeng2048.memorandum.data.backup

import com.jfeng2048.memorandum.domain.repository.EntryPhotos
import com.jfeng2048.memorandum.domain.repository.EntryMedia
import com.jfeng2048.memorandum.domain.repository.JournalDay
import com.jfeng2048.memorandum.domain.repository.Feeling
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest

/** 固定表顺序、列和字段类型。外部数据只能作为绑定值，不参与 SQL 拼接。 */
internal object BackupFormat {
    private const val LEGACY = 0x4D424B31 // MBK1
    private const val JOURNAL = 0x4D424B32 // MBK2
    private const val MAGIC = 0x4D424B33 // MBK3
    private const val TEXT_LIMIT = 1024 * 1024
    private const val ROW_LIMIT = 1_000_000
    const val MAX_TRANSFER = 1024L * 1024 * 1024

    // L: integer, S: nullable text, T: text, N: nullable integer, B: JPEG
    enum class Table(val sqlName: String, val columns: String, val types: String) {
        RELATIONSHIP("relationship", "relationship_id,name,color_index,sort_order,created_at", "LTLLL"),
        CATEGORY("category", "category_id,name,color_index,sort_order,created_at", "LTLLL"),
        PERSON("person", "person_id,name,avatar_uri,gender,description,created_at,updated_at", "LTSSSLL"),
        LINK("person_relationship", "person_id,relationship_id", "LL"),
        ENTRY("entry", "entry_id,person_id,title,category_id,content,created_at,updated_at", "LLTLSLL"),
        CONVERSATION("conversation", "conversation_id,person_id,content,source,conversation_time,created_at", "LLTTNL"),
        PHOTO("photo", "photo_id,entry_id,jpeg", "LLB"),
        MOOD("mood", "mood_id,feeling,note", "LTT"),
        CAPSULE("capsule", "capsule_id,title,body,opens_on,created_at", "LTTLL"),
        CLIP("clip", "clip_id,entry_id,video,duration,bytes", "LLLLL"),
        PART("clip_part", "clip_part_id,clip_id,position,payload", "LLLB"),
    }

    data class Header(val createdAt: Long, val counts: Map<Table, Int>) {
        init {
            require(createdAt > 0 && Table.entries.all { counts.getValue(it) in 0..ROW_LIMIT })
            require(counts.getValue(Table.CATEGORY) > 0 && counts.getValue(Table.RELATIONSHIP) > 0)
            require(counts.getValue(Table.PHOTO) <= counts.getValue(Table.ENTRY) * EntryPhotos.LIMIT)
            require(counts.getValue(Table.CLIP) <= counts.getValue(Table.ENTRY) * EntryMedia.LIMIT)
        }
    }

    fun header(input: DataInputStream): Header {
        val version = input.readInt()
        val last = when (version) {
            LEGACY -> Table.PHOTO
            JOURNAL -> Table.CAPSULE
            MAGIC -> Table.PART
            else -> error("不支持的备份版本")
        }
        return Header(input.readLong(), Table.entries.associateWith {
            if (it.ordinal > last.ordinal) 0 else input.readInt()
        })
    }

    fun write(output: OutputStream, header: Header, rows: (Table, (Array<Any?>) -> Unit) -> Unit) {
        val digest = MessageDigest.getInstance("SHA-256")
        val stream = DataOutputStream(DigestOutputStream(output, digest))
        stream.writeInt(MAGIC)
        stream.writeLong(header.createdAt)
        Table.entries.forEach { stream.writeInt(header.counts.getValue(it)) }
        for (table in Table.entries) {
            var count = 0
            rows(table) { row ->
                require(row.size == table.types.length)
                table.types.forEachIndexed { index, type ->
                    val value = row[index]
                    if (type == 'S' || type == 'N') {
                        stream.writeBoolean(value != null)
                        if (value == null) return@forEachIndexed
                    }
                    if (type == 'L' || type == 'N') {
                        stream.writeLong(value as Long)
                    } else {
                        val bytes = if (type == 'B') value as ByteArray else (value as String).toByteArray()
                        require(validSize(type, bytes.size))
                        stream.writeInt(bytes.size)
                        stream.write(bytes)
                    }
                }
                count++
            }
            check(count == header.counts.getValue(table))
        }
        output.write(digest.digest())
        output.flush()
    }

    private fun validSize(type: Char, size: Int) =
        if (type == 'B') size in 1..EntryPhotos.MAX_BYTES else size in 0..TEXT_LIMIT

    fun read(input: InputStream, accept: (Table, Array<Any?>) -> Unit): Header {
        val digest = MessageDigest.getInstance("SHA-256")
        val stream = DataInputStream(DigestInputStream(input, digest))
        val header = header(stream)
        val pending = mutableMapOf<Long, Long>()
        var active = 0L
        var position = 0L
        for (table in Table.entries) {
            repeat(header.counts.getValue(table)) {
                val row = Array<Any?>(table.types.length) { index ->
                    val type = table.types[index]
                    when {
                        (type == 'S' || type == 'N') && !stream.readBoolean() -> null
                        type == 'L' || type == 'N' -> stream.readLong()
                        else -> {
                            val size = stream.readInt()
                            require(validSize(type, size))
                            val bytes = ByteArray(size).also { stream.readFully(it) }
                            if (type == 'B') bytes else bytes.decodeToString(throwOnInvalidSequence = true)
                        }
                    }
                }
                require((row[0] as Long) in 1 until Long.MAX_VALUE)
                if (table == Table.CLIP) {
                    require(row[2] == 0L || row[2] == 1L)
                    require((row[3] as Long) > 0 && (row[4] as Long) in 1..EntryMedia.MAX_BYTES)
                    require(pending.put(row[0] as Long, row[4] as Long) == null)
                }
                if (table == Table.PART) {
                    val clip = row[1] as Long
                    if (clip != active) {
                        require(active !in pending)
                        active = clip
                        position = 0L
                    }
                    val remaining = requireNotNull(pending[clip])
                    val size = (row[3] as ByteArray).size.toLong()
                    require(row[2] == position++ && size == minOf(remaining, EntryMedia.CHUNK.toLong()))
                    if (size == remaining) pending.remove(clip) else pending[clip] = remaining - size
                }
                if (table == Table.MOOD || table == Table.CAPSULE) {
                    val day = row[if (table == Table.MOOD) 0 else 3] as Long
                    require(day in 10000101L..99991231L && JournalDay.valid(day.toInt()))
                    if (table == Table.MOOD) {
                        require(Feeling.entries.any { it.name == row[1] } && (row[2] as String).length <= 500)
                    } else require((row[1] as String).length <= 50 && (row[2] as String).length in 1..5000)
                }
                accept(table, row)
            }
        }
        require(pending.isEmpty())
        val expected = digest.digest()
        val actual = ByteArray(expected.size).also { stream.readFully(it) }
        require(MessageDigest.isEqual(expected, actual) && stream.read() == -1)
        return header
    }
}
