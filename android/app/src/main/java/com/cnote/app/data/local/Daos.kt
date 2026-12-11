package com.cnote.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryDao {
    @Query("SELECT * FROM diaries ORDER BY entryDate DESC, updatedAt DESC")
    fun observeAll(): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diaries ORDER BY updatedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<DiaryEntity>>

    @Query("SELECT * FROM diaries WHERE entryDate = :date ORDER BY createdAt DESC")
    fun observeByDate(date: String): Flow<List<DiaryEntity>>

    @Query(
        "SELECT entryDate, COUNT(*) AS count FROM diaries " +
            "WHERE entryDate LIKE :yearMonthPrefix || '%' GROUP BY entryDate"
    )
    fun observeDayCountsForMonth(yearMonthPrefix: String): Flow<List<DayDiaryCount>>

    @Query("SELECT COUNT(*) FROM diaries")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COALESCE(SUM(wordCount), 0) FROM diaries")
    fun observeTotalWords(): Flow<Int>

    @Query("SELECT COUNT(DISTINCT entryDate) FROM diaries")
    fun observeActiveDaysCount(): Flow<Int>

    @Query("SELECT * FROM diaries WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DiaryEntity?

    @Query("SELECT * FROM diaries WHERE entryDate = :date ORDER BY updatedAt DESC LIMIT 1")
    suspend fun getLatestByDate(date: String): DiaryEntity?

    @Query("SELECT * FROM diaries ORDER BY entryDate DESC, updatedAt DESC")
    suspend fun getAllOnce(): List<DiaryEntity>

    @Query("SELECT * FROM diaries WHERE entryDate >= :startDate AND entryDate <= :endDate ORDER BY entryDate ASC, createdAt ASC")
    suspend fun getByDateRangeOnce(startDate: String, endDate: String): List<DiaryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(diary: DiaryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(diaries: List<DiaryEntity>)

    @Query("DELETE FROM diaries WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface UserFontDao {
    @Query("SELECT * FROM user_fonts ORDER BY isBuiltIn DESC, createdAt ASC")
    fun observeAll(): Flow<List<UserFontEntity>>

    @Query("SELECT * FROM user_fonts ORDER BY isBuiltIn DESC, createdAt ASC")
    suspend fun getAllOnce(): List<UserFontEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(font: UserFontEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(fonts: List<UserFontEntity>)

    @Query("DELETE FROM user_fonts WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomById(id: String)
}
