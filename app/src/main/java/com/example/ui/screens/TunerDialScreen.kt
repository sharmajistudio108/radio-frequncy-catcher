package com.example.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.PlaybackStatus
import com.example.ui.components.CustomStreamUrlDialog
import com.example.ui.components.LiveSignalSpectrum
import com.example.ui.components.StationArtwork
import com.example.ui.theme.AmberGlow
import com.example.ui.theme.ElectricMint
import com.example.viewmodel.RadioUiState
import java.util.Locale

@Composable
fun TunerDialScreen(
    uiState: RadioUiState,
    onDialMoved: (Float) -> Unit,
    onCatchAtDial: (Float) -> Unit,
    onScanRandom: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onTuneCustomUrl: (String, String) -> Unit,
    bottomContentPadding: Dp
) {
    var showCustomDialog by remember { mutableStateOf(false) }

    if (showCustomDialog) {
        CustomStreamUrlDialog(
            onDismiss = { showCustomDialog = false },
            onTuneUrl = { name, url ->
                showCustomDialog = false
                onTuneCustomUrl(name, url)
            }
        )
    }

    val isPlaying = uiState.playbackStatus == PlaybackStatus.PLAYING
    val isBuffering = uiState.playbackStatus == PlaybackStatus.BUFFERING

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = bottomContentPadding + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Analog Frequency Tuner",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Drag the FM band (87.5 – 108.0 MHz) to catch live radio frequencies",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Dial Deck Card
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                    border = androidx.compose.foundation.BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f", uiState.dialFrequencyMhz),
                                style = MaterialTheme.typography.displaySmall.copy(
                                    color = ElectricMint
                                )
                            )
                            Text(
                                text = "MHz FM",
                                style = MaterialTheme.typography.titleMedium,
                                color = AmberGlow,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        // Custom Canvas Frequency Scale & Needle
                        val tickColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        val needleColor = AmberGlow
                        val bandFraction = ((uiState.dialFrequencyMhz - 87.5f) / (108.0f - 87.5f)).coerceIn(0f, 1f)

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(64.dp)
                        ) {
                            val totalTicks = 41
                            val spacing = size.width / (totalTicks - 1)
                            for (i in 0 until totalTicks) {
                                val x = i * spacing
                                val isMajor = i % 5 == 0
                                val topY = if (isMajor) 12.dp.toPx() else 24.dp.toPx()
                                val botY = size.height - 8.dp.toPx()
                                drawLine(
                                    color = if (isMajor) ElectricMint.copy(alpha = 0.7f) else tickColor,
                                    start = Offset(x, topY),
                                    end = Offset(x, botY),
                                    strokeWidth = if (isMajor) 2.5.dp.toPx() else 1.3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }

                            val needleX = bandFraction * size.width
                            drawLine(
                                color = needleColor,
                                start = Offset(needleX, 0f),
                                end = Offset(needleX, size.height),
                                strokeWidth = 3.5.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }

                        Slider(
                            value = uiState.dialFrequencyMhz,
                            onValueChange = onDialMoved,
                            onValueChangeFinished = { onCatchAtDial(uiState.dialFrequencyMhz) },
                            valueRange = 87.5f..108.0f,
                            colors = SliderDefaults.colors(
                                thumbColor = AmberGlow,
                                activeTrackColor = ElectricMint
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("fm_dial_slider")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    val next = (uiState.dialFrequencyMhz - 0.7f).coerceAtLeast(87.5f)
                                    onCatchAtDial(next)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.FastRewind, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Seek -")
                            }

                            FilledIconButton(
                                onClick = onTogglePlayPause,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("tuner_play_pause_button")
                            ) {
                                if (isBuffering) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.5.dp
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = stringResource(R.string.cd_play_pause),
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = {
                                    val next = (uiState.dialFrequencyMhz + 0.7f).coerceAtMost(108.0f)
                                    onCatchAtDial(next)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Seek +")
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Default.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            // Now Locked Signal Card
            item {
                val station = uiState.currentStation
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (station != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                StationArtwork(
                                    faviconUrl = station.faviconUrl,
                                    stationName = station.name,
                                    size = 56.dp
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = station.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = uiState.liveTrackTitle ?: "${station.country} • ${station.tags}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = "No station locked yet. Slide the dial or scan to catch a live signal!",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }

                        LiveSignalSpectrum(
                            isActive = isPlaying,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(36.dp)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onScanRandom,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("tuner_scan_random_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Radar, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Scan Random")
                            }
                            FilledTonalButton(
                                onClick = { showCustomDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("tuner_custom_url_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tune URL")
                            }
                        }
                    }
                }
            }
        }
    }
}
