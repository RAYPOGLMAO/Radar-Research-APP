package com.example.researchradar.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Query

interface ArxivApi {
    @GET("api/query")
    suspend fun query(
        @Query("search_query") searchQuery: String,
        @Query("start") start: Int = 0,
        @Query("max_results") maxResults: Int = 30,
        @Query("sortBy") sortBy: String = "submittedDate",
        @Query("sortOrder") sortOrder: String = "descending"
    ): String
}
