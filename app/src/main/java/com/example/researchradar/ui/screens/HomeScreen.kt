package com.example.researchradar.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.researchradar.ui.components.EmptyState
import com.example.researchradar.ui.components.PaperCard
import com.example.researchradar.ui.components.SectionHeader
import com.example.researchradar.ui.viewmodel.HomeViewModel

@Composable
fun HomeScreen(
    vm: HomeViewModel,
    onPaperClick: (String) -> Unit,
    onOpenProfiles: () -> Unit,
    onOpenSearch: () -> Unit
) {
    val papers by vm.papers.collectAsState()
    val syncing by vm.syncing.collectAsState()
    val lastResult by vm.lastResult.collectAsState()
    val error by vm.error.collectAsState()
    val profileCount by vm.profileCount.collectAsState()
    val bookmarkCount by vm.bookmarkCount.collectAsState()
    val lastSynced by vm.lastSynced.collectAsState()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        "Stay ahead of the literature",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Sync your research profiles to pull fresh papers from arXiv, OpenAlex, Semantic Scholar and more.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.sync() }, enabled = !syncing) {
                        if (syncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.padding(end = 8.dp),
                                strokeWidth = 2.dp
                            )
                            Text("Syncing…")
                        } else {
                            Icon(Icons.Filled.Refresh, contentDescription = null)
                            Text("  Sync now", modifier = Modifier.padding(start = 4.dp))
                        }
                    }
                    lastResult?.let { r ->
                        val total = r.profiles.sumOf { it.newPapers }
                        val errs = r.profiles.flatMap { it.errors }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (total > 0) "$total new paper(s) across ${r.profiles.size} profile(s)"
                            else if (errs.isEmpty()) "Everything is up to date"
                            else "Sync finished with ${errs.size} provider error(s) — no new papers",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        errs.take(3).forEach {
                            Text(
                                "• $it",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                    lastSynced?.let {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "$it • auto-sync hourly",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    error?.let {
                        Spacer(Modifier.height(8.dp))
                        Text(it, style = MaterialTheme.typography.bodySmall)
                        TextButton(onClick = { vm.clearError() }) { Text("Dismiss") }
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatCard("Papers", papers.size.toString(), Modifier.weight(1f))
                StatCard("Profiles", profileCount.toString(), Modifier.weight(1f))
                StatCard("Saved", bookmarkCount.toString(), Modifier.weight(1f))
            }
        }
        item {
            SectionHeader(
                title = "Recent papers",
                action = {
                    if (papers.isEmpty()) {
                        Row {
                            TextButton(onClick = onOpenSearch) { Text("Search") }
                            TextButton(onClick = onOpenProfiles) { Text("Profiles") }
                        }
                    } else {
                        OutlinedButton(onClick = onOpenSearch) { Text("New search") }
                    }
                }
            )
        }
        if (papers.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Science,
                    title = "No papers yet",
                    subtitle = "Run a search or sync a research profile to start tracking papers.",
                    actionLabel = "Search papers",
                    onAction = onOpenSearch
                )
            }
        } else {
            items(papers, key = { it.id }) { paper ->
                PaperCard(paper) { onPaperClick(paper.id) }
            }
        }
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(modifier = modifier, colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge)
            Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
