package com.example

import android.app.Application
import android.os.Process
import com.example.data.AppIconDiskCache
import com.example.ui.components.ViturImageLoader
import com.example.ui.components.hydrateFavoriteSquareIconsFromDisk
import com.example.ui.components.hydrateFavoriteTileArtworksFromDisk

/**
 * Starts disk-only pre-warming of favorite dock icons, tile banners, and the first 3 cached
 * carousel thumbnails immediately during process creation — in parallel with Activity launch and
 * Jetpack Compose inflation — so icons appear on Frame 0 with zero PackageManager Binder IPCs.
 */
class ViturApplication : Application() {
  override fun onCreate() {
    super.onCreate()
    val appCtx = applicationContext
    Thread(
      {
        runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_DEFAULT) }
        val favPackages = AppIconDiskCache.readBootFavoritePackages(appCtx)
        if (favPackages.isNotEmpty()) {
          hydrateFavoriteSquareIconsFromDisk(appCtx, favPackages)
          hydrateFavoriteTileArtworksFromDisk(appCtx, favPackages)
        }
        val carouselUrls = AppIconDiskCache.readBootCarouselUrls(appCtx)
        if (carouselUrls.isNotEmpty()) {
          ViturImageLoader.preloadFirstPreviewThumbnailsFromDisk(appCtx, carouselUrls)
        }
      },
      "vitur-boot-prewarm",
    ).start()
  }
}
