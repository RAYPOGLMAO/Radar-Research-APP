package com.example.researchradar.data.local.mappers

import com.example.researchradar.data.local.entities.PaperEntity
import com.example.researchradar.domain.deduplication.IdentifierNormalizer
import com.example.researchradar.domain.deduplication.PaperIdFactory
import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate

fun Paper.toEntity(json: Json): PaperEntity = PaperEntity(
    id = id,
    doi = IdentifierNormalizer.doi(doi),
    arxivId = IdentifierNormalizer.arxiv(arxivId),
    title = title,
    titleHash = PaperIdFactory.titleAuthorYearHash(
        title, authors.firstOrNull()?.name, publicationDate?.year
    ),
    abstractText = abstractText,
    authorsJson = json.encodeToString(ListSerializer(AuthorDto.serializer()), authors.map { AuthorDto(it.name, it.affiliation) }),
    publicationDate = publicationDate?.toString(),
    venue = venue,
    publisher = publisher,
    source = source.name,
    sourceUrl = sourceUrl,
    pdfUrl = pdfUrl,
    openAccessUrl = openAccessUrl,
    citationCount = citationCount,
    categoriesJson = json.encodeToString(ListSerializer(String.serializer()), categories),
    keywordsJson = json.encodeToString(ListSerializer(String.serializer()), keywords),
    fetchedAt = fetchedAt.toEpochMilli()
)

fun PaperEntity.toDomain(json: Json): Paper = Paper(
    id = id,
    doi = doi,
    arxivId = arxivId,
    externalId = null,
    title = title,
    abstractText = abstractText,
    authors = runCatching {
        json.decodeFromString(ListSerializer(AuthorDto.serializer()), authorsJson).map { Author(it.name, it.affiliation) }
    }.getOrDefault(emptyList()),
    publicationDate = publicationDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    venue = venue,
    publisher = publisher,
    source = source?.let { runCatching { PaperSource.valueOf(it) }.getOrNull() } ?: PaperSource.UNKNOWN,
    sourceUrl = sourceUrl.orEmpty(),
    pdfUrl = pdfUrl,
    openAccessUrl = openAccessUrl,
    citationCount = citationCount,
    categories = runCatching {
        json.decodeFromString(ListSerializer(String.serializer()), categoriesJson)
    }.getOrDefault(emptyList()),
    keywords = runCatching {
        json.decodeFromString(ListSerializer(String.serializer()), keywordsJson)
    }.getOrDefault(emptyList()),
    fetchedAt = Instant.ofEpochMilli(fetchedAt)
)

@kotlinx.serialization.Serializable
internal data class AuthorDto(val name: String, val affiliation: String? = null)
