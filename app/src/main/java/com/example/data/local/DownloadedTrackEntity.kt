package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.Track

@Entity(tableName = "downloaded_tracks")
data class DownloadedTrackEntity(
    @PrimaryKey val trackId: String,
    val title: String,
    val artistName: String,
    val genre: String,
    val durationSec: Int,
    val artworkUrl: String,
    val streamUrl: String,
    val localAudioPath: String,
    val localCoverPath: String?,
    val fileSizeBytes: Long,
    val downloadedAt: Long = System.currentTimeMillis(),
) {
    fun toTrack(): Track = Track(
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
