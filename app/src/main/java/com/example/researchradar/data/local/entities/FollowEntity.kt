package com.example.researchradar.data.local.entities

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "follows")
data class FollowEntity(
    @PrimaryKey val id: String,
    val targetType: String,
    val targetId: String,
    val followedAt: Long = System.currentTimeMillis()
)
