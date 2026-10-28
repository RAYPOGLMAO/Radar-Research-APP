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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.researchradar.di.AppContainer
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.sync.ProfileSyncResult
import com.example.researchradar.ui.components.EmptyState
import com.example.researchradar.ui.components.PaperCard
import com.example.researchradar.ui.components.SectionHeader
import kotlinx.coroutines.launch

private val ThresholdLabels = listOf("Low", "Medium", "High")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfileDetailScreen(
    container: AppContainer,
    profileId: Long,
    onPaperClick: (String) -> Unit,
    onDeleted: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val profile by container.profileRepository.observeProfile(profileId).collectAsState(initial = null)
    val queries by container.profileRepository.observeQueries(profileId).collectAsState(initial = emptyList())
    val feed by container.profileRepository.observeFeed(profileId).collectAsState(initial = emptyList())
    val alert by container.profileRepository.observeAlert(profileId).collectAsState(initial = null)
    var queryText by remember { mutableStateOf("") }
    var syncing by remember { mutableStateOf(false) }
    var lastSync by remember { mutableStateOf<ProfileSyncResult?>(null) }
    var recentFirst by remember { mutableStateOf(false) }
    val visibleFeed = remember(feed, recentFirst) {
        if (!recentFirst) feed
        else feed.sortedWith(
            compareByDescending<com.example.researchradar.domain.model.Paper> { it.publicationDate != null }
                .thenByDescending { it.publicationDate }
        )
    }

    val queryStrings = queries.filter { it.enabled }.map { it.query }
    val activeSources: Set<PaperSource> = remember(profile?.sourcesCsv) {
        profile?.sourcesCsv
            ?.split(",")?.mapNotNull { it.trim().takeIf(String::isNotEmpty) }
            ?.mapNotNull { runCatching { PaperSource.valueOf(it) }.getOrNull() }
            ?.toSet()
            ?: container.researchRepository.availableSources
    }

    fun toggleSource(src: PaperSource) {
        val current = profile ?: return
        val all = container.researchRepository.availableSources
        val next = activeSources.toMutableSet().apply {
            if (!add(src)) remove(src)
        }
        val csv = if (next == all || next.isEmpty()) null else next.joinToString(",") { it.name }
        scope.launch { container.profileRepository.updateProfile(current.copy(sourcesCsv = csv)) }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(profile?.name ?: "Profile", style = MaterialTheme.typography.titleLarge)
                profile?.description?.takeIf { it.isNotBlank() }?.let {
                    Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = {
                        scope.launch {
                            syncing = true
                            lastSync = runCatching { container.syncManager.syncProfile(profileId) }.getOrNull()
                            // Jump to newest-first so fresh papers are visible immediately.
                            if ((lastSync?.newPapers ?: 0) > 0) recentFirst = true
                            syncing = false
                        }
                    },
                    enabled = !syncing && queryStrings.isNotEmpty(),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (syncing) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.padding(end = 8.dp))
                        Text("Syncing…")
                    } else {
                        Icon(Icons.Filled.Refresh, contentDescription = null)
                        Text("  Sync profile", modifier = Modifier.padding(start = 4.dp))
                    }
                }
                if (queryStrings.isEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Add at least one query below to enable sync.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                lastSync?.let { r ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (r.newPapers > 0) "${r.newPapers} new paper(s) found"
                        else if (r.errors.isEmpty()) "Up to date — no new papers"
                        else "No new papers — ${r.errors.size} provider error(s):",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    r.errors.take(4).forEach {
                        Text(
                            "• $it",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Search queries", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = queryText,
                            onValueChange = { queryText = it },
                            label = { Text("New query") },
                            placeholder = { Text("e.g. jailbreak defense") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                if (queryText.isNotBlank()) {
                                    scope.launch {
                                        container.profileRepository.addQuery(profileId, queryText.trim())
                                        queryText = ""
                                    }
                                }
                            }
                        ) { Icon(Icons.Filled.Add, contentDescription = "Add query") }
                    }
                    queries.forEach { q ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                q.query,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = q.enabled,
                                onCheckedChange = {
                                    scope.launch { container.profileRepository.setQueryEnabled(q, it) }
                                }
                            )
                            IconButton(onClick = { scope.launch { container.profileRepository.removeQuery(q) } }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Remove query")
                            }
                        }
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Sources", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        container.researchRepository.availableSources.sortedBy { it.displayName }.forEach { src ->
                            FilterChip(
                                selected = src in activeSources,
                                onClick = { toggleSource(src) },
                                label = { Text(src.displayName) }
                            )
                        }
                    }
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                val a = alert
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Notifications, contentDescription = null)
                        Text("  Alerts", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.weight(1f))
                        Switch(
                            checked = a?.enabled == true,
                            onCheckedChange = { checked ->
                                a?.let { scope.launch { container.profileRepository.updateAlert(it.copy(enabled = checked)) } }
                            }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Notify me for new papers rated at least:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(4.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThresholdLabels.forEachIndexed { index, label ->
                            FilterChip(
                                selected = (a?.minRelevance ?: 1) == index,
                                enabled = a?.enabled == true,
                                onClick = {
                                    a?.let { scope.launch { container.profileRepository.updateAlert(it.copy(minRelevance = index)) } }
                                },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        }
        item {
            SectionHeader(
                title = "Feed (${feed.size})",
                action = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !recentFirst,
                            onClick = { recentFirst = false },
                            label = { Text("Top match") }
                        )
                        FilterChip(
                            selected = recentFirst,
                            onClick = { recentFirst = true },
                            label = { Text("Most recent") }
                        )
                    }
                }
            )
        }
        if (visibleFeed.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Science,
                    title = "Feed is empty",
                    subtitle = "Sync this profile to discover papers matching its queries."
                )
            }
        } else {
            items(visibleFeed, key = { it.id }) { paper ->
                val bucket = remember(paper.id, queryStrings) {
                    if (queryStrings.isEmpty()) null
                    else container.scorer.score(paper, queryStrings).bucket
                }
                PaperCard(paper, relevance = bucket) { onPaperClick(paper.id) }
            }
        }
        item {
            OutlinedButton(
                onClick = {
                    profile?.let { p ->
                        scope.launch {
                            container.profileRepository.deleteProfile(p)
                            onDeleted()
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
            ) { Text("Delete profile") }
        }
    }
}
