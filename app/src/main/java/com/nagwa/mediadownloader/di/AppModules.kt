package com.nagwa.mediadownloader.di

import android.content.pm.ApplicationInfo
import com.nagwa.mediadownloader.data.repository.MediaRepositoryImpl
import com.nagwa.mediadownloader.datasource.local.LocalFileStorageDataSource
import com.nagwa.mediadownloader.datasource.local.LocalFileStorageDataSourceImpl
import com.nagwa.mediadownloader.datasource.local.LocalMediaAssetDataSource
import com.nagwa.mediadownloader.datasource.local.LocalMediaAssetDataSourceImpl
import com.nagwa.mediadownloader.datasource.remote.RemoteMediaDownloadDataSource
import com.nagwa.mediadownloader.datasource.remote.RemoteMediaDownloadDataSourceImpl
import com.nagwa.mediadownloader.domain.repository.MediaRepository
import com.nagwa.mediadownloader.domain.usecase.DownloadMediaFileUseCase
import com.nagwa.mediadownloader.domain.usecase.GetMediaItemsUseCase
import com.nagwa.mediadownloader.domain.usecase.RefreshDownloadStatesUseCase
import com.nagwa.mediadownloader.presentation.viewmodel.MediaViewModel
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.Json
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.dsl.viewModel
import org.koin.core.qualifier.named
import org.koin.dsl.module

const val IO_DISPATCHER = "io_dispatcher"

val dispatcherModule = module {
    single<CoroutineDispatcher>(named(IO_DISPATCHER)) { Dispatchers.IO }
}

val networkModule = module {
    single {
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }
    }
    single {
        val isDebuggable =
            (androidContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0

        HttpClient(OkHttp) {
            install(HttpTimeout) {
                // The request timeout covers the whole body stream, so it must not cut off
                // long downloads; stalled connections are caught by the socket timeout.
                requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
                connectTimeoutMillis = 20_000L
                socketTimeoutMillis = 60_000L
            }
            if (isDebuggable) {
                install(Logging) {
                    level = LogLevel.HEADERS
                }
            }
            followRedirects = true
        }
    }
}

val dataSourceModule = module {
    single<LocalMediaAssetDataSource> {
        LocalMediaAssetDataSourceImpl(
            context = androidContext(),
            json = get(),
            ioDispatcher = get(named(IO_DISPATCHER))
        )
    }
    single<LocalFileStorageDataSource> {
        LocalFileStorageDataSourceImpl(
            context = androidContext(),
            ioDispatcher = get(named(IO_DISPATCHER))
        )
    }
    single<RemoteMediaDownloadDataSource> {
        RemoteMediaDownloadDataSourceImpl(
            httpClient = get(),
            ioDispatcher = get(named(IO_DISPATCHER))
        )
    }
}

val dataModule = module {
    single<MediaRepository> {
        MediaRepositoryImpl(
            localAssetDataSource = get(),
            localFileStorageDataSource = get(),
            remoteDownloadDataSource = get()
        )
    }
}

val domainModule = module {
    factory { GetMediaItemsUseCase(get()) }
    factory { DownloadMediaFileUseCase(get()) }
    factory { RefreshDownloadStatesUseCase(get()) }
}

val presentationModule = module {
    viewModel {
        MediaViewModel(
            getMediaItemsUseCase = get(),
            downloadMediaFileUseCase = get(),
            refreshDownloadStatesUseCase = get()
        )
    }
}

val appModules = listOf(
    dispatcherModule,
    networkModule,
    dataSourceModule,
    dataModule,
    domainModule,
    presentationModule
)