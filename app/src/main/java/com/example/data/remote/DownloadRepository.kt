package com.example.data.remote

import android.content.Context
import android.util.Log
import com.example.data.local.DownloadedTrackDao
import com.example.data.local.DownloadedTrackEntity
import com.example.model.Track
import com.example.model.sanitizeSafeId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class DownloadRepository(
    context: Context,
    private val dao: DownloadedTrackDao,
) {
    private val appContext = context.applicationContext

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
    }

    private val downloadsDir: File by lazy {
        File(appContext.filesDir, "sonora_downloads").apply { mkdirs() }
    }

    private val coversDir: File by lazy {
        File(appContext.filesDir, "sonora_covers").apply { mkdirs() }
    }

    private val _activeDownloads = MutableStateFlow<Map<String, Float>>(emptyMap())
    val activeDownloads: StateFlow<Map<String, Float>> = _activeDownloads.asStateFlow()

    val downloadedTracks: Flow<List<Track>> = dao.observeAll().map { entities ->
        entities.filter { File(it.localAudioPath).exists() }.map { it.toTrack() }
    }

    val totalDownloadedBytes: Flow<Long> = dao.observeTotalBytes()

    suspend fun downloadTrack(track: Track): Result<DownloadedTrackEntity> = withContext(Dispatchers.IO) {
        val safeId = sanitizeSafeId(track.id)
        val existing = dao.getById(track.id)
        if (existing != null && File(existing.localAudioPath).exists()) {
            return@withContext Result.success(existing)
        }

        val tempAudioFile = File(downloadsDir, "$safeId.mp3.tmp")
        val finalAudioFile = File(downloadsDir, "$safeId.mp3")

        _activeDownloads.update { it + (track.id to 0.02f) }
        try {
            val request = Request.Builder()
                .url(track.streamUrl)
                .header("User-Agent", "SonoraAndroid/1.0")
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                throw IllegalStateException("Erreur téléchargement HTTP ${response.code}")
            }

            val body = response.body ?: throw IllegalStateException("Réponse audio vide")
            val contentLength = body.contentLength()

            body.byteStream().use { input ->
                FileOutputStream(tempAudioFile).use { output ->
                    val buffer = ByteArray(16 * 1024)
                    var bytesCopied = 0L
                    while (true) {
                        val read = input.read(buffer)
                        if (read == -1) break
                        output.write(buffer, 0, read)
                        bytesCopied += read
                        if (contentLength > 0L) {
                            val progress = (bytesCopied.toFloat() / contentLength.toFloat()).coerceIn(0.05f, 0.96f)
                            _activeDownloads.update { it + (track.id to progress) }
                        }
                    }
                    output.flush()
                }
            }

            if (finalAudioFile.exists()) finalAudioFile.delete()
            if (!tempAudioFile.renameTo(finalAudioFile)) {
                tempAudioFile.copyTo(finalAudioFile, overwrite = true)
                tempAudioFile.delete()
            }

            val localCoverPath = downloadCoverBestEffort(safeId, track.artworkUrl)

            val entity = DownloadedTrackEntity(
                trackId = track.id,
                title = track.title,
                artistName = track.artistName,
                genre = track.genre,
                durationSec = track.durationSec,
                artworkUrl = track.artworkUrl,
                streamUrl = track.streamUrl,
                localAudioPath = finalAudioFile.absolutePath,
                localCoverPath = localCoverPath,
                fileSizeBytes = finalAudioFile.length(),
                downloadedAt = System.currentTimeMillis(),
            )
            dao.insert(entity)
            Result.success(entity)
        } catch (e: CancellationException) {
            tempAudioFile.delete()
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to download track ${track.id}", e)
            tempAudioFile.delete()
            Result.failure(e)
        } finally {
            _activeDownloads.update { it - track.id }
        }
    }

    private fun downloadCoverBestEffort(safeId: String, artworkUrl: String): String? {
        if (artworkUrl.isBlank()) return null
        val coverFile = File(coversDir, "$safeId.jpg")
        if (coverFile.exists()) return coverFile.absolutePath
        return try {
            val req = Request.Builder().url(artworkUrl).build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null
                val bytes = resp.body?.bytes() ?: return null
                coverFile.writeBytes(bytes)
                coverFile.absolutePath
            }
        } catch (e: Exception) {
            Log.w(TAG, "Cover download skipped for $safeId", e)
            null
        }
    }

    suspend fun removeDownload(trackId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val existing = dao.getById(trackId)
            if (existing != null) {
                File(existing.localAudioPath).delete()
                existing.localCoverPath?.let { File(it).delete() }
            }
            dao.deleteById(trackId)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to delete offline track $trackId", e)
            Result.failure(e)
        }
    }

    suspend fun getLocalAudioPath(trackId: String): String? = withContext(Dispatchers.IO) {
        val existing = dao.getById(trackId) ?: return@withContext null
        val file = File(existing.localAudioPath)
        if (file.exists() && file.length() > 0L) file.absolutePath else null
    }

    companion object {
        private const val TAG = "DownloadRepository"
    }
}
