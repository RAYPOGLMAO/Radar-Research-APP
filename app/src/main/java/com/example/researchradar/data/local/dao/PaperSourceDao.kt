package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.researchradar.data.local.entities.PaperSourceEntity

@Dao
interface PaperSourceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(sources: List<PaperSourceEntity>)

    @Query("SELECT * FROM paper_sources WHERE paperId = :paperId")
    suspend fun forPaper(paperId: String): List<PaperSourceEntity>

    @Query("SELECT * FROM paper_sources WHERE source = :source AND externalId = :externalId LIMIT 1")
    suspend fun findBySourceAndExternalId(source: String, externalId: String): PaperSourceEntity?
}
