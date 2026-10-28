package com.example.researchradar.notifications

import com.example.researchradar.data.local.entities.ResearchProfileEntity

interface Notifier {
    /** Posts a digest notification. Returns true only if it was actually posted. */
    fun notifyNewPapers(profile: ResearchProfileEntity, newCount: Int, topTitle: String?): Boolean
}
