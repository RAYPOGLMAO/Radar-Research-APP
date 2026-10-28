package com.example.researchradar.data.remote.adapters

import com.example.researchradar.data.remote.api.OpenReviewApi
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
import java.time.ZoneOffset

private fun kotlinx.serialization.json.JsonObject.stringOrNull(key: String): String? =
    (this[key] as? JsonPrimitive)?.contentOrNull

class OpenReviewAdapter(
    private val api: OpenReviewApi,
    private val json: Json = Json { ignoreUnknownKeys = true }
) : SourceAdapter {
    override val source = PaperSource.OPENREVIEW

    override suspend fun search(query: String, maxResults: Int): List<Paper> {
        val raw = api.search(term = query, limit = maxResults)
        return parse(raw)
    }

    internal fun parse(raw: String): List<Paper> {
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return emptyList()
        val notes = root["notes"]?.jsonArray ?: return emptyList()
        return notes.mapNotNull { el ->
            runCatching {
                val o = el.jsonObject
                val forumId = o.stringOrNull("forum")
                    ?: o.stringOrNull("id") ?: return@runCatching null
                val content = o["content"]?.jsonObject
                val title = content?.stringOrNull("title")
                    ?.takeIf { it.isNotBlank() } ?: return@runCatching null
                val abstract = content?.stringOrNull("abstract")
                val authorsRaw = content?.get("authors")?.jsonArray?.mapNotNull {
                    (it as? JsonPrimitive)?.contentOrNull
                } ?: emptyList()
                val authors = authorsRaw.map { Author(it) }
                val publicationDate = o.stringOrNull("pdate")?.toLongOrNull()
                val createdDate = o.stringOrNull("cdate")?.toLongOrNull()
                val date: LocalDate? = (publicationDate ?: createdDate)?.let {
                    Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate()
                }
                val venue = o.stringOrNull("invitation")
                val id = PaperIdFactory.canonicalId(null, null, title, authors.firstOrNull()?.name, date?.year)
                Paper(
                    id = id,
                    externalId = forumId,
                    title = title,
                    abstractText = abstract,
                    authors = authors,
                    publicationDate = date,
                    venue = venue,
                    source = PaperSource.OPENREVIEW,
                    sourceUrl = "https://openreview.net/forum?id=$forumId",
                    fetchedAt = Instant.now()
                )
            }.getOrNull()
        }
    }
}
