package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.researchradar.data.local.entities.AlertEntity

@Dao
interface AlertDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alert: AlertEntity)

    @Update
    suspend fun update(alert: AlertEntity)

    @Query("SELECT * FROM alerts WHERE profileId = :profileId LIMIT 1")
    suspend fun forProfile(profileId: Long): AlertEntity?

    @Query("SELECT * FROM alerts WHERE profileId = :profileId LIMIT 1")
    fun observeForProfile(profileId: Long): kotlinx.coroutines.flow.Flow<AlertEntity?>
}
