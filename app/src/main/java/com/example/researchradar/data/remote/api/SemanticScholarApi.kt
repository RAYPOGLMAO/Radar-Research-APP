package com.example.researchradar.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Query

interface SemanticScholarApi {
    @GET("graph/v1/paper/search")
    suspend fun search(
        @Query("query") query: String,
        @Query("limit") limit: Int = 30,
        @Query("fields") fields: String = "title,abstract,authors,year,venue,url,openAccessPdf,externalIds,citationCount"
    ): String
}
