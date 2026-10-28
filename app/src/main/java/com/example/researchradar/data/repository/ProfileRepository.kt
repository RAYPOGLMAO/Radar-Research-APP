package com.example.researchradar.data.repository

import com.example.researchradar.data.local.dao.AlertDao
import com.example.researchradar.data.local.dao.BookmarkDao
import com.example.researchradar.data.local.dao.FollowDao
import com.example.researchradar.data.local.dao.PaperDao
import com.example.researchradar.data.local.dao.ProfileDao
import com.example.researchradar.data.local.dao.ProfilePaperDao
import com.example.researchradar.data.local.dao.QueryDao
import com.example.researchradar.data.local.entities.AlertEntity
import com.example.researchradar.data.local.entities.BookmarkEntity
import com.example.researchradar.data.local.entities.FollowEntity
import com.example.researchradar.data.local.entities.ResearchProfileEntity
import com.example.researchradar.data.local.entities.SearchQueryEntity
import com.example.researchradar.data.local.mappers.toDomain
import com.example.researchradar.domain.model.Paper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

class ProfileRepository(
    private val profileDao: ProfileDao,
    private val queryDao: QueryDao,
    private val profilePaperDao: ProfilePaperDao,
    private val paperDao: PaperDao,
    private val bookmarkDao: BookmarkDao,
    private val followDao: FollowDao,
    private val alertDao: AlertDao,
    private val json: Json
) {
    fun observeProfiles(): Flow<List<ResearchProfileEntity>> = profileDao.observeAll()
    fun observeProfile(id: Long): Flow<ResearchProfileEntity?> = profileDao.observeById(id)
    fun observeQueries(profileId: Long): Flow<List<SearchQueryEntity>> = queryDao.observeForProfile(profileId)
    fun observeFeed(profileId: Long): Flow<List<Paper>> =
        profilePaperDao.observeFeedForProfile(profileId).map { list -> list.map { it.toDomain(json) } }
    fun observeBookmarks(): Flow<List<Paper>> =
        bookmarkDao.observeBookmarkedPapers().map { list -> list.map { it.toDomain(json) } }

    suspend fun createProfile(name: String, description: String?): Long {
        val id = profileDao.insert(ResearchProfileEntity(name = name, description = description))
        alertDao.upsert(AlertEntity(profileId = id))
        return id
    }

    suspend fun deleteProfile(profile: ResearchProfileEntity) = profileDao.delete(profile)

    suspend fun updateProfile(profile: ResearchProfileEntity) = profileDao.update(profile)

    suspend fun addQuery(profileId: Long, query: String): Long =
        queryDao.insert(SearchQueryEntity(profileId = profileId, query = query))

    suspend fun removeQuery(q: SearchQueryEntity) = queryDao.delete(q)

    suspend fun setQueryEnabled(q: SearchQueryEntity, enabled: Boolean) =
        queryDao.update(q.copy(enabled = enabled))

    fun observeAlert(profileId: Long): Flow<AlertEntity?> = alertDao.observeForProfile(profileId)

    suspend fun updateAlert(alert: AlertEntity) = alertDao.update(alert)

    suspend fun isBookmarked(paperId: String): Boolean = bookmarkDao.isBookmarked(paperId)

    fun observeIsBookmarked(paperId: String): Flow<Boolean> = bookmarkDao.observeIsBookmarked(paperId)

    suspend fun unbookmark(paperId: String) = bookmarkDao.remove(paperId)

    fun observeFollowing(id: String): Flow<Boolean> = followDao.observeFollowing(id)

    suspend fun toggleFollowPaper(paperId: String) {
        if (followDao.isFollowing("paper:$paperId")) unfollowPaper(paperId)
        else followPaper(paperId)
    }

    /** Seeds a starter profile on first launch so the app is useful immediately. */
    suspend fun seedIfEmpty() {
        if (profileDao.count() > 0) return
        val id = createProfile(
            "LLM Security",
            "AI security, jailbreaks, prompt injection & agent safety"
        )
        listOf(
            "LLM jailbreak",
            "prompt injection",
            "agentic AI security",
            "tool poisoning",
            "LLM guardrails"
        ).forEach { addQuery(id, it) }
    }

    suspend fun setSaved(profileId: Long, paperId: String, saved: Boolean) =
        profilePaperDao.setSaved(profileId, paperId, saved)

    suspend fun setDismissed(profileId: Long, paperId: String, dismissed: Boolean) =
        profilePaperDao.setDismissed(profileId, paperId, dismissed)

    suspend fun toggleBookmark(paperId: String) {
        if (bookmarkDao.isBookmarked(paperId)) bookmarkDao.remove(paperId)
        else bookmarkDao.bookmark(BookmarkEntity(paperId))
    }

    suspend fun followPaper(paperId: String) =
        followDao.follow(FollowEntity(id = "paper:$paperId", targetType = "paper", targetId = paperId))

    suspend fun unfollowPaper(paperId: String) = followDao.unfollow("paper:$paperId")
}
