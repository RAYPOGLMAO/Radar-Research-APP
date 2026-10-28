package com.example.researchradar.testutil

import com.example.researchradar.data.local.dao.AlertDao
import com.example.researchradar.data.local.dao.ProfileDao
import com.example.researchradar.data.local.dao.ProfilePaperDao
import com.example.researchradar.data.local.dao.QueryDao
import com.example.researchradar.data.local.entities.AlertEntity
import com.example.researchradar.data.local.entities.PaperEntity
import com.example.researchradar.data.local.entities.ProfilePaperEntity
import com.example.researchradar.data.local.entities.ResearchProfileEntity
import com.example.researchradar.data.local.entities.SearchQueryEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

class FakeProfileDao : ProfileDao {
    val profiles = mutableMapOf<Long, ResearchProfileEntity>()
    private var nextId = 1L
    override suspend fun insert(profile: ResearchProfileEntity): Long {
        val id = nextId++
        profiles[id] = profile.copy(id = id)
        return id
    }
    override suspend fun update(profile: ResearchProfileEntity) { profiles[profile.id] = profile }
    override suspend fun delete(profile: ResearchProfileEntity) { profiles.remove(profile.id) }
    override fun observeAll(): Flow<List<ResearchProfileEntity>> = flowOf(profiles.values.toList())
    override fun observeById(id: Long): Flow<ResearchProfileEntity?> = flowOf(profiles[id])
    override suspend fun getById(id: Long): ResearchProfileEntity? = profiles[id]
    override suspend fun getEnabled(): List<ResearchProfileEntity> = profiles.values.filter { it.enabled }
    override suspend fun count(): Int = profiles.size
}

class FakeQueryDao : QueryDao {
    val queries = mutableListOf<SearchQueryEntity>()
    private var nextId = 1L
    override suspend fun insert(q: SearchQueryEntity): Long {
        val id = nextId++
        queries += q.copy(id = id)
        return id
    }
    override suspend fun update(q: SearchQueryEntity) {
        queries.replaceAll { if (it.id == q.id) q else it }
    }
    override suspend fun delete(q: SearchQueryEntity) { queries.removeIf { it.id == q.id } }
    override fun observeForProfile(profileId: Long): Flow<List<SearchQueryEntity>> =
        flowOf(queries.filter { it.profileId == profileId })
    override suspend fun getEnabledForProfile(profileId: Long): List<SearchQueryEntity> =
        queries.filter { it.profileId == profileId && it.enabled }
}

class FakeProfilePaperDao : ProfilePaperDao {
    val rows = mutableMapOf<Pair<Long, String>, ProfilePaperEntity>()
    override suspend fun insertIgnore(items: List<ProfilePaperEntity>) {
        items.forEach { rows.putIfAbsent(it.profileId to it.paperId, it) }
    }
    override suspend fun upsertAll(items: List<ProfilePaperEntity>) {
        items.forEach { rows[it.profileId to it.paperId] = it }
    }
    override suspend fun paperIdsForProfile(profileId: Long): List<String> =
        rows.keys.filter { it.first == profileId }.map { it.second }
    override fun observePapersForProfile(profileId: Long, limit: Int): Flow<List<PaperEntity>> = flowOf(emptyList())
    override fun observeFeedForProfile(profileId: Long): Flow<List<PaperEntity>> = flowOf(emptyList())
    override suspend fun updateScore(pid: Long, paperId: String, score: Double) {
        rows[pid to paperId]?.let { rows[pid to paperId] = it.copy(relevanceScore = score) }
    }
    override suspend fun setSaved(profileId: Long, paperId: String, saved: Boolean) {
        rows[profileId to paperId]?.let { rows[profileId to paperId] = it.copy(saved = saved) }
    }
    override suspend fun setDismissed(profileId: Long, paperId: String, dismissed: Boolean) {
        rows[profileId to paperId]?.let { rows[profileId to paperId] = it.copy(dismissed = dismissed) }
    }
    override suspend fun setFollowed(profileId: Long, paperId: String, followed: Boolean) {
        rows[profileId to paperId]?.let { rows[profileId to paperId] = it.copy(followed = followed) }
    }
    override fun observeCountForProfile(profileId: Long): Flow<Int> =
        flowOf(rows.keys.count { it.first == profileId })
}

class FakeAlertDao : AlertDao {
    val alerts = mutableMapOf<Long, AlertEntity>()
    override suspend fun upsert(alert: AlertEntity) { alerts[alert.profileId] = alert }
    override suspend fun update(alert: AlertEntity) { alerts[alert.profileId] = alert }
    override suspend fun forProfile(profileId: Long): AlertEntity? = alerts[profileId]
    override fun observeForProfile(profileId: Long): Flow<AlertEntity?> = flowOf(alerts[profileId])
}
