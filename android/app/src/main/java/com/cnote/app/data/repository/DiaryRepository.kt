package com.cnote.app.data.repository

import android.net.Uri
import com.cnote.app.data.local.CnoteDatabase
import com.cnote.app.data.local.DayDiaryCount
import com.cnote.app.data.local.DiaryDao
import com.cnote.app.data.local.DiaryEntity
import com.cnote.app.data.local.MediaStorageManager
import com.cnote.app.data.local.UserFontDao
import com.cnote.app.data.local.UserFontEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.util.UUID

class DiaryRepository(
    private val diaryDao: DiaryDao,
    private val userFontDao: UserFontDao,
    private val mediaStorage: MediaStorageManager
) {
    suspend fun ensureBuiltInFontsSeeded() = withContext(Dispatchers.IO) {
        userFontDao.insertIgnore(CnoteDatabase.BUILT_IN_FONTS)
    }

    fun observeAllDiaries(): Flow<List<DiaryEntity>> = diaryDao.observeAll()

    fun observeRecentDiaries(limit: Int = 30): Flow<List<DiaryEntity>> =
        diaryDao.observeRecent(limit)

    fun observeDiariesByDate(date: LocalDate): Flow<List<DiaryEntity>> =
        diaryDao.observeByDate(date.toString())

    fun observeMonthCounts(yearMonth: YearMonth): Flow<List<DayDiaryCount>> =
        diaryDao.observeDayCountsForMonth(yearMonth.toString())

    fun observeTotalCount(): Flow<Int> = diaryDao.observeTotalCount()

    fun observeTotalWords(): Flow<Int> = diaryDao.observeTotalWords()

    fun observeActiveDaysCount(): Flow<Int> = diaryDao.observeActiveDaysCount()

    suspend fun getDiaryById(id: String): DiaryEntity? = withContext(Dispatchers.IO) {
        diaryDao.getById(id)
    }

    suspend fun getLatestDiaryByDate(date: LocalDate): DiaryEntity? = withContext(Dispatchers.IO) {
        diaryDao.getLatestByDate(date.toString())
    }

    suspend fun getAllDiariesOnce(): List<DiaryEntity> = withContext(Dispatchers.IO) {
        diaryDao.getAllOnce()
    }

    suspend fun getDiariesByDateRange(startDate: String, endDate: String): List<DiaryEntity> =
        withContext(Dispatchers.IO) {
            diaryDao.getByDateRangeOnce(startDate, endDate)
        }

    suspend fun createDraftDiary(
        entryDate: LocalDate = LocalDate.now(),
        defaultIndentChars: Int = 4
    ): DiaryEntity = withContext(Dispatchers.IO) {
        val now = System.currentTimeMillis()
        val initialDoc = if (defaultIndentChars == 4 || defaultIndentChars == 2) {
            """{"type":"doc","content":[{"type":"paragraph","attrs":{"indentChars":$defaultIndentChars}}]}"""
        } else {
            EMPTY_DOC_JSON
        }
        val entity = DiaryEntity(
            id = UUID.randomUUID().toString(),
            entryDate = entryDate.toString(),
            title = "",
            contentJson = initialDoc,
            plainTextPreview = "",
            wordCount = 0,
            coverImageFileName = null,
            createdAt = now,
            updatedAt = now,
            tagsJson = "[]",
            paperStyle = "white",
            paperWidth = 420
        )
        diaryDao.upsert(entity)
        entity
    }

    suspend fun saveDiary(diary: DiaryEntity) = withContext(Dispatchers.IO) {
        diaryDao.upsert(diary.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun upsertDiaries(diaries: List<DiaryEntity>) = withContext(Dispatchers.IO) {
        diaryDao.upsertAll(diaries)
    }

    suspend fun deleteDiary(id: String) = withContext(Dispatchers.IO) {
        diaryDao.deleteById(id)
    }

    // Fonts
    fun observeFonts(): Flow<List<UserFontEntity>> = userFontDao.observeAll()

    suspend fun getAllFontsOnce(): List<UserFontEntity> = withContext(Dispatchers.IO) {
        userFontDao.getAllOnce()
    }

    suspend fun importCustomFont(uri: Uri): UserFontEntity = withContext(Dispatchers.IO) {
        val (displayName, storedFileName) = mediaStorage.importCustomFont(uri)
        val id = "custom_${UUID.randomUUID().toString().take(8)}"
        val entity = UserFontEntity(
            id = id,
            displayName = displayName,
            cssFamilyName = "UserFont_${id.replace("-", "_")}",
            fileName = storedFileName,
            isBuiltIn = false,
            isPinned = false,
            createdAt = System.currentTimeMillis()
        )
        userFontDao.upsert(entity)
        entity
    }

    suspend fun deleteCustomFont(font: UserFontEntity) = withContext(Dispatchers.IO) {
        if (font.isBuiltIn) return@withContext
        userFontDao.deleteCustomById(font.id)
        mediaStorage.deleteUserFontFile(font.fileName)
    }

    companion object {
        const val EMPTY_DOC_JSON = """{"type":"doc","content":[{"type":"paragraph"}]}"""
    }
}
