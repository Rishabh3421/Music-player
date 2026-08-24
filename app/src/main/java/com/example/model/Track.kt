package com.example.model

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class AudiusResponse(
    val data: List<AudiusTrack>
)

@JsonClass(generateAdapter = true)
data class AudiusTrack(
    val id: String,
    val title: String,
    val user: AudiusUser,
    val artwork: AudiusArtwork?
)

@JsonClass(generateAdapter = true)
data class AudiusUser(
    val name: String
)

@JsonClass(generateAdapter = true)
data class AudiusArtwork(
    @param:Json(name = "150x150") val small: String?,
    @param:Json(name = "480x480") val medium: String?,
    @param:Json(name = "1000x1000") val large: String?
)

// Internal App Model
data class Track(
    val trackId: String,
    val artistName: String,
    val trackName: String,
    val streamUrl: String,
    val artworkUrlSmall: String?,
    val artworkUrlLarge: String?
)
