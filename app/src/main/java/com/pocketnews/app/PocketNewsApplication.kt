package com.pocketnews.app

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.crossfade
import com.pocketnews.app.data.NewsRepository
import com.pocketnews.app.data.db.PocketNewsDatabase
import com.pocketnews.app.data.net.Http
import com.pocketnews.app.data.settings.SettingsRepository
import com.pocketnews.app.pocketcards.PocketCardsNotifier
import com.pocketnews.app.provider.FeedChangeNotifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/** Tiny manual dependency container — the app is small enough not to need a DI framework. */
class AppContainer(context: Context) {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    val http = Http(context)
    val database = PocketNewsDatabase.create(context)
    val settings = SettingsRepository(context)
    val repository = NewsRepository(database, http, settings, appScope)
    /** Change notices for the launcher feed provider. */
    val feedNotifier = FeedChangeNotifier(context, repository, settings, database, appScope)
    /** Change notices for the Pocket cards provider. */
    val pocketCardsNotifier = PocketCardsNotifier(context, settings, database, appScope)
}

class PocketNewsApplication : Application(), SingletonImageLoader.Factory {

    /**
     * Created on first use rather than in [onCreate]: the feed provider is published before
     * onCreate runs, so another app's query can need the container first.
     */
    val container: AppContainer by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.appScope.launch { container.repository.migrate() }
        container.repository.retryPendingDownloads()
        container.feedNotifier.start()
        container.pocketCardsNotifier.start()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader =
        ImageLoader.Builder(context)
            .components { add(OkHttpNetworkFetcherFactory(callFactory = { container.http.client })) }
            .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.20).build() }
            .diskCache {
                DiskCache.Builder()
                    .directory(context.cacheDir.resolve("images"))
                    .maxSizeBytes(250L * 1024 * 1024)
                    .build()
            }
            .crossfade(true)
            .build()
}

val Context.appContainer: AppContainer
    get() = (applicationContext as PocketNewsApplication).container
