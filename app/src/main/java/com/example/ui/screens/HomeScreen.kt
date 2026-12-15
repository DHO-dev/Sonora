package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.RecommendedMix
import com.example.model.Track
import com.example.model.UiState
import com.example.model.UserPlaylist
import com.example.player.PlayerUiState
import com.example.ui.components.TrackCoverImage
import com.example.ui.components.TrackListItem
import com.example.ui.theme.MixPalette
import java.util.Calendar

@Composable
fun HomeScreen(
    offlineModeEnabled: Boolean,
    likedTracksCount: Int,
    downloadedTracks: List<Track>,
    playlistsState: UiState<List<UserPlaylist>>,
    recommendedMixesState: UiState<List<RecommendedMix>>,
    recentHistory: List<Track>,
    trendingTracksState: UiState<List<Track>>,
    selectedGenre: String,
    likedTrackIds: Set<String>,
    activeDownloads: Map<String, Float>,
    playerState: PlayerUiState,
    onGenreSelected: (String) -> Unit,
    onRefreshMixes: () -> Unit,
    onOpenTasteEditor: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDownloadMix: (List<Track>) -> Unit,
    onAddToPlaylist: (Track) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onOpenLikedTab: () -> Unit,
    onOpenDownloadsTab: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val greeting = remember {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when {
            hour < 12 -> "Bonjour"
            hour < 18 -> "Bon après-midi"
            else -> "Bonsoir"
        }
    }

    val genres = remember {
        listOf("Tous", "Electronic", "Hip-Hop/Rap", "Lo-Fi", "Pop", "House", "Chill", "R&B/Soul")
    }

    var selectedMixForSheet by remember { mutableStateOf<RecommendedMix?>(null) }

    val playlists = (playlistsState as? UiState.Success)?.data.orEmpty()

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.background,
                    ),
                    endY = 650f,
                )
            ),
        contentPadding = PaddingValues(bottom = 120.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = greeting,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f),
                            shape = CircleShape,
                        ) {
                            Text(
                                text = "100% Gratuit",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                        if (offlineModeEnabled) {
                            Surface(
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                shape = CircleShape,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WifiOff,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = "Hors ligne",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                            }
                        }
                    }
                }

                IconButton(
                    onClick = onOpenTasteEditor,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("edit_tastes_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = "Personnaliser mes goûts",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        // Quick-access 2-column grid (Liked, Offline, Playlists)
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    QuickTileCard(
                        title = "Titres aimés ($likedTracksCount)",
                        icon = Icons.Rounded.Favorite,
                        accentColor = MaterialTheme.colorScheme.primary,
                        onClick = onOpenLikedTab,
                        modifier = Modifier.weight(1f),
                    )
                    QuickTileCard(
                        title = "Hors ligne (${downloadedTracks.size})",
                        icon = Icons.Rounded.DownloadForOffline,
                        accentColor = MaterialTheme.colorScheme.secondary,
                        onClick = onOpenDownloadsTab,
                        modifier = Modifier.weight(1f),
                    )
                }

                val quickPlaylists = playlists.take(4).chunked(2)
                quickPlaylists.forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { playlist ->
                            QuickPlaylistTile(
                                playlist = playlist,
                                onClick = { onOpenPlaylist(playlist.id) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Personalized AI Taste Mixes
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Conçus selon vos goûts",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                IconButton(
                    onClick = onRefreshMixes,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("refresh_mixes_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Actualiser les recommandations",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))

            when (recommendedMixesState) {
                UiState.Loading -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeWidth = 2.5.dp,
                        )
                        Text(
                            text = "Préparation de vos mixes sur mesure…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                is UiState.Error -> {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = recommendedMixesState.message,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(onClick = onRefreshMixes) {
                                Text("Réessayer")
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(recommendedMixesState.data, key = { it.id }) { mix ->
                            MixRecommendationCard(
                                mix = mix,
                                onClick = { selectedMixForSheet = mix },
                                onQuickPlay = {
                                    mix.tracks.firstOrNull()?.let { first ->
                                        onPlayTrack(first, mix.tracks)
                                    }
                                },
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(22.dp))
        }

        // Recent Listening History
        if (recentHistory.isNotEmpty()) {
            item {
                Text(
                    text = "Écoutés récemment",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(recentHistory.take(10), key = { it.id }) { track ->
                        Column(
                            modifier = Modifier
                                .width(126.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onPlayTrack(track, recentHistory) }
                                .padding(4.dp),
                        ) {
                            TrackCoverImage(
                                artworkUrl = track.artworkUrl,
                                localCoverPath = track.localCoverPath,
                                contentDescription = track.title,
                                size = 118.dp,
                                cornerRadius = 12.dp,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = track.artistName,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(22.dp))
            }
        }

        // Trending / Offline Catalog
        item {
            Text(
                text = if (offlineModeEnabled) "Votre musique hors ligne" else "Tendances gratuites",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            if (!offlineModeEnabled) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(genres) { genre ->
                        FilterChip(
                            selected = selectedGenre == genre,
                            onClick = { onGenreSelected(genre) },
                            label = { Text(genre) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        if (offlineModeEnabled) {
            if (downloadedTracks.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(40.dp),
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Aucun titre téléchargé pour l'instant",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Désactivez le mode hors ligne pour télécharger vos morceaux préférés.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(downloadedTracks, key = { "offline_${it.id}" }) { track ->
                    TrackListItem(
                        track = track,
                        isCurrentlyPlaying = playerState.currentTrack?.id == track.id,
                        isPlayingActive = playerState.isPlaying,
                        isLiked = track.id in likedTrackIds,
                        downloadProgress = activeDownloads[track.id],
                        onPlayClick = { onPlayTrack(track, downloadedTracks) },
                        onLikeClick = { onToggleLike(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onAddToPlaylistClick = { onAddToPlaylist(track) },
                    )
                }
            }
        } else {
            when (trendingTracksState) {
                UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = trendingTracksState.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Button(onClick = { onGenreSelected(selectedGenre) }) {
                                    Text("Réessayer")
                                }
                            }
                        }
                    }
                }
                is UiState.Success -> {
                    val tracks = trendingTracksState.data
                    items(tracks, key = { it.id }) { track ->
                        TrackListItem(
                            track = track,
                            isCurrentlyPlaying = playerState.currentTrack?.id == track.id,
                            isPlayingActive = playerState.isPlaying,
                            isLiked = track.id in likedTrackIds,
                            downloadProgress = activeDownloads[track.id],
                            onPlayClick = { onPlayTrack(track, tracks) },
                            onLikeClick = { onToggleLike(track) },
                            onDownloadClick = { onDownloadTrack(track) },
                            onAddToPlaylistClick = { onAddToPlaylist(track) },
                        )
                    }
                }
            }
        }
    }

    selectedMixForSheet?.let { mix ->
        MixDetailSheet(
            mix = mix,
            likedTrackIds = likedTrackIds,
            activeDownloads = activeDownloads,
            playerState = playerState,
            onDismiss = { selectedMixForSheet = null },
            onPlayTrack = onPlayTrack,
            onToggleLike = onToggleLike,
            onDownloadTrack = onDownloadTrack,
            onDownloadAll = { onDownloadMix(mix.tracks) },
            onAddToPlaylist = onAddToPlaylist,
        )
    }
}

@Composable
private fun QuickTileCard(
    title: String,
    icon: ImageVector,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .background(accentColor.copy(alpha = 0.22f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@Composable
private fun QuickPlaylistTile(
    playlist: UserPlaylist,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = modifier
            .height(56.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!playlist.coverArtUrl.isNullOrBlank()) {
                TrackCoverImage(
                    artworkUrl = playlist.coverArtUrl,
                    contentDescription = playlist.name,
                    size = 56.dp,
                    cornerRadius = 0.dp,
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(MaterialTheme.colorScheme.surfaceContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LibraryMusic,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = playlist.name,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 8.dp),
            )
        }
    }
}

@Composable
private fun MixRecommendationCard(
    mix: RecommendedMix,
    onClick: () -> Unit,
    onQuickPlay: () -> Unit,
) {
    val colors = MixPalette[mix.accentColorIndex % MixPalette.size]
    val firstArt = mix.tracks.firstOrNull()?.artworkUrl.orEmpty()

    Box(
        modifier = Modifier
            .width(210.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(Brush.linearGradient(colors))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(14.dp)
            .testTag("mix_card_${mix.id}"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top,
            ) {
                TrackCoverImage(
                    artworkUrl = firstArt,
                    contentDescription = mix.title,
                    size = 76.dp,
                    cornerRadius = 12.dp,
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onQuickPlay),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = "Lire ${mix.title}",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = mix.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = mix.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Text(
                text = "${mix.genre} • ${mix.tracks.size} titres",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MixDetailSheet(
    mix: RecommendedMix,
    likedTrackIds: Set<String>,
    activeDownloads: Map<String, Float>,
    playerState: PlayerUiState,
    onDismiss: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onToggleLike: (Track) -> Unit,
    onDownloadTrack: (Track) -> Unit,
    onDownloadAll: () -> Unit,
    onAddToPlaylist: (Track) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 24.dp),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = mix.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = mix.reason.ifBlank { mix.subtitle },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = {
                            mix.tracks.firstOrNull()?.let { onPlayTrack(it, mix.tracks) }
                        },
                        shape = CircleShape,
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Écouter", fontWeight = FontWeight.Bold)
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onDownloadAll),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DownloadForOffline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Tout hors ligne",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(mix.tracks, key = { it.id }) { track ->
                    TrackListItem(
                        track = track,
                        isCurrentlyPlaying = playerState.currentTrack?.id == track.id,
                        isPlayingActive = playerState.isPlaying,
                        isLiked = track.id in likedTrackIds,
                        downloadProgress = activeDownloads[track.id],
                        onPlayClick = { onPlayTrack(track, mix.tracks) },
                        onLikeClick = { onToggleLike(track) },
                        onDownloadClick = { onDownloadTrack(track) },
                        onAddToPlaylistClick = { onAddToPlaylist(track) },
                    )
                }
            }
        }
    }
}
