package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.PlaybackStatus
import com.example.model.RadioStation
import com.example.ui.components.StationRowCard
import com.example.viewmodel.RadioUiState

@Composable
fun SavedStationsScreen(
    uiState: RadioUiState,
    onPlayStation: (RadioStation) -> Unit,
    onToggleFavorite: (RadioStation) -> Unit,
    bottomContentPadding: Dp
) {
    val isPlaying = uiState.playbackStatus == PlaybackStatus.PLAYING ||
        uiState.playbackStatus == PlaybackStatus.BUFFERING

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 840.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = "Saved & Recent Radio",
                    style = MaterialTheme.typography.headlineMedium
                )
            }

            if (uiState.favorites.isEmpty() && uiState.recents.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp, horizontal = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.FavoriteBorder,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "No saved stations yet",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Tap the heart icon on any station in Discover or tune a custom stream URL to keep it handy here.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (uiState.favorites.isNotEmpty()) {
                item {
                    Text(
                        text = "Favorites (${uiState.favorites.size})",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(uiState.favorites, key = { "fav_${it.id}_${it.streamUrl}" }) { station ->
                    StationRowCard(
                        station = station,
                        isCurrent = uiState.currentStation?.id == station.id,
                        isPlaying = isPlaying,
                        isFavorite = true,
                        onPlay = { onPlayStation(station) },
                        onToggleFavorite = { onToggleFavorite(station) }
                    )
                }
            }

            if (uiState.recents.isNotEmpty()) {
                item {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Recently Caught",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                items(uiState.recents, key = { "rec_${it.id}_${it.streamUrl}" }) { station ->
                    val isFav = uiState.favorites.any { it.id == station.id || it.streamUrl == station.streamUrl }
                    StationRowCard(
                        station = station,
                        isCurrent = uiState.currentStation?.id == station.id,
                        isPlaying = isPlaying,
                        isFavorite = isFav,
                        onPlay = { onPlayStation(station) },
                        onToggleFavorite = { onToggleFavorite(station) }
                    )
                }
            }
        }
    }
}
