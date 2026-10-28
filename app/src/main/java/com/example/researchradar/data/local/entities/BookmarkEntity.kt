package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "bookmarks")
data class BookmarkEntity(
    @PrimaryKey val paperId: String,
    val savedAt: Long = System.currentTimeMillis()
)
