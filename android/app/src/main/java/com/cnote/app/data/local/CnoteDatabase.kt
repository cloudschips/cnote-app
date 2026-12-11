package com.cnote.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [DiaryEntity::class, UserFontEntity::class],
    version = 3,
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

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS diaries_new (
                        id TEXT NOT NULL PRIMARY KEY,
                        entryDate TEXT NOT NULL,
                        title TEXT NOT NULL,
                        contentJson TEXT NOT NULL,
                        plainTextPreview TEXT NOT NULL,
                        wordCount INTEGER NOT NULL,
                        coverImageFileName TEXT,
                        themeSnapshot TEXT,
                        visibility TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        tagsJson TEXT NOT NULL,
                        locationName TEXT NOT NULL,
                        weatherIcon TEXT NOT NULL,
                        weatherLabel TEXT NOT NULL,
                        paperStyle TEXT NOT NULL,
                        paperWidth INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    INSERT INTO diaries_new (
                        id, entryDate, title, contentJson, plainTextPreview, wordCount,
                        coverImageFileName, themeSnapshot, visibility, createdAt, updatedAt,
                        tagsJson, locationName, weatherIcon, weatherLabel, paperStyle, paperWidth
                    )
                    SELECT
                        id, entryDate, title, contentJson, plainTextPreview, wordCount,
                        coverImageFileName, themeSnapshot, visibility, createdAt, updatedAt,
                        '[]', locationName, weatherIcon, weatherLabel, paperStyle, paperWidth
                    FROM diaries
                    """.trimIndent()
                )
                db.execSQL("DROP TABLE diaries")
                db.execSQL("ALTER TABLE diaries_new RENAME TO diaries")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_diaries_entryDate ON diaries(entryDate)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_diaries_updatedAt ON diaries(updatedAt)")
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
                .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                .build()
        }
    }
}
