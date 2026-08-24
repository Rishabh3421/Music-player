package com.example.api

import com.example.model.AudiusResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface MusicApi {
    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("app_name") appName: String = "MusicPlayerAndroid"
    ): AudiusResponse

    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("app_name") appName: String = "MusicPlayerAndroid"
    ): AudiusResponse
}
