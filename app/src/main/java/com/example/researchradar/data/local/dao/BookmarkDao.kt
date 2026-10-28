package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.researchradar.data.local.entities.BookmarkEntity
import com.example.researchradar.data.local.entities.PaperEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface BookmarkDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun bookmark(b: BookmarkEntity)

    @Query("DELETE FROM bookmarks WHERE paperId = :paperId")
    suspend fun remove(paperId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE paperId = :paperId)")
    fun observeIsBookmarked(paperId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM bookmarks WHERE paperId = :paperId)")
    suspend fun isBookmarked(paperId: String): Boolean

    @Query("""
        SELECT p.* FROM papers p
        INNER JOIN bookmarks b ON b.paperId = p.id
        ORDER BY b.savedAt DESC
    """)
    fun observeBookmarkedPapers(): Flow<List<PaperEntity>>
}
