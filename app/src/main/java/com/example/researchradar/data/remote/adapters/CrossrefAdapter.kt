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

private fun kotlinx.serialization.json.JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

class CrossrefAdapter(
    private val api: CrossrefApi,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SourceAdapter {
    override val source = PaperSource.CROSSREF

    override suspend fun search(query: String, maxResults: Int): List<Paper> {
        val raw = api.works(query = query, rows = maxResults)
        return parse(raw)
    }

    internal fun parse(raw: String): List<Paper> {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
        val items = root["message"]?.jsonObject?.get("items")?.jsonArray ?: return emptyList()
        return items.mapNotNull { el ->
            runCatching {
                val o = el.jsonObject
                val cleanDoi = IdentifierNormalizer.doi(o.stringOrNull("DOI")) ?: return@runCatching null
                val title = o["title"]?.jsonArray?.firstOrNull()
                    ?.let { (it as? JsonPrimitive)?.contentOrNull }
                    ?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val authors = o["author"]?.jsonArray?.mapNotNull {
                    val a = it.jsonObject
                    listOfNotNull(a.stringOrNull("given"), a.stringOrNull("family"))
                        .joinToString(" ").takeIf { n -> n.isNotBlank() }
                }?.map { Author(it) } ?: emptyList()
                val year = o["published"]?.jsonObject?.get("date-parts")?.jsonArray
                    ?.firstOrNull()?.jsonArray?.firstOrNull()
                    ?.let { (it as? JsonPrimitive)?.contentOrNull }?.toIntOrNull()
                    ?: o["created"]?.jsonObject?.get("date-parts")?.jsonArray
                        ?.firstOrNull()?.jsonArray?.firstOrNull()
                        ?.let { (it as? JsonPrimitive)?.contentOrNull }?.toIntOrNull()
                val date = year?.let { LocalDate.of(it, 1, 1) }
                val venue = o["container-title"]?.jsonArray?.firstOrNull()
                    ?.let { (it as? JsonPrimitive)?.contentOrNull }
                val publisher = o.stringOrNull("publisher")
                val url = o.stringOrNull("URL") ?: "https://doi.org/$cleanDoi"
                val id = PaperIdFactory.canonicalId(cleanDoi, null, title, authors.firstOrNull()?.name, year)
                Paper(
                    id = id,
                    doi = cleanDoi,
                    externalId = cleanDoi,
                    title = title,
                    abstractText = o.stringOrNull("abstract"),
                    authors = authors,
                    publicationDate = date,
                    venue = venue,
                    publisher = publisher,
                    source = PaperSource.CROSSREF,
                    sourceUrl = url,
                    fetchedAt = Instant.now()
                )
            }.getOrNull()
        }
    }
}
