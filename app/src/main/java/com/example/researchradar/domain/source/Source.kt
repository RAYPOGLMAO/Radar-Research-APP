package com.example.researchradar.domain.source

import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.deduplication.ResolvedPaper

data class SearchOutcome(
    val papers: List<Paper>,
    val merged: List<ResolvedPaper> = emptyList(),
    val errors: List<String> = emptyList(),
    val sourcesHit: Set<PaperSource> = emptySet()
)

interface PaperSearch {
    val availableSources: Set<PaperSource>
    suspend fun search(
        query: String,
        sources: Set<PaperSource> = availableSources,
        maxPerSource: Int = 30
    ): SearchOutcome
}

interface SourceAdapter {
    val source: PaperSource
    suspend fun search(query: String, maxResults: Int = 30): List<Paper>
}
