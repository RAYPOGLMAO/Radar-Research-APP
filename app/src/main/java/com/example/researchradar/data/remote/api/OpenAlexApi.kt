package com.example.researchradar.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Query

interface OpenAlexApi {
    @GET("works")
    suspend fun works(
        @Query("search") query: String,
        @Query("per-page") perPage: Int = 30,
        @Query("page") page: Int = 1,
        @Query("sort") sort: String = "publication_date:desc",
        @Query("mailto") mailto: String = "research-radar@example.org"
    ): String
}
