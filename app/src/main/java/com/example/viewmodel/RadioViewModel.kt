package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RadioBrowserRepository
import com.example.data.RadioPrefsRepository
import com.example.model.PlaybackStatus
import com.example.model.RadioCatalog
import com.example.model.RadioCategory
import com.example.model.RadioStation
import com.example.player.RadioController
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class RadioTab {
    DISCOVER,
    TUNER,
    SAVED
}

sealed interface StationListState {
    data object Loading : StationListState
    data class Success(val stations: List<RadioStation>) : StationListState
    data class Error(val message: String) : StationListState
}

data class RadioUiState(
    val activeTab: RadioTab = RadioTab.DISCOVER,
    val darkTheme: Boolean = true,
    val selectedCategory: RadioCategory = RadioCatalog.categories.first(),
    val searchQuery: String = "",
    val stationListState: StationListState = StationListState.Loading,
    val currentStation: RadioStation? = null,
    val playbackStatus: PlaybackStatus = PlaybackStatus.IDLE,
    val liveTrackTitle: String? = null,
    val liveStationArtist: String? = null,
    val playerError: String? = null,
    val isScanning: Boolean = false,
    val dialFrequencyMhz: Float = 98.3f,
    val volume: Float = 1.0f,
    val sleepTimerRemainingSec: Int? = null,
    val favorites: List<RadioStation> = emptyList(),
    val recents: List<RadioStation> = emptyList(),
    val showFullPlayerSheet: Boolean = false,
    val toastMessage: String? = null
)

class RadioViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = RadioBrowserRepository()
    private val prefsRepo = RadioPrefsRepository(application.applicationContext)
    private val controller = RadioController(application.applicationContext)

    private val _uiState = MutableStateFlow(RadioUiState())
    val uiState: StateFlow<RadioUiState> = _uiState.asStateFlow()

    private var fetchJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var searchDebounceJob: Job? = null

    init {
        controller.connect()

        viewModelScope.launch {
            prefsRepo.prefsFlow.collect { prefs ->
                _uiState.update {
                    it.copy(
                        favorites = prefs.favorites,
                        recents = prefs.recents,
                        darkTheme = prefs.darkTheme
                    )
                }
            }
        }

        viewModelScope.launch {
            controller.runtimeState.collect { runtime ->
                _uiState.update {
                    it.copy(
                        playbackStatus = runtime.status,
                        liveTrackTitle = runtime.liveTrackTitle,
                        liveStationArtist = runtime.liveStationArtist,
                        playerError = runtime.errorMessage
                    )
                }
            }
        }

        loadStations(RadioCatalog.categories.first(), "")
    }

    fun selectTab(tab: RadioTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun toggleTheme() {
        viewModelScope.launch { prefsRepo.toggleDarkTheme() }
    }

    fun setShowFullPlayer(show: Boolean) {
        _uiState.update { it.copy(showFullPlayerSheet = show) }
    }

    fun consumeToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    fun selectCategory(category: RadioCategory) {
        searchDebounceJob?.cancel()
        _uiState.update { it.copy(selectedCategory = category, searchQuery = "") }
        loadStations(category, "")
    }

    fun onSearchQueryChanged(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
        searchDebounceJob?.cancel()
        searchDebounceJob = viewModelScope.launch {
            delay(450L)
            loadStations(_uiState.value.selectedCategory, query)
        }
    }

    fun refreshStations() {
        searchDebounceJob?.cancel()
        loadStations(_uiState.value.selectedCategory, _uiState.value.searchQuery)
    }

    private fun loadStations(category: RadioCategory, query: String) {
        fetchJob?.cancel()
        _uiState.update { it.copy(stationListState = StationListState.Loading) }
        fetchJob = viewModelScope.launch {
            val result = repo.fetchStations(category = category, searchQuery = query)
            result.onSuccess { list ->
                _uiState.update { it.copy(stationListState = StationListState.Success(list)) }
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        stationListState = StationListState.Error(
                            err.message ?: "Could not load radio stations. Check internet."
                        )
                    )
                }
            }
        }
    }

    fun playStation(station: RadioStation, frequencyHint: Float? = null) {
        val mhz = frequencyHint ?: frequencyForStation(station)
        _uiState.update {
            it.copy(
                currentStation = station,
                dialFrequencyMhz = mhz,
                playerError = null
            )
        }
        controller.playStation(station)
        viewModelScope.launch {
            prefsRepo.recordRecent(station)
            repo.registerPlayClick(station.id)
        }
    }

    fun togglePlayPause() {
        if (_uiState.value.currentStation == null) {
            scanAndCatchRandomStation()
            return
        }
        controller.togglePlayPause()
    }

    fun stopPlayback() {
        controller.stopPlayback()
        cancelSleepTimer()
    }

    fun playNextStation() {
        val list = currentPlayablePool()
        if (list.isEmpty()) {
            scanAndCatchRandomStation()
            return
        }
        val current = _uiState.value.currentStation
        val idx = list.indexOfFirst { it.id == current?.id }
        val next = if (idx >= 0) list[(idx + 1) % list.size] else list.first()
        playStation(next)
    }

    fun playPreviousStation() {
        val list = currentPlayablePool()
        if (list.isEmpty()) {
            scanAndCatchRandomStation()
            return
        }
        val current = _uiState.value.currentStation
        val idx = list.indexOfFirst { it.id == current?.id }
        val prev = if (idx > 0) list[idx - 1] else list.last()
        playStation(prev)
    }

    fun scanAndCatchRandomStation() {
        if (_uiState.value.isScanning) return
        _uiState.update { it.copy(isScanning = true) }
        viewModelScope.launch {
            val pool = currentPlayablePool()
            val picked = if (pool.size >= 3) {
                val currentId = _uiState.value.currentStation?.id
                pool.filterNot { it.id == currentId }.random()
            } else {
                repo.catchRandomStation(_uiState.value.selectedCategory).getOrNull()
            }

            _uiState.update { it.copy(isScanning = false) }
            if (picked != null) {
                playStation(picked)
                _uiState.update { it.copy(toastMessage = "Caught signal: ${picked.name}") }
            } else {
                _uiState.update { it.copy(toastMessage = "No signal caught — check internet connection") }
            }
        }
    }

    fun onDialMoved(mhz: Float) {
        val clamped = mhz.coerceIn(87.5f, 108.0f)
        _uiState.update { it.copy(dialFrequencyMhz = clamped) }
    }

    fun catchAtDialFrequency(mhz: Float) {
        val clamped = mhz.coerceIn(87.5f, 108.0f)
        val pool = currentPlayablePool()
        if (pool.isEmpty()) {
            scanAndCatchRandomStation()
            return
        }
        val ratio = (clamped - 87.5f) / (108.0f - 87.5f)
        val index = (ratio * (pool.size - 1)).toInt().coerceIn(0, pool.lastIndex)
        playStation(pool[index], frequencyHint = clamped)
    }

    fun tuneCustomStreamUrl(stationName: String, rawUrl: String): Boolean {
        val cleanedUrl = rawUrl.trim()
        if (!cleanedUrl.startsWith("http://") && !cleanedUrl.startsWith("https://")) {
            _uiState.update { it.copy(toastMessage = "Enter a valid http:// or https:// stream URL") }
            return false
        }
        val cleanedName = stationName.trim().ifBlank { "Custom Live Radio" }
        val custom = RadioStation(
            id = "custom_${cleanedUrl.hashCode()}",
            name = cleanedName,
            streamUrl = cleanedUrl,
            country = "Direct Stream",
            tags = "Live Catch • Custom URL",
            codec = "LIVE",
            bitrate = 0,
            isCustomUrl = true
        )
        playStation(custom)
        _uiState.update {
            it.copy(
                toastMessage = "Tuning into $cleanedName",
                showFullPlayerSheet = true
            )
        }
        return true
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch {
            prefsRepo.toggleFavorite(station)
        }
    }

    fun setVolume(volume: Float) {
        val v = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(volume = v) }
        controller.setVolume(v)
    }

    fun setSleepTimer(minutes: Int) {
        sleepTimerJob?.cancel()
        if (minutes <= 0) {
            _uiState.update { it.copy(sleepTimerRemainingSec = null, toastMessage = "Sleep timer off") }
            return
        }
        var remaining = minutes * 60
        _uiState.update {
            it.copy(
                sleepTimerRemainingSec = remaining,
                toastMessage = "Sleep timer set for $minutes min"
            )
        }
        sleepTimerJob = viewModelScope.launch {
            while (isActive && remaining > 0) {
                delay(1000L)
                remaining--
                _uiState.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            if (isActive) {
                controller.stopPlayback()
                _uiState.update {
                    it.copy(
                        sleepTimerRemainingSec = null,
                        toastMessage = "Sleep timer ended — radio stopped"
                    )
                }
            }
        }
    }

    private fun cancelSleepTimer() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        _uiState.update { it.copy(sleepTimerRemainingSec = null) }
    }

    private fun currentPlayablePool(): List<RadioStation> {
        return when (val s = _uiState.value.stationListState) {
            is StationListState.Success -> s.stations
            else -> _uiState.value.favorites.ifEmpty { _uiState.value.recents }
        }
    }

    private fun frequencyForStation(station: RadioStation): Float {
        val hash = (station.id.hashCode() and 0x7FFFFFFF) % 205
        return 87.5f + (hash / 10f)
    }

    override fun onCleared() {
        controller.release()
        super.onCleared()
    }
}
