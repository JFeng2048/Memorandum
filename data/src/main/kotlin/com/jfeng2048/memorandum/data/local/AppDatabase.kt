package com.jfeng2048.memorandum.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jfeng2048.memorandum.data.local.entity.PhotoEntity
import com.jfeng2048.memorandum.data.local.entity.ClipEntity
import com.jfeng2048.memorandum.data.local.entity.ClipPartEntity
import com.jfeng2048.memorandum.data.local.entity.MoodEntity
import com.jfeng2048.memorandum.data.local.entity.CapsuleEntity
import com.jfeng2048.memorandum.data.local.dao.JournalDao
import com.jfeng2048.memorandum.data.local.dao.CategoryDao
import com.jfeng2048.memorandum.data.local.dao.ConversationDao
import com.jfeng2048.memorandum.data.local.dao.EntryDao
import com.jfeng2048.memorandum.data.local.dao.PersonDao
import com.jfeng2048.memorandum.data.local.dao.RelationshipDao
import com.jfeng2048.memorandum.data.local.entity.CategoryEntity
import com.jfeng2048.memorandum.data.local.entity.ConversationEntity
import com.jfeng2048.memorandum.data.local.entity.EntryEntity
import com.jfeng2048.memorandum.data.local.entity.PersonEntity
import com.jfeng2048.memorandum.data.local.entity.PersonRelationshipCrossRef
import com.jfeng2048.memorandum.data.local.entity.RelationshipEntity

@Database(
    entities = [
        PersonEntity::class,
        RelationshipEntity::class,
        PersonRelationshipCrossRef::class,
        CategoryEntity::class,
        EntryEntity::class,
        PhotoEntity::class,
        ConversationEntity::class,
        MoodEntity::class,
        CapsuleEntity::class,
        ClipEntity::class,
        ClipPartEntity::class,
    ],
    version = 9,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun journalDao(): JournalDao
    abstract fun personDao(): PersonDao
    abstract fun relationshipDao(): RelationshipDao
    abstract fun categoryDao(): CategoryDao
    abstract fun entryDao(): EntryDao
    abstract fun conversationDao(): ConversationDao

    companion object {
        const val NAME = "memorandum.db"

        val ADD_MEDIA = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE clip (clip_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    entry_id INTEGER NOT NULL, video INTEGER NOT NULL, duration INTEGER NOT NULL, bytes INTEGER NOT NULL,
                    FOREIGN KEY(entry_id) REFERENCES entry(entry_id) ON DELETE CASCADE)""")
                db.execSQL("CREATE INDEX index_clip_entry_id ON clip(entry_id)")
                db.execSQL("""CREATE TABLE clip_part (clip_part_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    clip_id INTEGER NOT NULL, position INTEGER NOT NULL, payload BLOB NOT NULL,
                    FOREIGN KEY(clip_id) REFERENCES clip(clip_id) ON DELETE CASCADE)""")
                db.execSQL("CREATE UNIQUE INDEX index_clip_part_clip_id_position ON clip_part(clip_id, position)")
            }
        }

        val ADD_JOURNAL = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE mood (mood_id INTEGER PRIMARY KEY NOT NULL, feeling TEXT NOT NULL, note TEXT NOT NULL)")
                db.execSQL("""CREATE TABLE capsule (capsule_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    title TEXT NOT NULL, body TEXT NOT NULL, opens_on INTEGER NOT NULL, created_at INTEGER NOT NULL)""")
            }
        }

        val ADD_PHOTOS = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("""CREATE TABLE photo (
                    photo_id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                    entry_id INTEGER NOT NULL, jpeg BLOB NOT NULL,
                    FOREIGN KEY(entry_id) REFERENCES entry(entry_id) ON DELETE CASCADE
                )""")
                db.execSQL("CREATE INDEX index_photo_entry_id ON photo(entry_id)")
            }
        }
    }
}
