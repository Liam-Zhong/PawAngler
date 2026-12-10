package org.chlzhong.pawangler

import android.app.Application
import androidx.appcompat.app.AppCompatDelegate
import coil.ImageLoader
import coil.ImageLoaderFactory
import coil.memory.MemoryCache

class PawApp : Application(), ImageLoaderFactory {
    override fun onCreate() {
        super.onCreate()
        // Make the window background (shown before Compose draws) follow the in-app theme choice.
        AppCompatDelegate.setDefaultNightMode(SettingsStore(this).load().themeMode.nightMode)
    }

    /**
     * All fish pictures are bundled assets, so there is nothing to cache on disk or to fade in:
     * no crossfade (it animates every image in a fast-scrolling grid), and a memory cache large enough to hold
     * the visible grid plus a few screens of scroll-back.
     */
    override fun newImageLoader(): ImageLoader =
        ImageLoader.Builder(this)
            .crossfade(false)
            .memoryCache { MemoryCache.Builder(this).maxSizePercent(0.20).build() }
            .build()
}
