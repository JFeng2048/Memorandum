package com.jfeng2048.memorandum.domain.repository

import java.util.Calendar
import kotlinx.coroutines.flow.Flow

enum class Feeling(val label: String) {
    HAPPY("开心"), CALM("平静"), TIRED("疲惫"), SAD("低落"), ANGRY("生气")
}

data class Mood(val day: Int, val feeling: Feeling, val note: String)
data class Capsule(val id: Long, val title: String, val opens: Int)

// 日期按本地日历日存为 yyyyMMdd，不把用户选定的日期换算为 UTC 时间戳。
object JournalDay {
    fun today(): Int = Calendar.getInstance().run { of(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH)) }
    fun of(year: Int, month: Int, day: Int) = year * 10000 + month * 100 + day
    fun calendar(key: Int): Calendar = Calendar.getInstance().apply {
        clear()
        isLenient = false
        set(key / 10000, key / 100 % 100 - 1, key % 100, 12, 0)
        timeInMillis
    }
    fun valid(key: Int) = key in 10000101..99991231 && runCatching { calendar(key) }.isSuccess
    fun label(key: Int) = "${key / 10000}年${key / 100 % 100}月${key % 100}日"
    fun add(key: Int, field: Int, amount: Int) = calendar(key).run {
        add(field, amount)
        of(get(Calendar.YEAR), get(Calendar.MONTH) + 1, get(Calendar.DAY_OF_MONTH))
    }
}

interface Journal {
    fun moods(): Flow<List<Mood>>
    fun capsules(): Flow<List<Capsule>>
    suspend fun record(mood: Mood)
    suspend fun clearMood(day: Int)
    suspend fun seal(title: String, body: String, opens: Int)
    suspend fun read(id: Long): String?
    suspend fun remove(id: Long)
}
