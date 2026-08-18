package com.example

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.decode.SvgDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache
import com.example.data.local.HeroVerseDatabase
import com.example.data.prefs.SessionStore
import com.example.data.remote.NetworkModule
import com.example.data.repository.HeroVerseRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Owns the object graph.
 *
 * The app has one repository and one HTTP stack, so a hand-rolled graph here is
 * cheaper to follow than a DI framework. Everything is created lazily and lives
 * for the process.
 */
class HeroVerseApplication : Application(), ImageLoaderFactory {

    private val database by lazy { HeroVerseDatabase.getDatabase(this) }

    val sessionStore by lazy { SessionStore(this) }

    private val api by lazy { NetworkModule.createApi(sessionStore) }

    val repository: HeroVerseRepository by lazy {
        HeroVerseRepository(
            watchItemDao = database.watchItemDao(),
            catalogCacheDao = database.catalogCacheDao(),
            api = api,
            sessionStore = sessionStore,
            moshi = NetworkModule.moshi
        )
    }

    /**
     * The server renders key art as SVG, so the decoder has to be registered
     * explicitly — Coil handles raster formats out of the box but not SVG.
     * Artwork is deterministic per title, so it is cached aggressively on disk.
     */
    override fun newImageLoader(): ImageLoader = ImageLoader.Builder(this)
        .components { add(SvgDecoder.Factory()) }
        .memoryCache {
            MemoryCache.Builder(this)
                .maxSizePercent(0.20)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.resolve("artwork"))
                .maxSizeBytes(64L * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .build()

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        // Read the persisted token before anything can issue a request, so a cold
        // launch does not fire its first call to the server unauthenticated.
        appScope.launch { sessionStore.prime() }
    }
}
