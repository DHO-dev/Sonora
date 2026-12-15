package com.example.data.local

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.Track
import com.example.model.UserPlaylist

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverArtUrl: String?,
    val trackCount: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun toDomain(): UserPlaylist = UserPlaylist(
        id = id,
        name = name,
        description = description,
        coverArtUrl = coverArtUrl,
        trackCount = trackCount,
        updatedAtMs = updatedAt,
    )
}

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["id"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE,
        )
    ],
    indices = [Index("playlistId")],
)
data class PlaylistTrackEntity(
    val playlistId: String,
    val trackId: String,
    val title: String,
    val artistName: String,
    val genre: String,
    val durationSec: Int,
    val artworkUrl: String,
    val streamUrl: String,
    val addedAt: Long = System.currentTimeMillis(),
) {
    fun toTrack(localAudioPath: String? = null, localCoverPath: String? = null): Track = Track(
        id = trackId,
        title = title,
        artistName = artistName,
        genre = genre,
        durationSec = durationSec,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        localAudioPath = localAudioPath,
        localCoverPath = localCoverPath,
    )
}

@Entity(tableName = "liked_tracks")
data class LikedTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artistName: String,
    val genre: String,
    val durationSec: Int,
    val artworkUrl: String,
    val streamUrl: String,
    val likedAt: Long = System.currentTimeMillis(),
) {
    fun toTrack(localAudioPath: String? = null, localCoverPath: String? = null): Track = Track(
        id = trackId,
        title = title,
        artistName = artistName,
        genre = genre,
        durationSec = durationSec,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        localAudioPath = localAudioPath,
        localCoverPath = localCoverPath,
    )
}

@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artistName: String,
    val genre: String,
    val durationSec: Int,
    val artworkUrl: String,
    val streamUrl: String,
    val playedAt: Long = System.currentTimeMillis(),
) {
    fun toTrack(localAudioPath: String? = null, localCoverPath: String? = null): Track = Track(
        id = trackId,
        title = title,
        artistName = artistName,
        genre = genre,
        durationSec = durationSec,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        localAudioPath = localAudioPath,
        localCoverPath = localCoverPath,
    )
}
