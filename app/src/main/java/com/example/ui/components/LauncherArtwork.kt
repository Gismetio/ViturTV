package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.ScaleFactor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.disk.DiskCache
import coil.memory.MemoryCache
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.size.Precision
import coil.size.Scale
import com.example.data.AppIconDiskCache
import com.example.data.SharedHttpClient
import com.example.model.AppItem
import com.example.model.PreviewArtKind
import com.example.model.PreviewItem
import com.example.ui.theme.ViturTheme
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import coil.network.HttpException
import coil.request.ErrorResult
import coil.request.SuccessResult
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

internal fun normalizePreviewImageUrl(rawUrl: String?): String? {
  val trimmed =
    rawUrl
      ?.trim()
      ?.trim('"', '\'')
      ?.replace("&amp;", "&")
      .orEmpty()
  if (trimmed.isEmpty()) return null
  val lowerRaw = trimmed.lowercase()
  val withScheme =
    when {
      trimmed.startsWith("//") -> "https:$trimmed"
      lowerRaw.startsWith("thumbs.dfs.ivi.ru/") ||
        lowerRaw.startsWith("avatars.mds.yandex.net/") ||
        lowerRaw.startsWith("i.ytimg.com/") ||
        lowerRaw.startsWith("image.tmdb.org/") -> "https://$trimmed"
      else -> trimmed
    }
  val lower = withScheme.lowercase()
  if (!lower.startsWith("http://") &&
    !lower.startsWith("https://") &&
    !lower.startsWith("content://") &&
    !lower.startsWith("android.resource://") &&
    !lower.startsWith("file://")
  ) {
    return null
  }
  if (lower.startsWith("http://")) {
    val shouldUpgrade =
      lower.contains("ivi.ru") ||
        lower.contains("yandex.net") ||
        lower.contains("kinopoisk") ||
        lower.contains("ytimg.com") ||
        lower.contains("okko.tv") ||
        lower.contains("wink.ru") ||
        lower.contains("more.tv")
    if (shouldUpgrade) {
      return "https://" + withScheme.substring(7)
    }
  }
  return withScheme
}

internal data class CoverLoadFailureRecord(
  val url: String,
  val host: String,
  val title: String,
  val reason: String,
)

internal data class CoverDiagnosticsSnapshot(
  val loadedCount: Int = 0,
  val failedCount: Int = 0,
  val missingUrlCount: Int = 0,
  val recentFailures: List<CoverLoadFailureRecord> = emptyList(),
)

internal data class PreviewBitmapLoadResult(
  val bitmap: ImageBitmap?,
  val failureReason: String? = null,
)

/**
 * Lightweight in-memory tracker for carousel cover loading results so NetworkDiagnosticsDialog
 * and failed placeholder cards can report exact failure reasons (HTTP 403/404, SSL, timeout, format,
 * content://, or missing poster URL in TV provider).
 */
internal object CoverLoadDiagnostics {
  private const val MAX_FAILURE_RECORDS = 16
  private val lock = Any()
  private val successUrls = LinkedHashSet<String>()
  private val failuresByUrl = LinkedHashMap<String, CoverLoadFailureRecord>()
  private val missingUrlByKey = LinkedHashMap<String, CoverLoadFailureRecord>()

  private val _snapshot = MutableStateFlow(CoverDiagnosticsSnapshot())
  val snapshot: StateFlow<CoverDiagnosticsSnapshot> = _snapshot.asStateFlow()

  private fun extractHost(url: String): String {
    if (url.startsWith("content://", ignoreCase = true)) {
      return runCatching { Uri.parse(url).authority ?: "content://" }.getOrDefault("content://")
    }
    return runCatching { Uri.parse(url).host.orEmpty() }.getOrDefault("")
      .ifBlank { url.take(28) }
  }

  private fun publishLocked() {
    val combined =
      (missingUrlByKey.values.toList() + failuresByUrl.values.toList())
        .reversed()
        .take(MAX_FAILURE_RECORDS)
    _snapshot.value =
      CoverDiagnosticsSnapshot(
        loadedCount = successUrls.size,
        failedCount = failuresByUrl.size,
        missingUrlCount = missingUrlByKey.size,
        recentFailures = combined,
      )
  }

  fun recordSuccess(url: String, itemKey: String? = null) {
    if (url.isBlank()) return
    synchronized(lock) {
      failuresByUrl.remove(url)
      if (!itemKey.isNullOrBlank()) {
        missingUrlByKey.remove(itemKey)
      }
      if (successUrls.size > 160 && !successUrls.contains(url)) {
        val it = successUrls.iterator()
        if (it.hasNext()) {
          it.next()
          it.remove()
        }
      }
      successUrls.add(url)
      publishLocked()
    }
  }

  fun recordFailure(url: String, title: String, reason: String) {
    if (url.isBlank() || reason.isBlank()) return
    synchronized(lock) {
      successUrls.remove(url)
      failuresByUrl.remove(url)
      failuresByUrl[url] =
        CoverLoadFailureRecord(
          url = url,
          host = extractHost(url),
          title = title.ifBlank { "Без названия" },
          reason = reason,
        )
      while (failuresByUrl.size > MAX_FAILURE_RECORDS) {
        val it = failuresByUrl.iterator()
        if (it.hasNext()) {
          it.next()
          it.remove()
        }
      }
      publishLocked()
    }
  }

  fun recordMissingUrl(itemKey: String, sourceLabel: String, title: String, reason: String) {
    if (itemKey.isBlank() || reason.isBlank()) return
    synchronized(lock) {
      missingUrlByKey.remove(itemKey)
      missingUrlByKey[itemKey] =
        CoverLoadFailureRecord(
          url = itemKey,
          host = sourceLabel.ifBlank { "База ТВ" },
          title = title.ifBlank { "Без названия" },
          reason = reason,
        )
      while (missingUrlByKey.size > MAX_FAILURE_RECORDS) {
        val it = missingUrlByKey.iterator()
        if (it.hasNext()) {
          it.next()
          it.remove()
        }
      }
      publishLocked()
    }
  }

  fun clear() {
    synchronized(lock) {
      successUrls.clear()
      failuresByUrl.clear()
      missingUrlByKey.clear()
      publishLocked()
    }
  }
}

internal fun classifyCoverLoadError(error: Throwable?): String =
  when (error) {
    is HttpException -> "HTTP ${error.response.code}"
    is SSLException -> "SSL / сертификат"
    is SocketTimeoutException -> "Таймаут"
    is UnknownHostException -> "DNS не найден"
    is SecurityException -> "Нет доступа (content://)"
    is FileNotFoundException -> "Файл не найден"
    is IOException -> "Ошибка сети"
    is IllegalArgumentException -> "Формат не поддержан"
    else -> {
      val msg = error?.message.orEmpty().lowercase()
      when {
        msg.contains("decode") || msg.contains("bitmap") -> "Формат не поддержан"
        msg.contains("403") -> "HTTP 403"
        msg.contains("404") -> "HTTP 404"
        msg.contains("ssl") || msg.contains("cert") -> "SSL / сертификат"
        msg.contains("timeout") -> "Таймаут"
        else -> error?.javaClass?.simpleName?.take(20)?.ifBlank { "Ошибка" } ?: "Ошибка"
      }
    }
  }

object ViturImageLoader {
  private const val TAG = "ViturImageLoader"
  private const val MAX_DIRECT_IMAGE_BYTES = 6 * 1024 * 1024
  private const val ACCEPT_IMAGE_HEADER = "image/jpeg,image/png,image/webp;q=0.9,*/*;q=0.5"
  private const val DEFAULT_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 11; SmartTV) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36"

  @Volatile private var instance: ImageLoader? = null
  @Volatile private var bareHttpClient: OkHttpClient? = null
  internal const val STANDARD_PREVIEW_CACHE_CAPACITY = 128
  internal const val LOW_RAM_PREVIEW_CACHE_CAPACITY = 64

  internal fun resolvePreviewBitmapCacheCapacity(isLowRamDevice: Boolean): Int =
    if (isLowRamDevice) LOW_RAM_PREVIEW_CACHE_CAPACITY else STANDARD_PREVIEW_CACHE_CAPACITY

  // Holds up to 128 already-decoded 320x180 RGB_565 carousel thumbnails (~115 KB each, ~14.7 MB max)
  // on standard TVs (64 on low-RAM devices) so scrolling from card 3 to the last card reads straight from RAM.
  private val previewImageBitmapCache = LruCache<String, ImageBitmap>(STANDARD_PREVIEW_CACHE_CAPACITY)
  @Volatile private var cacheCapacityConfigured = false
  // Allow up to 3 concurrent cover loads so a single slow IVI CDN link never blocks the whole row.
  private val previewLoadSemaphore = Semaphore(3)

  internal fun previewBitmapCacheMaxSize(): Int = previewImageBitmapCache.maxSize()

  fun get(context: Context): ImageLoader {
    instance?.let { return it }
    return synchronized(this) {
      val lowRam = AppIconDiskCache.isLowRamDevice(context)
      if (!cacheCapacityConfigured) {
        cacheCapacityConfigured = true
        val targetCap = resolvePreviewBitmapCacheCapacity(lowRam)
        if (previewImageBitmapCache.maxSize() != targetCap) {
          previewImageBitmapCache.resize(targetCap)
        }
      }
      val okHttp =
        SharedHttpClient.base
          .newBuilder()
          .followRedirects(true)
          .followSslRedirects(true)
          .connectTimeout(5, TimeUnit.SECONDS)
          .readTimeout(6, TimeUnit.SECONDS)
          .addInterceptor { chain ->
            val req = chain.request()
            val host = req.url.host.lowercase()
            val builder =
              req.newBuilder()
                .header("User-Agent", DEFAULT_USER_AGENT)
                .header("Accept", ACCEPT_IMAGE_HEADER)
            // Send Referer for ivi.ru without Origin (some CDN nodes reject cross-origin Origin headers on images).
            if (host.contains("ivi.ru")) {
              builder.header("Referer", "https://www.ivi.ru/")
            }
            chain.proceed(builder.build())
          }
          .build()
      instance
        ?: ImageLoader.Builder(context.applicationContext)
          .okHttpClient(okHttp)
          .fetcherDispatcher(Dispatchers.IO.limitedParallelism(4))
          .decoderDispatcher(Dispatchers.IO.limitedParallelism(2))
          .bitmapConfig(Bitmap.Config.RGB_565)
          .memoryCache {
            MemoryCache.Builder(context.applicationContext)
              .maxSizePercent(if (lowRam) 0.08 else 0.14)
              .build()
          }
          .diskCache {
            DiskCache.Builder()
              .directory(File(context.applicationContext.cacheDir, "vitur_image_cache_v2"))
              .maxSizeBytes(if (lowRam) 64L * 1024L * 1024L else 120L * 1024L * 1024L)
              .build()
          }
          .respectCacheHeaders(false)
          .crossfade(false)
          .build()
          .also { instance = it }
    }
  }

  private fun getBareHttpClient(): OkHttpClient {
    bareHttpClient?.let { return it }
    return synchronized(this) {
      bareHttpClient
        ?: SharedHttpClient.base
          .newBuilder()
          .followRedirects(true)
          .followSslRedirects(true)
          .connectTimeout(5, TimeUnit.SECONDS)
          .readTimeout(6, TimeUnit.SECONDS)
          .build()
          .also { bareHttpClient = it }
    }
  }

  internal fun carouselMemoryCacheKey(url: String): String = "carousel_320x180_$url"

  internal fun buildPreviewImageRequest(
    context: Context,
    url: String,
    diskCacheOnly: Boolean = false,
  ): ImageRequest =
    ImageRequest.Builder(context.applicationContext)
      .data(url)
      .memoryCacheKey(carouselMemoryCacheKey(url))
      .diskCacheKey(url)
      .size(320, 180)
      .scale(Scale.FILL)
      .precision(Precision.EXACT)
      .bitmapConfig(Bitmap.Config.RGB_565)
      .networkCachePolicy(if (diskCacheOnly) CachePolicy.DISABLED else CachePolicy.ENABLED)
      .diskCachePolicy(CachePolicy.ENABLED)
      .memoryCachePolicy(CachePolicy.ENABLED)
      .crossfade(false)
      // Software RGB_565 (~115 KB) avoids Android TV gralloc/EGL GraphicBuffer exhaustion when scrolling many cards
      .allowHardware(false)
      .build()

  internal fun putPreviewBitmap(url: String?, bitmap: Bitmap?) {
    if (url.isNullOrBlank() || bitmap == null || bitmap.isRecycled) return
    if (previewImageBitmapCache.get(url) != null) return
    previewImageBitmapCache.put(url, bitmap.asImageBitmap())
  }

  internal fun getCachedPreviewImageBitmap(context: Context, url: String?): ImageBitmap? {
    if (url.isNullOrBlank()) return null
    previewImageBitmapCache.get(url)?.let { return it }
    val entry = get(context).memoryCache?.get(MemoryCache.Key(carouselMemoryCacheKey(url)))
    val bmp = entry?.bitmap?.takeIf { !it.isRecycled } ?: return null
    return bmp.asImageBitmap().also { previewImageBitmapCache.put(url, it) }
  }

  internal fun getCachedPreviewBitmap(context: Context, url: String?): Bitmap? {
    if (url.isNullOrBlank()) return null
    val entry = get(context).memoryCache?.get(MemoryCache.Key(carouselMemoryCacheKey(url)))
    return entry?.bitmap?.takeIf { !it.isRecycled }
  }

  internal fun buildCoverUrlVariants(url: String): List<String> {
    val variants = LinkedHashSet<String>()
    val lower = url.lowercase()
    if (lower.contains(".avif")) {
      variants.add(url.replace(Regex("\\.avif", RegexOption.IGNORE_CASE), ".jpg"))
      variants.add(url.replace(Regex("\\.avif", RegexOption.IGNORE_CASE), ".webp"))
    }
    if (lower.contains("format=avif")) {
      variants.add(url.replace(Regex("format=avif", RegexOption.IGNORE_CASE), "format=jpg"))
      variants.add(url.replace(Regex("format=avif", RegexOption.IGNORE_CASE), "format=webp"))
    }
    val qIdx = url.indexOf('?')
    if (qIdx > 0 && (lower.contains("ivi.ru") || lower.contains("yandex.net"))) {
      variants.add(url.substring(0, qIdx))
    }
    variants.remove(url)
    return variants.toList()
  }

  private fun computeInSampleSize(srcW: Int, srcH: Int, reqW: Int = 320, reqH: Int = 180): Int {
    var inSampleSize = 1
    if (srcH > reqH || srcW > reqW) {
      val halfH = srcH / 2
      val halfW = srcW / 2
      while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
        inSampleSize *= 2
      }
    }
    return inSampleSize.coerceAtLeast(1)
  }

  private fun decodeSampledBitmapFromBytes(bytes: ByteArray): Bitmap? {
    if (bytes.isEmpty()) return null
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
    val opts =
      BitmapFactory.Options().apply {
        inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight)
        inPreferredConfig = Bitmap.Config.RGB_565
      }
    return runCatching { BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) }.getOrNull()
  }

  private fun tryFetchViaBareOkHttp(url: String): Pair<Bitmap?, String?> {
    val req =
      Request.Builder()
        .url(url)
        .header("User-Agent", DEFAULT_USER_AGENT)
        .header("Accept", ACCEPT_IMAGE_HEADER)
        .build()
    return try {
      getBareHttpClient().newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) {
          return null to "HTTP ${resp.code}"
        }
        val body = resp.body ?: return null to "Пустой ответ"
        val contentLength = body.contentLength()
        if (contentLength > MAX_DIRECT_IMAGE_BYTES) {
          return null to "Слишком большой файл"
        }
        val contentType = resp.header("Content-Type").orEmpty().lowercase()
        val bytes = body.bytes()
        if (bytes.size > MAX_DIRECT_IMAGE_BYTES) {
          return null to "Слишком большой файл"
        }
        val bmp = decodeSampledBitmapFromBytes(bytes)
        if (bmp != null && !bmp.isRecycled) {
          bmp to null
        } else if (contentType.contains("html") || contentType.contains("json") || contentType.contains("text/")) {
          null to "Ответ HTML (блок)"
        } else if (contentType.contains("avif")) {
          null to "Формат AVIF"
        } else {
          null to "Формат не поддержан"
        }
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      null to classifyCoverLoadError(e)
    }
  }

  private fun tryLoadFromContentUri(context: Context, uriStr: String): Pair<Bitmap?, String?> {
    return try {
      val uri = Uri.parse(uriStr)
      val bytes =
        context.contentResolver.openInputStream(uri)?.use { stream ->
          val buffer = java.io.ByteArrayOutputStream()
          val chunk = ByteArray(16 * 1024)
          var total = 0
          while (true) {
            val read = stream.read(chunk)
            if (read <= 0) break
            total += read
            if (total > MAX_DIRECT_IMAGE_BYTES) return null to "Слишком большой файл"
            buffer.write(chunk, 0, read)
          }
          buffer.toByteArray()
        } ?: return null to "Пустой content://"
      val bmp = decodeSampledBitmapFromBytes(bytes)
      if (bmp != null && !bmp.isRecycled) bmp to null else null to "Формат не поддержан"
    } catch (e: CancellationException) {
      throw e
    } catch (e: Throwable) {
      null to classifyCoverLoadError(e)
    }
  }

  internal suspend fun loadPreviewImageBitmapWithDiagnostics(
    context: Context,
    url: String?,
    title: String = "",
    diskCacheOnly: Boolean = false,
  ): PreviewBitmapLoadResult {
    if (url.isNullOrBlank()) return PreviewBitmapLoadResult(null, null)
    getCachedPreviewImageBitmap(context, url)?.let { return PreviewBitmapLoadResult(it, null) }
    return withContext(Dispatchers.IO) {
      getCachedPreviewImageBitmap(context, url)?.let { return@withContext PreviewBitmapLoadResult(it, null) }
      previewLoadSemaphore.withPermit {
        getCachedPreviewImageBitmap(context, url)?.let { return@withPermit PreviewBitmapLoadResult(it, null) }
        var failureReason = "Ошибка загрузки"

        // 1. Primary Coil request (with disk cache + Referer for ivi.ru, without Origin)
        try {
          when (val result = get(context).execute(buildPreviewImageRequest(context, url, diskCacheOnly))) {
            is SuccessResult -> {
              val bmp = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
              if (bmp != null && !bmp.isRecycled) {
                val imgBmp = bmp.asImageBitmap()
                if (previewImageBitmapCache.get(url) == null) {
                  previewImageBitmapCache.put(url, imgBmp)
                }
                CoverLoadDiagnostics.recordSuccess(url)
                return@withPermit PreviewBitmapLoadResult(previewImageBitmapCache.get(url) ?: imgBmp, null)
              }
              failureReason = "Формат не поддержан"
            }
            is ErrorResult -> {
              failureReason = classifyCoverLoadError(result.throwable)
            }
          }
        } catch (e: CancellationException) {
          throw e
        } catch (e: Throwable) {
          failureReason = classifyCoverLoadError(e)
        }

        if (diskCacheOnly) {
          return@withPermit PreviewBitmapLoadResult(null, null)
        }

        // 2. Retry strategies when primary Coil request failed
        val isContentUri = url.startsWith("content://", ignoreCase = true)
        val isHttpUri = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
        var recoveredBmp: Bitmap? = null

        if (isContentUri) {
          val (bmp, reason) = tryLoadFromContentUri(context.applicationContext, url)
          recoveredBmp = bmp
          if (reason != null) failureReason = reason
        } else if (isHttpUri) {
          // 2a. Bare headers (no Referer / no Origin) — handles CDNs that reject mismatched Referer
          val (bareBmp, bareReason) = tryFetchViaBareOkHttp(url)
          if (bareBmp != null) {
            recoveredBmp = bareBmp
          } else if (bareReason != null) {
            failureReason = bareReason
          }
          // 2b. Alternate URL variants (e.g. .avif -> .jpg/.webp, format=avif -> jpg/webp, query strip)
          if (recoveredBmp == null) {
            for (variantUrl in buildCoverUrlVariants(url)) {
              val (varBmp, _) = tryFetchViaBareOkHttp(variantUrl)
              if (varBmp != null) {
                recoveredBmp = varBmp
                break
              }
            }
          }
        }

        if (recoveredBmp != null && !recoveredBmp.isRecycled) {
          val imgBmp = recoveredBmp.asImageBitmap()
          if (previewImageBitmapCache.get(url) == null) {
            previewImageBitmapCache.put(url, imgBmp)
          }
          CoverLoadDiagnostics.recordSuccess(url)
          return@withPermit PreviewBitmapLoadResult(previewImageBitmapCache.get(url) ?: imgBmp, null)
        }

        Log.w(TAG, "Cover failed [$failureReason] title='$title' url=$url")
        CoverLoadDiagnostics.recordFailure(url = url, title = title, reason = failureReason)
        PreviewBitmapLoadResult(null, failureReason)
      }
    }
  }

  internal suspend fun loadPreviewImageBitmap(
    context: Context,
    url: String?,
    diskCacheOnly: Boolean = false,
  ): ImageBitmap? =
    loadPreviewImageBitmapWithDiagnostics(context, url, diskCacheOnly = diskCacheOnly).bitmap

  private const val RESOLVED_COVERS_PREFS = "vitur_resolved_covers_v1"
  private const val MAX_HTML_PROBE_BYTES = 240 * 1024
  private const val MAX_CACHED_RESOLVED_COVERS = 150
  private val fallbackResolveSemaphore = Semaphore(2)
  private val resolvedCoverUrlCache = java.util.concurrent.ConcurrentHashMap<String, String>()
  @Volatile private var resolvedPrefsLoaded = false

  private val iviWatchUrlRegex =
    Regex("""https?://(?:www\.)?ivi\.ru/watch/[^\s"'#&]+""", RegexOption.IGNORE_CASE)
  private val iviNumericIdRegexes =
    listOf(
      Regex("""watch/(\d{4,})""", RegexOption.IGNORE_CASE),
      Regex("""(?:content_id|item_id|video_id|film_id|show_id|id)=(\d{4,})""", RegexOption.IGNORE_CASE),
      Regex("""ivi://[^\s"'#?]*?/(\d{4,})(?:[/?#]|$)""", RegexOption.IGNORE_CASE),
    )
  private val ogImageRegexes =
    listOf(
      Regex("""<meta[^>]+(?:property|name)=["'](?:og:image|twitter:image)["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
      Regex("""<meta[^>]+content=["']([^"']+)["'][^>]+(?:property|name)=["'](?:og:image|twitter:image)["']""", RegexOption.IGNORE_CASE),
      Regex("""itemprop=["']thumbnailUrl["'][^>]+content=["']([^"']+)["']""", RegexOption.IGNORE_CASE),
      Regex(""""image"\s*:\s*"(https?:\\?/\\?/[^"]+)""""),
      Regex("""(https?://thumbs\.dfs\.ivi\.ru/[^"'\s<>\\]+)""", RegexOption.IGNORE_CASE),
    )

  private fun ensureResolvedPrefsLoaded(context: Context) {
    if (resolvedPrefsLoaded) return
    synchronized(this) {
      if (resolvedPrefsLoaded) return
      resolvedPrefsLoaded = true
      runCatching {
        val prefs = context.applicationContext.getSharedPreferences(RESOLVED_COVERS_PREFS, Context.MODE_PRIVATE)
        prefs.all.forEach { (k, v) ->
          if (v is String && v.isNotBlank()) {
            resolvedCoverUrlCache[k] = v
          }
        }
      }
    }
  }

  private fun persistResolvedCoverUrl(context: Context, key: String, url: String) {
    resolvedCoverUrlCache[key] = url
    runCatching {
      val prefs = context.applicationContext.getSharedPreferences(RESOLVED_COVERS_PREFS, Context.MODE_PRIVATE)
      val editor = prefs.edit()
      if (prefs.all.size >= MAX_CACHED_RESOLVED_COVERS) {
        val keysToDrop = prefs.all.keys.take(30)
        keysToDrop.forEach { editor.remove(it) }
      }
      editor.putString(key, url).apply()
    }
  }

  internal fun isIviPreview(preview: PreviewItem): Boolean {
    val pkg = preview.targetPackage.orEmpty().lowercase()
    val intent = preview.intentUri.orEmpty().lowercase()
    return pkg.contains("ivi") || intent.contains("ivi.ru") || intent.contains("ivi://") || intent.contains("ru.ivi.")
  }

  internal fun extractIviWatchUrl(preview: PreviewItem): String? {
    val rawIntent = preview.intentUri?.trim().orEmpty()
    if (rawIntent.isEmpty()) return null
    val decoded = runCatching { Uri.decode(rawIntent) }.getOrDefault(rawIntent)
    for (candidate in listOf(rawIntent, decoded)) {
      val direct = iviWatchUrlRegex.find(candidate)?.value
      if (!direct.isNullOrBlank()) return direct
      if (isIviPreview(preview)) {
        for (regex in iviNumericIdRegexes) {
          val id = regex.find(candidate)?.groupValues?.getOrNull(1)
          if (!id.isNullOrBlank()) {
            return "https://www.ivi.ru/watch/$id"
          }
        }
      }
    }
    return null
  }

  private fun extractOgImageFromHtml(html: String): String? {
    for (regex in ogImageRegexes) {
      val raw = regex.find(html)?.groupValues?.getOrNull(1)?.replace("\\/", "/") ?: continue
      val normalized = normalizePreviewImageUrl(raw)
      if (!normalized.isNullOrBlank() && !normalized.lowercase().contains("favicon")) {
        return normalized
      }
    }
    return null
  }

  private fun fetchIviWatchPageCover(watchUrl: String): String? {
    val req =
      Request.Builder()
        .url(watchUrl)
        .header("User-Agent", DEFAULT_USER_AGENT)
        .header("Accept", "text/html,application/xhtml+xml;q=0.9,*/*;q=0.8")
        .header("Accept-Language", "ru-RU,ru;q=0.9,en;q=0.5")
        .build()
    return runCatching {
      getBareHttpClient().newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val stream = resp.body?.byteStream() ?: return@use null
        val buf = java.io.ByteArrayOutputStream()
        val chunk = ByteArray(8 * 1024)
        var total = 0
        while (total < MAX_HTML_PROBE_BYTES) {
          val read = stream.read(chunk, 0, minOf(chunk.size, MAX_HTML_PROBE_BYTES - total))
          if (read <= 0) break
          buf.write(chunk, 0, read)
          total += read
        }
        val html = buf.toString(Charsets.UTF_8.name())
        extractOgImageFromHtml(html)
      }
    }.getOrNull()
  }

  private fun normalizeShortTitle(raw: String): String =
    raw
      .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), " ")
      .lowercase()
      .replace('ё', 'е')
      .replace(Regex("""[^a-zа-я0-9]+"""), " ")
      .trim()

  private fun fetchItunesPosterFallback(title: String): String? {
    val cleanTitle =
      title
        .substringBefore(" • ")
        .replace(Regex("""\([^)]*\)|\[[^\]]*]"""), " ")
        .trim()
    if (cleanTitle.length < 2) return null
    val encoded = runCatching { java.net.URLEncoder.encode(cleanTitle, "UTF-8") }.getOrNull() ?: return null
    val req =
      Request.Builder()
        .url("https://itunes.apple.com/search?term=$encoded&country=ru&media=all&limit=5")
        .header("User-Agent", DEFAULT_USER_AGENT)
        .build()
    return runCatching {
      getBareHttpClient().newCall(req).execute().use { resp ->
        if (!resp.isSuccessful) return@use null
        val body = resp.body?.string() ?: return@use null
        val results = org.json.JSONObject(body).optJSONArray("results") ?: return@use null
        val targetNorm = normalizeShortTitle(cleanTitle)
        if (targetNorm.length < 2) return@use null
        for (i in 0 until results.length()) {
          val obj = results.optJSONObject(i) ?: continue
          val track = obj.optString("trackName").ifBlank { obj.optString("collectionName") }
          val candNorm = normalizeShortTitle(track)
          val matched =
            candNorm == targetNorm ||
              (targetNorm.length >= 5 && (candNorm.startsWith("$targetNorm ") || targetNorm.startsWith("$candNorm ")))
          if (!matched) continue
          val art = obj.optString("artworkUrl100").ifBlank { obj.optString("artworkUrl60") }
          if (art.isNotBlank()) {
            return@use normalizePreviewImageUrl(
              art.replace("100x100bb", "600x600bb").replace("60x60bb", "600x600bb")
            )
          }
        }
        null
      }
    }.getOrNull()
  }

  internal suspend fun resolveMissingCoverUrlForPreview(
    context: Context,
    preview: PreviewItem,
  ): String? {
    val isActionTip = preview.intentUri?.startsWith("vitur://", ignoreCase = true) == true
    if (isActionTip || preview.title.isBlank()) return null
    val cacheKey = "${preview.id}|${preview.intentUri.orEmpty()}"
    ensureResolvedPrefsLoaded(context)
    resolvedCoverUrlCache[cacheKey]?.let { cached ->
      return cached.takeIf { it.isNotBlank() }
    }
    return withContext(Dispatchers.IO) {
      resolvedCoverUrlCache[cacheKey]?.let { cached ->
        return@withContext cached.takeIf { it.isNotBlank() }
      }
      fallbackResolveSemaphore.withPermit {
        resolvedCoverUrlCache[cacheKey]?.let { cached ->
          return@withPermit cached.takeIf { it.isNotBlank() }
        }
        val fromIvi =
          extractIviWatchUrl(preview)?.let { watchUrl ->
            fetchIviWatchPageCover(watchUrl)
          }
        val resolved = fromIvi ?: fetchItunesPosterFallback(preview.title)
        if (!resolved.isNullOrBlank()) {
          persistResolvedCoverUrl(context, cacheKey, resolved)
          resolved
        } else {
          // Negative-cache for this app session so scrolling doesn't re-hit the network repeatedly
          resolvedCoverUrlCache[cacheKey] = ""
          null
        }
      }
    }
  }

  internal fun describeMissingSource(preview: PreviewItem): String {
    val pkg = preview.targetPackage.orEmpty().lowercase()
    val scheme = runCatching { preview.intentUri?.let { Uri.parse(it).scheme } }.getOrNull().orEmpty()
    return when {
      pkg.contains("ivi") || scheme.equals("ivi", ignoreCase = true) -> "IVI (база ТВ)"
      pkg.isNotBlank() -> pkg
      scheme.isNotBlank() -> "$scheme://"
      else -> "База ТВ"
    }
  }

  internal suspend fun preloadSinglePreviewImage(
    context: Context,
    preview: PreviewItem,
    diskCacheOnly: Boolean = false,
  ) {
    val primary = preview.imageUrl?.takeIf { it.isNotBlank() } ?: return
    loadPreviewImageBitmap(context, primary, diskCacheOnly = diskCacheOnly)
  }

  /**
   * Decodes the first cached carousel cover thumbnails strictly from local disk cache into RAM
   * without touching the network — keeps cold TV boot completely free of DNS/TLS stalls.
   */
  fun preloadFirstPreviewThumbnailsFromDisk(context: Context, urls: List<String>) {
    val appCtx = context.applicationContext
    val loader = get(appCtx)
    urls.asSequence().filter { it.isNotBlank() }.distinct().take(3).forEach { url ->
      if (getCachedPreviewImageBitmap(appCtx, url) != null) return@forEach
      val req =
        ImageRequest.Builder(appCtx)
          .data(url)
          .memoryCacheKey(carouselMemoryCacheKey(url))
          .diskCacheKey(url)
          .size(320, 180)
          .scale(Scale.FILL)
          .precision(Precision.EXACT)
          .bitmapConfig(Bitmap.Config.RGB_565)
          .networkCachePolicy(CachePolicy.DISABLED)
          .diskCachePolicy(CachePolicy.ENABLED)
          .memoryCachePolicy(CachePolicy.ENABLED)
          .crossfade(false)
          .allowHardware(false)
          .listener(
            onSuccess = { _, result ->
              val bmp = (result.drawable as? android.graphics.drawable.BitmapDrawable)?.bitmap
              putPreviewBitmap(url, bmp)
            }
          )
          .build()
      loader.enqueue(req)
    }
  }

  /** Releases RAM preview bitmaps on OS memory pressure without creating ImageLoader or touching icon cache. */
  fun clearMemoryCacheIfInitialized() {
    previewImageBitmapCache.evictAll()
    instance?.memoryCache?.clear()
  }
}

private data class CachedAppArtwork(
  val bitmap: ImageBitmap,
  val isBanner: Boolean,
  val isLightArtwork: Boolean = false,
)

private object AppIconBitmapCache {
  val cache = LruCache<String, CachedAppArtwork>(48)
  val rawBitmaps = LruCache<String, Bitmap>(24)
}

internal fun computeIsLightArtwork(bitmap: Bitmap): Boolean {
  val w = bitmap.width
  val h = bitmap.height
  if (w <= 0 || h <= 0) return false
  val steps = 10
  var totalOpaque = 0
  var lightPixels = 0
  var edgeOpaque = 0
  var edgeLight = 0
  for (ix in 0 until steps) {
    val x = ((ix + 0.5f) * w / steps).toInt().coerceIn(0, w - 1)
    for (iy in 0 until steps) {
      val y = ((iy + 0.5f) * h / steps).toInt().coerceIn(0, h - 1)
      val px = bitmap.getPixel(x, y)
      val alpha = (px ushr 24) and 0xFF
      if (alpha < 128) continue
      val r = ((px ushr 16) and 0xFF) / 255f
      val g = ((px ushr 8) and 0xFF) / 255f
      val b = (px and 0xFF) / 255f
      val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
      val isEdge = ix == 0 || ix == steps - 1 || iy == 0 || iy == steps - 1
      totalOpaque++
      if (luma >= 0.76f) lightPixels++
      if (isEdge) {
        edgeOpaque++
        if (luma >= 0.76f) edgeLight++
      }
    }
  }
  if (totalOpaque == 0) return false
  val overallLight = lightPixels.toFloat() / totalOpaque.toFloat() >= 0.54f
  val edgeMostlyLight = edgeOpaque > 0 && (edgeLight.toFloat() / edgeOpaque.toFloat() >= 0.62f)
  return overallLight || edgeMostlyLight
}

private fun toCompactBannerBitmap(bmp: Bitmap): Bitmap {
  if (bmp.hasAlpha() || bmp.config == Bitmap.Config.RGB_565) return bmp
  val copy = runCatching { bmp.copy(Bitmap.Config.RGB_565, false) }.getOrNull()
  return if (copy != null) {
    bmp.recycle()
    copy
  } else {
    bmp
  }
}

/** Loads a packed binary tile atlas straight into RAM in one sequential flash read. */
fun hydrateTileArtworksFromAtlas(context: Context, atlasName: String, maxEntries: Int = 18): Int {
  val entries = AppIconDiskCache.readPackedAtlasFast(context, atlasName, maxEntries)
  if (entries.isEmpty()) return 0
  for (entry in entries) {
    AppIconBitmapCache.cache.put(
      entry.packageName,
      CachedAppArtwork(
        bitmap = entry.bitmap.asImageBitmap(),
        isBanner = entry.isBanner,
        isLightArtwork = entry.isLightArtwork,
      ),
    )
    AppIconBitmapCache.rawBitmaps.put(entry.packageName, entry.bitmap)
  }
  return entries.size
}

/** Fast disk-only pre-warm of favorite app tiles/banners (zero PackageManager Binder IPCs). */
fun hydrateFavoriteTileArtworksFromDisk(context: Context, packageNames: List<String>) {
  val appCtx = context.applicationContext
  for (pkg in packageNames) {
    if (pkg.isBlank() || AppIconBitmapCache.cache.get(pkg) != null) continue
    val entry = AppIconDiskCache.readTileArtwork(appCtx, pkg) ?: continue
    AppIconBitmapCache.cache.put(
      pkg,
      CachedAppArtwork(
        bitmap = entry.bitmap.asImageBitmap(),
        isBanner = entry.isBanner,
        isLightArtwork = entry.isLightArtwork,
      ),
    )
    AppIconBitmapCache.rawBitmaps.put(pkg, entry.bitmap)
  }
}

private fun loadAndCacheTileArtworkBlocking(context: Context, pkg: String): CachedAppArtwork? {
  AppIconBitmapCache.cache.get(pkg)?.let { return it }
  val appCtx = context.applicationContext
  AppIconDiskCache.readTileArtwork(appCtx, pkg)?.let { disk ->
    val bmp = disk.bitmap
    AppIconBitmapCache.rawBitmaps.put(pkg, bmp)
    return CachedAppArtwork(
      bitmap = bmp.asImageBitmap(),
      isBanner = disk.isBanner,
      isLightArtwork = disk.isLightArtwork,
    ).also { AppIconBitmapCache.cache.put(pkg, it) }
  }
  return runCatching {
    val pm = appCtx.packageManager
    val banner = runCatching { pm.getApplicationBanner(pkg) }.getOrNull()
    val (bmp, isBanner, isLight) =
      if (banner != null) {
        val rawBmp = banner.toBitmap(width = 240, height = 135)
        val light = computeIsLightArtwork(rawBmp)
        Triple(toCompactBannerBitmap(rawBmp), true, light)
      } else {
        val icon = pm.getApplicationIcon(pkg)
        val rawBmp = icon.toBitmap(width = 96, height = 96)
        Triple(rawBmp, false, computeIsLightArtwork(rawBmp))
      }
    AppIconDiskCache.writeTileArtwork(appCtx, pkg, bmp, isBanner, isLight)
    runCatching {
      val info = pm.getPackageInfo(pkg, 0)
      AppIconDiskCache.setStoredVersionTimestamp(appCtx, pkg, info.lastUpdateTime)
    }
    AppIconBitmapCache.rawBitmaps.put(pkg, bmp)
    CachedAppArtwork(
      bitmap = bmp.asImageBitmap(),
      isBanner = isBanner,
      isLightArtwork = isLight,
    ).also { AppIconBitmapCache.cache.put(pkg, it) }
  }.getOrNull()
}

/**
 * Rebuilds a packed raw-pixel tile atlas ONLY when the deterministic FNV-1a package hash changed
 * or the atlas file is missing. Runs lazily after cold boot settles.
 */
suspend fun rebuildTileArtworkAtlasIfNeeded(
  context: Context,
  apps: List<AppItem>,
  atlasName: String,
) = withContext(Dispatchers.IO) {
  val appCtx = context.applicationContext
  val packages = apps.mapNotNull { it.packageName }.filter { it.isNotBlank() }.distinct().take(18)
  if (packages.isEmpty()) return@withContext
  val timestamps = HashMap<String, Long>(packages.size)
  val pm = appCtx.packageManager
  for (pkg in packages) {
    timestamps[pkg] = runCatching { pm.getPackageInfo(pkg, 0).lastUpdateTime }.getOrDefault(0L)
  }
  val desiredHash = AppIconDiskCache.computePackageSetHash(packages, timestamps)
  if (AppIconDiskCache.atlasFileExists(appCtx, atlasName) &&
    AppIconDiskCache.getStoredAtlasHash(appCtx, atlasName) == desiredHash
  ) {
    return@withContext
  }
  val entries = ArrayList<AppIconDiskCache.AtlasEntry>(packages.size)
  for (pkg in packages) {
    val art = loadAndCacheTileArtworkBlocking(appCtx, pkg) ?: continue
    val rawBmp = AppIconBitmapCache.rawBitmaps.get(pkg)?.takeIf { !it.isRecycled }
      ?: AppIconDiskCache.readTileArtwork(appCtx, pkg)?.bitmap
      ?: continue
    val scaled =
      if (art.isBanner && (rawBmp.width != 240 || rawBmp.height != 135)) {
        val s = Bitmap.createScaledBitmap(rawBmp, 240, 135, true)
        toCompactBannerBitmap(s)
      } else if (!art.isBanner && (rawBmp.width != 96 || rawBmp.height != 96)) {
        Bitmap.createScaledBitmap(rawBmp, 96, 96, true)
      } else {
        rawBmp
      }
    entries.add(
      AppIconDiskCache.AtlasEntry(
        packageName = pkg,
        bitmap = scaled,
        isBanner = art.isBanner,
        isLightArtwork = art.isLightArtwork,
      )
    )
  }
  AppIconDiskCache.writePackedAtlas(appCtx, atlasName, entries, desiredHash)
}

@Composable
fun rememberIsAppArtworkLight(app: AppItem): Boolean {
  val context = LocalContext.current
  val pkg = app.packageName ?: return false
  val cached = remember(pkg) { AppIconBitmapCache.cache.get(pkg) }
  if (cached != null) return cached.isLightArtwork
  return produceState(initialValue = false, key1 = pkg) {
    AppIconBitmapCache.cache.get(pkg)?.let {
      value = it.isLightArtwork
      return@produceState
    }
    val loaded = withContext(Dispatchers.IO) { loadAndCacheTileArtworkBlocking(context, pkg) }
    if (loaded != null) {
      value = loaded.isLightArtwork
    }
  }.value
}

suspend fun preloadAppArtworks(context: Context, apps: List<AppItem>) =
  withContext(Dispatchers.IO) {
    for (app in apps) {
      val pkg = app.packageName ?: continue
      if (AppIconBitmapCache.cache.get(pkg) != null) continue
      loadAndCacheTileArtworkBlocking(context, pkg)
    }
  }

/**
 * Runs lazily after cold boot settles: checks each installed app's `lastUpdateTime` and only
 * re-renders disk-cached icons/banners when an app was updated or is missing from disk.
 */
suspend fun refreshStaleAppIconsInBackground(context: Context, apps: List<AppItem>) =
  withContext(Dispatchers.IO) {
    val appCtx = context.applicationContext
    val pm = appCtx.packageManager
    for (app in apps) {
      val pkg = app.packageName ?: continue
      val currentUpdateTime = runCatching { pm.getPackageInfo(pkg, 0).lastUpdateTime }.getOrDefault(-1L)
      if (currentUpdateTime <= 0L) continue
      val storedUpdateTime = AppIconDiskCache.getStoredVersionTimestamp(appCtx, pkg)
      if (storedUpdateTime == currentUpdateTime) continue
      // Only re-render tile & square icon if app actually updated (stored > 0) or wasn't timestamped yet
      if (storedUpdateTime > 0L) {
        AppIconDiskCache.remove(appCtx, pkg)
        AppIconBitmapCache.cache.remove(pkg)
        invalidateSquareIconMemoryCache(pkg)
      }
      loadAndCacheTileArtworkBlocking(appCtx, pkg)
      warmSquareIconIfMissing(appCtx, pkg)
      AppIconDiskCache.setStoredVersionTimestamp(appCtx, pkg, currentUpdateTime)
      delay(24L)
    }
  }

internal fun selectCarouselPreloadTargets(
  previews: List<PreviewItem>,
  heroCoversCarousel: Boolean,
  maxCount: Int = ViturImageLoader.STANDARD_PREVIEW_CACHE_CAPACITY,
): List<PreviewItem> =
  if (heroCoversCarousel) previews.take(3)
  else previews.drop(3).take(maxCount.coerceAtLeast(0))

suspend fun preloadCarouselImages(context: Context, previews: List<PreviewItem>) =
  withContext(Dispatchers.IO) {
    if (previews.isEmpty()) return@withContext
    delay(500L)
    for (preview in previews) {
      val url = preview.imageUrl?.takeIf { it.isNotBlank() } ?: continue
      if (ViturImageLoader.getCachedPreviewImageBitmap(context, url) != null) continue
      ViturImageLoader.preloadSinglePreviewImage(context, preview)
      delay(180L)
    }
  }

/**
 * Fills rectangular TV app tiles cleanly from top to bottom without dark letterbox bars AND
 * without horizontally cropping banner text/logos (e.g. LAMPA, HDRezka).
 */
private object SafeBannerContentScale : ContentScale {
  override fun computeScaleFactor(srcSize: Size, dstSize: Size): ScaleFactor {
    if (srcSize.width <= 0f || srcSize.height <= 0f || dstSize.width <= 0f || dstSize.height <= 0f) {
      return ScaleFactor(1f, 1f)
    }
    val scaleX = dstSize.width / srcSize.width
    val scaleY = dstSize.height / srcSize.height
    val ratioDelta = maxOf(scaleX / scaleY, scaleY / scaleX)
    return if (ratioDelta <= 1.38f) {
      ScaleFactor(scaleX, scaleY)
    } else {
      val fitScale = minOf(scaleX, scaleY)
      ScaleFactor(
        scaleX = scaleX.coerceAtMost(fitScale * 1.26f),
        scaleY = scaleY.coerceAtMost(fitScale * 1.26f),
      )
    }
  }
}

@Composable
fun AppTileArtwork(
  app: AppItem,
  modifier: Modifier = Modifier,
  showLabelInside: Boolean = true,
) {
  if (app.isCamera) {
    CameraTileArt(modifier)
  } else if (app.packageName != null) {
    InstalledAppTileArt(app = app, showLabelInside = showLabelInside, modifier = modifier)
  } else {
    when (app.presetKey) {
      "smarttube" -> SmartTubeTileArt(modifier)
      "lampa" -> LampaTileArt(modifier)
      "kinopoisk" -> KinopoiskTileArt(modifier)
      "tv_bro" -> TvBroTileArt(modifier)
      "live_tv" -> LiveTvTileArt(modifier)
      else -> InstalledAppTileArt(app = app, showLabelInside = showLabelInside, modifier = modifier)
    }
  }
}

@Composable
private fun SmartTubeTileArt(modifier: Modifier) {
  val bgBrush = remember { Brush.verticalGradient(listOf(Color(0xFF42474F), Color(0xFF282C33))) }
  val badgeBrush = remember { Brush.verticalGradient(listOf(Color(0xFFF43F5E), Color(0xFFDC2626))) }
  Box(
    modifier = modifier.background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier =
        Modifier.size(width = 68.dp, height = 44.dp)
          .clip(RoundedCornerShape(9.dp))
          .background(badgeBrush),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "S",
        color = Color.White,
        fontSize = 26.sp,
        fontWeight = FontWeight.ExtraBold,
      )
    }
    Box(
      modifier =
        Modifier.align(Alignment.BottomCenter)
          .padding(bottom = 10.dp)
          .size(width = 32.dp, height = 3.dp)
          .clip(RoundedCornerShape(2.dp))
          .background(Color(0xFF991B1B))
    )
  }
}

@Composable
private fun LampaTileArt(modifier: Modifier) {
  val bgBrush = remember { Brush.linearGradient(listOf(Color(0xFF171A24), Color(0xFF232734))) }
  BoxWithConstraints(
    modifier = modifier.background(bgBrush).padding(horizontal = 10.dp, vertical = 6.dp),
    contentAlignment = Alignment.Center,
  ) {
    val isNarrow = maxWidth < 130.dp
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Canvas(modifier = Modifier.size(if (isNarrow) 22.dp else 28.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(
          color = Color.White.copy(alpha = 0.25f),
          radius = size.minDimension * 0.45f,
          center = center,
          style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
          color = Color.White.copy(alpha = 0.55f),
          radius = size.minDimension * 0.29f,
          center = center,
          style = Stroke(width = 2.dp.toPx()),
        )
        drawCircle(
          color = Color.White,
          radius = size.minDimension * 0.13f,
          center = center,
        )
      }
      Spacer(modifier = Modifier.width(if (isNarrow) 5.dp else 7.dp))
      Text(
        text = "LAMPA",
        color = Color.White,
        fontSize = if (isNarrow) 12.sp else 14.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = if (isNarrow) 0.8.sp else 1.2.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun KinopoiskTileArt(modifier: Modifier) {
  val bgBrush = remember {
    Brush.linearGradient(
      listOf(Color(0xFF0A0A0C), Color(0xFF3E180B), Color(0xFFEA580C), Color(0xFFF59E0B))
    )
  }
  Box(
    modifier = modifier.background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "КИНОПОИСК",
        color = Color.White,
        fontSize = 13.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.3.sp,
      )
      Spacer(modifier = Modifier.size(2.dp))
      Text(
        text = "Яндекс Плюс",
        color = Color(0xFFFDE68A),
        fontSize = 9.sp,
        fontWeight = FontWeight.SemiBold,
      )
    }
  }
}

@Composable
private fun TvBroTileArt(modifier: Modifier) {
  val bgBrush = remember {
    Brush.linearGradient(listOf(Color(0xFF101935), Color(0xFF1E293B), Color(0xFF3B1D36)))
  }
  Box(
    modifier = modifier.background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
      Text(
        text = "TV",
        color = Color(0xFFFACC15),
        fontSize = 18.sp,
        fontWeight = FontWeight.Black,
      )
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = "BRO",
          color = Color(0xFF60A5FA),
          fontSize = 16.sp,
          fontWeight = FontWeight.ExtraBold,
          letterSpacing = 1.0.sp,
        )
        Spacer(modifier = Modifier.width(4.dp))
        Icon(
          imageVector = Icons.Rounded.Public,
          contentDescription = null,
          tint = Color(0xFFF97316),
          modifier = Modifier.size(16.dp),
        )
      }
    }
  }
}

@Composable
private fun LiveTvTileArt(modifier: Modifier) {
  val bgBrush = remember { Brush.linearGradient(listOf(Color(0xFF60A5FA), Color(0xFF93C5FD))) }
  Box(
    modifier = modifier.background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Row(verticalAlignment = Alignment.CenterVertically) {
      Icon(
        imageVector = Icons.Rounded.LiveTv,
        contentDescription = null,
        tint = Color.White,
        modifier = Modifier.size(28.dp),
      )
      Spacer(modifier = Modifier.width(7.dp))
      Text(
        text = "LIVE TV",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 0.6.sp,
      )
    }
  }
}

@Composable
private fun CameraTileArt(modifier: Modifier) {
  val colors = ViturTheme.colors
  val bgBrush =
    remember(colors.heroGradientStart, colors.heroGradientMid, colors.backgroundMid) {
      Brush.linearGradient(
        listOf(colors.backgroundDeep, colors.heroGradientStart, colors.backgroundMid)
      )
    }
  Box(
    modifier = modifier.background(bgBrush),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier.size(34.dp)
            .clip(CircleShape)
            .background(colors.cameraAccent.copy(alpha = 0.22f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Videocam,
          contentDescription = null,
          tint = colors.cameraAccent,
          modifier = Modifier.size(20.dp),
        )
      }
      Spacer(modifier = Modifier.width(7.dp))
      Column {
        Text(
          text = "Camera",
          color = colors.textPrimary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Bold,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
          Box(
            modifier = Modifier.size(5.dp).clip(CircleShape).background(colors.liveRed)
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = "LIVE",
            color = colors.glowAccent,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
fun InstalledAppTileArt(
  app: AppItem,
  showLabelInside: Boolean = true,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val colors = ViturTheme.colors
  val pkg = app.packageName
  val cachedInitial = remember(pkg) { pkg?.let { AppIconBitmapCache.cache.get(it) } }

  val artwork =
    if (cachedInitial != null) {
      cachedInitial
    } else {
      produceState<CachedAppArtwork?>(initialValue = null, key1 = pkg) {
        if (pkg == null) {
          value = null
          return@produceState
        }
        AppIconBitmapCache.cache.get(pkg)?.let {
          value = it
          return@produceState
        }
        val loaded = withContext(Dispatchers.IO) { loadAndCacheTileArtworkBlocking(context, pkg) }
        value = loaded
      }.value
    }

  val art = artwork
  // Avoid allocating and shading a full-card gradient behind opaque banners or glass library cards
  val containerModifier =
    if (art != null && (art.isBanner || !showLabelInside)) {
      modifier
    } else {
      val bgBrush =
        remember(colors.cardGradientStart, colors.cardGradientEnd, colors.backgroundMid) {
          Brush.linearGradient(
            listOf(colors.cardGradientEnd, colors.cardGradientStart, colors.backgroundMid)
          )
        }
      modifier.background(bgBrush)
    }

  Box(
    modifier = containerModifier,
    contentAlignment = Alignment.Center,
  ) {
    when {
      art != null && art.isBanner && !showLabelInside -> {
        Image(
          bitmap = art.bitmap,
          contentDescription = app.title,
          contentScale = SafeBannerContentScale,
          filterQuality = FilterQuality.Low,
          modifier = Modifier.fillMaxSize(),
        )
      }
      art != null && art.isBanner -> {
        Image(
          bitmap = art.bitmap,
          contentDescription = app.title,
          contentScale = SafeBannerContentScale,
          filterQuality = FilterQuality.Low,
          modifier = Modifier.fillMaxSize(),
        )
      }
      art != null && !showLabelInside -> {
        Image(
          bitmap = art.bitmap,
          contentDescription = app.title,
          contentScale = ContentScale.Fit,
          filterQuality = FilterQuality.Low,
          modifier =
            Modifier.fillMaxSize()
              .padding(4.dp)
              .clip(RoundedCornerShape(10.dp)),
        )
      }
      art != null -> {
        Row(
          modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.Center,
        ) {
          Image(
            bitmap = art.bitmap,
            contentDescription = app.title,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.Medium,
            modifier =
              Modifier.size(34.dp)
                .clip(RoundedCornerShape(8.dp)),
          )
          Spacer(modifier = Modifier.width(7.dp))
          Text(
            text = app.title,
            color = colors.textPrimary,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      else -> {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Tv,
            contentDescription = null,
            tint = colors.glowAccent,
            modifier = Modifier.size(26.dp),
          )
          if (showLabelInside) {
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = app.title,
              color = colors.textPrimary,
              style = MaterialTheme.typography.labelMedium,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }
    }
  }
}

@Composable
fun PreviewCardBackdrop(
  preview: PreviewItem,
  modifier: Modifier = Modifier,
  deferNetworkLoad: Boolean = false,
  forcePlaceholder: Boolean = false,
  loadDelayMs: Long = 0L,
) {
  val context = LocalContext.current
  val colors = ViturTheme.colors
  val normalizedPrimary = remember(preview.imageUrl) { normalizePreviewImageUrl(preview.imageUrl) }
  val normalizedFallback = remember(preview.fallbackImageUrl) { normalizePreviewImageUrl(preview.fallbackImageUrl) }
  val isActionTip = preview.intentUri?.startsWith("vitur://", ignoreCase = true) == true
  val hasDirectUrl = !normalizedPrimary.isNullOrBlank() || !normalizedFallback.isNullOrBlank()
  var resolvedExtraUrl by remember(preview.id, normalizedPrimary, normalizedFallback) { mutableStateOf<String?>(null) }
  var extraLookupDone by remember(preview.id, normalizedPrimary, normalizedFallback) { mutableStateOf(hasDirectUrl || isActionTip) }
  var triedHttpsUpgrade by remember(preview.id, normalizedPrimary) { mutableStateOf(false) }
  var useFallback by remember(preview.id, normalizedPrimary) { mutableStateOf(false) }
  var allFailed by remember(preview.id, normalizedPrimary) { mutableStateOf(false) }
  var failureReason by remember(preview.id, normalizedPrimary) { mutableStateOf<String?>(null) }

  LaunchedEffect(preview.id, hasDirectUrl, isActionTip, deferNetworkLoad, forcePlaceholder) {
    if (hasDirectUrl || isActionTip || deferNetworkLoad || forcePlaceholder || extraLookupDone) return@LaunchedEffect
    if (loadDelayMs > 0L) {
      delay(loadDelayMs)
    }
    val foundUrl = ViturImageLoader.resolveMissingCoverUrlForPreview(context, preview)
    resolvedExtraUrl = foundUrl
    if (foundUrl.isNullOrBlank()) {
      val missingLabel =
        if (ViturImageLoader.isIviPreview(preview)) "Нет ссылки (IVI)"
        else "Нет ссылки"
      failureReason = missingLabel
      CoverLoadDiagnostics.recordMissingUrl(
        itemKey = "${preview.id}|${preview.title}",
        sourceLabel = ViturImageLoader.describeMissingSource(preview),
        title = preview.title,
        reason = missingLabel,
      )
    }
    extraLookupDone = true
  }

  val activeUrl =
    when {
      allFailed -> null
      !resolvedExtraUrl.isNullOrBlank() -> resolvedExtraUrl
      useFallback -> normalizedFallback
      triedHttpsUpgrade && normalizedPrimary?.startsWith("http://", ignoreCase = true) == true ->
        "https://" + normalizedPrimary.substring(7)
      else -> normalizedPrimary ?: normalizedFallback
    }

  val cachedImageBitmap =
    remember(activeUrl) {
      ViturImageLoader.getCachedPreviewImageBitmap(context, activeUrl)
    }

  val shouldLoadAsync =
    cachedImageBitmap == null &&
      activeUrl != null &&
      !deferNetworkLoad &&
      !forcePlaceholder

  val asyncLoadedBitmap by produceState<ImageBitmap?>(
    initialValue = null,
    key1 = activeUrl,
    key2 = shouldLoadAsync,
    key3 = loadDelayMs,
  ) {
    if (!shouldLoadAsync || activeUrl == null) {
      value = null
      return@produceState
    }
    if (loadDelayMs > 0L) {
      delay(loadDelayMs)
    }
    val res =
      ViturImageLoader.loadPreviewImageBitmapWithDiagnostics(
        context = context,
        url = activeUrl,
        title = preview.title,
      )
    if (res.bitmap != null) {
      failureReason = null
      CoverLoadDiagnostics.recordSuccess(activeUrl, itemKey = "${preview.id}|${preview.title}")
      value = res.bitmap
    } else {
      val cur = activeUrl
      if (!triedHttpsUpgrade && !useFallback && cur.startsWith("http://", ignoreCase = true)) {
        triedHttpsUpgrade = true
      } else if (!useFallback && !normalizedFallback.isNullOrBlank() && normalizedFallback != cur) {
        useFallback = true
      } else {
        failureReason = res.failureReason
        allFailed = true
      }
    }
  }

  val resolvedBitmap = cachedImageBitmap ?: asyncLoadedBitmap
  val isResolvingMissingUrl = activeUrl == null && !extraLookupDone && !deferNetworkLoad && !forcePlaceholder

  val fallbackBrush =
    remember(preview.accentStartHex, preview.accentEndHex, colors.cardGradientStart, colors.cardGradientEnd) {
      if (preview.accentStartHex == 0xFF0F294A && preview.accentEndHex == 0xFF1E3A8A) {
        Brush.linearGradient(listOf(colors.cardGradientStart, colors.cardGradientEnd))
      } else {
        Brush.linearGradient(listOf(Color(preview.accentStartHex), Color(preview.accentEndHex)))
      }
    }

  Box(
    modifier =
      if (resolvedBitmap != null) modifier else modifier.background(colors.surfaceGlass)
  ) {
    if (resolvedBitmap != null) {
      // Synchronous frame-0 or single-decode ImageBitmap draw with zero AsyncImage painter overhead
      Image(
        bitmap = resolvedBitmap,
        contentDescription = preview.title,
        contentScale = ContentScale.Crop,
        filterQuality = FilterQuality.Low,
        modifier = Modifier.fillMaxSize(),
      )
    } else if (activeUrl != null || isResolvingMissingUrl) {
      // Clean silent card gradient while settling or loading off-thread
      Box(modifier = Modifier.fillMaxSize().background(fallbackBrush))
    } else {
      Box(modifier = Modifier.fillMaxSize().background(fallbackBrush))
      Canvas(modifier = Modifier.fillMaxSize()) {
        when (preview.artKind) {
          PreviewArtKind.FIREPLACE -> {
            drawCircle(
              color = Color(0xFFEA580C).copy(alpha = 0.55f),
              center = Offset(size.width * 0.5f, size.height * 0.7f),
              radius = size.width * 0.36f,
            )
            drawRoundRect(
              color = Color(0xFF451A03),
              topLeft = Offset(size.width * 0.2f, size.height * 0.72f),
              size = Size(size.width * 0.6f, size.height * 0.14f),
              cornerRadius = CornerRadius(10f, 10f),
            )
          }
          else -> {
            drawCircle(
              color = Color.White.copy(alpha = 0.10f),
              radius = size.width * 0.30f,
              center = Offset(size.width * 0.76f, size.height * 0.26f),
            )
            drawCircle(
              color = Color.White.copy(alpha = 0.06f),
              radius = size.width * 0.22f,
              center = Offset(size.width * 0.2f, size.height * 0.8f),
            )
          }
        }
      }
      Icon(
        imageVector = Icons.Rounded.Movie,
        contentDescription = null,
        tint = Color.White.copy(alpha = 0.22f),
        modifier = Modifier.align(Alignment.Center).size(38.dp),
      )
      if (!failureReason.isNullOrBlank()) {
        Text(
          text = failureReason.orEmpty(),
          color = if (allFailed) Color(0xFFFCA5A5) else Color(0xFFFDE68A),
          style = MaterialTheme.typography.labelSmall,
          fontSize = 10.sp,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier =
            Modifier.align(Alignment.TopEnd)
              .padding(8.dp)
              .background(Color.Black.copy(alpha = 0.68f), RoundedCornerShape(6.dp))
              .padding(horizontal = 6.dp, vertical = 2.dp),
        )
      }
    }
  }
}

/**
 * Zero-redraw GPU-layer focus highlight, luminous top rim, and diagonal glass sheen sweep.
 *
 * All brushes and strokes are allocated and recorded ONCE inside `drawWithCache`.
 * During focus/sheen animations, Compose mutates ONLY RenderNode `alpha` and `translationX`
 * inside `graphicsLayer`, keeping parent card artwork 100% static and maintaining a locked 60 FPS
 * even on low-end Android TV GPUs.
 */
@Composable
internal fun FocusHighlightOverlay(
  focusProgressState: State<Float>,
  cornerRadius: Dp,
  accentColor: Color,
  borderColor: Color,
  borderWidth: Dp,
  focusFillColor: Color = Color.Transparent,
  outerHaloColor: Color? = null,
  smallCornerRadius: Dp = cornerRadius,
  modifier: Modifier = Modifier.fillMaxSize(),
) {
  Spacer(
    modifier =
      modifier
        .graphicsLayer {
          alpha = focusProgressState.value
        }
        .drawWithCache {
          val cornerPx = cornerRadius.toPx()
          val smallPx = smallCornerRadius.toPx()
          val isAsymmetric = kotlin.math.abs(cornerPx - smallPx) > 0.5f
          val strokePx = borderWidth.toPx()
          val haloStrokePx = strokePx + 2.5.dp.toPx()
          val topRimHeightPx = 2.5.dp.toPx()
          val asymPath =
            if (isAsymmetric) {
              androidx.compose.ui.graphics.Path().apply {
                addRoundRect(
                  androidx.compose.ui.geometry.RoundRect(
                    left = 0f,
                    top = 0f,
                    right = size.width,
                    bottom = size.height,
                    topLeftCornerRadius = CornerRadius(cornerPx, cornerPx),
                    topRightCornerRadius = CornerRadius(smallPx, smallPx),
                    bottomRightCornerRadius = CornerRadius(cornerPx, cornerPx),
                    bottomLeftCornerRadius = CornerRadius(smallPx, smallPx),
                  )
                )
              }
            } else {
              null
            }
          val rimBrush =
            Brush.horizontalGradient(
              colors =
                listOf(
                  Color.Transparent,
                  accentColor.copy(alpha = 0.48f),
                  Color.White.copy(alpha = 0.40f),
                  accentColor.copy(alpha = 0.48f),
                  Color.Transparent,
                )
            )
          onDrawBehind {
            if (asymPath != null) {
              if (focusFillColor.alpha > 0.001f) {
                drawPath(path = asymPath, color = focusFillColor)
              }
              val rimInset = (cornerPx * 0.45f).coerceAtMost(size.width * 0.2f)
              drawRect(
                brush = rimBrush,
                topLeft = Offset(rimInset, 0f),
                size = Size((size.width - rimInset * 2f).coerceAtLeast(0f), topRimHeightPx),
              )
              if (outerHaloColor != null) {
                drawPath(
                  path = asymPath,
                  color = outerHaloColor,
                  style = Stroke(width = haloStrokePx),
                )
              }
              drawPath(
                path = asymPath,
                color = borderColor,
                style = Stroke(width = strokePx),
              )
            } else {
              if (focusFillColor.alpha > 0.001f) {
                drawRoundRect(
                  color = focusFillColor,
                  cornerRadius = CornerRadius(cornerPx, cornerPx),
                )
              }
              val rimInset = (cornerPx * 0.45f).coerceAtMost(size.width * 0.2f)
              drawRect(
                brush = rimBrush,
                topLeft = Offset(rimInset, 0f),
                size = Size((size.width - rimInset * 2f).coerceAtLeast(0f), topRimHeightPx),
              )
              if (outerHaloColor != null) {
                drawRoundRect(
                  color = outerHaloColor,
                  cornerRadius = CornerRadius(cornerPx, cornerPx),
                  style = Stroke(width = haloStrokePx),
                )
              }
              drawRoundRect(
                color = borderColor,
                cornerRadius = CornerRadius(cornerPx, cornerPx),
                style = Stroke(width = strokePx),
              )
            }
          }
        }
  )
}

