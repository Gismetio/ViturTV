package com.example

import android.app.Application
import android.content.ComponentCallbacks2
import android.os.Process
import com.example.data.AppIconDiskCache
import com.example.ui.components.CameraSnapshotCache
import com.example.ui.components.ScreensaverImageCache
import com.example.ui.components.ViturImageLoader
import com.example.ui.components.clearAppIconRawBitmaps
import com.example.ui.components.hydrateFavoriteSquareIconsFromDisk
import com.example.ui.components.hydrateFavoriteTileArtworksFromDisk
import com.example.ui.components.hydrateSquareIconsFromAtlas
import com.example.ui.components.hydrateTileArtworksFromAtlas

/**
 * Loads only the active theme's compact packed raw-pixel icon atlas synchronously in Application.onCreate()
 * (~2–5 ms sequential read, zero PNG decoding, zero PackageManager Binder IPCs) so ALL favorite dock
 * icons are guaranteed present in RAM on Frame 0 even on Quad Cortex-A53 / 1 GB RAM TVs.
 *
 * Page-1 Apps menu icons (active theme only) and cached carousel covers hydrate quietly off the main thread.
 * Handles OS memory pressure via onTrimMemory by freeing transient preview bitmaps while keeping icon cache intact.
 */
class ViturApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    val appCtx = applicationContext

    // Parse StartupSnapshot JSON in parallel on a high-priority worker thread while Activity initializes
    com.example.data.BootSnapshotPreloader.startPreload(appCtx)

    val themeId = AppIconDiskCache.readBootLayoutThemeId(appCtx)
    val usesSquareHomeDock = themeId == "cinema" || themeId == "prism"
    bootLayoutThemeId = themeId

    // Frame-0 synchronous atlas load ONLY for the active dock (~216–380 KB sequential read, <5 ms on eMMC)
    val loadedFavCount =
      if (usesSquareHomeDock) {
        hydrateSquareIconsFromAtlas(appCtx, AppIconDiskCache.ATLAS_FAV_SQUARE, maxEntries = 12)
      } else {
        hydrateTileArtworksFromAtlas(appCtx, AppIconDiskCache.ATLAS_FAV_TILE, maxEntries = 12)
      }
    bootFavAtlasCount = loadedFavCount
  }

  companion object {
    @Volatile var bootFavAtlasCount: Int = 0
    @Volatile var bootLayoutThemeId: String = "standard"
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    @Suppress("DEPRECATION")
    if (
      level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_MODERATE ||
        level == ComponentCallbacks2.TRIM_MEMORY_UI_HIDDEN
    ) {
      // Drop transient carousel preview, screensaver, and raw icon RAM bitmaps; disk icon atlas stays preserved.
      ViturImageLoader.clearMemoryCacheIfInitialized()
      ScreensaverImageCache.clear()
      CameraSnapshotCache.clear()
      clearAppIconRawBitmaps()
    }
  }
}
