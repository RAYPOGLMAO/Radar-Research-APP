package com.example.researchradar.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.researchradar.data.local.entities.FollowEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FollowDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun follow(f: FollowEntity)

    @Query("DELETE FROM follows WHERE id = :id")
    suspend fun unfollow(id: String)

    @Query("SELECT EXISTS(SELECT 1 FROM follows WHERE id = :id)")
    fun observeFollowing(id: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM follows WHERE id = :id)")
    suspend fun isFollowing(id: String): Boolean

    @Query("SELECT * FROM follows WHERE targetType = :type")
    suspend fun getByType(type: String): List<FollowEntity>
}
