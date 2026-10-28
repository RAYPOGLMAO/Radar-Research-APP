package com.example.researchradar

import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.ranking.RelevanceBucket
import com.example.researchradar.domain.ranking.RelevanceScorer
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OpenReviewDateTest {
    @Test fun `missing date stays null and gets no recency bonus`() {
        val paper = Paper(
            id = "or:x", title = "A paper", source = PaperSource.OPENREVIEW,
            sourceUrl = "https://openreview.net/forum?id=x", publicationDate = null
        )
        assertNull(paper.publicationDate)
        val score = RelevanceScorer().score(paper, listOf("paper"))
        assertTrue(score.bucket != RelevanceBucket.HIGH)
    }
}

class RelevanceScorerNullDateTest {
    @Test fun `null date scores without crashing`() {
        val paper = Paper(
            id = "x", title = "Prompt injection defenses", source = PaperSource.ARXIV,
            sourceUrl = "u", publicationDate = null
        )
        val scored = RelevanceScorer().score(paper, listOf("prompt"))
        assertTrue(scored.score >= 0.0)
    }
}
