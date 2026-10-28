package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.researchradar.data.local.entities.PaperEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface PaperDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(paper: PaperEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(papers: List<PaperEntity>)

    @Query("SELECT * FROM papers WHERE id = :id")
    suspend fun getById(id: String): PaperEntity?

    @Query("SELECT * FROM papers WHERE id = :id")
    fun observeById(id: String): Flow<PaperEntity?>

    @Query("SELECT * FROM papers ORDER BY fetchedAt DESC LIMIT :limit")
    fun observeRecent(limit: Int): Flow<List<PaperEntity>>

    @Query("SELECT * FROM papers WHERE id IN (:ids)")
    suspend fun getByIds(ids: List<String>): List<PaperEntity>

    @Query("SELECT * FROM papers WHERE doi = :doi LIMIT 1")
    suspend fun findByDoi(doi: String): PaperEntity?

    @Query("SELECT * FROM papers WHERE arxivId = :arxivId LIMIT 1")
    suspend fun findByArxivId(arxivId: String): PaperEntity?

    @Query("SELECT * FROM papers WHERE titleHash = :hash LIMIT 1")
    suspend fun findByTitleHash(hash: String): PaperEntity?

    @Query("SELECT COUNT(*) FROM papers")
    suspend fun count(): Int
}
