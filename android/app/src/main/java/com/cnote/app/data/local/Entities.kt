package com.cnote.app.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "diaries",
    indices = [Index(value = ["entryDate"]), Index(value = ["updatedAt"])]
)
data class DiaryEntity(
    @PrimaryKey val id: String,
    val entryDate: String, // YYYY-MM-DD
    val title: String,
    val contentJson: String,
    val plainTextPreview: String,
    val wordCount: Int,
    val coverImageFileName: String? = null,
    val themeSnapshot: String? = null,
    val visibility: String = "shared",
    val createdAt: Long,
    val updatedAt: Long,
    val tagsJson: String = "[]",
    val locationName: String = "",
    val weatherIcon: String = "",
    val weatherLabel: String = "",
    val paperStyle: String = "white",
    val paperWidth: Int = 420
)

data class DayDiaryCount(
    val entryDate: String,
    val count: Int
)

@Entity(tableName = "user_fonts")
data class UserFontEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val cssFamilyName: String,
    val fileName: String,
    val isBuiltIn: Boolean,
    val isPinned: Boolean,
    val createdAt: Long
)
