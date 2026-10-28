package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "papers",
    indices = [Index(value = ["doi"]), Index(value = ["arxivId"]), Index(value = ["titleHash"])]
)
data class PaperEntity(
    @PrimaryKey val id: String,
    val doi: String?,
    val arxivId: String?,
    val title: String,
    val titleHash: String?,
    val abstractText: String?,
    val authorsJson: String,
    val publicationDate: String?,
    val venue: String?,
    val publisher: String?,
    val source: String?,
    val sourceUrl: String?,
    val pdfUrl: String?,
    val openAccessUrl: String?,
    val citationCount: Int?,
    val categoriesJson: String,
    val keywordsJson: String,
    val fetchedAt: Long
)
