package com.example.researchradar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.ranking.RelevanceBucket
import com.example.researchradar.ui.components.EmptyState
import com.example.researchradar.ui.components.PaperCard
import com.example.researchradar.ui.components.SectionHeader
import com.example.researchradar.ui.viewmodel.DateFilterPresets
import com.example.researchradar.ui.viewmodel.SearchSort
import com.example.researchradar.ui.viewmodel.SearchViewModel
import com.example.researchradar.ui.viewmodel.SuggestedTopics

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(vm: SearchViewModel, onPaperClick: (String) -> Unit) {
    val query by vm.query.collectAsState()
    val selected by vm.selectedSources.collectAsState()
    val results by vm.results.collectAsState()
    val errors by vm.errors.collectAsState()
    val sourcesHit by vm.sourcesHit.collectAsState()
    val loading by vm.loading.collectAsState()
    val searched by vm.searched.collectAsState()
    val sort by vm.sort.collectAsState()
    val minBucket by vm.minBucket.collectAsState()
    val minYear by vm.minYear.collectAsState()
    val resultSources by vm.resultSources.collectAsState()
    val sourcesInResults by vm.sourcesInResults.collectAsState()
    val bookmarkedIds by vm.bookmarkedIds.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { vm.setQuery(it) },
                    label = { Text("Search papers") },
                    placeholder = { Text("e.g. prompt injection") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!searched) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Your topics",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SuggestedTopics.forEach { topic ->
                            SuggestionChip(
                                onClick = { vm.searchTopic(topic) },
                                enabled = !loading,
                                label = { Text(topic) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Sources",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(4.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    vm.availableSources.sortedBy { it.displayName }.forEach { src ->
                        FilterChip(
                            selected = src in selected,
                            onClick = { vm.toggleSource(src) },
                            label = { Text(src.displayName) }
                        )
                    }
                    listOf(PaperSource.IEEE, PaperSource.ACM).forEach { src ->
                        FilterChip(
                            selected = false,
                            enabled = false,
                            onClick = {},
                            label = { Text("${src.displayName} · soon") }
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { vm.search() },
                    enabled = !loading && query.isNotBlank() && selected.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (loading) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 8.dp))
                        Text("Searching ${selected.size} source(s)…")
                    } else {
                        Icon(Icons.Filled.Search, contentDescription = null)
                        Text("  Search", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                if (errors.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Filled.Warning, contentDescription = null)
                                Text("Some providers failed", style = MaterialTheme.typography.titleSmall)
                            }
                            errors.forEach {
                                Text(
                                    "• $it",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
        if (searched) {
            item {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = sort == SearchSort.RELEVANCE,
                            onClick = { vm.setSort(SearchSort.RELEVANCE) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2),
                            label = { Text("Most relevant") }
                        )
                        SegmentedButton(
                            selected = sort == SearchSort.RECENT,
                            onClick = { vm.setSort(SearchSort.RECENT) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2),
                            label = { Text("Most recent") }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Published",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DateFilterPresets.forEach { (label, year) ->
                            FilterChip(
                                selected = minYear == year,
                                onClick = { vm.setMinYear(year) },
                                label = { Text(label) }
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Relevance",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = minBucket == null,
                            onClick = { vm.setMinBucket(null) },
                            label = { Text("All") }
                        )
                        FilterChip(
                            selected = minBucket == RelevanceBucket.MEDIUM,
                            onClick = { vm.setMinBucket(if (minBucket == RelevanceBucket.MEDIUM) null else RelevanceBucket.MEDIUM) },
                            label = { Text("Relevant+") }
                        )
                        FilterChip(
                            selected = minBucket == RelevanceBucket.HIGH,
                            onClick = { vm.setMinBucket(if (minBucket == RelevanceBucket.HIGH) null else RelevanceBucket.HIGH) },
                            label = { Text("Highly relevant") }
                        )
                    }
                    if (sourcesInResults.size > 1) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Platforms in results",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(4.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            sourcesInResults.sortedBy { it.displayName }.forEach { src ->
                                val active = resultSources == null || src in resultSources!!
                                FilterChip(
                                    selected = active,
                                    onClick = { vm.toggleResultSource(src) },
                                    label = { Text(src.displayName) }
                                )
                            }
                        }
                    }
                }
            }
            item {
                SectionHeader(
                    title = if (results.isEmpty()) "No results"
                    else "${results.size} result(s) • ${sourcesHit.size} source(s)"
                )
            }
        }
        if (!searched && !loading) {
            item {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "Search the literature",
                    subtitle = "Pick one of your topics above or type a query. Results are ranked by relevance and deduplicated automatically."
                )
            }
        } else if (searched && results.isEmpty() && !loading) {
            item {
                EmptyState(
                    icon = Icons.Filled.Search,
                    title = "Nothing found",
                    subtitle = "Try different keywords, more sources, or loosen the date and relevance filters."
                )
            }
        } else {
            items(results, key = { it.paper.id }) { scored ->
                PaperCard(
                    scored.paper,
                    relevance = scored.bucket,
                    isBookmarked = scored.paper.id in bookmarkedIds,
                    onBookmarkToggle = { vm.toggleBookmark(scored.paper.id) }
                ) { onPaperClick(scored.paper.id) }
            }
        }
    }
}
