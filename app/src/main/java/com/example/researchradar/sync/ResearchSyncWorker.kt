package com.example.researchradar.sync

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.researchradar.ResearchRadarApp

class ResearchSyncWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {
    override suspend fun doWork(): Result {
        return try {
            val container = com.example.researchradar.di.AppContainer.get(applicationContext)
            container.syncManager.syncAll()
            applicationContext.getSharedPreferences(ResearchRadarApp.PREFS, Context.MODE_PRIVATE)
                .edit()
                .putLong(ResearchRadarApp.KEY_LAST_SYNC, System.currentTimeMillis())
                .apply()
            Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
