package com.example.researchradar.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Query

interface OpenReviewApi {
    @GET("notes/search")
    suspend fun search(
        @Query("term") term: String,
        @Query("limit") limit: Int = 30
    ): String
}
