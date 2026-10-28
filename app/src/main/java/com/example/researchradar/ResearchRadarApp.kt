package com.example.researchradar

import android.app.Application
import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.researchradar.di.AppContainer
import com.example.researchradar.sync.ResearchSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

class ResearchRadarApp : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.get(this)
        schedulePeriodicSync()
        syncIfStale()
        appScope.launch {
            runCatching { container.profileRepository.seedIfEmpty() }
        }
    }

    private fun schedulePeriodicSync() {
        val request = PeriodicWorkRequestBuilder<ResearchSyncWorker>(1, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            WORK_PERIODIC,
            ExistingPeriodicWorkPolicy.KEEP,
            request
        )
    }

    /** Catch-up sync on launch when nothing synced for a while (e.g. worker missed its window). */
    private fun syncIfStale() {
        val prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val last = prefs.getLong(KEY_LAST_SYNC, 0L)
        if (System.currentTimeMillis() - last < FOREGROUND_STALE_MS) return
        val request = OneTimeWorkRequestBuilder<ResearchSyncWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .build()
            )
            .build()
        WorkManager.getInstance(this).enqueueUniqueWork(
            WORK_FOREGROUND,
            ExistingWorkPolicy.KEEP,
            request
        )
    }

    companion object {
        const val PREFS = "radar_prefs"
        const val KEY_LAST_SYNC = "last_sync_ms"
        const val KEY_THEME_MODE = "theme_mode" // "system" | "light" | "dark"
        const val WORK_PERIODIC = "research_radar_periodic_sync"
        const val WORK_FOREGROUND = "research_radar_foreground_sync"
        const val FOREGROUND_STALE_MS = 60 * 60 * 1000L
    }
}
