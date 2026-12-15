package com.example.data.remote

import com.example.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import retrofit2.http.GET
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class AudiusTracksResponse(
    val data: List<AudiusTrackDto> = emptyList()
)

@JsonClass(generateAdapter = true)
data class AudiusTrackDto(
    val id: String = "",
    val title: String? = null,
    val genre: String? = null,
    val mood: String? = null,
    val duration: Int? = null,
    @Json(name = "play_count") val playCount: Long? = null,
    val artwork: AudiusArtworkDto? = null,
    val user: AudiusUserDto? = null,
) {
    fun toDomainTrack(baseStreamHost: String = "https://api.audius.co"): Track? {
        if (id.isBlank() || title.isNullOrBlank()) return null
        val art = artwork?.medium
            ?: artwork?.small
            ?: artwork?.large
            ?: user?.profilePicture?.medium
            ?: user?.profilePicture?.small
            ?: ""
        return Track(
            id = id,
            title = title.trim().take(200),
            artistName = user?.name?.trim()?.ifBlank { user.handle ?: "Artiste indépendant" }?.take(150)
                ?: "Artiste indépendant",
            genre = genre?.trim()?.ifBlank { "Électro" }?.take(80) ?: "Électro",
            mood = mood?.trim().orEmpty(),
            durationSec = (duration ?: 180).coerceIn(1, 36000),
            artworkUrl = art.take(600),
            streamUrl = "$baseStreamHost/v1/tracks/$id/stream?app_name=Sonora",
            playCount = playCount ?: 0L,
        )
    }
}

@JsonClass(generateAdapter = true)
data class AudiusArtworkDto(
    @Json(name = "150x150") val small: String? = null,
    @Json(name = "480x480") val medium: String? = null,
    @Json(name = "1000x1000") val large: String? = null,
)

@JsonClass(generateAdapter = true)
data class AudiusUserDto(
    val id: String? = null,
    val name: String? = null,
    val handle: String? = null,
    @Json(name = "profile_picture") val profilePicture: AudiusArtworkDto? = null,
)

interface AudiusApiService {
    @GET("v1/tracks/trending")
    suspend fun getTrendingTracks(
        @Query("limit") limit: Int = 25,
        @Query("genre") genre: String? = null,
        @Query("time") time: String = "week",
        @Query("app_name") appName: String = "Sonora",
    ): AudiusTracksResponse

    @GET("v1/tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("limit") limit: Int = 25,
        @Query("app_name") appName: String = "Sonora",
    ): AudiusTracksResponse
}
