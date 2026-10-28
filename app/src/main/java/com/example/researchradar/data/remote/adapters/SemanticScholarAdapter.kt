package com.example.researchradar.data.remote.adapters

import com.example.researchradar.data.remote.api.SemanticScholarApi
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

private fun kotlinx.serialization.json.JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

class SemanticScholarAdapter(
    private val api: SemanticScholarApi,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SourceAdapter {
    override val source = PaperSource.SEMANTIC_SCHOLAR

    override suspend fun search(query: String, maxResults: Int): List<Paper> {
        val raw = api.search(query = query, limit = maxResults)
        return parse(raw)
    }

    internal fun parse(raw: String): List<Paper> {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
        val data = root["data"]?.jsonArray ?: return emptyList()
        return data.mapNotNull { el ->
            runCatching {
                val o = el.jsonObject
                val s2Id = o.stringOrNull("paperId")
                val ext = o["externalIds"]?.jsonObject
                val doi = IdentifierNormalizer.doi(ext?.stringOrNull("DOI"))
                val arxiv = IdentifierNormalizer.arxiv(ext?.stringOrNull("ArXiv"))
                val title = o.stringOrNull("title")?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val year = o.stringOrNull("year")?.toIntOrNull()
                val date = year?.let { LocalDate.of(it, 1, 1) }
                val authors = o["authors"]?.jsonArray?.mapNotNull {
                    it.jsonObject.stringOrNull("name")
                }?.map { Author(it) } ?: emptyList()
                val pdf = o["openAccessPdf"]?.jsonObject?.stringOrNull("url")
                val cites = o.stringOrNull("citationCount")?.toIntOrNull()
                val id = PaperIdFactory.canonicalId(doi, arxiv, title, authors.firstOrNull()?.name, year)
                Paper(
                    id = id,
                    doi = doi,
                    arxivId = arxiv,
                    externalId = s2Id,
                    title = title,
                    abstractText = o.stringOrNull("abstract"),
                    authors = authors,
                    publicationDate = date,
                    venue = o.stringOrNull("venue"),
                    source = PaperSource.SEMANTIC_SCHOLAR,
                    sourceUrl = o.stringOrNull("url") ?: "https://semanticscholar.org/paper/$s2Id",
                    pdfUrl = pdf,
                    openAccessUrl = pdf,
                    citationCount = cites,
                    fetchedAt = Instant.now()
                )
            }.getOrNull()
        }
    }
}
