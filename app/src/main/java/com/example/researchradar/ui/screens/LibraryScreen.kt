package com.example.researchradar.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.researchradar.di.AppContainer
import com.example.researchradar.ui.components.EmptyState
import com.example.researchradar.ui.components.PaperCard
import com.example.researchradar.ui.components.SectionHeader
import kotlinx.coroutines.launch

@Composable
fun LibraryScreen(container: AppContainer, onPaperClick: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val bookmarks by container.profileRepository.observeBookmarks().collectAsState(initial = emptyList())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item { SectionHeader(title = "${bookmarks.size} saved paper(s)") }
        if (bookmarks.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.BookmarkBorder,
                    title = "Nothing saved yet",
                    subtitle = "Open any paper and tap Save to keep it here — even offline."
                )
            }
        } else {
            items(bookmarks, key = { it.id }) { paper ->
                Box {
                    PaperCard(paper) { onPaperClick(paper.id) }
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 24.dp, top = 14.dp)
                    ) {
                        IconButton(
                            onClick = {
                                scope.launch { container.profileRepository.unbookmark(paper.id) }
                            }
                        ) {
                            Icon(Icons.Filled.Bookmark, contentDescription = "Remove bookmark")
                        }
                    }
                }
            }
        }
    }
}
