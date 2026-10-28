package com.example.researchradar

import com.example.researchradar.domain.deduplication.IdentityStore
import com.example.researchradar.domain.deduplication.IncomingPaper
import com.example.researchradar.domain.deduplication.PaperIdFactory
import com.example.researchradar.domain.deduplication.PaperIdentityResolver
import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PaperIdentityResolverTest {
    private class FakeStore : IdentityStore {
        val byDoi = mutableMapOf<String, String>()
        val byArxiv = mutableMapOf<String, String>()
        val byHash = mutableMapOf<String, String>()
        val bySrc = mutableMapOf<Pair<String, String>, String>()
        val papers = mutableMapOf<String, Paper>()
        override suspend fun findPaperIdByDoi(doi: String) = byDoi[doi]
        override suspend fun findPaperIdByArxivId(a: String) = byArxiv[a]
        override suspend fun findPaperIdByTitleHash(h: String) = byHash[h]
        override suspend fun findPaperIdBySourceExternalId(s: String, e: String) = bySrc[s to e]
        override suspend fun loadPaper(id: String) = papers[id]
    }

    private fun arxivPaper() = Paper(
        id = "arxiv:2401.00001", arxivId = "2401.00001", externalId = "2401.00001",
        title = "Universal Jailbreaks in LLMs",
        authors = listOf(Author("Alice Smith")),
        publicationDate = LocalDate.of(2024, 1, 1),
        source = PaperSource.ARXIV,
        sourceUrl = "https://arxiv.org/abs/2401.00001"
    )

    private fun openAlexPaper() = Paper(
        id = "doi:10.1234/universal", doi = "10.1234/universal", externalId = "W123",
        title = "Universal Jailbreaks in LLMs",
        authors = listOf(Author("Alice Smith")),
        publicationDate = LocalDate.of(2024, 1, 1),
        venue = "NeurIPS",
        citationCount = 42,
        source = PaperSource.OPENALEX,
        sourceUrl = "https://openalex.org/W123"
    )

    @Test
    fun `arxiv-only paper and openalex-doi paper resolve to same canonical id`() = runBlocking {
        val store = FakeStore()
        val resolver = PaperIdentityResolver(store)
        val first = resolver.resolve(listOf(IncomingPaper(arxivPaper(), PaperSource.ARXIV))).single()
        assertEquals("arxiv:2401.00001", first.canonicalId)
        store.papers[first.canonicalId] = first.paper
        store.byHash[PaperIdFactory.titleAuthorYearHash(first.paper.title, "Alice Smith", 2024)] = first.canonicalId
        store.byArxiv["2401.00001"] = first.canonicalId
        store.bySrc["ARXIV" to "2401.00001"] = first.canonicalId
        val second = resolver.resolve(listOf(IncomingPaper(openAlexPaper(), PaperSource.OPENALEX))).single()
        assertEquals("arxiv:2401.00001", second.canonicalId)
        assertEquals("2401.00001", second.paper.arxivId)
        assertEquals("10.1234/universal", second.paper.doi)
        assertEquals("NeurIPS", second.paper.venue)
        assertEquals(42, second.paper.citationCount)
    }

    @Test
    fun `resolved paper retains refs from every contributing source`() = runBlocking {
        val resolver = PaperIdentityResolver(FakeStore())
        val resolved = resolver.resolve(
            listOf(
                IncomingPaper(arxivPaper(), PaperSource.ARXIV),
                IncomingPaper(openAlexPaper(), PaperSource.OPENALEX)
            )
        ).single()
        assertEquals(setOf(PaperSource.ARXIV, PaperSource.OPENALEX), resolved.refs.map { it.source }.toSet())
    }

    @Test
    fun `paper without identifiers matches existing via title hash`() = runBlocking {
        val store = FakeStore()
        val hash = PaperIdFactory.titleAuthorYearHash("Universal Jailbreaks in LLMs", "Alice Smith", 2024)
        store.byHash[hash] = "arxiv:2401.00001"
        store.papers["arxiv:2401.00001"] = arxivPaper()
        val lonely = Paper(
            id = "hash:whatever", title = "Universal Jailbreaks in LLMs",
            authors = listOf(Author("Alice Smith")),
            publicationDate = LocalDate.of(2024, 1, 1),
            source = PaperSource.CROSSREF, sourceUrl = "u"
        )
        val out = PaperIdentityResolver(store)
            .resolve(listOf(IncomingPaper(lonely, PaperSource.CROSSREF))).single()
        assertEquals("arxiv:2401.00001", out.canonicalId)
    }

    @Test
    fun `fuzzy fallback merges when identifiers are entirely absent`() = runBlocking {
        val resolver = PaperIdentityResolver(FakeStore())
        val a = Paper(
            id = "hash:a", title = "Adversarial Prompts Against Vision Transformers",
            authors = listOf(Author("Alice Smith")), publicationDate = LocalDate.of(2024, 1, 1),
            source = PaperSource.CROSSREF, sourceUrl = "u"
        )
        val b = Paper(
            id = "hash:b", title = "Adversarial Prompts Against Vision Transformers (Extended)",
            authors = listOf(Author("Alice Smith")), publicationDate = LocalDate.of(2024, 1, 1),
            source = PaperSource.OPENALEX, sourceUrl = "u"
        )
        val out = resolver.resolve(listOf(IncomingPaper(a, PaperSource.CROSSREF), IncomingPaper(b, PaperSource.OPENALEX)))
        assertEquals(1, out.size)
    }

    @Test
    fun `fuzzy fallback refuses to merge different authors`() = runBlocking {
        val resolver = PaperIdentityResolver(FakeStore())
        val a = Paper(
            id = "hash:a", title = "Adversarial Prompts Against Vision Transformers",
            authors = listOf(Author("Alice Smith")), publicationDate = LocalDate.of(2024, 1, 1),
            source = PaperSource.CROSSREF, sourceUrl = "u"
        )
        val b = Paper(
            id = "hash:b", title = "Adversarial Prompts Against Vision Transformers",
            authors = listOf(Author("Bob Jones")), publicationDate = LocalDate.of(2024, 1, 1),
            source = PaperSource.OPENALEX, sourceUrl = "u"
        )
        assertEquals(
            2, resolver.resolve(listOf(IncomingPaper(a, PaperSource.CROSSREF), IncomingPaper(b, PaperSource.OPENALEX))).size
        )
    }
}
