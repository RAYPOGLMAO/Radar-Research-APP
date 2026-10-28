package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "research_profiles")
data class ResearchProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String? = null,
    val enabled: Boolean = true,
    val sourcesCsv: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
