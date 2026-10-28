package com.example.researchradar.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PersonOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.researchradar.ui.components.SourceChip
import com.example.researchradar.ui.viewmodel.PaperDetailViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PaperDetailScreen(vm: PaperDetailViewModel) {
    val paper by vm.paper.collectAsState()
    val bookmarked by vm.isBookmarked.collectAsState()
    val following by vm.isFollowing.collectAsState()
    val context = LocalContext.current
    val p = paper

    if (p == null) {
        Column(
            modifier = Modifier.fillMaxSize().padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text("Loading paper…", style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SourceChip(p.source)
            p.citationCount?.let {
                Text(
                    "$it citations",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Text(p.title, style = MaterialTheme.typography.titleLarge)
        if (p.authors.isNotEmpty()) {
            Text(
                p.authors.joinToString(", ") { it.name },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        listOfNotNull(p.venue, p.publicationDate?.toString()).joinToString(" • ")
            .takeIf { it.isNotBlank() }?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            val url = vm.openUrl()
            Button(
                onClick = {
                    url?.let { context.startActivity(Intent(Intent.ACTION_VIEW, it.toUri())) }
                },
                enabled = url != null,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Filled.OpenInNew, contentDescription = null)
                Text("  Open paper", modifier = Modifier.padding(start = 4.dp))
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(onClick = { vm.toggleBookmark() }, modifier = Modifier.weight(1f)) {
                Icon(
                    if (bookmarked) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                    contentDescription = null
                )
                Text(if (bookmarked) "  Saved" else "  Save", modifier = Modifier.padding(start = 4.dp))
            }
            OutlinedButton(onClick = { vm.toggleFollow() }, modifier = Modifier.weight(1f)) {
                Icon(
                    if (following) Icons.Filled.Person else Icons.Filled.PersonOutline,
                    contentDescription = null
                )
                Text(if (following) "  Following" else "  Follow", modifier = Modifier.padding(start = 4.dp))
            }
        }

        p.abstractText?.takeIf { it.isNotBlank() }?.let { abs ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Abstract", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(8.dp))
                    Text(abs, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Details", style = MaterialTheme.typography.titleSmall)
                DetailRow("DOI", p.doi ?: "—")
                DetailRow("arXiv", p.arxivId ?: "—")
                DetailRow("Venue", p.venue ?: "—")
                DetailRow("Publisher", p.publisher ?: "—")
                DetailRow("Published", p.publicationDate?.toString() ?: "—")
                DetailRow("Citations", p.citationCount?.toString() ?: "—")
                DetailRow("PDF", p.pdfUrl ?: "—")
            }
        }

        if (p.categories.isNotEmpty() || p.keywords.isNotEmpty()) {
            Text("Topics", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                (p.categories + p.keywords).distinct().take(20).forEach {
                    AssistChip(onClick = {}, label = { Text(it) })
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.35f)
        )
        Text(value, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(0.65f))
    }
}
