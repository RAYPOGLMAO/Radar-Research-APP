package com.example.researchradar.domain.model

enum class PaperSource(val displayName: String) {
    ARXIV("arXiv"),
    OPENALEX("OpenAlex"),
    SEMANTIC_SCHOLAR("Semantic Scholar"),
    CROSSREF("Crossref"),
    OPENREVIEW("OpenReview"),
    ACL_ANTHOLOGY("ACL Anthology"),
    IEEE("IEEE Xplore"),
    ACM("ACM"),
    UNKNOWN("Unknown")
}
