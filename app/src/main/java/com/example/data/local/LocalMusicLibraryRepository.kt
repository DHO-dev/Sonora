package com.example.data.local

import com.example.model.Track
import com.example.model.UserPlaylist
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class LocalMusicLibraryRepository(
    private val libraryDao: LibraryDao,
    private val preferences: OfflinePreferences,
) {
    val favoriteGenres: Flow<List<String>> = preferences.favoriteGenres

    suspend fun updateFavoriteGenres(genres: List<String>): Result<Unit> {
        return try {
            preferences.setFavoriteGenres(genres)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePlaylists(): Flow<List<UserPlaylist>> =
        libraryDao.observePlaylists().map { list -> list.map { it.toDomain() } }

    suspend fun createPlaylist(name: String, description: String = ""): Result<String> {
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Le nom de la playlist ne peut pas être vide." }
            val now = System.currentTimeMillis()
            val newId = UUID.randomUUID().toString()
            libraryDao.insertPlaylist(
                PlaylistEntity(
                    id = newId,
                    name = cleanName,
                    description = description.trim().take(250),
                    coverArtUrl = null,
                    trackCount = 0L,
                    createdAt = now,
                    updatedAt = now,
                )
            )
            Result.success(newId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String): Result<Unit> {
        return try {
            val cleanName = name.trim().take(80)
            require(cleanName.isNotEmpty()) { "Le nom de la playlist ne peut pas être vide." }
            libraryDao.updatePlaylistInfo(
                playlistId = playlistId,
                name = cleanName,
                description = description.trim().take(250),
                updatedAt = System.currentTimeMillis(),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePlaylist(playlistId: String): Result<Unit> {
        return try {
            libraryDao.deletePlaylist(playlistId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observePlaylistTracks(playlistId: String): Flow<List<PlaylistTrackEntity>> =
        libraryDao.observePlaylistTracks(playlistId)

    suspend fun addTrackToPlaylist(playlistId: String, track: Track): Result<Boolean> {
        return try {
            if (libraryDao.isTrackInPlaylist(playlistId, track.id)) {
                return Result.success(false)
            }
            libraryDao.insertPlaylistTrack(
                PlaylistTrackEntity(
                    playlistId = playlistId,
                    trackId = track.id,
                    title = track.title,
                    artistName = track.artistName,
                    genre = track.genre,
                    durationSec = track.durationSec,
                    artworkUrl = track.artworkUrl,
                    streamUrl = track.streamUrl,
                )
            )
            val count = libraryDao.countPlaylistTracks(playlistId)
            libraryDao.updatePlaylistMeta(
                playlistId = playlistId,
                count = count,
                coverArtUrl = track.artworkUrl.takeIf { it.isNotBlank() },
                updatedAt = System.currentTimeMillis(),
            )
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String): Result<Unit> {
        return try {
            libraryDao.deletePlaylistTrack(playlistId, trackId)
            val count = libraryDao.countPlaylistTracks(playlistId)
            libraryDao.updatePlaylistMeta(
                playlistId = playlistId,
                count = count,
                coverArtUrl = null,
                updatedAt = System.currentTimeMillis(),
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeLikedTracks(): Flow<List<LikedTrackEntity>> = libraryDao.observeLikedTracks()

    suspend fun toggleLikeTrack(track: Track, currentlyLiked: Boolean): Result<Boolean> {
        return try {
            if (currentlyLiked) {
                libraryDao.deleteLikedTrack(track.id)
                Result.success(false)
            } else {
                libraryDao.insertLikedTrack(
                    LikedTrackEntity(
                        trackId = track.id,
                        title = track.title,
                        artistName = track.artistName,
                        genre = track.genre,
                        durationSec = track.durationSec,
                        artworkUrl = track.artworkUrl,
                        streamUrl = track.streamUrl,
                    )
                )
                Result.success(true)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun observeListeningHistory(): Flow<List<ListeningHistoryEntity>> = libraryDao.observeListeningHistory()

    suspend fun recordListeningHistory(track: Track): Result<Unit> {
        return try {
            libraryDao.upsertHistory(
                ListeningHistoryEntity(
                    trackId = track.id,
                    title = track.title,
                    artistName = track.artistName,
                    genre = track.genre,
                    durationSec = track.durationSec,
                    artworkUrl = track.artworkUrl,
                    streamUrl = track.streamUrl,
                    playedAt = System.currentTimeMillis(),
                )
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
