package com.jfeng2048.memorandum.data.repository

import com.jfeng2048.memorandum.data.local.AppDatabase
import com.jfeng2048.memorandum.data.local.entity.CapsuleEntity
import com.jfeng2048.memorandum.data.local.entity.MoodEntity
import com.jfeng2048.memorandum.domain.repository.*
import javax.inject.Inject
import kotlinx.coroutines.flow.map

class LocalJournal @Inject constructor(database: AppDatabase) : Journal {
    private val dao = database.journalDao()
    override fun moods() = dao.moods().map { rows -> rows.map { Mood(it.day, Feeling.valueOf(it.feeling), it.note) } }
    override fun capsules() = dao.capsules()
    override suspend fun record(mood: Mood) {
        require(JournalDay.valid(mood.day) && mood.day <= JournalDay.today() && mood.note.length <= 500)
        dao.record(MoodEntity(mood.day, mood.feeling.name, mood.note.trim()))
    }
    override suspend fun clearMood(day: Int) = dao.clearMood(day)
    override suspend fun seal(title: String, body: String, opens: Int) {
        require(JournalDay.valid(opens) && opens > JournalDay.today())
        require(title.length <= 50 && body.isNotBlank() && body.length <= 5000)
        dao.seal(CapsuleEntity(title = title.trim().ifEmpty { "写给未来的我" }, body = body,
            opens = opens, createdAt = System.currentTimeMillis()))
    }
    override suspend fun read(id: Long) = dao.read(id, JournalDay.today())
    override suspend fun remove(id: Long) = dao.remove(id)
}
