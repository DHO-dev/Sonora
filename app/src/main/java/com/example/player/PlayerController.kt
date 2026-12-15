package com.example.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.example.data.remote.DownloadRepository
import com.example.model.Track
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File

data class PlayerUiState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val errorMessage: String? = null,
)

class PlayerController(
    context: Context,
    private val downloadRepository: DownloadRepository,
    private val onTrackStarted: (Track) -> Unit,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var mediaController: MediaController? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(PlayerUiState())
    val state: StateFlow<PlayerUiState> = _state.asStateFlow()

    private val playerListener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(isPlaying = isPlaying) }
            if (isPlaying) startProgressPolling() else stopProgressPolling()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            val buffering = playbackState == Player.STATE_BUFFERING
            val duration = mediaController?.duration?.takeIf { it > 0 } ?: 0L
            _state.update {
                it.copy(
                    isBuffering = buffering,
                    durationMs = if (duration > 0L) duration else it.durationMs
                )
            }
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val controller = mediaController ?: return
            val idx = controller.currentMediaItemIndex
            val queue = _state.value.queue
            val transitionedTrack = queue.getOrNull(idx)
            if (transitionedTrack != null) {
                val dur = controller.duration.takeIf { it > 0L }
                    ?: (transitionedTrack.durationSec * 1000L)
                _state.update {
                    it.copy(
                        currentTrack = transitionedTrack,
                        currentIndex = idx,
                        positionMs = 0L,
                        durationMs = dur,
                        errorMessage = null,
                    )
                }
                onTrackStarted(transitionedTrack)
            }
        }

        override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
            _state.update { it.copy(isShuffleEnabled = shuffleModeEnabled) }
        }

        override fun onRepeatModeChanged(repeatMode: Int) {
            _state.update { it.copy(repeatMode = repeatMode) }
        }

        override fun onPlayerError(error: PlaybackException) {
            Log.e(TAG, "ExoPlayer error: ${error.errorCodeName}", error)
            _state.update {
                it.copy(
                    isPlaying = false,
                    isBuffering = false,
                    errorMessage = "Impossible de lire ce morceau (${error.errorCodeName}). Vérifiez votre connexion ou téléchargez-le.",
                )
            }
        }
    }

    init {
        connectController()
    }

    private fun connectController() {
        val sessionToken = SessionToken(appContext, ComponentName(appContext, PlaybackService::class.java))
        val future = MediaController.Builder(appContext, sessionToken).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val controller = future.get()
                mediaController = controller
                controller.addListener(playerListener)
            } catch (e: Exception) {
                Log.e(TAG, "Failed to connect MediaController", e)
            }
        }, ContextCompat.getMainExecutor(appContext))
    }

    fun playTrack(track: Track, queueTracks: List<Track> = listOf(track)) {
        scope.launch {
            val controller = mediaController
            if (controller == null) {
                connectController()
                _state.update { it.copy(errorMessage = "Initialisation du lecteur audio en cours...") }
                return@launch
            }
            val effectiveQueue = if (queueTracks.any { it.id == track.id }) {
                queueTracks
            } else {
                listOf(track) + queueTracks
            }
            val startIndex = effectiveQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)

            val resolvedMediaItems = effectiveQueue.map { item ->
                val localPath = item.localAudioPath?.takeIf { File(it).exists() }
                    ?: downloadRepository.getLocalAudioPath(item.id)
                val uri = if (localPath != null) {
                    Uri.fromFile(File(localPath))
                } else {
                    Uri.parse(item.streamUrl)
                }
                val artworkUri = item.localCoverPath?.takeIf { File(it).exists() }?.let { Uri.fromFile(File(it)) }
                    ?: item.artworkUrl.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }

                val metadata = MediaMetadata.Builder()
                    .setTitle(item.title)
                    .setArtist(item.artistName)
                    .setArtworkUri(artworkUri)
                    .build()

                MediaItem.Builder()
                    .setMediaId(item.id)
                    .setUri(uri)
                    .setMediaMetadata(metadata)
                    .build()
            }

            _state.update {
                it.copy(
                    currentTrack = effectiveQueue[startIndex],
                    queue = effectiveQueue,
                    currentIndex = startIndex,
                    positionMs = 0L,
                    durationMs = effectiveQueue[startIndex].durationSec * 1000L,
                    isBuffering = true,
                    errorMessage = null,
                )
            }
            controller.setMediaItems(resolvedMediaItems, startIndex, 0L)
            controller.prepare()
            controller.play()
            onTrackStarted(effectiveQueue[startIndex])
        }
    }

    fun togglePlayPause() {
        val controller = mediaController ?: return
        if (controller.isPlaying) {
            controller.pause()
        } else {
            controller.play()
        }
    }

    fun skipNext() {
        val controller = mediaController ?: return
        if (controller.hasNextMediaItem()) {
            controller.seekToNextMediaItem()
        }
    }

    fun skipPrevious() {
        val controller = mediaController ?: return
        if (controller.currentPosition > 3500L) {
            controller.seekTo(0L)
        } else if (controller.hasPreviousMediaItem()) {
            controller.seekToPreviousMediaItem()
        } else {
            controller.seekTo(0L)
        }
    }

    fun seekTo(positionMs: Long) {
        val controller = mediaController ?: return
        controller.seekTo(positionMs.coerceAtLeast(0L))
        _state.update { it.copy(positionMs = positionMs.coerceAtLeast(0L)) }
    }

    fun toggleShuffle() {
        val controller = mediaController ?: return
        controller.shuffleModeEnabled = !controller.shuffleModeEnabled
    }

    fun cycleRepeatMode() {
        val controller = mediaController ?: return
        val next = when (controller.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        controller.repeatMode = next
    }

    fun clearError() {
        _state.update { it.copy(errorMessage = null) }
    }

    fun stopAndRelease() {
        stopProgressPolling()
        mediaController?.stop()
        mediaController?.removeListener(playerListener)
        controllerFuture?.let { MediaController.releaseFuture(it) }
        mediaController = null
        controllerFuture = null
        _state.value = PlayerUiState()
    }

    private fun startProgressPolling() {
        if (progressJob?.isActive == true) return
        progressJob = scope.launch {
            while (isActive) {
                val controller = mediaController
                if (controller != null) {
                    val pos = controller.currentPosition.coerceAtLeast(0L)
                    val dur = controller.duration.takeIf { it > 0L } ?: _state.value.durationMs
                    _state.update { it.copy(positionMs = pos, durationMs = dur) }
                }
                delay(400L)
            }
        }
    }

    private fun stopProgressPolling() {
        progressJob?.cancel()
        progressJob = null
    }

    companion object {
        private const val TAG = "PlayerController"
    }
}
