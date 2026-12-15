package com.example.data.remote

import android.util.Log
import com.example.model.Track
import com.squareup.moshi.Moshi
import kotlinx.coroutines.CancellationException
import okhttp3.Cache
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit

class MusicCatalogRepository(
    private val cacheDir: File? = null,
) {
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .apply {
                if (cacheDir != null) {
                    cache(Cache(File(cacheDir, "audius_http_cache"), 15L * 1024L * 1024L))
                }
            }
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder().build()
    }

    private val primaryApi: AudiusApiService by lazy {
        createService(PRIMARY_HOST)
    }

    private val fallbackApi: AudiusApiService by lazy {
        createService(FALLBACK_HOST)
    }

    private fun createService(baseUrl: String): AudiusApiService {
        return Retrofit.Builder()
            .baseUrl("$baseUrl/")
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AudiusApiService::class.java)
    }

    suspend fun fetchTrendingTracks(genre: String? = null, limit: Int = 25): Result<List<Track>> {
        return executeWithFallback { api, host ->
            val cleanGenre = genre?.takeIf { it.isNotBlank() && it != "Tous" }
            api.getTrendingTracks(limit = limit, genre = cleanGenre)
                .data
                .mapNotNull { it.toDomainTrack(host) }
                .filter { it.durationSec >= 20 }
        }
    }

    suspend fun searchTracks(query: String, limit: Int = 25): Result<List<Track>> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return Result.success(emptyList())
        return executeWithFallback { api, host ->
            api.searchTracks(query = trimmed, limit = limit)
                .data
                .mapNotNull { it.toDomainTrack(host) }
                .filter { it.durationSec >= 15 }
        }
    }

    private suspend fun <T> executeWithFallback(
        block: suspend (AudiusApiService, String) -> T
    ): Result<T> {
        return try {
            Result.success(block(primaryApi, PRIMARY_HOST))
        } catch (e: CancellationException) {
            throw e
        } catch (primaryError: Exception) {
            Log.w(TAG, "Primary Audius host failed, trying discovery fallback", primaryError)
            try {
                Result.success(block(fallbackApi, FALLBACK_HOST))
            } catch (e: CancellationException) {
                throw e
            } catch (fallbackError: Exception) {
                Log.e(TAG, "All Audius hosts failed", fallbackError)
                Result.failure(fallbackError)
            }
        }
    }

    companion object {
        private const val TAG = "MusicCatalogRepo"
        private const val PRIMARY_HOST = "https://api.audius.co"
        private const val FALLBACK_HOST = "https://discoveryprovider.audius.co"
    }
}
