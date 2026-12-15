package com.example.data.firebase

import android.util.Log
import com.example.model.RecommendedMix
import com.example.model.Track
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

class AiRecommendationService {

    private val mixesSchema = Schema.obj(
        properties = mapOf(
            "mixes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Catchy French playlist mix title (3 to 5 words)"),
                        "subtitle" to Schema.string(description = "Short French mood description (max 10 words)"),
                        "reason" to Schema.string(description = "Short French explanation referencing the user tastes"),
                        "searchQuery" to Schema.string(description = "1-2 English/international music keywords to search on Audius"),
                        "genre" to Schema.string(description = "Primary music genre name"),
                    )
                ),
                description = "Exactly 4 personalized music mixes based on the listener's taste"
            )
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = mixesSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun generatePersonalizedMixBlueprints(
        favoriteGenres: List<String>,
        likedTracks: List<Track>,
        recentHistory: List<Track>,
    ): Result<List<RecommendedMix>> {
        val genresText = favoriteGenres.ifEmpty { listOf("Electronic", "Chill", "Lo-Fi") }.joinToString(", ")
        val likedText = likedTracks.take(10).joinToString("; ") { "${it.title} - ${it.artistName} (${it.genre})" }
            .ifBlank { "Aucun titre liké pour le moment" }
        val historyText = recentHistory.take(10).joinToString("; ") { "${it.title} - ${it.artistName} (${it.genre})" }
            .ifBlank { "Première session d'écoute" }

        val prompt = """
            Tu es le curateur musical intelligent de Sonora (plateforme de streaming 100% gratuite).
            Analyse les goûts de l'utilisateur et crée exactement 4 mixes personnalisés en français.
            - Genres préférés : $genresText
            - Titres aimés récemment : $likedText
            - Historique d'écoute : $historyText
            
            Pour chaque mix :
            - title : un titre inspirant et élégant en français (ex: "Évasion Électro Nocturne", "Focus Lo-Fi Doré")
            - subtitle : description courte de l'ambiance en français
            - reason : pourquoi ce mix correspond aux goûts de l'utilisateur en français
            - searchQuery : 1 ou 2 mots-clés musicaux efficaces pour trouver de vrais morceaux sur Audius (ex: "synthwave", "deep house", "lofi chill", "afrobeats", "ambient piano")
            - genre : le genre principal (ex: "Electronic", "Lo-Fi", "Hip-Hop/Rap", "Ambient", "House", "Pop", "R&B/Soul", "Jazz")
        """.trimIndent()

        return try {
            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Réponse IA vide."))
            }
            val parsed = parseMixesJson(jsonText)
            if (parsed.isEmpty()) {
                Result.failure(IllegalStateException("Aucun mix généré."))
            } else {
                Result.success(parsed)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI mix generation timed out after fallback", e)
            Result.failure(IllegalStateException("Délai dépassé pour les recommandations IA. Réessayez."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI mix generation failed", e)
            Result.failure(e)
        }
    }

    private fun parseMixesJson(jsonString: String): List<RecommendedMix> {
        val root = JSONObject(jsonString)
        val array = root.getJSONArray("mixes")
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val title = obj.optString("title").trim()
                val subtitle = obj.optString("subtitle").trim()
                val reason = obj.optString("reason").trim()
                val searchQuery = obj.optString("searchQuery").trim()
                val genre = obj.optString("genre").trim()
                if (title.isNotBlank() && searchQuery.isNotBlank()) {
                    add(
                        RecommendedMix(
                            id = "ai_mix_$i",
                            title = title,
                            subtitle = subtitle,
                            reason = reason,
                            searchQuery = searchQuery,
                            genre = genre.ifBlank { "Electronic" },
                            accentColorIndex = i,
                        )
                    )
                }
            }
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    companion object {
        private const val TAG = "AiRecommendService"
        private const val PRIMARY_TIMEOUT_MS = 25_000L
        private const val FALLBACK_TIMEOUT_MS = 35_000L
        private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
        private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
        private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded",
        )
    }
}
