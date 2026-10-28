package com.example.researchradar.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.researchradar.data.local.entities.ResearchProfileEntity
import com.example.researchradar.di.AppContainer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ProfilesViewModel(private val container: AppContainer) : ViewModel() {
    val profiles = container.profileRepository.observeProfiles()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _busy = MutableStateFlow<Set<Long>>(emptySet())
    val busy: StateFlow<Set<Long>> = _busy

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message

    fun createProfile(name: String, description: String?) {
        viewModelScope.launch {
            runCatching { container.profileRepository.createProfile(name, description) }
                .onFailure { _message.value = it.message ?: "Could not create profile" }
        }
    }

    fun deleteProfile(profile: ResearchProfileEntity) {
        viewModelScope.launch { container.profileRepository.deleteProfile(profile) }
    }

    fun syncProfile(id: Long) {
        viewModelScope.launch {
            _busy.value = _busy.value + id
            runCatching { container.syncManager.syncProfile(id) }
                .onSuccess { r ->
                    _message.value = if (r.newPapers > 0)
                        "${r.newPapers} new paper(s) in ${r.profileName}"
                    else
                        "${r.profileName} is up to date"
                }
                .onFailure { _message.value = it.message ?: "Sync failed" }
            _busy.value = _busy.value - id
        }
    }

    fun clearMessage() { _message.value = null }
}
