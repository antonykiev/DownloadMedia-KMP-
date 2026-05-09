package com.media.downloader

import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.media.downloader.app.di.AndroidAppGraph
import com.media.downloader.app.ui.MediaDownloaderAndroidApp
import com.media.downloader.feature.history.presentation.DownloadHistoryViewModel
import com.media.downloader.feature.pasteurl.presentation.PasteUrlViewModel
import dev.zacsweers.metro.createGraphFactory

class MainActivity : ComponentActivity() {
    private val appGraph: AndroidAppGraph by lazy(LazyThreadSafetyMode.NONE) {
        createGraphFactory<AndroidAppGraph.Factory>().create(application as Application)
    }

    private val pasteUrlViewModel: PasteUrlViewModel by viewModels {
        MetroViewModelFactory(PasteUrlViewModel::class.java) {
            appGraph.pasteUrlViewModel
        }
    }

    private val downloadHistoryViewModel: DownloadHistoryViewModel by viewModels {
        MetroViewModelFactory(DownloadHistoryViewModel::class.java) {
            appGraph.downloadHistoryViewModel
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        setContent {
            MediaDownloaderAndroidApp(
                pasteUrlViewModel = pasteUrlViewModel,
                downloadHistoryViewModel = downloadHistoryViewModel,
                playbackController = appGraph.downloadedMediaPlaybackController,
            )
        }
    }

    override fun onDestroy() {
        appGraph.downloadedMediaPlaybackController.release()
        super.onDestroy()
    }
}

private class MetroViewModelFactory<T : ViewModel>(
    private val expectedClass: Class<T>,
    private val creator: () -> T,
) : ViewModelProvider.Factory {

    override fun <VM : ViewModel> create(modelClass: Class<VM>): VM = createInternal(modelClass)

    override fun <VM : ViewModel> create(
        modelClass: Class<VM>,
        extras: CreationExtras,
    ): VM = createInternal(modelClass)

    private fun <VM : ViewModel> createInternal(modelClass: Class<VM>): VM {
        require(modelClass.isAssignableFrom(expectedClass)) {
            "Unknown ViewModel class: ${modelClass.name}"
        }
        @Suppress("UNCHECKED_CAST")
        return creator() as VM
    }
}
