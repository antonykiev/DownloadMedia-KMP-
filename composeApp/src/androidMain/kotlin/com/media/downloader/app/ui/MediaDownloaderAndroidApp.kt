package com.media.downloader.app.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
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

@Composable
fun MediaDownloaderAndroidApp(viewModel: PasteUrlViewModel) {
    MediaDownloaderTheme {
        PasteUrlRoute(viewModel = viewModel)
    }
}
