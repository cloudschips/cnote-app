package com.cnote.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DiaryEntity::class, UserFontEntity::class],
    version = 2,
    exportSchema = false
)
abstract class CnoteDatabase : RoomDatabase() {
    abstract fun diaryDao(): DiaryDao
    abstract fun userFontDao(): UserFontDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE diaries ADD COLUMN moodEmoji TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diaries ADD COLUMN locationName TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diaries ADD COLUMN weatherIcon TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diaries ADD COLUMN weatherLabel TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE diaries ADD COLUMN paperStyle TEXT NOT NULL DEFAULT 'white'")
                db.execSQL("ALTER TABLE diaries ADD COLUMN paperWidth INTEGER NOT NULL DEFAULT 420")
            }
        }

        val BUILT_IN_FONTS: List<UserFontEntity> = listOf(
            UserFontEntity(
                id = "builtin_kaiti",
                displayName = "楷体",
                cssFamilyName = "CnoteKai",
                fileName = "CnoteKai.ttf",
                isBuiltIn = true,
                isPinned = true,
                createdAt = 1L
            ),
            UserFontEntity(
                id = "builtin_songti",
                displayName = "宋体",
                cssFamilyName = "CnoteSong",
                fileName = "CnoteSong.ttf",
                isBuiltIn = true,
                isPinned = true,
                createdAt = 2L
            ),
            UserFontEntity(
                id = "builtin_heiti",
                displayName = "黑体",
                cssFamilyName = "CnoteHei",
                fileName = "CnoteHei.ttf",
                isBuiltIn = true,
                isPinned = true,
                createdAt = 3L
            )
        )

        fun create(context: Context): CnoteDatabase {
            return Room.databaseBuilder(
                context.applicationContext,
                CnoteDatabase::class.java,
                "cnote.db"
            )
                .addMigrations(MIGRATION_1_2)
                .build()
        }
    }
}
