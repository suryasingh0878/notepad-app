package com.example.data

import kotlinx.coroutines.flow.Flow

class DiaryRepository(private val dao: DiaryPageDao) {

    val allPages: Flow<List<DiaryPage>> = dao.getAllPagesFlow()

    suspend fun getPageByNumber(pageNumber: Int): DiaryPage? {
        return dao.getPageByNumber(pageNumber)
    }

    suspend fun insertOrUpdatePage(page: DiaryPage): Long {
        val existing = dao.getPageByNumber(page.pageNumber)
        return if (existing != null) {
            val updated = existing.copy(
                content = page.content,
                lastModified = System.currentTimeMillis()
            )
            dao.updatePage(updated)
            updated.id
        } else {
            dao.insertPage(page)
        }
    }

    suspend fun createNewPage(): Int {
        val currentPages = dao.getAllPages()
        val nextNumber = if (currentPages.isEmpty()) 1 else currentPages.maxOf { it.pageNumber } + 1
        val newPage = DiaryPage(
            pageNumber = nextNumber,
            content = ""
        )
        dao.insertPage(newPage)
        return nextNumber
    }

    suspend fun deletePage(page: DiaryPage) {
        dao.deletePage(page)
        // Reindex subsequent pages to ensure sequential ordering without gaps
        val remainingPages = dao.getAllPages().sortedBy { it.pageNumber }
        remainingPages.forEachIndexed { index, diaryPage ->
            val correctNumber = index + 1
            if (diaryPage.pageNumber != correctNumber) {
                dao.updatePage(diaryPage.copy(pageNumber = correctNumber))
            }
        }
    }

    suspend fun clearAll() {
        dao.deleteAll()
    }
}
