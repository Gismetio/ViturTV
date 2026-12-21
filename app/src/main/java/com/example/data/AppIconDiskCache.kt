package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

/**
 * Persistent on-disk cache & packed raw-pixel binary atlas for pre-rendered launcher icons/banners.
 *
 * Designed specifically for low-RAM Android TV hardware (e.g., Quad Cortex-A53, 1 GB RAM):
 * - Single sequential binary atlas read loads favorite dock icons in ~2–5 ms synchronously inside
 *   Application.onCreate() with ZERO PNG zlib decoding, ZERO dir.list() syscalls, ZERO XML parses,
 *   and ZERO PackageManager Binder IPCs.
 * - Compact 96×96 rounded icons (36 KB raw) and 240×135 RGB_565 banners (64 KB raw) cut RAM usage
 *   by ~45% compared to 128×128 / 320×180 bitmaps while remaining sharp on TV tiles.
 * - Deterministic 64-bit FNV-1a package-set hash prevents rebuilding unchanged atlases.
 */
object AppIconDiskCache {
  private const val TAG = "AppIconDiskCache"
  private const val DIR_NAME = "vitur_icon_cache"
  private const val META_PREFS = "vitur_icon_meta"
  private const val BOOT_INDEX_PREFS = "vitur_boot_index"
  private const val KEY_FAV_PACKAGES = "fav_packages"
  private const val KEY_CAROUSEL_URLS = "carousel_urls"
  private const val KEY_LAYOUT_THEME_ID = "layout_theme_id"
  private const val KEY_META_PREFIX = "m_"
  private const val KEY_TIME_PREFIX = "t_"
  private const val KEY_ATLAS_HASH_PREFIX = "ah_"
  private const val SAFE_NAME_MAX_LEN = 80
  private val UNSAFE_CHARS = Regex("[^a-zA-Z0-9._-]")

  private const val ATLAS_MAGIC = 0x56494341 // "VICA"
  private const val ATLAS_VERSION = 1
  private const val FLAG_RGB_565 = 1
  private const val FLAG_BANNER = 2
  private const val FLAG_LIGHT_ARTWORK = 4

  const val ATLAS_FAV_SQUARE = "fav_square_atlas_v1.bin"
  const val ATLAS_APPS_SQUARE = "apps_square_atlas_v1.bin"
  const val ATLAS_FAV_TILE = "fav_tile_atlas_v1.bin"
  const val ATLAS_APPS_TILE = "apps_tile_atlas_v1.bin"

  data class TileDiskEntry(
    val bitmap: Bitmap,
    val isBanner: Boolean,
    val isLightArtwork: Boolean,
  )

  data class AtlasEntry(
    val packageName: String,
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
  @Volatile private var cachedLowRamFlag: Boolean? = null

  private val existingFiles = ConcurrentHashMap.newKeySet<String>()
  private val tileMetaMemory = ConcurrentHashMap<String, TileMeta>()
  private val fileWriteLock = Any()

  /** Detects 1 GB – 1.5 GB RAM TV devices so caches stay lean and avoid ART GC thrashing. */
  fun isLowRamDevice(context: Context): Boolean {
    cachedLowRamFlag?.let { return it }
    val low =
      runCatching {
        val am = context.applicationContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        if (am != null) {
          val info = ActivityManager.MemoryInfo()
          am.getMemoryInfo(info)
          am.isLowRamDevice || info.totalMem <= 1_650L * 1024L * 1024L
        } else {
          true
        }
      }.getOrDefault(true)
    cachedLowRamFlag = low
    return low
  }

  private fun cacheDirFast(context: Context): File =
    cacheDir ?: File(context.applicationContext.filesDir, DIR_NAME)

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

  /** Fast deterministic 64-bit FNV-1a hash for package list + update-timestamp signature. */
  fun computePackageSetHash(packages: List<String>, timestamps: Map<String, Long> = emptyMap()): Long {
    var h = -3750763034362895579L // 0xcbf29ce484222325
    val prime = 1099511628211L
    for (pkg in packages) {
      for (ch in pkg) {
        h = (h xor ch.code.toLong()) * prime
      }
      h = (h xor 0x3AL) * prime
      val ts = timestamps[pkg] ?: 0L
      h = (h xor ts) * prime
      h = (h xor 0x7CL) * prime
    }
    return h
  }

  fun getStoredAtlasHash(context: Context, atlasName: String): Long {
    ensureInitialized(context)
    return metaPrefs?.getLong(KEY_ATLAS_HASH_PREFIX + atlasName, 0L) ?: 0L
  }

  fun atlasFileExists(context: Context, atlasName: String): Boolean {
    val file = File(cacheDirFast(context), atlasName)
    return file.exists() && file.length() > 12L
  }

  /**
   * Reads a packed binary icon atlas in ONE sequential buffered stream read — zero zlib decoding,
   * zero dir.list(), zero SharedPreferences XML parsing. Safe to call on Application.onCreate()
   * for small favorite atlases (~200–380 KB, ~2–5 ms on eMMC).
   */
  fun readPackedAtlasFast(
    context: Context,
    atlasName: String,
    maxEntries: Int = 24,
  ): List<AtlasEntry> {
    val file = File(cacheDirFast(context), atlasName)
    if (!file.exists() || file.length() < 12L || file.length() > 6L * 1024L * 1024L) {
      return emptyList()
    }
    return runCatching {
      DataInputStream(BufferedInputStream(FileInputStream(file), 64 * 1024)).use { input ->
        val magic = input.readInt()
        val version = input.readInt()
        val count = input.readInt()
        if (magic != ATLAS_MAGIC || version != ATLAS_VERSION || count <= 0 || count > 64) {
          return emptyList()
        }
        val toRead = count.coerceAtMost(maxEntries)
        val result = ArrayList<AtlasEntry>(toRead)
        for (i in 0 until toRead) {
          val pkgLen = input.readUnsignedShort()
          if (pkgLen <= 0 || pkgLen > 256) break
          val pkgBytes = ByteArray(pkgLen)
          input.readFully(pkgBytes)
          val pkg = String(pkgBytes, Charsets.UTF_8)

          val width = input.readUnsignedShort()
          val height = input.readUnsignedShort()
          val flags = input.readUnsignedByte()
          val pixelLen = input.readInt()
          if (width <= 0 || width > 512 || height <= 0 || height > 512 || pixelLen <= 0 || pixelLen > 1024 * 1024) {
            break
          }
          val isRgb565 = (flags and FLAG_RGB_565) != 0
          val isBanner = (flags and FLAG_BANNER) != 0
          val isLight = (flags and FLAG_LIGHT_ARTWORK) != 0
          val expectedBytes = width * height * if (isRgb565) 2 else 4
          if (pixelLen != expectedBytes) break

          val pixelBytes = ByteArray(pixelLen)
          input.readFully(pixelBytes)
          val config = if (isRgb565) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
          val bmp = Bitmap.createBitmap(width, height, config)
          bmp.copyPixelsFromBuffer(ByteBuffer.wrap(pixelBytes))
          result.add(
            AtlasEntry(
              packageName = pkg,
              bitmap = bmp,
              isBanner = isBanner,
              isLightArtwork = isLight,
            )
          )
        }
        result
      }
    }.getOrElse {
      runCatching { file.delete() }
      emptyList()
    }
  }

  /** Atomically writes a packed raw-pixel icon atlas along with its package-set hash. */
  fun writePackedAtlas(
    context: Context,
    atlasName: String,
    entries: List<AtlasEntry>,
    packageHash: Long,
  ) {
    if (entries.isEmpty()) return
    val dir = ensureInitialized(context) ?: return
    val target = safeChildFile(dir, atlasName) ?: return
    synchronized(fileWriteLock) {
      runCatching {
        val tmp = File(dir, "$atlasName.tmp")
        DataOutputStream(BufferedOutputStream(FileOutputStream(tmp), 64 * 1024)).use { out ->
          out.writeInt(ATLAS_MAGIC)
          out.writeInt(ATLAS_VERSION)
          out.writeInt(entries.size)
          for (entry in entries) {
            val bmp = entry.bitmap
            if (bmp.isRecycled) continue
            val pkgBytes = entry.packageName.toByteArray(Charsets.UTF_8)
            val isRgb565 = bmp.config == Bitmap.Config.RGB_565
            var flags = 0
            if (isRgb565) flags = flags or FLAG_RGB_565
            if (entry.isBanner) flags = flags or FLAG_BANNER
            if (entry.isLightArtwork) flags = flags or FLAG_LIGHT_ARTWORK
            val byteCount = bmp.byteCount
            val buf = ByteBuffer.allocate(byteCount)
            bmp.copyPixelsToBuffer(buf)

            out.writeShort(pkgBytes.size)
            out.write(pkgBytes)
            out.writeShort(bmp.width)
            out.writeShort(bmp.height)
            out.writeByte(flags)
            out.writeInt(byteCount)
            out.write(buf.array(), 0, byteCount)
          }
          out.flush()
        }
        if (!tmp.renameTo(target)) {
          tmp.copyTo(target, overwrite = true)
          tmp.delete()
        }
        existingFiles.add(atlasName)
        metaPrefs?.edit()?.putLong(KEY_ATLAS_HASH_PREFIX + atlasName, packageHash)?.apply()
      }.onFailure { err ->
        Log.w(TAG, "Failed writing packed atlas $atlasName", err)
      }
    }
  }

  /** Fast direct read of the last active layout theme ID (avoids parsing StartupSnapshot JSON). */
  fun readBootLayoutThemeId(context: Context): String =
    context.applicationContext
      .getSharedPreferences(BOOT_INDEX_PREFS, Context.MODE_PRIVATE)
      .getString(KEY_LAYOUT_THEME_ID, "standard")
      ?.ifBlank { "standard" }
      ?: "standard"

  /** Tiny fast index read by ViturApplication.onCreate() without parsing StartupSnapshot JSON. */
  fun saveBootIndex(
    context: Context,
    favoritePackages: List<String>,
    carouselUrls: List<String>? = null,
    layoutThemeId: String? = null,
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
    if (!layoutThemeId.isNullOrBlank() && prefs.getString(KEY_LAYOUT_THEME_ID, null) != layoutThemeId) {
      edit.putString(KEY_LAYOUT_THEME_ID, layoutThemeId)
      changed = true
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
    val quality = if (format == Bitmap.CompressFormat.JPEG) 86 else 100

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
