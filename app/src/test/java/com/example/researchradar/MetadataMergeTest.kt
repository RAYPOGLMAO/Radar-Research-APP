package com.example.researchradar

import com.example.researchradar.domain.deduplication.mergePapersMetadata
import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class MetadataMergeTest {
    private fun p(
        id: String, source: PaperSource, doi: String? = null, arxiv: String? = null,
        abstract: String? = null, pdf: String? = null, oa: String? = null,
        venue: String? = null, publisher: String? = null, cites: Int? = null,
        authors: List<Author> = emptyList(), date: LocalDate? = null,
        cats: List<String> = emptyList(), keys: List<String> = emptyList()
    ) = Paper(
        id = id, doi = doi, arxivId = arxiv, title = "T", abstractText = abstract, authors = authors,
        publicationDate = date, venue = venue, publisher = publisher, source = source,
        sourceUrl = "u", pdfUrl = pdf, openAccessUrl = oa, citationCount = cites,
        categories = cats, keywords = keys
    )

    @Test fun `three-provider merge keeps best of each field`() {
        val arxiv = p(
            "arxiv:x", PaperSource.ARXIV, arxiv = "2401.1",
            abstract = "arXiv abstract", authors = listOf(Author("A")), date = LocalDate.of(2024, 1, 1)
        )
        val oa = p(
            "doi:10.1/y", PaperSource.OPENALEX, doi = "10.1/y", venue = "NeurIPS",
            pdf = "https://oa/pdf", cites = 20
        )
        val s2 = p(
            "s2:z", PaperSource.SEMANTIC_SCHOLAR, doi = "10.1/y", arxiv = "2401.1",
            abstract = "A longer and more complete semantic-scholar abstract",
            authors = listOf(Author("A"), Author("B"), Author("C")),
            cites = 42, oa = "https://oa/free", cats = listOf("cs.CR"), keys = listOf("jailbreak")
        )
        val m = listOf(arxiv, oa, s2).reduce { a, b -> mergePapersMetadata(a, b) }
        assertEquals("10.1/y", m.doi)
        assertEquals("2401.1", m.arxivId)
        assertEquals("A longer and more complete semantic-scholar abstract", m.abstractText)
        assertEquals("https://oa/pdf", m.pdfUrl)
        assertEquals("https://oa/free", m.openAccessUrl)
        assertEquals("NeurIPS", m.venue)
        assertEquals(42, m.citationCount)
        assertEquals(3, m.authors.size)
        assertEquals(LocalDate.of(2024, 1, 1), m.publicationDate)
        assertEquals(listOf("cs.CR"), m.categories)
        assertEquals(listOf("jailbreak"), m.keywords)
    }

    @Test fun `does not blank out populated fields`() {
        val rich = p(
            "a", PaperSource.ARXIV, arxiv = "2401.1", abstract = "rich abstract",
            authors = listOf(Author("A"), Author("B")), venue = "NeurIPS"
        )
        val poor = p("b", PaperSource.CROSSREF)
        val m = mergePapersMetadata(rich, poor)
        assertEquals("2401.1", m.arxivId)
        assertEquals("rich abstract", m.abstractText)
        assertEquals("NeurIPS", m.venue)
        assertEquals(2, m.authors.size)
    }
}
