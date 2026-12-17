package com.example.ui.navigation

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.audio.SrtFormatter
import com.example.ui.components.SrtSubtitleSheet
import com.example.ui.screens.CustomVoiceScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioDashboardScreen
import com.example.ui.theme.ElectricViolet
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.WaveformCyan
import com.example.ui.viewmodel.GenerationUiState
import com.example.ui.viewmodel.StudioViewModel
import kotlinx.serialization.Serializable

@Serializable data object StudioRoute
@Serializable data object HistoryRoute
@Serializable data object CustomVoiceRoute
@Serializable data object SettingsRoute

private data class NavDestinationItem(
    val route: Any,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

@Composable
fun StudioAppRoot(
    viewModel: StudioViewModel = viewModel(),
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = backStackEntry?.destination

    val editorState by viewModel.editorState.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val recordingState by viewModel.recordingState.collectAsStateWithLifecycle()
    val historyItems by viewModel.historyItems.collectAsStateWithLifecycle()
    val customVoices by viewModel.customVoices.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()

    var pendingMp3SourcePath by remember { mutableStateOf<String?>(null) }

    val mp3ExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/mpeg"),
    ) { uri ->
        val sourcePath = pendingMp3SourcePath
        if (uri != null && sourcePath != null) {
            viewModel.exportAudioToUri(sourcePath, uri)
        }
        pendingMp3SourcePath = null
    }

    val srtExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
    ) { uri ->
        if (uri != null) {
            viewModel.exportSrtToUri(uri)
        }
    }

    fun launchMp3Export(filePath: String, title: String) {
        pendingMp3SourcePath = filePath
        val safeName = title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifEmpty { "studio_audio" }
        mp3ExportLauncher.launch("$safeName.mp3")
    }

    fun launchSrtExport(title: String) {
        val safeName = title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").trim('_').ifEmpty { "subtitles" }
        srtExportLauncher.launch("$safeName.srt")
    }

    val navItems = remember {
        listOf(
            NavDestinationItem(StudioRoute, R.string.nav_studio, Icons.Filled.GraphicEq, Icons.Outlined.GraphicEq, "nav_studio"),
            NavDestinationItem(HistoryRoute, R.string.nav_history, Icons.Filled.History, Icons.Outlined.History, "nav_history"),
            NavDestinationItem(CustomVoiceRoute, R.string.nav_custom_voice, Icons.Filled.Mic, Icons.Outlined.Mic, "nav_custom_voice"),
            NavDestinationItem(SettingsRoute, R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings, "nav_settings"),
        )
    }

    fun navigateTo(route: Any) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(containerColor = StudioSurface) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = WaveformCyan,
                                    selectedTextColor = WaveformCyan,
                                    indicatorColor = ElectricViolet.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail) {
                    NavigationRail(containerColor = StudioSurface) {
                        navItems.forEach { item ->
                            val selected = currentDestination?.hasRoute(item.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = stringResource(item.labelRes),
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(item.labelRes),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = WaveformCyan,
                                    selectedTextColor = WaveformCyan,
                                    indicatorColor = ElectricViolet.copy(alpha = 0.25f),
                                ),
                                modifier = Modifier.testTag(item.testTag),
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = StudioRoute,
                    ) {
                        composable<StudioRoute> {
                            StudioDashboardScreen(
                                editorState = editorState,
                                generationState = generationState,
                                playerState = playerState,
                                historyCount = historyItems.size,
                                isLiveAiConfigured = viewModel.isLiveAiConfigured,
                                aiStatusNoticeBn = viewModel.aiStatusNoticeBn,
                                onTitleChange = viewModel::updateTitle,
                                onInputTextChange = viewModel::updateInputText,
                                onPasteClick = viewModel::pasteFromClipboard,
                                onSampleClick = viewModel::insertSampleText,
                                onClearClick = viewModel::clearInputText,
                                onLanguageSelect = viewModel::selectLanguage,
                                onGenderFilterSelect = viewModel::selectGenderFilter,
                                onVoiceSelect = viewModel::selectVoice,
                                onPreviewVoice = viewModel::previewVoice,
                                onStyleSelect = viewModel::selectStyle,
                                onQualitySelect = viewModel::selectQuality,
                                onFormatSelect = viewModel::selectFormat,
                                onSpeedChange = viewModel::updateSpeed,
                                onVolumeChange = viewModel::updateVolume,
                                onGenerateClick = viewModel::generateAudio,
                                onCancelGenerateClick = viewModel::cancelGeneration,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onStopAudio = viewModel::stopAudio,
                                onSeekTo = viewModel::seekTo,
                                onDownloadMp3 = ::launchMp3Export,
                                onOpenSrt = viewModel::openSrtEditor,
                                onDismissBanners = viewModel::dismissBanners,
                            )
                        }
                        composable<HistoryRoute> {
                            val activeResult = (generationState as? GenerationUiState.Success)?.result
                            HistoryScreen(
                                items = historyItems,
                                playerState = playerState,
                                activeAudioResult = activeResult,
                                onPlayItem = viewModel::playHistoryItem,
                                onTogglePlayPause = viewModel::togglePlayPause,
                                onStopAudio = viewModel::stopAudio,
                                onSeekTo = viewModel::seekTo,
                                onSpeedChange = viewModel::updateSpeed,
                                onVolumeChange = viewModel::updateVolume,
                                onDownloadMp3 = { item -> launchMp3Export(item.mp3FilePath, item.title) },
                                onOpenSrt = { item ->
                                    viewModel.playHistoryItem(item)
                                    viewModel.openSrtEditor()
                                },
                                onDeleteItem = viewModel::deleteHistoryItem,
                            )
                        }
                        composable<CustomVoiceRoute> {
                            CustomVoiceScreen(
                                recordingState = recordingState,
                                playerState = playerState,
                                customVoices = customVoices,
                                hasMicPermission = viewModel::hasMicPermission,
                                onStartRecording = viewModel::startVoiceRecording,
                                onStopAndSaveRecording = viewModel::stopAndSaveVoiceRecording,
                                onImportAudioUri = viewModel::importCustomVoiceSample,
                                onPlaySample = viewModel::playCustomVoiceSample,
                                onStopPlayback = viewModel::stopAudio,
                                onDeleteSample = viewModel::deleteCustomVoiceSample,
                            )
                        }
                        composable<SettingsRoute> {
                            SettingsScreen(
                                settings = settings,
                                historyCount = historyItems.size,
                                isLiveAiConfigured = viewModel.isLiveAiConfigured,
                                onDefaultLanguageChange = viewModel::updateDefaultLanguage,
                                onDefaultQualityChange = viewModel::updateDefaultQuality,
                                onDefaultFormatChange = viewModel::updateDefaultFormat,
                                onDefaultSpeedChange = viewModel::updateDefaultSpeed,
                                onAutoSrtChange = viewModel::updateAutoSrt,
                                onClearAllHistory = viewModel::clearAllHistory,
                            )
                        }
                    }
                }
            }
        }
    }

    if (editorState.isSrtSheetVisible) {
        val activeTitle = (generationState as? GenerationUiState.Success)?.result?.title ?: "subtitles"
        SrtSubtitleSheet(
            cues = editorState.editableSrtCues,
            rawSrtText = editorState.rawSrtText.ifBlank { SrtFormatter.toSrtString(editorState.editableSrtCues) },
            onCueTextChange = viewModel::updateCueText,
            onRawSrtChange = viewModel::updateRawSrtText,
            onDownloadSrt = { launchSrtExport(activeTitle) },
            onDismiss = viewModel::closeSrtEditor,
        )
    }
}
