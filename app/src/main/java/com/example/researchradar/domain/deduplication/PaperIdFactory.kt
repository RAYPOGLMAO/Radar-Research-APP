package com.example.researchradar.domain.deduplication

import com.example.researchradar.domain.model.Paper
import java.security.MessageDigest

object PaperIdFactory {
    fun canonicalId(
        doi: String?,
        arxivId: String?,
        title: String,
        firstAuthor: String?,
        year: Int?
    ): String {
        IdentifierNormalizer.doi(doi)?.let { return "doi:$it" }
        IdentifierNormalizer.arxiv(arxivId)?.let { return "arxiv:$it" }
        return "hash:${titleAuthorYearHash(title, firstAuthor, year)}"
    }

    fun canonicalId(paper: Paper): String = canonicalId(
        paper.doi, paper.arxivId, paper.title,
        paper.authors.firstOrNull()?.name,
        paper.publicationDate?.year
    )

    fun titleAuthorYearHash(title: String, firstAuthor: String?, year: Int?): String {
        val normTitle = IdentifierNormalizer.title(title)
        val first = IdentifierNormalizer.familyName(firstAuthor).orEmpty()
        val y = year?.toString().orEmpty()
        return sha1("$normTitle|$first|$y")
    }

    private fun sha1(input: String): String =
        MessageDigest.getInstance("SHA-1").digest(input.toByteArray())
            .joinToString("") { "%02x".format(it) }
}
