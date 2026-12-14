package com.jfeng2048.memorandum.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.jfeng2048.memorandum.data.local.entity.PhotoEntity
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
    ],
    version = 7,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun personDao(): PersonDao
    abstract fun relationshipDao(): RelationshipDao
    abstract fun categoryDao(): CategoryDao
    abstract fun entryDao(): EntryDao
    abstract fun conversationDao(): ConversationDao

    companion object {
        const val NAME = "memorandum.db"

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
