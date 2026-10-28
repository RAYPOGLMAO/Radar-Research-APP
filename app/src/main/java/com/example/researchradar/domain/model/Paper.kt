package com.example.researchradar.domain.model

import java.time.Instant
import java.time.LocalDate

data class Author(
    val name: String,
    val affiliation: String? = null
)

data class Paper(
    val id: String,
    val doi: String? = null,
    val arxivId: String? = null,
    val externalId: String? = null,
    val title: String,
    val abstractText: String? = null,
    val authors: List<Author> = emptyList(),
    val publicationDate: LocalDate? = null,
    val venue: String? = null,
    val publisher: String? = null,
    val source: PaperSource,
    val sourceUrl: String,
    val pdfUrl: String? = null,
    val openAccessUrl: String? = null,
    val citationCount: Int? = null,
    val categories: List<String> = emptyList(),
    val keywords: List<String> = emptyList(),
    val fetchedAt: Instant = Instant.now()
)

/**
 * Provider metadata sometimes contains implausible dates (e.g. journal records
 * pre-assigned to 2027/2028). Anything outside [1900, next year] is treated as
 * unknown rather than shown/sorted/scored as a real date.
 */
fun sanePublicationDate(date: LocalDate?): LocalDate? {
    if (date == null) return null
    val thisYear = LocalDate.now().year
    return date.takeIf { it.year in 1900..thisYear + 1 }
}

fun Paper.sanitized(): Paper = copy(publicationDate = sanePublicationDate(publicationDate))
