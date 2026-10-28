package com.example.researchradar.domain.deduplication

object TitleSimilarity {
    private val STOPWORDS = setOf(
        "the", "and", "for", "with", "from", "into", "via", "using",
        "toward", "towards", "based", "analysis", "study", "paper"
    )

    fun tokens(raw: String): Set<String> =
        IdentifierNormalizer.title(raw).split(" ")
            .filter { it.length > 2 && it !in STOPWORDS }.toSet()

    fun jaccard(a: String, b: String): Double {
        val ta = tokens(a)
        val tb = tokens(b)
        if (ta.isEmpty() || tb.isEmpty()) return 0.0
        return ta.intersect(tb).size.toDouble() / ta.union(tb).size.toDouble()
    }

    fun looksLikeSamePaper(
        titleA: String, authorA: String?, yearA: Int?,
        titleB: String, authorB: String?, yearB: Int?
    ): Boolean {
        if (jaccard(titleA, titleB) < 0.5) return false
        val fa = IdentifierNormalizer.familyName(authorA)
        val fb = IdentifierNormalizer.familyName(authorB)
        if (fa == null || fb == null || fa != fb) return false
        if (yearA != null && yearB != null && kotlin.math.abs(yearA - yearB) > 1) return false
        return true
    }
}
