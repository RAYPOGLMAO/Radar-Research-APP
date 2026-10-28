package com.example.researchradar.data.repository

import com.example.researchradar.data.local.dao.PaperDao
import com.example.researchradar.data.local.dao.PaperSourceDao
import com.example.researchradar.data.local.entities.PaperSourceEntity
import com.example.researchradar.data.local.mappers.toDomain
import com.example.researchradar.data.local.mappers.toEntity
import com.example.researchradar.domain.deduplication.IncomingPaper
import com.example.researchradar.domain.deduplication.PaperIdentityResolver
import com.example.researchradar.domain.deduplication.ResolvedPaper
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.model.sanitized
import com.example.researchradar.domain.source.PaperSearch
import com.example.researchradar.domain.source.SearchOutcome
import com.example.researchradar.domain.source.SourceAdapter
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.serialization.json.Json

class ResearchRepository(
    private val paperDao: PaperDao,
    private val paperSourceDao: PaperSourceDao,
    private val adapters: Map<PaperSource, SourceAdapter>,
    private val resolver: PaperIdentityResolver,
    private val json: Json
) : PaperSearch {
    override val availableSources: Set<PaperSource> get() = adapters.keys

    override suspend fun search(
        query: String,
        sources: Set<PaperSource>,
        maxPerSource: Int
    ): SearchOutcome = coroutineScope {
        val active = sources.intersect(adapters.keys)
        val jobs = active.map { src ->
            src to async { runCatching { adapters.getValue(src).search(query, maxPerSource) } }
        }
        val raw = mutableListOf<IncomingPaper>()
        val errors = mutableListOf<String>()
        val hits = mutableSetOf<PaperSource>()
        for ((src, deferred) in jobs) {
            deferred.await()
                .onSuccess { papers ->
                    if (papers.isNotEmpty()) hits += src
                    papers.forEach { raw += IncomingPaper(it, src) }
                }
                .onFailure { errors += "${src.displayName}: ${it.message ?: it::class.simpleName}" }
        }
        val resolved = resolver.resolve(raw)
        resolved.forEach { persist(it) }
        SearchOutcome(
            papers = resolved.map { it.paper.sanitized() },
            merged = resolved,
            errors = errors,
            sourcesHit = hits
        )
    }

    private suspend fun persist(m: ResolvedPaper) {
        // Preserve the original first-seen timestamp: otherwise every sync would
        // rewrite fetchedAt=now for all rediscovered papers and "recent" lists
        // would churn old papers to the top forever.
        // Sanitize first: drops implausible provider dates (e.g. year 2028).
        val entity = m.paper.sanitized().toEntity(json)
        val existing = paperDao.getById(m.canonicalId)
        paperDao.upsert(
            if (existing == null) entity
            else entity.copy(fetchedAt = existing.fetchedAt)
        )
        paperSourceDao.upsertAll(m.refs.map {
            PaperSourceEntity(m.canonicalId, it.source.name, it.externalId, it.url)
        })
    }

    suspend fun getPaper(id: String): Paper? = paperDao.getById(id)?.toDomain(json)
}
