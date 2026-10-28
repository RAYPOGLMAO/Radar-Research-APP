package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.researchradar.data.local.entities.SearchQueryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QueryDao {
    @Insert suspend fun insert(q: SearchQueryEntity): Long
    @Update suspend fun update(q: SearchQueryEntity)
    @Delete suspend fun delete(q: SearchQueryEntity)
    @Query("SELECT * FROM search_queries WHERE profileId = :profileId ORDER BY id ASC")
    fun observeForProfile(profileId: Long): Flow<List<SearchQueryEntity>>
    @Query("SELECT * FROM search_queries WHERE profileId = :profileId AND enabled = 1")
    suspend fun getEnabledForProfile(profileId: Long): List<SearchQueryEntity>
}
