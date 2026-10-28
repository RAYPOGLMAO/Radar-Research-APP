package com.example.researchradar

import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.model.sanePublicationDate
import com.example.researchradar.domain.model.sanitized
import com.example.researchradar.domain.ranking.RelevanceScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class FutureDateTest {
    private fun paper(date: LocalDate?) = Paper(
        id = "x", title = "LLM jailbreak study",
        authors = listOf(Author("Alice Smith")),
        publicationDate = date,
        source = PaperSource.ARXIV, sourceUrl = "https://arxiv.org/abs/x"
    )

    @Test fun `future year is nulled`() {
        assertNull(sanePublicationDate(LocalDate.now().plusYears(2)))
        assertNull(sanePublicationDate(LocalDate.now().plusYears(5)))
        assertNull(paper(LocalDate.now().plusYears(2)).sanitized().publicationDate)
    }

    @Test fun `next year is tolerated for forthcoming issues`() {
        val nextYear = LocalDate.now().plusYears(1)
        assertEquals(nextYear, sanePublicationDate(nextYear))
    }

    @Test fun `sane dates survive`() {
        val d = LocalDate.now()
        assertEquals(d, sanePublicationDate(d))
        assertEquals(LocalDate.of(2023, 5, 1), sanePublicationDate(LocalDate.of(2023, 5, 1)))
        assertNull(sanePublicationDate(null))
    }

    @Test fun `future date gets no recency bonus`() {
        val scorer = RelevanceScorer()
        val future = scorer.score(paper(LocalDate.now().plusYears(2)), listOf("llm jailbreak"))
        val past = scorer.score(paper(LocalDate.now().minusDays(3)), listOf("llm jailbreak"))
        // Same title match, but the recent real paper must outscore the time-traveller.
        assertEquals(true, past.score > future.score)
    }
}
