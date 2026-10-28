package com.example.researchradar.data.remote.adapters

import com.example.researchradar.data.remote.api.CrossrefApi
import com.example.researchradar.domain.deduplication.IdentifierNormalizer
import com.example.researchradar.domain.deduplication.PaperIdFactory
import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.source.SourceAdapter
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.time.LocalDate

private fun kotlinx.serialization.json.JsonObject.aclStringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

/**
 * ACL Anthology via the legitimate Crossref path: ACL papers carry the
 * DOI prefix 10.18653, so we query Crossref filtered to that prefix and
 * tag results as ACL_ANTHOLOGY. No scraping involved.
 */
class AclAdapter(
    private val api: CrossrefApi,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SourceAdapter {
    override val source = PaperSource.ACL_ANTHOLOGY

    override suspend fun search(query: String, maxResults: Int): List<Paper> {
        val raw = api.works(query = query, rows = maxResults, filter = "prefix:10.18653")
        return parse(raw)
    }

    internal fun parse(raw: String): List<Paper> {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
        val items = root["message"]?.jsonObject?.get("items")?.jsonArray ?: return emptyList()
        return items.mapNotNull { el ->
            runCatching {
                val o = el.jsonObject
                val cleanDoi = IdentifierNormalizer.doi(o.aclStringOrNull("DOI")) ?: return@runCatching null
                if (!cleanDoi.startsWith("10.18653")) return@runCatching null
                val title = o["title"]?.jsonArray?.firstOrNull()
                    ?.let { (it as? JsonPrimitive)?.contentOrNull }
                    ?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val authors = o["author"]?.jsonArray?.mapNotNull {
                    val a = it.jsonObject
                    listOfNotNull(a.aclStringOrNull("given"), a.aclStringOrNull("family"))
                        .joinToString(" ").takeIf { n -> n.isNotBlank() }
                }?.map { Author(it) } ?: emptyList()
                val year = o["published"]?.jsonObject?.get("date-parts")?.jsonArray
                    ?.firstOrNull()?.jsonArray?.firstOrNull()
                    ?.let { (it as? JsonPrimitive)?.contentOrNull }?.toIntOrNull()
                val date = year?.let { LocalDate.of(it, 1, 1) }
                val url = o.aclStringOrNull("URL") ?: "https://doi.org/$cleanDoi"
                val id = PaperIdFactory.canonicalId(cleanDoi, null, title, authors.firstOrNull()?.name, year)
                Paper(
                    id = id,
                    doi = cleanDoi,
                    externalId = cleanDoi,
                    title = title,
                    authors = authors,
                    publicationDate = date,
                    venue = "ACL Anthology",
                    publisher = o.aclStringOrNull("publisher"),
                    source = PaperSource.ACL_ANTHOLOGY,
                    sourceUrl = url,
                    pdfUrl = null,
                    fetchedAt = Instant.now()
                )
            }.getOrNull()
        }
    }

    fun fromAclEntry(
        doi: String?,
        title: String,
        authors: List<String>,
        year: Int?,
        url: String,
        pdfUrl: String?
    ): Paper? {
        if (title.isBlank()) return null
        val cleanDoi = IdentifierNormalizer.doi(doi)
        val date = year?.let { java.time.LocalDate.of(it, 1, 1) }
        val id = PaperIdFactory.canonicalId(cleanDoi, null, title, authors.firstOrNull(), year)
        return Paper(
            id = id,
            doi = cleanDoi,
            externalId = cleanDoi ?: id,
            title = title,
            authors = authors.map { Author(it) },
            publicationDate = date,
            venue = "ACL Anthology",
            source = PaperSource.ACL_ANTHOLOGY,
            sourceUrl = url,
            pdfUrl = pdfUrl,
            fetchedAt = Instant.now()
        )
    }
}
