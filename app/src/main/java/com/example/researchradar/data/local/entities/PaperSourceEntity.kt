package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "paper_sources",
    primaryKeys = ["paperId", "source"],
    indices = [Index(value = ["paperId"]), Index(value = ["source", "externalId"])]
)
data class PaperSourceEntity(
    val paperId: String,
    val source: String,
    val externalId: String,
    val url: String
)
