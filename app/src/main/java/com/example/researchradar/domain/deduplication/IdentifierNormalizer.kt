package com.example.researchradar.domain.deduplication

object IdentifierNormalizer {
    fun doi(raw: String?): String? {
        val s0 = raw?.trim()?.lowercase().orEmpty()
        if (s0.isEmpty()) return null
        val s = s0
            .removePrefix("https://doi.org/").removePrefix("http://doi.org/")
            .removePrefix("https://dx.doi.org/").removePrefix("http://dx.doi.org/")
            .removePrefix("doi:").trim()
            .trimEnd('.', ',', ';', ')', ']', '}', '"', '\'')
        return s.takeIf { it.isNotEmpty() }
    }

    fun arxiv(raw: String?): String? {
        val s0 = raw?.trim()?.lowercase().orEmpty()
        if (s0.isEmpty()) return null
        val s = s0
            .removePrefix("https://arxiv.org/abs/").removePrefix("http://arxiv.org/abs/")
            .removePrefix("https://arxiv.org/pdf/").removePrefix("http://arxiv.org/pdf/")
            .removePrefix("arxiv:").removeSuffix(".pdf").trim()
            .replace(Regex("v\\d+$"), "")
        return s.takeIf { it.isNotEmpty() }
    }

    fun title(raw: String): String =
        raw.lowercase().replace(Regex("[^a-z0-9]+"), " ").trim()

    fun familyName(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        return raw.lowercase().replace(Regex("[^a-z]+"), " ").trim()
            .split(" ").lastOrNull()?.takeIf { it.isNotEmpty() }
    }
}
