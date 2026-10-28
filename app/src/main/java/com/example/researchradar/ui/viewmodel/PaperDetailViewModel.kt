package com.example.researchradar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.researchradar.di.AppContainer
import com.example.researchradar.data.local.mappers.toDomain
import com.example.researchradar.domain.model.Paper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PaperDetailViewModel(private val container: AppContainer, private val paperId: String) : ViewModel() {
    private val _paper = MutableStateFlow<Paper?>(null)
    val paper: StateFlow<Paper?> = _paper

    val isBookmarked: StateFlow<Boolean> =
        container.profileRepository.observeIsBookmarked(paperId)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val isFollowing: StateFlow<Boolean> =
        container.profileRepository.observeFollowing("paper:$paperId")
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    init {
        viewModelScope.launch {
            _paper.value = container.paperDao.getById(paperId)
                ?.toDomain(container.json)
        }
    }

    /** Best URL to open: PDF → open-access → landing page. */
    fun openUrl(): String? = _paper.value?.let { p ->
        p.pdfUrl?.takeIf { it.isNotBlank() }
            ?: p.openAccessUrl?.takeIf { it.isNotBlank() }
            ?: p.sourceUrl.takeIf { it.isNotBlank() }
    }

    fun toggleBookmark() {
        viewModelScope.launch { container.profileRepository.toggleBookmark(paperId) }
    }

    fun toggleFollow() {
        viewModelScope.launch { container.profileRepository.toggleFollowPaper(paperId) }
    }
}
