package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.AiRecommendationService
import com.example.data.local.LocalMusicLibraryRepository
import com.example.data.local.OfflinePreferences
import com.example.data.remote.DownloadRepository
import com.example.data.remote.MusicCatalogRepository
import com.example.model.RecommendedMix
import com.example.model.Track
import com.example.model.UiState
import com.example.model.UserPlaylist
import com.example.player.PlayerController
import com.example.player.PlayerUiState
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SonoraViewModel(
    private val libraryRepository: LocalMusicLibraryRepository,
    private val catalogRepository: MusicCatalogRepository,
    private val downloadRepository: DownloadRepository,
    private val aiRecommendationService: AiRecommendationService,
    private val offlinePreferences: OfflinePreferences,
    val playerController: PlayerController,
) : ViewModel() {

    private val _toastMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessages: SharedFlow<String> = _toastMessages.asSharedFlow()

    val playerState: StateFlow<PlayerUiState> = playerController.state

    val activeDownloads: StateFlow<Map<String, Float>> = downloadRepository.activeDownloads

    val downloadedTracks: StateFlow<List<Track>> = downloadRepository.downloadedTracks
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val downloadedById: StateFlow<Map<String, Track>> = downloadedTracks
        .map { list -> list.associateBy { it.id } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val totalDownloadedBytes: StateFlow<Long> = downloadRepository.totalDownloadedBytes
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0L)

    val offlineModeEnabled: StateFlow<Boolean> = offlinePreferences.offlineModeEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val favoriteGenres: StateFlow<List<String>> = libraryRepository.favoriteGenres
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            listOf("Electronic", "Lo-Fi", "Chill")
        )

    val playlistsState: StateFlow<UiState<List<UserPlaylist>>> = libraryRepository.observePlaylists()
        .map<List<UserPlaylist>, UiState<List<UserPlaylist>>> { UiState.Success(it) }
        .catch { error -> emit(UiState.Error(error.localizedMessage ?: "Erreur playlists")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val likedTracks: StateFlow<List<Track>> =
        combine(libraryRepository.observeLikedTracks(), downloadedById) { entities, dlMap ->
            entities.map { entity ->
                val dl = dlMap[entity.trackId]
                entity.toTrack(dl?.localAudioPath, dl?.localCoverPath)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val likedTrackIds: StateFlow<Set<String>> = likedTracks
        .map { tracks -> tracks.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptySet())

    val recentHistory: StateFlow<List<Track>> =
        combine(libraryRepository.observeListeningHistory(), downloadedById) { entities, dlMap ->
            entities.map { entity ->
                val dl = dlMap[entity.trackId]
                entity.toTrack(dl?.localAudioPath, dl?.localCoverPath)
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedHomeGenre = MutableStateFlow("Tous")
    val selectedHomeGenre: StateFlow<String> = _selectedHomeGenre.asStateFlow()

    private val _rawTrendingTracks = MutableStateFlow<UiState<List<Track>>>(UiState.Loading)
    val trendingTracksState: StateFlow<UiState<List<Track>>> =
        combine(_rawTrendingTracks, downloadedById) { state, dlMap ->
            when (state) {
                is UiState.Success -> UiState.Success(mergeOfflineInfo(state.data, dlMap))
                is UiState.Error -> state
                UiState.Loading -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _rawSearchTracks = MutableStateFlow<UiState<List<Track>>>(UiState.Success(emptyList()))
    val searchTracksState: StateFlow<UiState<List<Track>>> =
        combine(_rawSearchTracks, downloadedById) { state, dlMap ->
            when (state) {
                is UiState.Success -> UiState.Success(mergeOfflineInfo(state.data, dlMap))
                is UiState.Error -> state
                UiState.Loading -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    private val _rawRecommendedMixes = MutableStateFlow<UiState<List<RecommendedMix>>>(UiState.Loading)
    val recommendedMixesState: StateFlow<UiState<List<RecommendedMix>>> =
        combine(_rawRecommendedMixes, downloadedById) { state, dlMap ->
            when (state) {
                is UiState.Success -> UiState.Success(
                    state.data.map { mix ->
                        mix.copy(tracks = mergeOfflineInfo(mix.tracks, dlMap))
                    }
                )
                is UiState.Error -> state
                UiState.Loading -> UiState.Loading
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    init {
        loadTrending("Tous")
        refreshAiRecommendations()
        viewModelScope.launch {
            playerController.state
                .mapNotNull { it.currentTrack }
                .distinctUntilChanged { a, b -> a.id == b.id }
                .drop(0)
                .collect { startedTrack ->
                    libraryRepository.recordListeningHistory(startedTrack)
                }
        }
    }

    fun observePlaylistTracks(playlistId: String): Flow<UiState<List<Track>>> {
        return libraryRepository.observePlaylistTracks(playlistId)
            .combine(downloadedById) { entities, dlMap ->
                entities.map { entity ->
                    val dl = dlMap[entity.trackId]
                    entity.toTrack(dl?.localAudioPath, dl?.localCoverPath)
                }
            }
            .map<List<Track>, UiState<List<Track>>> { UiState.Success(it) }
            .catch { error -> emit(UiState.Error(error.localizedMessage ?: "Erreur chargement playlist")) }
    }

    fun loadTrending(genre: String = _selectedHomeGenre.value) {
        _selectedHomeGenre.value = genre
        viewModelScope.launch {
            _rawTrendingTracks.value = UiState.Loading
            val result = catalogRepository.fetchTrendingTracks(genre = genre, limit = 25)
            _rawTrendingTracks.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { err ->
                    UiState.Error(err.localizedMessage ?: "Erreur réseau lors du chargement des tendances.")
                }
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
        if (query.isBlank()) {
            _rawSearchTracks.value = UiState.Success(emptyList())
        }
    }

    fun executeSearch(query: String = _searchQuery.value) {
        val clean = query.trim()
        _searchQuery.value = query
        if (clean.isEmpty()) {
            _rawSearchTracks.value = UiState.Success(emptyList())
            return
        }
        viewModelScope.launch {
            _rawSearchTracks.value = UiState.Loading
            val result = catalogRepository.searchTracks(clean, limit = 25)
            _rawSearchTracks.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { err ->
                    UiState.Error(err.localizedMessage ?: "Recherche indisponible hors ligne.")
                }
            )
        }
    }

    fun refreshAiRecommendations() {
        viewModelScope.launch {
            _rawRecommendedMixes.value = UiState.Loading
            val profileGenres = favoriteGenres.value
            val liked = likedTracks.value
            val history = recentHistory.value

            val blueprintResult = aiRecommendationService.generatePersonalizedMixBlueprints(
                favoriteGenres = profileGenres,
                likedTracks = liked,
                recentHistory = history,
            )

            blueprintResult.fold(
                onSuccess = { mixes ->
                    val hydratedMixes = coroutineScope {
                        mixes.map { mix ->
                            async {
                                val tracks = catalogRepository.searchTracks(mix.searchQuery, limit = 10)
                                    .getOrElse {
                                        catalogRepository.fetchTrendingTracks(genre = mix.genre, limit = 10)
                                            .getOrDefault(emptyList())
                                    }
                                mix.copy(tracks = tracks)
                            }
                        }.awaitAll()
                    }.filter { it.tracks.isNotEmpty() }

                    if (hydratedMixes.isEmpty()) {
                        _rawRecommendedMixes.value = UiState.Error(
                            "Aucun morceau trouvé pour les mixes. Vérifiez votre connexion."
                        )
                    } else {
                        _rawRecommendedMixes.value = UiState.Success(hydratedMixes)
                    }
                },
                onFailure = { err ->
                    _rawRecommendedMixes.value = UiState.Error(
                        err.localizedMessage ?: "Impossible de générer les mixes IA."
                    )
                }
            )
        }
    }

    fun updateFavoriteGenres(genres: List<String>) {
        viewModelScope.launch {
            val result = libraryRepository.updateFavoriteGenres(genres)
            result.onSuccess {
                _toastMessages.tryEmit("Vos goûts musicaux ont été mis à jour")
                refreshAiRecommendations()
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Erreur lors de la sauvegarde des goûts")
            }
        }
    }

    fun playTrack(track: Track, queue: List<Track> = listOf(track)) {
        val isOfflineOnly = offlineModeEnabled.value
        val dlMap = downloadedById.value
        val resolvedTrack = dlMap[track.id] ?: track
        val resolvedQueue = mergeOfflineInfo(queue, dlMap)

        if (isOfflineOnly && !resolvedTrack.isOfflineAvailable) {
            val offlineQueue = resolvedQueue.filter { it.isOfflineAvailable }
            if (offlineQueue.isEmpty()) {
                _toastMessages.tryEmit("Mode hors ligne actif : téléchargez ce titre pour l'écouter sans réseau.")
                return
            }
        }

        val finalQueue = if (isOfflineOnly) {
            resolvedQueue.filter { it.isOfflineAvailable }.ifEmpty { listOf(resolvedTrack) }
        } else {
            resolvedQueue
        }

        playerController.playTrack(resolvedTrack, finalQueue)
    }

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val currentlyLiked = track.id in likedTrackIds.value
            val result = libraryRepository.toggleLikeTrack(track, currentlyLiked)
            result.onSuccess { nowLiked ->
                _toastMessages.tryEmit(if (nowLiked) "Ajouté aux titres aimés" else "Retiré des titres aimés")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Impossible de modifier le favori")
            }
        }
    }

    fun downloadTrack(track: Track) {
        if (track.isOfflineAvailable || track.id in activeDownloads.value) return
        viewModelScope.launch {
            _toastMessages.tryEmit("Téléchargement de « ${track.title} »…")
            val result = downloadRepository.downloadTrack(track)
            result.onSuccess {
                _toastMessages.tryEmit("« ${track.title} » disponible hors ligne")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Échec du téléchargement")
            }
        }
    }

    fun downloadPlaylist(tracks: List<Track>) {
        val pending = tracks.filter { !it.isOfflineAvailable && it.id !in activeDownloads.value }
        if (pending.isEmpty()) {
            _toastMessages.tryEmit("Tous les titres sont déjà disponibles hors ligne")
            return
        }
        viewModelScope.launch {
            _toastMessages.tryEmit("Téléchargement de ${pending.size} titres pour l'écoute hors ligne…")
            var successCount = 0
            for (track in pending) {
                if (downloadRepository.downloadTrack(track).isSuccess) {
                    successCount++
                }
            }
            _toastMessages.tryEmit("$successCount/${pending.size} titres téléchargés hors ligne")
        }
    }

    fun removeDownload(trackId: String) {
        viewModelScope.launch {
            downloadRepository.removeDownload(trackId).onSuccess {
                _toastMessages.tryEmit("Titre supprimé du stockage hors ligne")
            }
        }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            offlinePreferences.setOfflineMode(enabled)
            _toastMessages.tryEmit(
                if (enabled) "Mode hors ligne activé" else "Mode streaming en ligne activé"
            )
        }
    }

    fun createPlaylist(name: String, description: String, initialTrack: Track? = null) {
        viewModelScope.launch {
            libraryRepository.createPlaylist(name, description).onSuccess { newId ->
                if (initialTrack != null) {
                    libraryRepository.addTrackToPlaylist(newId, initialTrack)
                }
                _toastMessages.tryEmit("Playlist « $name » créée")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Impossible de créer la playlist")
            }
        }
    }

    fun renamePlaylist(playlistId: String, name: String, description: String) {
        viewModelScope.launch {
            libraryRepository.renamePlaylist(playlistId, name, description).onSuccess {
                _toastMessages.tryEmit("Playlist mise à jour")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Impossible de renommer la playlist")
            }
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            libraryRepository.deletePlaylist(playlistId).onSuccess {
                _toastMessages.tryEmit("Playlist supprimée")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Impossible de supprimer la playlist")
            }
        }
    }

    fun addTrackToPlaylist(playlistId: String, playlistName: String, track: Track) {
        viewModelScope.launch {
            libraryRepository.addTrackToPlaylist(playlistId, track).onSuccess { added ->
                _toastMessages.tryEmit(
                    if (added) "Ajouté à « $playlistName »" else "Déjà présent dans « $playlistName »"
                )
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Impossible d'ajouter à la playlist")
            }
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, trackId: String) {
        viewModelScope.launch {
            libraryRepository.removeTrackFromPlaylist(playlistId, trackId).onSuccess {
                _toastMessages.tryEmit("Titre retiré de la playlist")
            }.onFailure { err ->
                _toastMessages.tryEmit(err.localizedMessage ?: "Impossible de retirer le titre")
            }
        }
    }

    private fun mergeOfflineInfo(tracks: List<Track>, dlMap: Map<String, Track>): List<Track> {
        return tracks.map { track ->
            val dl = dlMap[track.id]
            if (dl != null) {
                track.copy(localAudioPath = dl.localAudioPath, localCoverPath = dl.localCoverPath)
            } else {
                track
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        playerController.stopAndRelease()
    }
}
