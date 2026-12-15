package com.example.model

data class Track(
    val id: String,
    val title: String,
    val artistName: String,
    val genre: String,
    val mood: String = "",
    val durationSec: Int,
    val artworkUrl: String,
    val streamUrl: String,
    val playCount: Long = 0L,
    val localAudioPath: String? = null,
    val localCoverPath: String? = null,
) {
    val isOfflineAvailable: Boolean
        get() = !localAudioPath.isNullOrBlank()
}

data class UserPlaylist(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val coverArtUrl: String? = null,
    val trackCount: Long = 0L,
    val updatedAtMs: Long = 0L,
)

data class RecommendedMix(
    val id: String,
    val title: String,
    val subtitle: String,
    val reason: String,
    val searchQuery: String,
    val genre: String,
    val accentColorIndex: Int,
    val tracks: List<Track> = emptyList(),
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

fun sanitizeSafeId(raw: String): String {
    val cleaned = raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
    return cleaned.ifBlank { "track_${raw.hashCode().toUInt()}" }
}
