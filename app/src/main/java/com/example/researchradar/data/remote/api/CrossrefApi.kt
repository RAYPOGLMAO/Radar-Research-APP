package com.example.researchradar.data.remote.api

import retrofit2.http.GET
import retrofit2.http.Query

interface CrossrefApi {
    @GET("works")
    suspend fun works(
        @Query("query.bibliographic") query: String,
        @Query("rows") rows: Int = 30,
        @Query("filter") filter: String? = null,
        @Query("sort") sort: String = "published",
        @Query("order") order: String = "desc"
    ): String
}
