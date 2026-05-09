package com.media.downloader.app.di

import android.app.Application
import androidx.room.Room
import com.media.downloader.feature.history.data.local.RoomDownloadedMediaRepository
import com.media.downloader.feature.history.domain.repository.DownloadedMediaRepository
import com.media.downloader.feature.history.presentation.DownloadHistoryViewModel
import com.media.downloader.feature.history.presentation.DownloadedMediaPlaybackController
import com.media.downloader.feature.pasteurl.data.local.MediaDownloaderDatabase
import com.media.downloader.feature.pasteurl.data.local.RoomRecentUrlRepository
import com.media.downloader.feature.pasteurl.domain.repository.RecentUrlRepository
import com.media.downloader.feature.pasteurl.presentation.PasteUrlViewModel
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.Scope
import dev.zacsweers.metro.SingleIn

@Scope
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION)
annotation class AppScope

@DependencyGraph(AppScope::class)
interface AndroidAppGraph {
    val pasteUrlViewModel: PasteUrlViewModel
    val downloadHistoryViewModel: DownloadHistoryViewModel
    val downloadedMediaPlaybackController: DownloadedMediaPlaybackController

    @Provides
    @SingleIn(AppScope::class)
    fun provideDatabase(application: Application): MediaDownloaderDatabase =
        Room.databaseBuilder(
            application,
            MediaDownloaderDatabase::class.java,
            "media-downloader.db",
        )
            .fallbackToDestructiveMigration(true)
            .build()

    @Provides
    fun provideRecentUrlRepository(
        repository: RoomRecentUrlRepository,
    ): RecentUrlRepository = repository

    @Provides
    fun provideDownloadedMediaRepository(
        repository: RoomDownloadedMediaRepository,
    ): DownloadedMediaRepository = repository

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides application: Application): AndroidAppGraph
    }
}
