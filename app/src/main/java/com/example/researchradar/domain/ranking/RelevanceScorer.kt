package com.example.researchradar.domain.ranking

import com.example.researchradar.domain.model.Paper
import java.time.LocalDate
import java.time.temporal.ChronoUnit

enum class RelevanceBucket { LOW, MEDIUM, HIGH }

fun RelevanceBucket.toOrdinal(): Int = when (this) {
    RelevanceBucket.LOW -> 0
    RelevanceBucket.MEDIUM -> 1
    RelevanceBucket.HIGH -> 2
}

data class ScoredPaper(val paper: Paper, val score: Double, val bucket: RelevanceBucket)

class RelevanceScorer {
    fun score(paper: Paper, queries: List<String>): ScoredPaper {
        var score = 0.0
        val title = paper.title.lowercase()
        val abstractText = paper.abstractText?.lowercase().orEmpty()
        val keywords = paper.keywords.joinToString(" ").lowercase()
        queries.forEach { q ->
            val needle = q.lowercase().trim()
            if (needle.isEmpty()) return@forEach
            if (title.contains(needle)) score += 5.0
            if (abstractText.contains(needle)) score += 3.0
            if (keywords.contains(needle)) score += 2.0
            val tokens = needle.split(Regex("\\s+")).filter { it.length > 2 }
            tokens.forEach { t ->
                if (title.contains(t)) score += 1.0
                if (abstractText.contains(t)) score += 0.5
            }
        }
        paper.publicationDate?.let { d ->
            val today = LocalDate.now()
            // Future-dated records get no recency bonus (and are nulled upstream
            // by sanePublicationDate); without this guard they scored max bonus.
            if (d.isAfter(today)) return@let
            val days = ChronoUnit.DAYS.between(d, today).coerceAtLeast(0)
            score += when {
                days <= 7 -> 3.0
                days <= 30 -> 2.0
                days <= 90 -> 1.0
                else -> 0.0
            }
        }
        val bucket = when {
            score >= 8.0 -> RelevanceBucket.HIGH
            score >= 3.0 -> RelevanceBucket.MEDIUM
            else -> RelevanceBucket.LOW
        }
        return ScoredPaper(paper, score, bucket)
    }
}
