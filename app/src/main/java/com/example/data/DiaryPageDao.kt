package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DiaryPageDao {
    @Query("SELECT * FROM diary_pages ORDER BY pageNumber ASC")
    fun getAllPagesFlow(): Flow<List<DiaryPage>>

    @Query("SELECT * FROM diary_pages ORDER BY pageNumber ASC")
    suspend fun getAllPages(): List<DiaryPage>

    @Query("SELECT * FROM diary_pages WHERE pageNumber = :pageNo LIMIT 1")
    suspend fun getPageByNumber(pageNo: Int): DiaryPage?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPage(diaryPage: DiaryPage): Long

    @Update
    suspend fun updatePage(diaryPage: DiaryPage)

    @Delete
    suspend fun deletePage(diaryPage: DiaryPage)

    @Query("DELETE FROM diary_pages")
    suspend fun deleteAll()
}
