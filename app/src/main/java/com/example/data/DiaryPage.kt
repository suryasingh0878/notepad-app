package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "diary_pages")
data class DiaryPage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pageNumber: Int, // 1-indexed page number
    val content: String,
    val lastModified: Long = System.currentTimeMillis()
)
