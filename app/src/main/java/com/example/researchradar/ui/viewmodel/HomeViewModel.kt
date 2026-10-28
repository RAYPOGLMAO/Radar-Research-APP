package com.example.researchradar.ui.viewmodel

import android.content.Context
import android.text.format.DateUtils
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.researchradar.ResearchRadarApp
import com.example.researchradar.data.local.mappers.toDomain
import com.example.researchradar.di.AppContainer
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.sync.SyncResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class HomeViewModel(private val container: AppContainer) : ViewModel() {
    private val _papers = MutableStateFlow<List<Paper>>(emptyList())
    val papers: StateFlow<List<Paper>> = _papers
    private val _syncing = MutableStateFlow(false)
    val syncing: StateFlow<Boolean> = _syncing
    private val _lastResult = MutableStateFlow<SyncResult?>(null)
    val lastResult: StateFlow<SyncResult?> = _lastResult
    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error
    private val _lastSynced = MutableStateFlow<String?>(null)
    val lastSynced: StateFlow<String?> = _lastSynced

    val profileCount: StateFlow<Int> = container.profileRepository.observeProfiles()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val bookmarkCount: StateFlow<Int> = container.profileRepository.observeBookmarks()
        .map { it.size }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    init {
        refreshLastSynced()
        viewModelScope.launch {
            container.paperDao.observeRecent(50).collect { list ->
                _papers.value = list.map { it.toDomain(container.json) }
            }
        }
    }

    fun refreshLastSynced() {
        val ms = container.appContext
            .getSharedPreferences(ResearchRadarApp.PREFS, Context.MODE_PRIVATE)
            .getLong(ResearchRadarApp.KEY_LAST_SYNC, 0L)
        _lastSynced.value = if (ms == 0L) null
        else "Last synced ${DateUtils.getRelativeTimeSpanString(ms, System.currentTimeMillis(), DateUtils.MINUTE_IN_MILLIS)}"
    }

    fun sync() {
        viewModelScope.launch {
            _syncing.value = true
            _error.value = null
            runCatching { container.syncManager.syncAll() }
                .onSuccess {
                    _lastResult.value = it
                    container.appContext.getSharedPreferences(ResearchRadarApp.PREFS, Context.MODE_PRIVATE)
                        .edit()
                        .putLong(ResearchRadarApp.KEY_LAST_SYNC, System.currentTimeMillis())
                        .apply()
                    refreshLastSynced()
                }
                .onFailure { _error.value = it.message ?: "Sync failed" }
            _syncing.value = false
        }
    }

    fun clearError() { _error.value = null }
}
