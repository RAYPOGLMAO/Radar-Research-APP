package com.example.researchradar

import com.example.researchradar.domain.deduplication.IdentifierNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class IdentifierNormalizerTest {
    @Test fun doi_strips_https() {
        assertEquals("10.1234/abc", IdentifierNormalizer.doi("https://doi.org/10.1234/ABC"))
    }
    @Test fun doi_strips_doi_prefix() {
        assertEquals("10.1234/abc", IdentifierNormalizer.doi("doi:10.1234/ABC"))
    }
    @Test fun doi_trims_trailing_punctuation() {
        assertEquals("10.1234/abc", IdentifierNormalizer.doi("10.1234/abc."))
    }
    @Test fun doi_null_and_blank() {
        assertNull(IdentifierNormalizer.doi(null))
        assertNull(IdentifierNormalizer.doi(""))
        assertNull(IdentifierNormalizer.doi("doi:"))
    }
    @Test fun arxiv_strips_url_and_version() {
        assertEquals("2401.00001", IdentifierNormalizer.arxiv("https://arxiv.org/abs/2401.00001v2"))
    }
    @Test fun arxiv_strips_arxiv_prefix() {
        assertEquals("2401.00001", IdentifierNormalizer.arxiv("arXiv:2401.00001"))
    }
    @Test fun arxiv_handles_old_style_id() {
        assertEquals("cs/0601001", IdentifierNormalizer.arxiv("cs/0601001v1"))
    }
    @Test fun family_name_takes_last_token() {
        assertEquals("smith", IdentifierNormalizer.familyName("Alice M. Smith"))
    }
}
