package com.example.researchradar.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.researchradar.data.local.entities.ResearchProfileEntity

object NotificationChannels {
    const val NEW_PAPERS = "new_papers"

    fun ensure(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (manager.getNotificationChannel(NEW_PAPERS) == null) {
            manager.createNotificationChannel(
                NotificationChannel(NEW_PAPERS, "New papers", NotificationManager.IMPORTANCE_DEFAULT)
            )
        }
    }
}

class AppNotificationManager(private val context: Context) : Notifier {
    override fun notifyNewPapers(profile: ResearchProfileEntity, newCount: Int, topTitle: String?): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        NotificationChannels.ensure(context)
        val text = if (topTitle != null) "$newCount new papers — e.g. \"$topTitle\"" else "$newCount new papers"
        val notification = NotificationCompat.Builder(context, NotificationChannels.NEW_PAPERS)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Research Radar · ${profile.name}")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .build()
        return runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.notify(profile.id.toInt(), notification)
        }.isSuccess
    }
}
