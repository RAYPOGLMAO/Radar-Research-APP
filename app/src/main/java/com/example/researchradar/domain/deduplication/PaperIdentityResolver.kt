package com.example.researchradar.domain.deduplication

import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource

data class IncomingPaper(val paper: Paper, val source: PaperSource) {
    val externalId: String get() = paper.externalId ?: paper.id
}

data class SourceRef(val source: PaperSource, val externalId: String, val url: String)

data class ResolvedPaper(
    val canonicalId: String,
    val paper: Paper,
    val refs: List<SourceRef>,
    val isExisting: Boolean
)

interface IdentityStore {
    suspend fun findPaperIdByDoi(doi: String): String?
    suspend fun findPaperIdByArxivId(arxivId: String): String?
    suspend fun findPaperIdByTitleHash(hash: String): String?
    suspend fun findPaperIdBySourceExternalId(source: String, externalId: String): String?
    suspend fun loadPaper(id: String): Paper?
}

class PaperIdentityResolver(private val store: IdentityStore) {
    suspend fun resolve(incoming: List<IncomingPaper>): List<ResolvedPaper> {
        if (incoming.isEmpty()) return emptyList()
        val keysByIdx = incoming.map { keysFor(it) }
        val keyToIndices = mutableMapOf<String, MutableList<Int>>()
        keysByIdx.forEachIndexed { i, ks ->
            ks.forEach { k -> keyToIndices.getOrPut(k) { mutableListOf() }.add(i) }
        }
        val uf = UnionFind(incoming.size)
        for ((_, idxs) in keyToIndices) for (k in 1 until idxs.size) uf.union(idxs[0], idxs[k])
        val groupExistingId = mutableMapOf<Int, String>()
        for ((key, idxs) in keyToIndices) {
            val existing = lookupExistingId(key) ?: continue
            groupExistingId.putIfAbsent(uf.find(idxs[0]), existing)
        }
        applyFuzzyMerges(incoming, uf, groupExistingId)
        val groups = mutableMapOf<Int, MutableList<Int>>()
        incoming.indices.forEach { i -> groups.getOrPut(uf.find(i)) { mutableListOf() }.add(i) }
        return groups.map { (root, members) ->
            val existing = groupExistingId[root]
            val incomingPapers = members.map { incoming[it].paper }
            val existingPaper = existing?.let { store.loadPaper(it) }
            val allPapers = if (existingPaper != null) listOf(existingPaper) + incomingPapers
            else incomingPapers
            val canonical = existing ?: freshIdFor(allPapers)
            val merged = allPapers.reduce { a, b -> mergePapersMetadata(a, b) }.copy(id = canonical)
            val refs = members.map { i ->
                val inc = incoming[i]
                SourceRef(inc.source, inc.externalId, inc.paper.sourceUrl)
            }.distinctBy { it.source }
            ResolvedPaper(canonical, merged, refs, isExisting = existing != null)
        }
    }

    private fun keysFor(inc: IncomingPaper): List<String> = buildList {
        IdentifierNormalizer.doi(inc.paper.doi)?.let { add("doi:$it") }
        IdentifierNormalizer.arxiv(inc.paper.arxivId)?.let { add("arxiv:$it") }
        add("hash:${PaperIdFactory.titleAuthorYearHash(
            inc.paper.title, inc.paper.authors.firstOrNull()?.name,
            inc.paper.publicationDate?.year
        )}")
        add("src:${inc.source.name}:${inc.externalId}")
    }

    private suspend fun lookupExistingId(key: String): String? = when {
        key.startsWith("doi:") -> store.findPaperIdByDoi(key.removePrefix("doi:"))
        key.startsWith("arxiv:") -> store.findPaperIdByArxivId(key.removePrefix("arxiv:"))
        key.startsWith("hash:") -> store.findPaperIdByTitleHash(key.removePrefix("hash:"))
        key.startsWith("src:") -> {
            val rest = key.removePrefix("src:")
            val sep = rest.indexOf(':')
            if (sep <= 0) null else store.findPaperIdBySourceExternalId(
                rest.substring(0, sep), rest.substring(sep + 1)
            )
        }
        else -> null
    }

    private fun applyFuzzyMerges(
        incoming: List<IncomingPaper>,
        uf: UnionFind,
        groupExistingId: MutableMap<Int, String>
    ) {
        val candidates = incoming.indices.filter { i ->
            IdentifierNormalizer.doi(incoming[i].paper.doi) == null &&
                IdentifierNormalizer.arxiv(incoming[i].paper.arxivId) == null
        }
        for (a in 0 until candidates.size) for (b in a + 1 until candidates.size) {
            val ia = candidates[a]
            val ib = candidates[b]
            if (uf.find(ia) == uf.find(ib)) continue
            val pa = incoming[ia].paper
            val pb = incoming[ib].paper
            if (!TitleSimilarity.looksLikeSamePaper(
                    pa.title, pa.authors.firstOrNull()?.name, pa.publicationDate?.year,
                    pb.title, pb.authors.firstOrNull()?.name, pb.publicationDate?.year
                )) continue
            val rootA = uf.find(ia)
            val rootB = uf.find(ib)
            val exA = groupExistingId[rootA]
            val exB = groupExistingId[rootB]
            if (exA != null && exB != null && exA != exB) continue
            uf.union(ia, ib)
            (exA ?: exB)?.let { groupExistingId[uf.find(ia)] = it }
        }
    }

    private fun freshIdFor(papers: List<Paper>): String {
        papers.forEach { IdentifierNormalizer.doi(it.doi)?.let { d -> return "doi:$d" } }
        papers.forEach { IdentifierNormalizer.arxiv(it.arxivId)?.let { a -> return "arxiv:$a" } }
        val best = papers.maxByOrNull { it.title.length } ?: papers.first()
        return "hash:${PaperIdFactory.titleAuthorYearHash(
            best.title, best.authors.firstOrNull()?.name, best.publicationDate?.year
        )}"
    }
}

private class UnionFind(size: Int) {
    private val parent = IntArray(size) { it }
    fun find(x: Int): Int {
        var r = x
        while (parent[r] != r) r = parent[r]
        var c = x
        while (parent[c] != r) {
            val n = parent[c]
            parent[c] = r
            c = n
        }
        return r
    }
    fun union(a: Int, b: Int) {
        val ra = find(a)
        val rb = find(b)
        if (ra != rb) parent[rb] = ra
    }
}
