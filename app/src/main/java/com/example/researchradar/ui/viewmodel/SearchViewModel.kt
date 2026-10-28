package com.example.researchradar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.researchradar.di.AppContainer
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.ranking.RelevanceBucket
import com.example.researchradar.domain.ranking.RelevanceScorer
import com.example.researchradar.domain.ranking.ScoredPaper
import com.example.researchradar.domain.ranking.toOrdinal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchSort { RELEVANCE, RECENT }

val SuggestedTopics = listOf(
    "LLM jailbreak",
    "AI red teaming",
    "prompt injection",
    "agent security",
    "tool poisoning",
    "jailbreak defense",
    "adversarial prompting",
    "LLM guardrails"
)

val DateFilterPresets: List<Pair<String, Int?>> = listOf(
    "Any time" to null,
    "2023+" to 2023,
    "2024+" to 2024,
    "2025+" to 2025
)

/**
 * Activity-scoped (see [Factory]): query, results, sources, sort and filters
 * survive tab switches, paper-detail visits and rotation.
 */
class SearchViewModel(private val container: AppContainer) : ViewModel() {
    private val scorer = RelevanceScorer()

    val availableSources: Set<PaperSource> =
        container.researchRepository.availableSources

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query
    private val _selected = MutableStateFlow(availableSources)
    val selectedSources: StateFlow<Set<PaperSource>> = _selected
    private val _scored = MutableStateFlow<List<ScoredPaper>>(emptyList())
    private val _errors = MutableStateFlow<List<String>>(emptyList())
    val errors: StateFlow<List<String>> = _errors
    private val _sourcesHit = MutableStateFlow<Set<PaperSource>>(emptySet())
    val sourcesHit: StateFlow<Set<PaperSource>> = _sourcesHit
    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading
    private val _searched = MutableStateFlow(false)
    val searched: StateFlow<Boolean> = _searched

    private val _sort = MutableStateFlow(SearchSort.RELEVANCE)
    val sort: StateFlow<SearchSort> = _sort
    private val _minBucket = MutableStateFlow<RelevanceBucket?>(null)
    val minBucket: StateFlow<RelevanceBucket?> = _minBucket
    private val _minYear = MutableStateFlow<Int?>(null)
    val minYear: StateFlow<Int?> = _minYear

    /** Null = all sources; set of sources to keep, when result-filtered. */
    private val _resultSources = MutableStateFlow<Set<PaperSource>?>(null)
    val resultSources: StateFlow<Set<PaperSource>?> = _resultSources

    /** Sources actually present in the current results (for the filter row). */
    val sourcesInResults: StateFlow<Set<PaperSource>> = _scored
        .map { list -> list.map { it.paper.source }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    val bookmarkedIds: StateFlow<Set<String>> =
        container.profileRepository.observeBookmarks()
            .map { list -> list.map(Paper::id).toSet() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptySet())

    /** Ranked, sorted and filtered results ready for display. */
    val results: StateFlow<List<ScoredPaper>> =
        combine(_scored, _sort, _minBucket, _minYear, _resultSources) { scored, sort, min, minYear, keepSources ->
            var list = scored
            if (min != null) list = list.filter { it.bucket.toOrdinal() >= min.toOrdinal() }
            if (minYear != null) list = list.filter { (it.paper.publicationDate?.year ?: 0) >= minYear }
            if (keepSources != null) list = list.filter { it.paper.source in keepSources }
            when (sort) {
                SearchSort.RELEVANCE -> list.sortedByDescending { it.score }
                // Papers without dates sink to the bottom.
                SearchSort.RECENT -> list.sortedWith(
                    compareByDescending<ScoredPaper> { it.paper.publicationDate != null }
                        .thenByDescending { it.paper.publicationDate }
                        .thenByDescending { it.score }
                )
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun setQuery(q: String) { _query.value = q }

    fun setSort(sort: SearchSort) { _sort.value = sort }

    fun setMinBucket(bucket: RelevanceBucket?) { _minBucket.value = bucket }

    fun setMinYear(year: Int?) { _minYear.value = year }

    fun toggleResultSource(source: PaperSource) {
        val current = _resultSources.value
        _resultSources.value = when {
            current == null -> setOf(source)
            source in current -> (current - source).takeIf { it.isNotEmpty() }
            else -> current + source
        }
    }

    fun toggleSource(source: PaperSource) {
        _selected.value = _selected.value.toMutableSet().apply {
            if (!add(source)) remove(source)
        }
    }

    fun toggleBookmark(paperId: String) {
        viewModelScope.launch { container.profileRepository.toggleBookmark(paperId) }
    }

    /** One-tap topic search (also used by the suggestion chips). */
    fun searchTopic(topic: String) {
        _query.value = topic
        search()
    }

    fun search() {
        val q = _query.value.trim()
        if (q.isEmpty() || _selected.value.isEmpty()) return
        viewModelScope.launch {
            _loading.value = true
            runCatching { container.researchRepository.search(q, sources = _selected.value) }
                .onSuccess { outcome ->
                    _scored.value = outcome.papers.map { scorer.score(it, listOf(q)) }
                    _errors.value = outcome.errors
                    _sourcesHit.value = outcome.sourcesHit
                    _resultSources.value = null
                    _searched.value = true
                }
                .onFailure { _errors.value = listOf(it.message ?: "Search failed") }
            _loading.value = false
        }
    }

    class Factory(private val container: AppContainer) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T =
            SearchViewModel(container) as T
    }
}
