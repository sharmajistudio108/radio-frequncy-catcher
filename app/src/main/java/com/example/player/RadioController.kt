package com.example.player

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import com.example.model.PlaybackStatus
import com.example.model.RadioStation
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import okhttp3.OkHttpClient

data class PlayerRuntimeState(
    val status: PlaybackStatus = PlaybackStatus.IDLE,
    val liveTrackTitle: String? = null,
    val liveStationArtist: String? = null,
    val errorMessage: String? = null
)

class RadioController(private val context: Context) {

    private val _runtimeState = MutableStateFlow(PlayerRuntimeState())
    val runtimeState: StateFlow<PlayerRuntimeState> = _runtimeState.asStateFlow()

    private var exoPlayer: ExoPlayer? = null
    private var currentStation: RadioStation? = null

    private val playerListener = object : Player.Listener {
        override fun onPlaybackStateChanged(playbackState: Int) {
            syncStateFromPlayer()
        }

        override fun onIsPlayingChanged(isPlaying: Boolean) {
            syncStateFromPlayer()
        }

        override fun onMediaMetadataChanged(mediaMetadata: MediaMetadata) {
            val icyTitle = mediaMetadata.title?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val icyArtist = mediaMetadata.artist?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            val stationLabel = mediaMetadata.station?.toString()?.trim()?.takeIf { it.isNotEmpty() }
            _runtimeState.update { state ->
                state.copy(
                    liveTrackTitle = icyTitle ?: state.liveTrackTitle,
                    liveStationArtist = icyArtist ?: stationLabel ?: state.liveStationArtist
                )
            }
            updateNotificationIfActive()
        }

        override fun onPlayerError(error: PlaybackException) {
            _runtimeState.update {
                it.copy(
                    status = PlaybackStatus.ERROR,
                    errorMessage = "Could not catch audio stream (${error.errorCodeName}). Try another station or check network."
                )
            }
            RadioPlaybackService.stop(context)
        }
    }

    @OptIn(UnstableApi::class)
    fun connect() {
        if (exoPlayer != null) return

        val okHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .retryOnConnectionFailure(true)
            .build()

        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setUserAgent("WaveCatchRadio/1.0 (Linux; Android)")

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        exoPlayer = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .setAudioAttributes(audioAttributes, true)
            .setHandleAudioBecomingNoisy(true)
            .build()
            .apply {
                addListener(playerListener)
            }

        RadioPlaybackService.onToggleRequested = { togglePlayPause() }
        RadioPlaybackService.onStopRequested = { stopPlayback() }
    }

    fun playStation(station: RadioStation) {
        if (exoPlayer == null) connect()
        val player = exoPlayer ?: return
        currentStation = station

        val metadata = MediaMetadata.Builder()
            .setTitle(station.name)
            .setArtist(if (station.tags.isNotBlank()) station.tags else station.country)
            .setStation(station.name)
            .apply {
                if (station.faviconUrl.startsWith("http")) {
                    setArtworkUri(Uri.parse(station.faviconUrl))
                }
            }
            .build()

        val item = MediaItem.Builder()
            .setMediaId(station.id)
            .setUri(station.streamUrl)
            .setMediaMetadata(metadata)
            .build()

        _runtimeState.update {
            it.copy(
                status = PlaybackStatus.BUFFERING,
                liveTrackTitle = null,
                liveStationArtist = null,
                errorMessage = null
            )
        }

        player.setMediaItem(item)
        player.prepare()
        player.play()

        RadioPlaybackService.startOrUpdate(
            context = context,
            title = station.name,
            subtitle = "Catching live signal…",
            isPlaying = true
        )
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying || player.playbackState == Player.STATE_BUFFERING) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_IDLE && player.currentMediaItem != null) {
                player.prepare()
            }
            player.play()
        }
    }

    fun stopPlayback() {
        exoPlayer?.stop()
        _runtimeState.update {
            it.copy(
                status = PlaybackStatus.PAUSED,
                liveTrackTitle = null,
                errorMessage = null
            )
        }
        RadioPlaybackService.stop(context)
    }

    fun setVolume(volume: Float) {
        exoPlayer?.volume = volume.coerceIn(0f, 1f)
    }

    private fun syncStateFromPlayer() {
        val player = exoPlayer ?: return
        val newStatus = when {
            player.playerError != null -> PlaybackStatus.ERROR
            player.playbackState == Player.STATE_BUFFERING -> PlaybackStatus.BUFFERING
            player.isPlaying -> PlaybackStatus.PLAYING
            player.playbackState == Player.STATE_READY && !player.playWhenReady -> PlaybackStatus.PAUSED
            player.playbackState == Player.STATE_ENDED -> PlaybackStatus.PAUSED
            else -> PlaybackStatus.IDLE
        }
        _runtimeState.update {
            it.copy(
                status = newStatus,
                errorMessage = if (newStatus == PlaybackStatus.PLAYING || newStatus == PlaybackStatus.BUFFERING) null else it.errorMessage
            )
        }
        updateNotificationIfActive()
    }

    private fun updateNotificationIfActive() {
        val station = currentStation ?: return
        val state = _runtimeState.value
        val active = state.status == PlaybackStatus.PLAYING || state.status == PlaybackStatus.BUFFERING
        if (active) {
            RadioPlaybackService.startOrUpdate(
                context = context,
                title = station.name,
                subtitle = state.liveTrackTitle ?: "${station.country} • Live Radio",
                isPlaying = true
            )
        } else if (state.status == PlaybackStatus.PAUSED) {
            RadioPlaybackService.startOrUpdate(
                context = context,
                title = station.name,
                subtitle = "Paused",
                isPlaying = false
            )
        }
    }

    fun release() {
        RadioPlaybackService.onToggleRequested = null
        RadioPlaybackService.onStopRequested = null
        RadioPlaybackService.stop(context)
        exoPlayer?.removeListener(playerListener)
        exoPlayer?.release()
        exoPlayer = null
    }
}
