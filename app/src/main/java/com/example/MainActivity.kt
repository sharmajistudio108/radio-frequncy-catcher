package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.FullRadioPlayerSheet
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.SavedStationsScreen
import com.example.ui.screens.TunerDialScreen
import com.example.ui.theme.WaveCatchTheme
import com.example.viewmodel.RadioTab
import com.example.viewmodel.RadioViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WaveCatchApp()
        }
    }
}

@Composable
fun WaveCatchApp(
    viewModel: RadioViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    var askedNotificationPermission by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { _ -> }
    )

    fun ensureNotificationPermissionIfNeeded() {
        if (askedNotificationPermission) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                askedNotificationPermission = true
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    LaunchedEffect(uiState.toastMessage) {
        val msg = uiState.toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeToast()
    }

    BackHandler(enabled = uiState.activeTab != RadioTab.DISCOVER && !uiState.showFullPlayerSheet) {
        viewModel.selectTab(RadioTab.DISCOVER)
    }

    WaveCatchTheme(darkTheme = uiState.darkTheme) {
        if (uiState.showFullPlayerSheet && uiState.currentStation != null) {
            FullRadioPlayerSheet(
                uiState = uiState,
                onDismiss = { viewModel.setShowFullPlayer(false) },
                onTogglePlayPause = viewModel::togglePlayPause,
                onNext = viewModel::playNextStation,
                onPrevious = viewModel::playPreviousStation,
                onToggleFavorite = viewModel::toggleFavorite,
                onVolumeChange = viewModel::setVolume,
                onSetSleepTimer = viewModel::setSleepTimer
            )
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 720.dp

            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                snackbarHost = {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.navigationBarsPadding()
                    )
                },
                bottomBar = {
                    if (!useRail) {
                        Column(
                            modifier = Modifier
                                .navigationBarsPadding()
                        ) {
                            AnimatedVisibility(visible = uiState.currentStation != null) {
                                MiniPlayerBar(
                                    uiState = uiState,
                                    onOpenFullPlayer = { viewModel.setShowFullPlayer(true) },
                                    onTogglePlayPause = viewModel::togglePlayPause,
                                    onNextStation = viewModel::playNextStation
                                )
                            }
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.surface
                            ) {
                                NavigationBarItem(
                                    selected = uiState.activeTab == RadioTab.DISCOVER,
                                    onClick = { viewModel.selectTab(RadioTab.DISCOVER) },
                                    icon = {
                                        Icon(
                                            if (uiState.activeTab == RadioTab.DISCOVER) Icons.Filled.Public else Icons.Outlined.Public,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_discover)) },
                                    modifier = Modifier.testTag("nav_discover")
                                )
                                NavigationBarItem(
                                    selected = uiState.activeTab == RadioTab.TUNER,
                                    onClick = { viewModel.selectTab(RadioTab.TUNER) },
                                    icon = {
                                        Icon(
                                            if (uiState.activeTab == RadioTab.TUNER) Icons.Filled.Tune else Icons.Outlined.Tune,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_tuner)) },
                                    modifier = Modifier.testTag("nav_tuner")
                                )
                                NavigationBarItem(
                                    selected = uiState.activeTab == RadioTab.SAVED,
                                    onClick = { viewModel.selectTab(RadioTab.SAVED) },
                                    icon = {
                                        Icon(
                                            if (uiState.activeTab == RadioTab.SAVED) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                            contentDescription = null
                                        )
                                    },
                                    label = { Text(stringResource(R.string.tab_favorites)) },
                                    modifier = Modifier.testTag("nav_saved")
                                )
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NavigationRailItem(
                                selected = uiState.activeTab == RadioTab.DISCOVER,
                                onClick = { viewModel.selectTab(RadioTab.DISCOVER) },
                                icon = {
                                    Icon(
                                        if (uiState.activeTab == RadioTab.DISCOVER) Icons.Filled.Public else Icons.Outlined.Public,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_discover)) }
                            )
                            NavigationRailItem(
                                selected = uiState.activeTab == RadioTab.TUNER,
                                onClick = { viewModel.selectTab(RadioTab.TUNER) },
                                icon = {
                                    Icon(
                                        if (uiState.activeTab == RadioTab.TUNER) Icons.Filled.Tune else Icons.Outlined.Tune,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_tuner)) }
                            )
                            NavigationRailItem(
                                selected = uiState.activeTab == RadioTab.SAVED,
                                onClick = { viewModel.selectTab(RadioTab.SAVED) },
                                icon = {
                                    Icon(
                                        if (uiState.activeTab == RadioTab.SAVED) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = null
                                    )
                                },
                                label = { Text(stringResource(R.string.tab_favorites)) }
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                        val bottomPad = innerPadding.calculateBottomPadding()
                        when (uiState.activeTab) {
                            RadioTab.DISCOVER -> {
                                DiscoverScreen(
                                    uiState = uiState,
                                    onToggleTheme = viewModel::toggleTheme,
                                    onSelectCategory = viewModel::selectCategory,
                                    onSearchChange = viewModel::onSearchQueryChanged,
                                    onRefresh = viewModel::refreshStations,
                                    onPlayStation = { station ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.playStation(station)
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    onScanRandom = {
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.scanAndCatchRandomStation()
                                    },
                                    onTuneCustomUrl = { name, url ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.tuneCustomStreamUrl(name, url)
                                    },
                                    bottomContentPadding = bottomPad
                                )
                            }
                            RadioTab.TUNER -> {
                                TunerDialScreen(
                                    uiState = uiState,
                                    onDialMoved = viewModel::onDialMoved,
                                    onCatchAtDial = { mhz ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.catchAtDialFrequency(mhz)
                                    },
                                    onScanRandom = {
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.scanAndCatchRandomStation()
                                    },
                                    onTogglePlayPause = {
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.togglePlayPause()
                                    },
                                    onTuneCustomUrl = { name, url ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.tuneCustomStreamUrl(name, url)
                                    },
                                    bottomContentPadding = bottomPad
                                )
                            }
                            RadioTab.SAVED -> {
                                SavedStationsScreen(
                                    uiState = uiState,
                                    onPlayStation = { station ->
                                        ensureNotificationPermissionIfNeeded()
                                        viewModel.playStation(station)
                                    },
                                    onToggleFavorite = viewModel::toggleFavorite,
                                    bottomContentPadding = bottomPad
                                )
                            }
                        }

                        if (useRail && uiState.currentStation != null) {
                            MiniPlayerBar(
                                uiState = uiState,
                                onOpenFullPlayer = { viewModel.setShowFullPlayer(true) },
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onNextStation = viewModel::playNextStation,
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 12.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
