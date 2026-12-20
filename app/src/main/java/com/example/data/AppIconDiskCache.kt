package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Persistent on-disk cache for pre-rendered launcher icons and banners.
 *
 * Stored under [Context.getFilesDir] (not `cacheDir`) so Android TV never wipes cached icons
 * under storage pressure. Eliminates slow PackageManager Binder IPCs, vector rasterization,
 * BitmapShader rounding, and pixel brightness sampling on cold TV boot.
 */
object AppIconDiskCache {
  private const val TAG = "AppIconDiskCache"
  private const val DIR_NAME = "vitur_icon_cache"
  private const val META_PREFS = "vitur_icon_meta"
  private const val BOOT_INDEX_PREFS = "vitur_boot_index"
  private const val KEY_FAV_PACKAGES = "fav_packages"
  private const val KEY_CAROUSEL_URLS = "carousel_urls"
  private const val KEY_META_PREFIX = "m_"
  private const val KEY_TIME_PREFIX = "t_"
  private const val SAFE_NAME_MAX_LEN = 80
  private val UNSAFE_CHARS = Regex("[^a-zA-Z0-9._-]")

  data class TileDiskEntry(
    val bitmap: Bitmap,
    val isBanner: Boolean,
    val isLightArtwork: Boolean,
  )

  private data class TileMeta(
    val isBanner: Boolean,
    val isLightArtwork: Boolean,
  )

  @Volatile private var cacheDir: File? = null
  @Volatile private var canonicalDirPath: String? = null
  @Volatile private var metaPrefs: android.content.SharedPreferences? = null
  @Volatile private var bootPrefs: android.content.SharedPreferences? = null
  @Volatile private var fileIndexLoaded = false

  private val existingFiles = ConcurrentHashMap.newKeySet<String>()
  private val tileMetaMemory = ConcurrentHashMap<String, TileMeta>()
  private val fileWriteLock = Any()

  private fun ensureInitialized(context: Context): File? {
    cacheDir?.let { return it }
    return synchronized(this) {
      cacheDir?.let { return@synchronized it }
      val appCtx = context.applicationContext
      val dir = File(appCtx.filesDir, DIR_NAME)
      if (!dir.exists()) {
        dir.mkdirs()
      }
      canonicalDirPath = runCatching { dir.canonicalPath }.getOrNull()
      metaPrefs = appCtx.getSharedPreferences(META_PREFS, Context.MODE_PRIVATE)
      bootPrefs = appCtx.getSharedPreferences(BOOT_INDEX_PREFS, Context.MODE_PRIVATE)
      if (!fileIndexLoaded) {
        val names = runCatching { dir.list() }.getOrNull()
        if (names != null) {
          existingFiles.addAll(names)
        }
        fileIndexLoaded = true
      }
      cacheDir = dir
      dir
    }
  }

  /** Tiny fast index read by ViturApplication.onCreate() without parsing StartupSnapshot JSON. */
  fun saveBootIndex(
    context: Context,
    favoritePackages: List<String>,
    carouselUrls: List<String>? = null,
  ) {
    ensureInitialized(context)
    val prefs = bootPrefs ?: return
    val pkgCsv = favoritePackages.asSequence().filter { it.isNotBlank() }.distinct().take(12).joinToString("\n")
    val edit = prefs.edit()
    var changed = false
    if (prefs.getString(KEY_FAV_PACKAGES, null) != pkgCsv) {
      edit.putString(KEY_FAV_PACKAGES, pkgCsv)
      changed = true
    }
    if (carouselUrls != null) {
      val urlCsv = carouselUrls.asSequence().filter { it.isNotBlank() }.distinct().take(3).joinToString("\n")
      if (prefs.getString(KEY_CAROUSEL_URLS, null) != urlCsv) {
        edit.putString(KEY_CAROUSEL_URLS, urlCsv)
        changed = true
      }
    }
    if (changed) {
      edit.apply()
    }
  }

  fun readBootFavoritePackages(context: Context): List<String> {
    ensureInitialized(context)
    val raw = bootPrefs?.getString(KEY_FAV_PACKAGES, null).orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split('\n').filter { it.isNotBlank() }
  }

  fun readBootCarouselUrls(context: Context): List<String> {
    ensureInitialized(context)
    val raw = bootPrefs?.getString(KEY_CAROUSEL_URLS, null).orEmpty()
    if (raw.isBlank()) return emptyList()
    return raw.split('\n').filter { it.isNotBlank() }
  }

  fun readSquareIconBitmap(context: Context, packageName: String): Bitmap? {
    val dir = ensureInitialized(context) ?: return null
    val fileName = squareFileName(packageName)
    if (!existingFiles.contains(fileName)) return null
    val file = safeChildFile(dir, fileName) ?: return null
    if (!file.exists()) {
      existingFiles.remove(fileName)
      return null
    }
    return runCatching {
      val opts =
        BitmapFactory.Options().apply {
          inPreferredConfig = Bitmap.Config.ARGB_8888
          inScaled = false
        }
      BitmapFactory.decodeFile(file.absolutePath, opts)
    }.getOrNull() ?: run {
      existingFiles.remove(fileName)
      runCatching { file.delete() }
      null
    }
  }

  fun writeSquareIconBitmap(context: Context, packageName: String, bitmap: Bitmap) {
    if (bitmap.isRecycled) return
    val dir = ensureInitialized(context) ?: return
    val fileName = squareFileName(packageName)
    val target = safeChildFile(dir, fileName) ?: return
    synchronized(fileWriteLock) {
      runCatching {
        val tmp = File(dir, "$fileName.tmp")
        FileOutputStream(tmp).use { out ->
          bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
          out.flush()
        }
        if (!tmp.renameTo(target)) {
          tmp.copyTo(target, overwrite = true)
          tmp.delete()
        }
        existingFiles.add(fileName)
      }.onFailure { err ->
        Log.w(TAG, "Failed writing square icon for $packageName", err)
      }
    }
  }

  fun readTileArtwork(context: Context, packageName: String): TileDiskEntry? {
    val dir = ensureInitialized(context) ?: return null
    val meta = readTileMeta(packageName)
    val bannerName = tileBannerFileName(packageName)
    val iconName = tileIconFileName(packageName)

    val (targetName, isBanner) =
      when {
        meta != null && meta.isBanner && existingFiles.contains(bannerName) -> bannerName to true
        meta != null && !meta.isBanner && existingFiles.contains(iconName) -> iconName to false
        existingFiles.contains(bannerName) -> bannerName to true
        existingFiles.contains(iconName) -> iconName to false
        else -> return null
      }

    val file = safeChildFile(dir, targetName) ?: return null
    if (!file.exists()) {
      existingFiles.remove(targetName)
      return null
    }
    val bmp =
      runCatching {
        val opts =
          BitmapFactory.Options().apply {
            inPreferredConfig = if (isBanner) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
            inScaled = false
          }
        BitmapFactory.decodeFile(file.absolutePath, opts)
      }.getOrNull()
    if (bmp == null) {
      existingFiles.remove(targetName)
      runCatching { file.delete() }
      return null
    }
    return TileDiskEntry(
      bitmap = bmp,
      isBanner = isBanner,
      isLightArtwork = meta?.isLightArtwork ?: false,
    )
  }

  fun writeTileArtwork(
    context: Context,
    packageName: String,
    bitmap: Bitmap,
    isBanner: Boolean,
    isLightArtwork: Boolean,
  ) {
    if (bitmap.isRecycled) return
    val dir = ensureInitialized(context) ?: return
    val targetName = if (isBanner) tileBannerFileName(packageName) else tileIconFileName(packageName)
    val staleName = if (isBanner) tileIconFileName(packageName) else tileBannerFileName(packageName)
    val target = safeChildFile(dir, targetName) ?: return
    val format = if (isBanner && !bitmap.hasAlpha()) Bitmap.CompressFormat.JPEG else Bitmap.CompressFormat.PNG
    val quality = if (format == Bitmap.CompressFormat.JPEG) 88 else 100

    synchronized(fileWriteLock) {
      runCatching {
        val tmp = File(dir, "$targetName.tmp")
        FileOutputStream(tmp).use { out ->
          bitmap.compress(format, quality, out)
          out.flush()
        }
        if (!tmp.renameTo(target)) {
          tmp.copyTo(target, overwrite = true)
          tmp.delete()
        }
        existingFiles.add(targetName)
        if (existingFiles.remove(staleName)) {
          safeChildFile(dir, staleName)?.delete()
        }
        val meta = TileMeta(isBanner = isBanner, isLightArtwork = isLightArtwork)
        tileMetaMemory[packageName] = meta
        val encoded = "${if (isBanner) "b" else "i"}|${if (isLightArtwork) "1" else "0"}"
        metaPrefs?.edit()?.putString(KEY_META_PREFIX + packageName, encoded)?.apply()
      }.onFailure { err ->
        Log.w(TAG, "Failed writing tile artwork for $packageName", err)
      }
    }
  }

  fun getStoredVersionTimestamp(context: Context, packageName: String): Long {
    ensureInitialized(context)
    return metaPrefs?.getLong(KEY_TIME_PREFIX + packageName, -1L) ?: -1L
  }

  fun setStoredVersionTimestamp(context: Context, packageName: String, lastUpdateTime: Long) {
    ensureInitialized(context)
    metaPrefs?.edit()?.putLong(KEY_TIME_PREFIX + packageName, lastUpdateTime)?.apply()
  }

  fun remove(context: Context, packageName: String) {
    val dir = ensureInitialized(context) ?: return
    synchronized(fileWriteLock) {
      listOf(
        squareFileName(packageName),
        tileBannerFileName(packageName),
        tileIconFileName(packageName),
      ).forEach { name ->
        existingFiles.remove(name)
        runCatching { safeChildFile(dir, name)?.delete() }
      }
      tileMetaMemory.remove(packageName)
      metaPrefs
        ?.edit()
        ?.remove(KEY_META_PREFIX + packageName)
        ?.remove(KEY_TIME_PREFIX + packageName)
        ?.apply()
    }
  }

  private fun readTileMeta(packageName: String): TileMeta? {
    tileMetaMemory[packageName]?.let { return it }
    val raw = metaPrefs?.getString(KEY_META_PREFIX + packageName, null) ?: return null
    val parts = raw.split('|')
    if (parts.size != 2) return null
    val meta = TileMeta(isBanner = parts[0] == "b", isLightArtwork = parts[1] == "1")
    tileMetaMemory[packageName] = meta
    return meta
  }

  private fun safeKey(packageName: String): String {
    val sanitized = packageName.replace(UNSAFE_CHARS, "_")
    return if (sanitized.length <= SAFE_NAME_MAX_LEN && !sanitized.contains("..")) {
      sanitized
    } else {
      val digest = MessageDigest.getInstance("SHA-1").digest(packageName.toByteArray(Charsets.UTF_8))
      val hash = digest.joinToString("") { "%02x".format(it) }.take(20)
      "${sanitized.take(40).replace("..", "_")}_$hash"
    }
  }

  private fun squareFileName(packageName: String): String = "sq_${safeKey(packageName)}.png"

  private fun tileBannerFileName(packageName: String): String = "tb_${safeKey(packageName)}.jpg"

  private fun tileIconFileName(packageName: String): String = "ti_${safeKey(packageName)}.png"

  private fun safeChildFile(dir: File, fileName: String): File? {
    if (fileName.contains('/') || fileName.contains('\\') || fileName.contains("..")) return null
    val candidate = File(dir, fileName)
    val baseCanonical = canonicalDirPath ?: return candidate
    val candCanonical = runCatching { candidate.canonicalPath }.getOrNull() ?: return null
    return if (candCanonical.startsWith("$baseCanonical${File.separator}")) candidate else null
  }
}
