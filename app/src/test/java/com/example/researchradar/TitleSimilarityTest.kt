package com.example.researchradar

import com.example.researchradar.domain.deduplication.TitleSimilarity
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TitleSimilarityTest {
    @Test fun near_identical_titles_match() {
        assertTrue(
            TitleSimilarity.looksLikeSamePaper(
                "Universal Jailbreaks in LLMs", "Alice Smith", 2024,
                "Universal Jailbreaks in LLMs: Extended Version", "Alice Smith", 2024
            )
        )
    }
    @Test fun different_authors_do_not_match() {
        assertFalse(
            TitleSimilarity.looksLikeSamePaper(
                "Universal Jailbreaks in LLMs", "Alice Smith", 2024,
                "Universal Jailbreaks in LLMs", "Bob Jones", 2024
            )
        )
    }
    @Test fun far_apart_years_do_not_match() {
        assertFalse(
            TitleSimilarity.looksLikeSamePaper(
                "Universal Jailbreaks in LLMs", "Alice Smith", 2020,
                "Universal Jailbreaks in LLMs", "Alice Smith", 2024
            )
        )
    }
    @Test fun unrelated_titles_do_not_match() {
        assertFalse(
            TitleSimilarity.looksLikeSamePaper(
                "Adversarial Robustness of Vision Transformers", "Alice Smith", 2024,
                "Prompt Injection Defenses for Agents", "Alice Smith", 2024
            )
        )
    }
}
