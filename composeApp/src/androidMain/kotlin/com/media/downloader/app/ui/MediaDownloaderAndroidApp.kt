package com.media.downloader.app.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import com.media.downloader.feature.history.presentation.DownloadHistoryRoute
import com.media.downloader.feature.history.presentation.DownloadHistoryViewModel
import com.media.downloader.feature.history.presentation.DownloadedMediaPlaybackController
import com.media.downloader.feature.pasteurl.presentation.PasteUrlRoute
import com.media.downloader.feature.pasteurl.presentation.PasteUrlViewModel

private val MediaDownloaderColors = lightColorScheme(
    primary = Color(0xFF7A3914),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9C9),
    onPrimaryContainer = Color(0xFF2D1204),
    secondary = Color(0xFF695548),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF3DED1),
    onSecondaryContainer = Color(0xFF241A12),
    tertiary = Color(0xFF4A6358),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCCE9DB),
    onTertiaryContainer = Color(0xFF062018),
    background = Color(0xFFFFF8F4),
    onBackground = Color(0xFF211A16),
    surface = Color(0xFFFFF8F4),
    onSurface = Color(0xFF211A16),
    surfaceVariant = Color(0xFFF2DFD6),
    onSurfaceVariant = Color(0xFF52443D),
    outline = Color(0xFF85736B),
)

@Composable
fun MediaDownloaderTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = MediaDownloaderColors) {
        content()
    }
}

private enum class AppDestination {
    Download,
    History,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaDownloaderAndroidApp(
    pasteUrlViewModel: PasteUrlViewModel,
    downloadHistoryViewModel: DownloadHistoryViewModel,
    playbackController: DownloadedMediaPlaybackController,
) {
    var destination by rememberSaveable { mutableStateOf(AppDestination.Download) }

    MediaDownloaderTheme {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = if (destination == AppDestination.Download) {
                                "Media Downloader"
                            } else {
                                "History"
                            },
                        )
                    },
                    navigationIcon = {
                        if (destination == AppDestination.History) {
                            TextButton(
                                onClick = { destination = AppDestination.Download },
                            ) {
                                Text("Back")
                            }
                        }
                    },
                    actions = {
                        if (destination == AppDestination.Download) {
                            TextButton(
                                onClick = { destination = AppDestination.History },
                            ) {
                                Text("History")
                            }
                        }
                    },
                )
            },
        ) { innerPadding ->
            when (destination) {
                AppDestination.Download -> {
                    PasteUrlRoute(
                        viewModel = pasteUrlViewModel,
                        modifier = Modifier.padding(innerPadding),
                    )
                }

                AppDestination.History -> {
                    DownloadHistoryRoute(
                        viewModel = downloadHistoryViewModel,
                        playbackController = playbackController,
                        modifier = Modifier.padding(innerPadding),
                    )
                }
            }
        }
    }
}
