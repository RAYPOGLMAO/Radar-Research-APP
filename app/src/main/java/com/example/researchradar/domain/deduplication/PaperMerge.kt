package com.example.researchradar.domain.deduplication

import com.example.researchradar.domain.model.Paper

internal fun mergePapersMetadata(a: Paper, b: Paper): Paper = a.copy(
    doi = IdentifierNormalizer.doi(a.doi) ?: IdentifierNormalizer.doi(b.doi),
    arxivId = IdentifierNormalizer.arxiv(a.arxivId) ?: IdentifierNormalizer.arxiv(b.arxivId),
    abstractText = pickLongerNonBlank(a.abstractText, b.abstractText),
    pdfUrl = a.pdfUrl ?: b.pdfUrl,
    openAccessUrl = a.openAccessUrl ?: b.openAccessUrl,
    citationCount = listOfNotNull(a.citationCount, b.citationCount).maxOrNull(),
    venue = a.venue?.takeIf { it.isNotBlank() } ?: b.venue?.takeIf { it.isNotBlank() },
    publisher = a.publisher?.takeIf { it.isNotBlank() } ?: b.publisher?.takeIf { it.isNotBlank() },
    authors = if (a.authors.size >= b.authors.size) a.authors else b.authors,
    publicationDate = a.publicationDate ?: b.publicationDate,
    categories = (a.categories + b.categories).distinct(),
    keywords = (a.keywords + b.keywords).distinct()
)

private fun pickLongerNonBlank(x: String?, y: String?): String? {
    val a = x?.takeIf { it.isNotBlank() }
    val b = y?.takeIf { it.isNotBlank() }
    return when {
        a == null -> b
        b == null -> a
        a.length >= b.length -> a
        else -> b
    }
}
