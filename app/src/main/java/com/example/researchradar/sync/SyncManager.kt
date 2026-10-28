package com.example.researchradar.sync

import com.example.researchradar.data.local.dao.AlertDao
import com.example.researchradar.data.local.dao.ProfileDao
import com.example.researchradar.data.local.dao.ProfilePaperDao
import com.example.researchradar.data.local.dao.QueryDao
import com.example.researchradar.data.local.entities.ProfilePaperEntity
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.ranking.RelevanceBucket
import com.example.researchradar.domain.ranking.RelevanceScorer
import com.example.researchradar.domain.ranking.toOrdinal
import com.example.researchradar.domain.source.PaperSearch
import com.example.researchradar.notifications.Notifier
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

data class ProfileSyncResult(
    val profileId: Long,
    val profileName: String,
    val newPapers: Int,
    val newHighRelevance: Int,
    val topNewTitle: String?,
    val errors: List<String> = emptyList()
)

data class SyncResult(val profiles: List<ProfileSyncResult>)

class SyncManager(
    private val profileDao: ProfileDao,
    private val queryDao: QueryDao,
    private val profilePaperDao: ProfilePaperDao,
    private val alertDao: AlertDao,
    private val repository: PaperSearch,
    private val scorer: RelevanceScorer,
    private val notifier: Notifier
) {
    private val syncMutex = Mutex()

    suspend fun syncAll(): SyncResult = syncMutex.withLock {
        SyncResult(profileDao.getEnabled().map { syncProfileInternal(it.id) })
    }

    suspend fun syncProfile(profileId: Long): ProfileSyncResult =
        syncMutex.withLock { syncProfileInternal(profileId) }

    private suspend fun syncProfileInternal(profileId: Long): ProfileSyncResult {
        val profile = profileDao.getById(profileId)
        val queries = queryDao.getEnabledForProfile(profileId)
        val queryStrings = queries.map { it.query }
        val errors = mutableListOf<String>()
        val sourceFilter: Set<PaperSource>? = profile?.sourcesCsv
            ?.split(",")?.mapNotNull { it.trim().takeIf(String::isNotEmpty) }
            ?.mapNotNull { runCatching { PaperSource.valueOf(it) }.getOrNull() }
            ?.toSet()?.takeIf { it.isNotEmpty() }
        val known = profilePaperDao.paperIdsForProfile(profileId).toHashSet()
        val discovered = LinkedHashMap<String, Scored>()
        for (q in queries) {
            val outcome = try {
                repository.search(q.query, sources = sourceFilter ?: repository.availableSources)
            } catch (e: Exception) {
                errors += "Query '${q.query}': ${e.message ?: "failed"}"
                continue
            }
            outcome.errors.forEach { errors += "Query '${q.query}' -> $it" }
            for (paper in outcome.papers) {
                if (paper.id in discovered) continue
                val s = scorer.score(paper, queryStrings)
                discovered[paper.id] = Scored(paper, s.score, s.bucket)
            }
        }
        val newThisRun = mutableListOf<Scored>()
        for ((id, scored) in discovered) {
            profilePaperDao.insertIgnore(
                listOf(
                    ProfilePaperEntity(
                        profileId = profileId, paperId = id, relevanceScore = scored.score
                    )
                )
            )
            profilePaperDao.updateScore(profileId, id, scored.score)
            if (id !in known) newThisRun += scored
        }
        val alert = alertDao.forProfile(profileId)
        if (alert != null && alert.enabled && newThisRun.isNotEmpty() && profile != null) {
            val minBucket = bucketFromOrdinal(alert.minRelevance)
            val candidates = newThisRun.filter { it.bucket.toOrdinal() >= minBucket.toOrdinal() }
            if (candidates.isNotEmpty()) {
                val posted = notifier.notifyNewPapers(profile, candidates.size, candidates.first().paper.title)
                if (posted) {
                    alertDao.update(alert.copy(lastNotifiedAt = System.currentTimeMillis()))
                } else {
                    errors += "Notification not posted (permission denied?)"
                }
            }
        }
        return ProfileSyncResult(
            profileId = profileId,
            profileName = profile?.name ?: "Profile $profileId",
            newPapers = newThisRun.size,
            newHighRelevance = newThisRun.count { it.bucket == RelevanceBucket.HIGH },
            topNewTitle = newThisRun.firstOrNull()?.paper?.title,
            errors = errors
        )
    }

    private fun bucketFromOrdinal(ord: Int) = when (ord) {
        0 -> RelevanceBucket.LOW
        2 -> RelevanceBucket.HIGH
        else -> RelevanceBucket.MEDIUM
    }

    private data class Scored(val paper: Paper, val score: Double, val bucket: RelevanceBucket)
}
