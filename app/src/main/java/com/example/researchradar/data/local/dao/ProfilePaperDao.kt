package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.researchradar.data.local.entities.PaperEntity
import com.example.researchradar.data.local.entities.ProfilePaperEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfilePaperDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(items: List<ProfilePaperEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ProfilePaperEntity>)

    @Query("SELECT paperId FROM profile_papers WHERE profileId = :profileId")
    suspend fun paperIdsForProfile(profileId: Long): List<String>

    @Query("""
        SELECT p.* FROM papers p
        INNER JOIN profile_papers pp ON pp.paperId = p.id
        WHERE pp.profileId = :profileId
        ORDER BY pp.relevanceScore DESC, p.fetchedAt DESC
        LIMIT :limit
    """)
    fun observePapersForProfile(profileId: Long, limit: Int): Flow<List<PaperEntity>>

    @Query("""
        SELECT p.* FROM papers p
        INNER JOIN profile_papers pp ON pp.paperId = p.id
        WHERE pp.profileId = :profileId AND pp.dismissed = 0
        ORDER BY pp.relevanceScore DESC, p.fetchedAt DESC
    """)
    fun observeFeedForProfile(profileId: Long): Flow<List<PaperEntity>>

    @Query("UPDATE profile_papers SET relevanceScore = :score WHERE profileId = :pid AND paperId = :paperId")
    suspend fun updateScore(pid: Long, paperId: String, score: Double)

    @Query("UPDATE profile_papers SET saved = :saved WHERE profileId = :profileId AND paperId = :paperId")
    suspend fun setSaved(profileId: Long, paperId: String, saved: Boolean)

    @Query("UPDATE profile_papers SET dismissed = :dismissed WHERE profileId = :profileId AND paperId = :paperId")
    suspend fun setDismissed(profileId: Long, paperId: String, dismissed: Boolean)

    @Query("UPDATE profile_papers SET followed = :followed WHERE profileId = :profileId AND paperId = :paperId")
    suspend fun setFollowed(profileId: Long, paperId: String, followed: Boolean)

    @Query("SELECT COUNT(*) FROM profile_papers WHERE profileId = :profileId AND dismissed = 0")
    fun observeCountForProfile(profileId: Long): Flow<Int>
}
