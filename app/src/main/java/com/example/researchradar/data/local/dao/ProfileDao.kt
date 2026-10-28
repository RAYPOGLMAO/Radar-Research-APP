package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.researchradar.data.local.entities.ResearchProfileEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
    @Insert suspend fun insert(profile: ResearchProfileEntity): Long
    @Update suspend fun update(profile: ResearchProfileEntity)
    @Delete suspend fun delete(profile: ResearchProfileEntity)
    @Query("SELECT * FROM research_profiles ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ResearchProfileEntity>>
    @Query("SELECT * FROM research_profiles WHERE id = :id")
    fun observeById(id: Long): Flow<ResearchProfileEntity?>
    @Query("SELECT * FROM research_profiles WHERE id = :id")
    suspend fun getById(id: Long): ResearchProfileEntity?
    @Query("SELECT * FROM research_profiles WHERE enabled = 1")
    suspend fun getEnabled(): List<ResearchProfileEntity>
    @Query("SELECT COUNT(*) FROM research_profiles")
    suspend fun count(): Int
}
