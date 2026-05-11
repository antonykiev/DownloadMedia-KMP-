package com.media.downloader.app.ui

import androidx.compose.ui.window.ComposeUIViewController
import com.media.downloader.feature.history.presentation.DownloadHistoryViewModel
import com.media.downloader.feature.history.presentation.DownloadedMediaPlaybackController
import com.media.downloader.feature.pasteurl.presentation.PasteUrlViewModel
import platform.UIKit.UIViewController

fun MainViewController(
    pasteUrlViewModel: PasteUrlViewModel,
    downloadHistoryViewModel: DownloadHistoryViewModel,
    playbackController: DownloadedMediaPlaybackController,
): UIViewController = ComposeUIViewController {
    MediaDownloaderApp(
        pasteUrlViewModel = pasteUrlViewModel,
        downloadHistoryViewModel = downloadHistoryViewModel,
        playbackController = playbackController,
    )
}
