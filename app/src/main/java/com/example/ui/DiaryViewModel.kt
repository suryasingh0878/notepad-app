package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.DiaryPage
import com.example.data.DiaryRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class DiaryViewModel(private val repository: DiaryRepository) : ViewModel() {

    private val _allPages = MutableStateFlow<List<DiaryPage>>(emptyList())
    val allPages: StateFlow<List<DiaryPage>> = _allPages.asStateFlow()

    private val _currentPageNumber = MutableStateFlow(1)
    val currentPageNumber: StateFlow<Int> = _currentPageNumber.asStateFlow()

    private val _currentContent = MutableStateFlow("")
    val currentContent: StateFlow<String> = _currentContent.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private var saveJob: Job? = null

    init {
        // Collect pages from DAO reactively
        viewModelScope.launch {
            repository.allPages.collectLatest { pages ->
                _allPages.value = pages
                
                // If there are absolutely no pages, initialize page 1
                if (pages.isEmpty()) {
                    repository.createNewPage()
                } else {
                    // Update current text if the current page was updated from repository (and we're not typing)
                    val activePage = pages.find { it.pageNumber == _currentPageNumber.value }
                    if (activePage != null && saveJob == null) {
                        _currentContent.value = activePage.content
                    }
                }
            }
        }
    }

    fun updateContent(newContent: String) {
        _currentContent.value = newContent
        
        // Debounce database write to prevent excessive I/O while typing
        saveJob?.cancel()
        _isSaving.value = true
        saveJob = viewModelScope.launch {
            delay(500) // 500ms debounce
            saveCurrentPageToDatabase(newContent)
            _isSaving.value = false
        }
    }

    private suspend fun saveCurrentPageToDatabase(content: String) {
        val pageNum = _currentPageNumber.value
        val existingPage = _allPages.value.find { it.pageNumber == pageNum }
        val diaryPage = DiaryPage(
            id = existingPage?.id ?: 0,
            pageNumber = pageNum,
            content = content
        )
        repository.insertOrUpdatePage(diaryPage)
    }

    fun forceImmediateSave() {
        // Immediately commit any pending changes
        val currentJob = saveJob
        if (currentJob != null && currentJob.isActive) {
            currentJob.cancel()
            viewModelScope.launch {
                saveCurrentPageToDatabase(_currentContent.value)
                _isSaving.value = false
            }
            saveJob = null
        }
    }

    fun goToPage(pageNo: Int) {
        if (pageNo == _currentPageNumber.value) return
        val totalPages = getTotalPages()
        if (pageNo < 1 || pageNo > totalPages) return

        viewModelScope.launch {
            // First force-save current page
            saveCurrentPageToDatabase(_currentContent.value)
            saveJob?.cancel()
            saveJob = null
            
            // Set new page and its content
            _currentPageNumber.value = pageNo
            val pages = _allPages.value
            val targetPage = pages.find { it.pageNumber == pageNo }
            _currentContent.value = targetPage?.content ?: ""
        }
    }

    fun goToNextPage() {
        val total = getTotalPages()
        if (_currentPageNumber.value < total) {
            goToPage(_currentPageNumber.value + 1)
        }
    }

    fun goToPreviousPage() {
        if (_currentPageNumber.value > 1) {
            goToPage(_currentPageNumber.value - 1)
        }
    }

    fun addNewPage() {
        viewModelScope.launch {
            // 1. Force save the current page text first
            saveCurrentPageToDatabase(_currentContent.value)
            saveJob?.cancel()
            saveJob = null

            // 2. Create the new page at the end of the stack
            val newPageNum = repository.createNewPage()
            
            // 3. Switch to the newly created page
            _currentPageNumber.value = newPageNum
            _currentContent.value = ""
        }
    }

    fun deleteCurrentPage() {
        val pages = _allPages.value
        if (pages.size <= 1) return // Disallow empty diary (at least 1 page must exist)

        viewModelScope.launch {
            saveJob?.cancel()
            saveJob = null
            
            val pageNumToDelete = _currentPageNumber.value
            val pageToDelete = pages.find { it.pageNumber == pageNumToDelete }
            
            if (pageToDelete != null) {
                repository.deletePage(pageToDelete)
                
                // Settle on the closest valid page index
                val newPageNum = if (pageNumToDelete > 1) {
                    pageNumToDelete - 1
                } else {
                    1
                }
                
                _currentPageNumber.value = newPageNum
                // Let the next collection cycle set the text correctly, or set it directly
                delay(50) // Small delay for reindexing sorting to settle in flow
                val updatedPages = _allPages.value
                val activePage = updatedPages.find { it.pageNumber == newPageNum }
                _currentContent.value = activePage?.content ?: ""
            }
        }
    }

    fun getTotalPages(): Int {
        val size = _allPages.value.size
        return if (size == 0) 1 else size
    }
}

class DiaryViewModelFactory(private val repository: DiaryRepository) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(DiaryViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return DiaryViewModel(repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
