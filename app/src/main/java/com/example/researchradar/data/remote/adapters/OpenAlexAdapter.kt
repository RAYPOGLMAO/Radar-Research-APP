package com.example.researchradar.data.remote.adapters

import com.example.researchradar.data.remote.api.OpenAlexApi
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
import kotlinx.serialization.json.jsonPrimitive
import java.time.Instant
import java.time.LocalDate

private fun kotlinx.serialization.json.JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

class OpenAlexAdapter(
    private val api: OpenAlexApi,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SourceAdapter {
    override val source = PaperSource.OPENALEX

    override suspend fun search(query: String, maxResults: Int): List<Paper> {
        val raw = api.works(query = query, perPage = maxResults)
        return parse(raw)
    }

    internal fun parse(raw: String): List<Paper> {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
        val results = root["results"]?.jsonArray ?: return emptyList()
        return results.mapNotNull { el ->
            runCatching {
                val o = el.jsonObject
                val openAlexId = o.stringOrNull("id")?.substringAfterLast("/") ?: return@runCatching null
                val doi = IdentifierNormalizer.doi(o.stringOrNull("doi"))
                val title = o.stringOrNull("title")?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val date = o.stringOrNull("publication_date")
                    ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
                val venue = o["primary_location"]?.jsonObject
                    ?.get("source")?.jsonObject?.stringOrNull("display_name")
                val cites = o.stringOrNull("cited_by_count")?.toIntOrNull()
                val authors = o["authorships"]?.jsonArray?.mapNotNull {
                    it.jsonObject["author"]?.jsonObject?.stringOrNull("display_name")
                }?.map { Author(it) } ?: emptyList()
                val pdf = o["open_access"]?.jsonObject?.stringOrNull("oa_url")
                val id = PaperIdFactory.canonicalId(doi, null, title, authors.firstOrNull()?.name, date?.year)
                Paper(
                    id = id,
                    doi = doi,
                    externalId = openAlexId,
                    title = title,
                    abstractText = null,
                    authors = authors,
                    publicationDate = date,
                    venue = venue,
                    source = PaperSource.OPENALEX,
                    sourceUrl = "https://openalex.org/$openAlexId",
                    pdfUrl = pdf,
                    openAccessUrl = pdf,
                    citationCount = cites,
                    fetchedAt = Instant.now()
                )
            }.getOrNull()
        }
    }
}
