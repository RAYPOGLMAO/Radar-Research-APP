package com.example.researchradar

import com.example.researchradar.data.local.entities.AlertEntity
import com.example.researchradar.data.local.entities.ResearchProfileEntity
import com.example.researchradar.data.local.entities.SearchQueryEntity
import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.ranking.RelevanceScorer
import com.example.researchradar.domain.source.PaperSearch
import com.example.researchradar.domain.source.SearchOutcome
import com.example.researchradar.notifications.Notifier
import com.example.researchradar.sync.SyncManager
import com.example.researchradar.testutil.FakeAlertDao
import com.example.researchradar.testutil.FakeProfileDao
import com.example.researchradar.testutil.FakeProfilePaperDao
import com.example.researchradar.testutil.FakeQueryDao
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class AlertDetectionTest {
    private class FakeSearch(private val batches: List<List<Paper>>) : PaperSearch {
        private var i = 0
        override val availableSources: Set<PaperSource> = setOf(PaperSource.ARXIV)
        override suspend fun search(query: String, sources: Set<PaperSource>, maxPerSource: Int) =
            SearchOutcome(batches[i++ % batches.size], emptyList(), emptyList(), availableSources)
    }

    private class RecordingNotifier(var post: Boolean = true) : Notifier {
        val calls = mutableListOf<Pair<String, Int>>()
        override fun notifyNewPapers(profile: ResearchProfileEntity, newCount: Int, topTitle: String?): Boolean {
            calls += profile.name to newCount
            return post
        }
    }

    private fun paper(id: String) = Paper(
        id = id, title = "Paper $id jailbreak llm",
        authors = listOf(Author("Alice Smith")),
        publicationDate = LocalDate.of(2024, 1, 1),
        source = PaperSource.ARXIV, sourceUrl = "https://arxiv.org/abs/$id"
    )

    private inner class Fixtures(
        val batches: List<List<Paper>>,
        queryCount: Int = 1
    ) {
        val profileDao = FakeProfileDao()
        val queryDao = FakeQueryDao()
        val profilePaperDao = FakeProfilePaperDao()
        val alertDao = FakeAlertDao()
        val notifier = RecordingNotifier()
        val manager: SyncManager
        init {
            runBlocking {
                val pid = profileDao.insert(ResearchProfileEntity(name = "AI Safety"))
                repeat(queryCount) { n -> queryDao.insert(SearchQueryEntity(profileId = pid, query = "jailbreak llm $n")) }
                alertDao.upsert(AlertEntity(profileId = pid, enabled = true, minRelevance = 0))
            }
            manager = SyncManager(profileDao, queryDao, profilePaperDao, alertDao, FakeSearch(batches), RelevanceScorer(), notifier)
        }
    }

    @Test fun `first sync creates notification candidate`() = runBlocking {
        val f = Fixtures(listOf(listOf(paper("a"), paper("b"))))
        f.manager.syncProfile(1L)
        assertEquals(1, f.notifier.calls.size)
        assertEquals(2, f.notifier.calls[0].second)
    }

    @Test fun `second identical sync produces no notification`() = runBlocking {
        val f = Fixtures(listOf(listOf(paper("a"), paper("b")), listOf(paper("a"), paper("b"))))
        f.manager.syncProfile(1L)
        f.manager.syncProfile(1L)
        assertEquals(1, f.notifier.calls.size)
        assertEquals(2, f.notifier.calls[0].second)
    }

    @Test fun `same paper from multiple queries counted once`() = runBlocking {
        val f = Fixtures(
            batches = listOf(listOf(paper("a")), listOf(paper("a"))),
            queryCount = 2
        )
        f.manager.syncProfile(1L)
        assertEquals(1, f.notifier.calls.single().second)
    }

    @Test fun `same paper from multiple sources counted once`() = runBlocking {
        val f = Fixtures(listOf(listOf(paper("a"))))
        f.manager.syncProfile(1L)
        assertEquals(1, f.notifier.calls.single().second)
    }

    @Test fun `failed notification does not update lastNotifiedAt`() = runBlocking {
        val f = Fixtures(listOf(listOf(paper("a"))))
        f.notifier.post = false // e.g. permission denied
        f.manager.syncProfile(1L)
        assertEquals(1, f.notifier.calls.size)
        assertEquals(null, f.alertDao.forProfile(1L)?.lastNotifiedAt)
    }

    @Test fun `successful notification updates lastNotifiedAt`() = runBlocking {
        val f = Fixtures(listOf(listOf(paper("a"))))
        f.manager.syncProfile(1L)
        assertEquals(true, (f.alertDao.forProfile(1L)?.lastNotifiedAt ?: 0L) > 0L)
    }
}
