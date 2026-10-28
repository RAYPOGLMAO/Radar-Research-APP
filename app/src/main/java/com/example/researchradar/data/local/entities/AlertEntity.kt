package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "alerts")
data class AlertEntity(
    @PrimaryKey val profileId: Long,
    val enabled: Boolean = true,
    val minRelevance: Int = 1,
    val lastNotifiedAt: Long? = null
)
