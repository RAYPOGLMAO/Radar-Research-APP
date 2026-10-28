package com.example.researchradar.data.remote.adapters

import android.util.Xml
import com.example.researchradar.data.remote.api.ArxivApi
import com.example.researchradar.domain.deduplication.IdentifierNormalizer
import com.example.researchradar.domain.deduplication.PaperIdFactory
import com.example.researchradar.domain.model.Author
import com.example.researchradar.domain.model.Paper
import com.example.researchradar.domain.model.PaperSource
import com.example.researchradar.domain.source.SourceAdapter
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.time.Instant
import java.time.LocalDate

class ArxivAdapter(private val api: ArxivApi) : SourceAdapter {
    override val source = PaperSource.ARXIV

    override suspend fun search(query: String, maxResults: Int): List<Paper> {
        // Phrase-quote multi-word queries so "AI jailbreak" matches the phrase
        // instead of AND-ing loose terms across all fields.
        val q = query.trim().let {
            if (' ' in it && !(it.startsWith("\"") && it.endsWith("\""))) "\"$it\"" else it
        }
        val xml = api.query(searchQuery = "all:$q", maxResults = maxResults)
        return parse(xml)
    }

    internal fun parse(xml: String): List<Paper> {
        val parser = Xml.newPullParser()
        parser.setInput(StringReader(xml))
        val out = mutableListOf<Paper>()
        var event = parser.eventType
        var title: String? = null
        var summary: String? = null
        var published: String? = null
        var arxivId: String? = null
        var pdfUrl: String? = null
        val authors = mutableListOf<String>()
        var inAuthor = false
        var text = StringBuilder()
        fun flushText(): String = text.toString().trim().replace(Regex("\\s+"), " ")
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    text = StringBuilder()
                    when (parser.name) {
                        "entry" -> {
                            title = null; summary = null; published = null
                            arxivId = null; pdfUrl = null; authors.clear()
                        }
                        "author" -> inAuthor = true
                        "link" -> {
                            val href = parser.getAttributeValue(null, "href").orEmpty()
                            if (href.contains("arxiv.org/pdf")) pdfUrl = href
                        }
                    }
                }
                XmlPullParser.TEXT -> text.append(parser.text)
                XmlPullParser.END_TAG -> when (parser.name) {
                    "title" -> if (!inAuthor) title = flushText()
                    "summary" -> summary = flushText()
                    "published" -> published = flushText()
                    "id" -> arxivId = IdentifierNormalizer.arxiv(flushText())
                    "name" -> if (inAuthor) authors.add(flushText())
                    "author" -> inAuthor = false
                    "entry" -> {
                        val t = title?.takeIf { it.isNotBlank() }
                        if (t != null) {
                            val date = published?.let {
                                runCatching { LocalDate.parse(it.substring(0, 10)) }.getOrNull()
                            }
                            val id = PaperIdFactory.canonicalId(
                                null, arxivId, t, authors.firstOrNull(), date?.year
                            )
                            out.add(
                                Paper(
                                    id = id,
                                    arxivId = arxivId,
                                    externalId = arxivId,
                                    title = t,
                                    abstractText = summary,
                                    authors = authors.map { Author(it) },
                                    publicationDate = date,
                                    source = PaperSource.ARXIV,
                                    sourceUrl = "https://arxiv.org/abs/$arxivId",
                                    pdfUrl = pdfUrl,
                                    fetchedAt = Instant.now()
                                )
                            )
                        }
                    }
                }
            }
            event = parser.next()
        }
        return out
    }
}
