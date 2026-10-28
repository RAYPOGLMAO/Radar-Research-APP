package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.Index

@Entity(
    tableName = "profile_papers",
    primaryKeys = ["profileId", "paperId"],
    indices = [Index("paperId")]
)
data class ProfilePaperEntity(
    val profileId: Long,
    val paperId: String,
    val relevanceScore: Double,
    val discoveredAt: Long = System.currentTimeMillis(),
    val saved: Boolean = false,
    val dismissed: Boolean = false,
    val followed: Boolean = false
)
