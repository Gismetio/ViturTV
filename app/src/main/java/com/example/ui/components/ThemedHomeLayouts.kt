package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.Matrix as AndroidMatrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.util.LruCache
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusGroup
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.graphics.drawable.toBitmap
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import com.example.data.AppIconDiskCache
import com.example.data.YandexScenario
import com.example.data.YandexSmartDevice
import com.example.model.AppItem
import com.example.model.MacOsLiveWallpaper
import com.example.model.MacOsRandomWallpaperCategory
import com.example.model.MacOsStaticWallpaper
import com.example.model.MacOsWallpaperMode
import com.example.model.PreviewItem
import com.example.model.RandomWallpaperCatalog
import com.example.model.WeatherInfo
import com.example.ui.LauncherUiState
import com.example.ui.theme.LocalIsRandomWallpaperActive
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Isolated ambient backdrop state so dock scrolling and preview switches only update the backdrop
 * layer instead of recomposing MainActivity, AeroTopBar, and the entire dashboard.
 */
@Stable
class AmbientBackdropController {
  var artworkUrl by mutableStateOf<String?>(null)
  var fallbackApp by mutableStateOf<AppItem?>(null)
  var hasPreviews by mutableStateOf(true)

  fun update(url: String?, app: AppItem?, hasPreviews: Boolean) {
    if (artworkUrl != url) artworkUrl = url
    if (fallbackApp?.id != app?.id) fallbackApp = app
    if (this.hasPreviews != hasPreviews) this.hasPreviews = hasPreviews
  }
}

private object SquareIconBitmapCache {
  // Raw copies only needed occasionally for AMBIENT streak backdrop — keep tiny on 1 GB RAM TVs
  val cache = LruCache<String, Bitmap>(12)
  // Rounded 96x96 ARGB_8888 (36 KB each) — 48 entries = ~1.7 MB RAM total (covers dock + 2 full pages)
  val roundedCache = LruCache<String, ImageBitmap>(48)
  val roundedRawCache = LruCache<String, Bitmap>(24)
}

private object StreakBackdropCache {
  val cache = LruCache<String, ImageBitmap>(48)
}

/**
 * Bakes vertical color streaks together with top/bottom/side vignettes into ONE opaque 64×36
 * ImageBitmap. Rendering one opaque drawImage eliminates 3 stacked full-screen 4K alpha blends.
 */
private fun buildVerticalStreakBitmap(source: Bitmap): ImageBitmap {
  val outW = 64
  val outH = 36
  val srcW = source.width.coerceAtLeast(1)
  val srcH = source.height.coerceAtLeast(1)
  val ySamples = 6
  val pixels = IntArray(outW * outH)
  val colR = FloatArray(outW)
  val colG = FloatArray(outW)
  val colB = FloatArray(outW)

  for (x in 0 until outW) {
    val sx = ((x + 0.5f) * srcW / outW).toInt().coerceIn(0, srcW - 1)
    var rSum = 0
    var gSum = 0
    var bSum = 0
    for (yi in 0 until ySamples) {
      val sy = ((yi + 0.5f) * srcH / ySamples).toInt().coerceIn(0, srcH - 1)
      val c = source.getPixel(sx, sy)
      rSum += AndroidColor.red(c)
      gSum += AndroidColor.green(c)
      bSum += AndroidColor.blue(c)
    }
    val r = rSum / ySamples.toFloat()
    val g = gSum / ySamples.toFloat()
    val b = bSum / ySamples.toFloat()
    val avg = (r + g + b) / 3f
    colR[x] = ((avg + (r - avg) * 1.45f) * 0.58f).coerceIn(8f, 175f)
    colG[x] = ((avg + (g - avg) * 1.45f) * 0.58f).coerceIn(8f, 175f)
    colB[x] = ((avg + (b - avg) * 1.45f) * 0.58f).coerceIn(10f, 185f)
  }

  for (y in 0 until outH) {
    val ny = y.toFloat() / (outH - 1).coerceAtLeast(1)
    // Vertical vignette matching previous 0f/0.34f/0.66f/1f alpha scrims
    val vDark =
      when {
        ny < 0.34f -> 0.58f - (ny / 0.34f) * (0.58f - 0.32f)
        ny < 0.66f -> 0.32f + ((ny - 0.34f) / 0.32f) * (0.44f - 0.32f)
        else -> 0.44f + ((ny - 0.66f) / 0.34f) * (0.78f - 0.44f)
      }
    val vKeep = 1f - vDark
    val rowOffset = y * outW
    for (x in 0 until outW) {
      val nx = x.toFloat() / (outW - 1).coerceAtLeast(1)
      val sDark =
        when {
          nx < 0.20f -> 0.51f - (nx / 0.20f) * (0.51f - 0.13f)
          nx > 0.80f -> 0.13f + ((nx - 0.80f) / 0.20f) * (0.51f - 0.13f)
          else -> 0.13f
        }
      val keep = vKeep * (1f - sDark)
      val baseR = 6f * (1f - keep)
      val baseG = 8f * (1f - keep)
      val baseB = 14f * (1f - keep)
      val pr = (colR[x] * keep + baseR).toInt().coerceIn(0, 255)
      val pg = (colG[x] * keep + baseG).toInt().coerceIn(0, 255)
      val pb = (colB[x] * keep + baseB).toInt().coerceIn(0, 255)
      pixels[rowOffset + x] = AndroidColor.argb(255, pr, pg, pb)
    }
  }
  val bmp = Bitmap.createBitmap(pixels, outW, outH, Bitmap.Config.ARGB_8888)
  return bmp.asImageBitmap()
}

private const val SQUARE_ICON_PX = 96

private fun roundBitmapWithHairlineBorderBitmap(source: Bitmap, radiusFraction: Float = 0.23f): Bitmap {
  val size = SQUARE_ICON_PX
  val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(out)
  val scaled =
    if (source.width == size && source.height == size) source
    else Bitmap.createScaledBitmap(source, size, size, true)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
  paint.shader = BitmapShader(scaled, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
  val radius = size * radiusFraction
  val rect = RectF(0f, 0f, size.toFloat(), size.toFloat())
  canvas.drawRoundRect(rect, radius, radius, paint)

  val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
    style = Paint.Style.STROKE
    strokeWidth = 1.6f
    color = AndroidColor.argb(42, 255, 255, 255)
  }
  val insetRect = RectF(0.8f, 0.8f, size - 0.8f, size - 0.8f)
  canvas.drawRoundRect(insetRect, radius, radius, borderPaint)
  if (scaled !== source) {
    scaled.recycle()
  }
  return out
}

/** Loads a packed binary square icon atlas straight into RAM in one sequential flash read. */
fun hydrateSquareIconsFromAtlas(context: Context, atlasName: String, maxEntries: Int = 18): Int {
  val entries = AppIconDiskCache.readPackedAtlasFast(context, atlasName, maxEntries)
  if (entries.isEmpty()) return 0
  for (entry in entries) {
    SquareIconBitmapCache.roundedRawCache.put(entry.packageName, entry.bitmap)
    SquareIconBitmapCache.roundedCache.put(entry.packageName, entry.bitmap.asImageBitmap())
  }
  return entries.size
}

/** Fast disk-only pre-warm of rounded square dock icons (zero PackageManager Binder IPCs). */
fun hydrateFavoriteSquareIconsFromDisk(context: Context, packageNames: List<String>) {
  val appCtx = context.applicationContext
  for (pkg in packageNames) {
    if (pkg.isBlank() || SquareIconBitmapCache.roundedCache.get(pkg) != null) continue
    val bmp = AppIconDiskCache.readSquareIconBitmap(appCtx, pkg) ?: continue
    SquareIconBitmapCache.roundedRawCache.put(pkg, bmp)
    SquareIconBitmapCache.roundedCache.put(pkg, bmp.asImageBitmap())
  }
}

internal fun invalidateSquareIconMemoryCache(packageName: String) {
  SquareIconBitmapCache.cache.remove(packageName)
  SquareIconBitmapCache.roundedCache.remove(packageName)
  SquareIconBitmapCache.roundedRawCache.remove(packageName)
}

internal fun warmSquareIconIfMissing(context: Context, packageName: String) {
  val appCtx = context.applicationContext
  if (SquareIconBitmapCache.roundedCache.get(packageName) != null) return
  AppIconDiskCache.readSquareIconBitmap(appCtx, packageName)?.let { diskBmp ->
    val scaled =
      if (diskBmp.width != SQUARE_ICON_PX || diskBmp.height != SQUARE_ICON_PX) {
        Bitmap.createScaledBitmap(diskBmp, SQUARE_ICON_PX, SQUARE_ICON_PX, true).also {
          AppIconDiskCache.writeSquareIconBitmap(appCtx, packageName, it)
        }
      } else {
        diskBmp
      }
    SquareIconBitmapCache.roundedRawCache.put(packageName, scaled)
    SquareIconBitmapCache.roundedCache.put(packageName, scaled.asImageBitmap())
    return
  }
  runCatching {
    val raw = appCtx.packageManager.getApplicationIcon(packageName).toBitmap(width = SQUARE_ICON_PX, height = SQUARE_ICON_PX)
    val rounded = roundBitmapWithHairlineBorderBitmap(raw)
    AppIconDiskCache.writeSquareIconBitmap(appCtx, packageName, rounded)
    if (raw !== rounded) raw.recycle()
    SquareIconBitmapCache.roundedRawCache.put(packageName, rounded)
    SquareIconBitmapCache.roundedCache.put(packageName, rounded.asImageBitmap())
  }
}

suspend fun preloadFavoriteSquareIcons(context: Context, apps: List<AppItem>) =
  withContext(Dispatchers.IO) {
    for (app in apps) {
      val pkg = app.packageName ?: continue
      if (app.isCamera) continue
      warmSquareIconIfMissing(context, pkg)
    }
  }

/**
 * Rebuilds a packed raw-pixel square icon atlas ONLY when the deterministic FNV-1a package hash
 * changed or the atlas file is missing. Runs lazily after cold boot settles.
 */
suspend fun rebuildSquareIconAtlasIfNeeded(
  context: Context,
  apps: List<AppItem>,
  atlasName: String,
) = withContext(Dispatchers.IO) {
  val appCtx = context.applicationContext
  val packages = apps.filter { !it.isCamera }.mapNotNull { it.packageName }.filter { it.isNotBlank() }.distinct().take(18)
  if (packages.isEmpty()) return@withContext
  val pm = appCtx.packageManager
  val timestamps = HashMap<String, Long>(packages.size)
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
    warmSquareIconIfMissing(appCtx, pkg)
    val rawBmp =
      SquareIconBitmapCache.roundedRawCache.get(pkg)?.takeIf { !it.isRecycled }
        ?: AppIconDiskCache.readSquareIconBitmap(appCtx, pkg)
        ?: continue
    val sized =
      if (rawBmp.width != SQUARE_ICON_PX || rawBmp.height != SQUARE_ICON_PX) {
        Bitmap.createScaledBitmap(rawBmp, SQUARE_ICON_PX, SQUARE_ICON_PX, true)
      } else {
        rawBmp
      }
    entries.add(
      AppIconDiskCache.AtlasEntry(
        packageName = pkg,
        bitmap = sized,
        isBanner = false,
        isLightArtwork = false,
      )
    )
  }
  AppIconDiskCache.writePackedAtlas(appCtx, atlasName, entries, desiredHash)
}

private suspend fun loadPreviewSoftwareBitmap(context: Context, url: String): Bitmap? {
  ViturImageLoader.getCachedPreviewBitmap(context, url)?.let { return it }
  return withContext(Dispatchers.IO) {
    runCatching {
      val result = ViturImageLoader.get(context).execute(ViturImageLoader.buildPreviewImageRequest(context, url))
      if (result is SuccessResult) {
        result.drawable.toBitmap(width = 160, height = 90, config = Bitmap.Config.RGB_565)
      } else {
        null
      }
    }.getOrNull()
  }
}

private suspend fun loadSquareIconBitmap(context: Context, packageName: String): Bitmap? {
  SquareIconBitmapCache.cache.get(packageName)?.takeIf { !it.isRecycled }?.let { return it }
  SquareIconBitmapCache.roundedRawCache.get(packageName)?.takeIf { !it.isRecycled }?.let { return it }
  return withContext(Dispatchers.IO) {
    AppIconDiskCache.readSquareIconBitmap(context, packageName)?.let { diskBmp ->
      SquareIconBitmapCache.roundedRawCache.put(packageName, diskBmp)
      SquareIconBitmapCache.roundedCache.put(packageName, diskBmp.asImageBitmap())
      return@withContext diskBmp
    }
    runCatching {
      val bmp = context.packageManager.getApplicationIcon(packageName).toBitmap(width = SQUARE_ICON_PX, height = SQUARE_ICON_PX)
      val rounded = roundBitmapWithHairlineBorderBitmap(bmp)
      AppIconDiskCache.writeSquareIconBitmap(context, packageName, rounded)
      SquareIconBitmapCache.cache.put(packageName, bmp)
      SquareIconBitmapCache.roundedRawCache.put(packageName, rounded)
      SquareIconBitmapCache.roundedCache.put(packageName, rounded.asImageBitmap())
      bmp
    }.getOrNull()
  }
}

private suspend fun loadRoundedSquareIconImageBitmap(context: Context, packageName: String): ImageBitmap? {
  SquareIconBitmapCache.roundedCache.get(packageName)?.let { return it }
  return withContext(Dispatchers.IO) {
    SquareIconBitmapCache.roundedCache.get(packageName)?.let { return@withContext it }
    AppIconDiskCache.readSquareIconBitmap(context, packageName)?.let { diskBmp ->
      val img = diskBmp.asImageBitmap()
      SquareIconBitmapCache.roundedRawCache.put(packageName, diskBmp)
      SquareIconBitmapCache.roundedCache.put(packageName, img)
      return@withContext img
    }
    runCatching {
      val bmp = context.packageManager.getApplicationIcon(packageName).toBitmap(width = SQUARE_ICON_PX, height = SQUARE_ICON_PX)
      val rounded = roundBitmapWithHairlineBorderBitmap(bmp)
      AppIconDiskCache.writeSquareIconBitmap(context, packageName, rounded)
      if (bmp !== rounded) bmp.recycle()
      val img = rounded.asImageBitmap()
      SquareIconBitmapCache.roundedRawCache.put(packageName, rounded)
      SquareIconBitmapCache.roundedCache.put(packageName, img)
      img
    }.getOrNull()
  }
}

/**
 * Full-screen MacOS ambient vertical-streak backdrop (single opaque 64×36 ImageBitmap with baked
 * vignettes — 1 GPU draw pass instead of 3 stacked 4K alpha gradients!).
 */
@Composable
fun MacOsStreakBackdrop(
  controller: AmbientBackdropController,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val artworkUrl = controller.artworkUrl
  val fallbackApp = controller.fallbackApp
  val cacheKey = artworkUrl?.takeIf { it.isNotBlank() } ?: fallbackApp?.packageName ?: fallbackApp?.id ?: "default"

  val streakBitmap by produceState<ImageBitmap?>(
    initialValue = StreakBackdropCache.cache.get(cacheKey),
    key1 = cacheKey,
    key2 = artworkUrl,
    key3 = fallbackApp?.packageName,
  ) {
    StreakBackdropCache.cache.get(cacheKey)?.let {
      value = it
      return@produceState
    }
    // Instant fallback from cached app icon if preview bitmap is not yet in RAM
    val fastIconBmp =
      fallbackApp?.packageName?.let { pkg ->
        SquareIconBitmapCache.cache.get(pkg)?.takeIf { !it.isRecycled }
      }
    if (fastIconBmp != null && value == null) {
      value = buildVerticalStreakBitmap(fastIconBmp)
    }
    val built =
      withContext(Dispatchers.IO) {
        val srcBmp: Bitmap? =
          if (!artworkUrl.isNullOrBlank()) {
            // Strictly RAM cache first so scrolling never stalls the decoder
            ViturImageLoader.getCachedPreviewBitmap(context, artworkUrl)
              ?: fallbackApp?.packageName?.let { loadSquareIconBitmap(context, it) }
          } else {
            fallbackApp?.packageName?.let { loadSquareIconBitmap(context, it) }
          }
        srcBmp?.takeIf { !it.isRecycled }?.let { buildVerticalStreakBitmap(it) }
      }
    if (built != null) {
      StreakBackdropCache.cache.put(cacheKey, built)
      value = built
    }
  }

  val fallbackBrush = remember {
    Brush.horizontalGradient(
      listOf(
        Color(0xFF07090F),
        Color(0xFF100E1B),
        Color(0xFF0C1422),
        Color(0xFF150F15),
        Color(0xFF07090F),
      )
    )
  }

  val currentBmp = streakBitmap
  if (currentBmp != null) {
    Canvas(modifier = modifier.fillMaxSize()) {
      drawImage(
        image = currentBmp,
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.Low,
      )
    }
  } else {
    Box(modifier = modifier.fillMaxSize().background(fallbackBrush))
  }
}

private object StaticWallpaperBitmapCache {
  val cache = LruCache<String, ImageBitmap>(8)
  val liveBaseCache = LruCache<String, ImageBitmap>(6)
  val liveOrbCache = LruCache<String, ImageBitmap>(18)
  val randomBakedCache = LruCache<String, ImageBitmap>(3)
  @Volatile var lastRandomWallpaperUrl: String? = null
  @Volatile var lastRandomWallpaperBitmap: ImageBitmap? = null
}

internal fun getCachedRandomWallpaperSnapshot(): Pair<String?, ImageBitmap?> {
  return StaticWallpaperBitmapCache.lastRandomWallpaperUrl to
    StaticWallpaperBitmapCache.lastRandomWallpaperBitmap
}

internal fun getCachedRandomWallpaperBitmapForUrl(url: String): ImageBitmap? {
  val suffix = "_$url"
  val snapshot = StaticWallpaperBitmapCache.randomBakedCache.snapshot()
  for ((key, bmp) in snapshot) {
    if (key.endsWith(suffix)) return bmp
  }
  return null
}

fun clearRandomWallpaperMemoryCache() {
  StaticWallpaperBitmapCache.randomBakedCache.evictAll()
  StaticWallpaperBitmapCache.lastRandomWallpaperUrl = null
  StaticWallpaperBitmapCache.lastRandomWallpaperBitmap = null
}

private fun bakeRandomWallpaperBitmap(
  src: Bitmap,
  outW: Int,
  outH: Int,
): ImageBitmap {
  val w = outW.coerceAtLeast(1)
  val h = outH.coerceAtLeast(1)
  val out = Bitmap.createBitmap(w, h, Bitmap.Config.RGB_565)
  val canvas = AndroidCanvas(out)
  val srcW = src.width.coerceAtLeast(1)
  val srcH = src.height.coerceAtLeast(1)
  val targetAspect = w.toFloat() / h.toFloat()
  val srcAspect = srcW.toFloat() / srcH.toFloat()
  val srcRect =
    if (srcAspect > targetAspect) {
      val cropW = (srcH * targetAspect).roundToInt().coerceIn(1, srcW)
      val left = ((srcW - cropW) / 2).coerceAtLeast(0)
      android.graphics.Rect(left, 0, left + cropW, srcH)
    } else {
      val cropH = (srcW / targetAspect).roundToInt().coerceIn(1, srcH)
      val top = ((srcH - cropH) / 2).coerceAtLeast(0)
      android.graphics.Rect(0, top, srcW, top + cropH)
    }
  val dstRect = android.graphics.Rect(0, 0, w, h)
  val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
  canvas.drawBitmap(src, srcRect, dstRect, paint)

  // Bake the dark readability gradient scrim directly into the opaque RGB_565 bitmap once on IO,
  // avoiding a full-screen alpha-blended gradient shader pass on every UI animation frame.
  val scrimPaint = Paint(Paint.DITHER_FLAG)
  scrimPaint.shader =
    android.graphics.LinearGradient(
      0f,
      0f,
      0f,
      h.toFloat(),
      intArrayOf(0x88000000.toInt(), 0x42000000, 0x94000000.toInt()),
      floatArrayOf(0f, 0.42f, 1f),
      Shader.TileMode.CLAMP,
    )
  canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), scrimPaint)
  return out.asImageBitmap()
}

private fun blendChannel(c0: Int, c1: Int, t: Float): Float = c0 + (c1 - c0) * t

/**
 * Smooth, block-free, opaque RGB_565 base backdrop for LIVE wallpapers (zero dithering stripes,
 * ~24 KB total RAM, drawn once with zero per-frame redraws).
 */
private fun buildLiveBaseTexture(preset: MacOsLiveWallpaper): ImageBitmap {
  val w = 128
  val h = 72
  val pixels = IntArray(w * h)
  val baseR = (preset.baseHex.toInt() ushr 16) and 0xFF
  val baseG = (preset.baseHex.toInt() ushr 8) and 0xFF
  val baseB = preset.baseHex.toInt() and 0xFF

  val w1R = (preset.wave1Hex.toInt() ushr 16) and 0xFF
  val w1G = (preset.wave1Hex.toInt() ushr 8) and 0xFF
  val w1B = preset.wave1Hex.toInt() and 0xFF

  val w2R = (preset.wave2Hex.toInt() ushr 16) and 0xFF
  val w2G = (preset.wave2Hex.toInt() ushr 8) and 0xFF
  val w2B = preset.wave2Hex.toInt() and 0xFF

  val wm = (w - 1).coerceAtLeast(1).toFloat()
  val hm = (h - 1).coerceAtLeast(1).toFloat()
  for (y in 0 until h) {
    val v = y / hm
    val row = y * w
    for (x in 0 until w) {
      val u = x / wm
      // Gentle smooth diagonal ambient bed (no harsh bands or stripes).
      val dx1 = u - 0.18f
      val dy1 = v - 0.25f
      val g1 = kotlin.math.exp(-(dx1 * dx1 * 1.4f + dy1 * dy1 * 2.1f)) * 0.26f

      val dx2 = u - 0.84f
      val dy2 = v - 0.78f
      val g2 = kotlin.math.exp(-(dx2 * dx2 * 1.3f + dy2 * dy2 * 1.9f)) * 0.24f

      var r = blendChannel(baseR, w1R, g1)
      var g = blendChannel(baseG, w1G, g1)
      var b = blendChannel(baseB, w1B, g1)

      r += (w2R - r) * g2
      g += (w2G - g) * g2
      b += (w2B - b) * g2

      val ir = r.roundToInt().coerceIn(0, 255)
      val ig = g.roundToInt().coerceIn(0, 255)
      val ib = b.roundToInt().coerceIn(0, 255)
      pixels[row + x] = (0xFF shl 24) or (ir shl 16) or (ig shl 8) or ib
    }
  }
  val argb = Bitmap.createBitmap(pixels, w, h, Bitmap.Config.ARGB_8888)
  val rgb565 = argb.copy(Bitmap.Config.RGB_565, false)
  return if (rgb565 != null) {
    argb.recycle()
    rgb565.asImageBitmap()
  } else {
    argb.asImageBitmap()
  }
}

/**
 * Generates a silky 96×96 Gaussian-falloff radial glow sprite whose edge alpha reaches exact 0.0,
 * making visible seams, borders, or stripes mathematically impossible when translated on GPU.
 */
private fun buildLiveGlowOrbTexture(
  outerColorHex: Long,
  coreColorHex: Long,
  peakAlpha: Float,
): ImageBitmap {
  val size = 96
  val pixels = IntArray(size * size)
  val oR = (outerColorHex.toInt() ushr 16) and 0xFF
  val oG = (outerColorHex.toInt() ushr 8) and 0xFF
  val oB = outerColorHex.toInt() and 0xFF

  val cR = (coreColorHex.toInt() ushr 16) and 0xFF
  val cG = (coreColorHex.toInt() ushr 8) and 0xFF
  val cB = coreColorHex.toInt() and 0xFF

  val center = (size - 1) * 0.5f
  val invRadius = 1f / center

  for (y in 0 until size) {
    val ny = (y - center) * invRadius
    val ny2 = ny * ny
    val row = y * size
    for (x in 0 until size) {
      val nx = (x - center) * invRadius
      val r2 = nx * nx + ny2
      if (r2 >= 1f) {
        pixels[row + x] = 0
      } else {
        // Smooth Gaussian multiplied by smooth edge fade to guarantee exact 0 at r = 1.
        val edge = (1f - r2)
        val gauss = kotlin.math.exp(-r2 * 4.2f) * edge * edge
        val coreMix = kotlin.math.exp(-r2 * 5.2f).coerceIn(0f, 1f) * 0.45f
        val a = (peakAlpha * gauss * 255f).roundToInt().coerceIn(0, 255)
        val r = blendChannel(oR, cR, coreMix).roundToInt().coerceIn(0, 255)
        val g = blendChannel(oG, cG, coreMix).roundToInt().coerceIn(0, 255)
        val b = blendChannel(oB, cB, coreMix).roundToInt().coerceIn(0, 255)
        pixels[row + x] = (a shl 24) or (r shl 16) or (g shl 8) or b
      }
    }
  }
  return Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
}

private val MacOsSpotlightCardShape = RoundedCornerShape(16.dp)
private val MacOsSpotlightThumbShape = RoundedCornerShape(10.dp)
private val MacOsDockCapsuleShape = RoundedCornerShape(24.dp)
private val MacOsDockIconShape = RoundedCornerShape(14.dp)

private fun buildStaticWallpaperBitmap(preset: MacOsStaticWallpaper): ImageBitmap {
  val w = 96
  val h = 54
  val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
  val canvas = AndroidCanvas(bmp)
  val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
  paint.shader =
    android.graphics.LinearGradient(
      0f,
      0f,
      0f,
      h.toFloat(),
      intArrayOf(preset.topHex.toInt(), preset.midHex.toInt(), preset.bottomHex.toInt()),
      floatArrayOf(0f, 0.52f, 1f),
      Shader.TileMode.CLAMP,
    )
  canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
  paint.shader =
    android.graphics.RadialGradient(
      w * 0.28f,
      h * 0.24f,
      w * 0.58f,
      intArrayOf((preset.glowHex.toInt() and 0x00FFFFFF) or 0x7A000000, 0),
      floatArrayOf(0f, 1f),
      Shader.TileMode.CLAMP,
    )
  canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
  paint.shader =
    android.graphics.RadialGradient(
      w * 0.78f,
      h * 0.78f,
      w * 0.50f,
      intArrayOf((preset.glowHex.toInt() and 0x00FFFFFF) or 0x52000000, 0),
      floatArrayOf(0f, 1f),
      Shader.TileMode.CLAMP,
    )
  canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
  return bmp.asImageBitmap()
}

/**
 * Unified MacOS wallpaper renderer supporting:
 * - STATIC: single opaque 96×54 ImageBitmap (locked 60 FPS, zero alpha blending, calm static look)
 * - AMBIENT ("Рандомные обои"): curated 4K internet photos by category rotating smoothly every 5 minutes
 * - LIVE: seamless edge-free periodic aurora/nebula Shader layers panning continuously at 60 FPS
 */
@Composable
fun MacOsWallpaperBackdrop(
  modeId: String,
  staticPresetId: String,
  livePresetId: String = "aurora",
  randomCategoryId: String = "auto",
  selectedUrlsByCategory: Map<String, Set<String>> = emptyMap(),
  customPoolsByCategory: Map<String, List<String>> = emptyMap(),
  randomRefreshTick: Int = 0,
  controller: AmbientBackdropController,
  animateLiveOrbs: Boolean,
  modifier: Modifier = Modifier,
) {
  val mode = remember(modeId) { MacOsWallpaperMode.fromId(modeId) }
  when (mode) {
    MacOsWallpaperMode.AMBIENT -> {
      RandomWallpaperBackdrop(
        categoryId = randomCategoryId,
        selectedUrlsByCategory = selectedUrlsByCategory,
        customPoolsByCategory = customPoolsByCategory,
        randomRefreshTick = randomRefreshTick,
        modifier = modifier,
      )
    }
    MacOsWallpaperMode.STATIC -> {
      val preset = remember(staticPresetId) { MacOsStaticWallpaper.fromId(staticPresetId) }
      val staticBmp =
        remember(preset.id) {
          StaticWallpaperBitmapCache.cache.get(preset.id)
            ?: buildStaticWallpaperBitmap(preset).also {
              StaticWallpaperBitmapCache.cache.put(preset.id, it)
            }
        }
      Canvas(modifier = modifier.fillMaxSize().graphicsLayer {}) {
        drawImage(
          image = staticBmp,
          dstOffset = IntOffset.Zero,
          dstSize = IntSize(size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1)),
          filterQuality = FilterQuality.Low,
        )
      }
    }
    MacOsWallpaperMode.LIVE -> {
      val preset = remember(livePresetId) { MacOsLiveWallpaper.fromId(livePresetId) }
      val baseBmp =
        remember(preset.id) {
          StaticWallpaperBitmapCache.liveBaseCache.get(preset.id)
            ?: buildLiveBaseTexture(preset).also {
              StaticWallpaperBitmapCache.liveBaseCache.put(preset.id, it)
            }
        }
      val orb1Bmp =
        remember(preset.id) {
          val k = "${preset.id}_orb1"
          StaticWallpaperBitmapCache.liveOrbCache.get(k)
            ?: buildLiveGlowOrbTexture(preset.wave1Hex, preset.ribbonHex, peakAlpha = 0.72f).also {
              StaticWallpaperBitmapCache.liveOrbCache.put(k, it)
            }
        }
      val orb2Bmp =
        remember(preset.id) {
          val k = "${preset.id}_orb2"
          StaticWallpaperBitmapCache.liveOrbCache.get(k)
            ?: buildLiveGlowOrbTexture(preset.wave2Hex, preset.wave1Hex, peakAlpha = 0.66f).also {
              StaticWallpaperBitmapCache.liveOrbCache.put(k, it)
            }
        }
      val orb3Bmp =
        remember(preset.id) {
          val k = "${preset.id}_orb3"
          StaticWallpaperBitmapCache.liveOrbCache.get(k)
            ?: buildLiveGlowOrbTexture(preset.ribbonHex, preset.wave2Hex, peakAlpha = 0.42f).also {
              StaticWallpaperBitmapCache.liveOrbCache.put(k, it)
            }
        }
      val livePhaseState = remember { mutableFloatStateOf(0.08f) }
      val context = LocalContext.current
      val isTvPerfProfile =
        remember(context) {
          val dm = context.resources.displayMetrics
          dm.widthPixels >= 1280 || dm.heightPixels >= 720
        }
      LaunchedEffect(animateLiveOrbs, isTvPerfProfile) {
        if (!animateLiveOrbs) return@LaunchedEffect
        delay(220L)
        var lastNanos = 0L
        var lastEmitNanos = 0L
        // Gentle 22s nebula orbit: ~16 FPS on TV/large screens (Xiaomi 4K reports 1920x1080 logical),
        // ~24 FPS on compact screens, and fully paused during D-pad navigation
        val minStepNanos = if (isTvPerfProfile) 62_000_000L else 41_666_666L
        while (true) {
          withFrameNanos { now ->
            if (UiPerfThrottle.isActivelyNavigating()) {
              lastNanos = now
              lastEmitNanos = now
            } else if (lastNanos > 0L && now - lastEmitNanos >= minStepNanos) {
              val dtSec = ((now - lastNanos) / 1_000_000_000f).coerceAtMost(0.1f)
              livePhaseState.floatValue = (livePhaseState.floatValue + dtSec / 22f) % 1f
              lastNanos = now
              lastEmitNanos = now
            } else if (lastNanos == 0L) {
              lastNanos = now
              lastEmitNanos = now
            }
          }
        }
      }
      val phaseState: androidx.compose.runtime.State<Float>? = if (animateLiveOrbs) livePhaseState else null
      // Static opaque RGB_565 base + 3 tiny (96x96) Gaussian orbs (~126 KB total in GPU L1 cache):
      // Smooth periodic Lissajous orbits via pure RenderThread graphicsLayer translation.
      // Zero seams, zero stripes, zero recompositions, low fillrate for locked high FPS on 4K TVs.
      BoxWithConstraints(modifier = modifier.fillMaxSize().clipToBounds()) {
        val density = LocalDensity.current
        val widthDp = maxWidth
        val heightDp = maxHeight
        val widthPx = with(density) { widthDp.toPx() }.coerceAtLeast(1f)
        val heightPx = with(density) { heightDp.toPx() }.coerceAtLeast(1f)
        val twoPi = (Math.PI * 2.0).toFloat()

        Image(
          bitmap = baseBmp,
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier = Modifier.fillMaxSize(),
        )

        Image(
          bitmap = orb1Bmp,
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier.align(Alignment.Center)
              .size(width = widthDp * 0.68f, height = heightDp * 0.96f)
              .graphicsLayer {
                val angle = (phaseState?.value ?: 0.08f) * twoPi
                translationX = (-0.20f + 0.24f * cos(angle)) * widthPx
                translationY = (-0.16f + 0.14f * sin(angle * 2f)) * heightPx
                alpha = 0.78f + 0.14f * sin(angle)
              },
        )

        Image(
          bitmap = orb2Bmp,
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier.align(Alignment.Center)
              .size(width = widthDp * 0.64f, height = heightDp * 0.90f)
              .graphicsLayer {
                val angle = (phaseState?.value ?: 0.35f) * twoPi + Math.PI.toFloat()
                translationX = (0.20f + 0.22f * sin(angle)) * widthPx
                translationY = (0.14f + 0.15f * cos(angle)) * heightPx
                alpha = 0.72f + 0.16f * cos(angle)
              },
        )

        Image(
          bitmap = orb3Bmp,
          contentDescription = null,
          contentScale = ContentScale.FillBounds,
          modifier =
            Modifier.align(Alignment.Center)
              .size(width = widthDp * 0.50f, height = heightDp * 0.72f)
              .graphicsLayer {
                val angle = (phaseState?.value ?: 0.62f) * twoPi + 1.1f
                translationX = (0.04f + 0.28f * sin(angle)) * widthPx
                translationY = (0.02f + 0.22f * cos(angle * 2f)) * heightPx
                alpha = 0.60f + 0.22f * sin(angle + 0.8f)
              },
        )
      }
    }
  }
}

@Composable
private fun RandomWallpaperBackdrop(
  categoryId: String,
  selectedUrlsByCategory: Map<String, Set<String>> = emptyMap(),
  customPoolsByCategory: Map<String, List<String>> = emptyMap(),
  randomRefreshTick: Int = 0,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val category = remember(categoryId) { MacOsRandomWallpaperCategory.fromId(categoryId) }
  val lowRam = remember(context) { AppIconDiskCache.isLowRamDevice(context) }
  val fallbackBrush =
    remember(category) {
      Brush.verticalGradient(
        listOf(
          Color(category.previewTopHex).copy(alpha = 0.65f),
          Color(category.previewMidHex).copy(alpha = 0.72f),
          Color(category.previewBottomHex).copy(alpha = 0.85f),
        )
      )
    }

  // Cap decoded/baked random wallpaper to <= 1080p RGB_565 (720p on low-RAM TVs) so GPU memory
  // bandwidth stays fast during TopBar & screen transitions while keeping crisp photographic detail.
  val targetSize =
    remember(context, lowRam) {
      val dm = context.resources.displayMetrics
      val maxW = if (lowRam) 1280 else 1920
      val maxH = if (lowRam) 720 else 1080
      val rawW = dm.widthPixels.coerceAtLeast(1)
      val rawH = dm.heightPixels.coerceAtLeast(1)
      val scale = minOf(maxW.toFloat() / rawW, maxH.toFloat() / rawH, 1f)
      val w = (rawW * scale).roundToInt().coerceIn(960, maxW)
      val h = (rawH * scale).roundToInt().coerceIn(540, maxH)
      w to h
    }

  val playlist =
    remember(category, selectedUrlsByCategory, customPoolsByCategory, randomRefreshTick) {
      RandomWallpaperCatalog.resolvePlaylist(
        category = category,
        selectedUrlsByCategory = selectedUrlsByCategory,
        customPools = customPoolsByCategory,
      ).shuffled()
    }

  var currentBitmap by remember(category.id) { mutableStateOf<ImageBitmap?>(null) }
  var previousBitmap by remember(category.id) { mutableStateOf<ImageBitmap?>(null) }
  val fadeAlpha = remember(category.id) { Animatable(1f) }

  LaunchedEffect(category.id, playlist, randomRefreshTick) {
    if (playlist.isEmpty()) return@LaunchedEffect
    var cycleList = playlist
    var index = 0
    var lastShownUrl: String? = null
    val loader = ViturImageLoader.get(context)
    while (true) {
      var loaded: ImageBitmap? = null
      var attempts = 0
      while (loaded == null && attempts < cycleList.size.coerceAtMost(5)) {
        if (index >= cycleList.size) {
          cycleList =
            if (playlist.size > 1) {
              val reshuffled = playlist.shuffled().toMutableList()
              if (reshuffled.first() == lastShownUrl) {
                val swapIdx = 1
                val tmp = reshuffled[0]
                reshuffled[0] = reshuffled[swapIdx]
                reshuffled[swapIdx] = tmp
              }
              reshuffled
            } else {
              playlist
            }
          index = 0
        }
        val url = cycleList[index]
        index++
        attempts++
        val bakedKey = "${targetSize.first}x${targetSize.second}_$url"
        loaded = StaticWallpaperBitmapCache.randomBakedCache.get(bakedKey)
        if (loaded != null) {
          lastShownUrl = url
        }
        if (loaded == null) {
          val req =
            ImageRequest.Builder(context.applicationContext)
              .data(url)
              .diskCacheKey("random_wp_4k_$url")
              .size(targetSize.first, targetSize.second)
              .scale(Scale.FILL)
              .bitmapConfig(Bitmap.Config.RGB_565)
              .diskCachePolicy(CachePolicy.ENABLED)
              .memoryCachePolicy(CachePolicy.DISABLED)
              .allowHardware(false)
              .crossfade(false)
              .build()
          loaded =
            withContext(Dispatchers.IO) {
              runCatching {
                val res = loader.execute(req)
                if (res is SuccessResult) {
                  (res.drawable as? android.graphics.drawable.BitmapDrawable)
                    ?.bitmap
                    ?.takeIf { !it.isRecycled }
                    ?.let { src ->
                      bakeRandomWallpaperBitmap(src, targetSize.first, targetSize.second).also { baked ->
                        StaticWallpaperBitmapCache.randomBakedCache.put(bakedKey, baked)
                      }
                    }
                } else {
                  null
                }
              }.getOrNull()
            }
          if (loaded != null) {
            lastShownUrl = url
          }
        }
      }
      if (loaded != null) {
        StaticWallpaperBitmapCache.lastRandomWallpaperUrl = lastShownUrl
        StaticWallpaperBitmapCache.lastRandomWallpaperBitmap = loaded
        if (currentBitmap == null) {
          previousBitmap = null
          currentBitmap = loaded
          fadeAlpha.snapTo(1f)
        } else if (currentBitmap != loaded) {
          previousBitmap = currentBitmap
          currentBitmap = loaded
          fadeAlpha.snapTo(0f)
          fadeAlpha.animateTo(1f, tween(durationMillis = 1200, easing = FastOutSlowInEasing))
          previousBitmap = null
        }
        kotlinx.coroutines.delay(MacOsRandomWallpaperCategory.ROTATION_INTERVAL_MS)
      } else {
        // Offline or all attempted URLs failed; retry after a short interval while showing calm gradient fallback.
        kotlinx.coroutines.delay(30_000L)
      }
    }
  }

  if (currentBitmap != null) {
    Canvas(modifier = modifier.fillMaxSize().graphicsLayer {}) {
      val dstSize =
        IntSize(
          size.width.roundToInt().coerceAtLeast(1),
          size.height.roundToInt().coerceAtLeast(1),
        )
      val prev = previousBitmap
      val cur = currentBitmap
      if (prev != null) {
        drawImage(
          image = prev,
          dstOffset = IntOffset.Zero,
          dstSize = dstSize,
          filterQuality = FilterQuality.Low,
        )
      }
      if (cur != null) {
        val alpha = if (prev != null) fadeAlpha.value.coerceIn(0f, 1f) else 1f
        drawImage(
          image = cur,
          dstOffset = IntOffset.Zero,
          dstSize = dstSize,
          alpha = alpha,
          filterQuality = FilterQuality.Low,
        )
      }
    }
  } else {
    Box(
      modifier =
        modifier
          .fillMaxSize()
          .graphicsLayer {}
          .background(Color(0xFF0A0F1A))
          .background(fallbackBrush)
    )
  }
}

/**
 * Full-screen PlayStatoon right-side hero artwork backdrop with soft horizontal/vertical fade scrims
 * (modeled directly on Reference Video 2). Uses cached software RGB_565 bitmaps for zero 4K stutter.
 */
@Composable
fun PlayStatoonHeroBackdrop(
  controller: AmbientBackdropController,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val artworkUrl = controller.artworkUrl
  val fallbackApp = controller.fallbackApp
  val hasPreviews = controller.hasPreviews
  val baseColor = Color(0xFF0B101B)

  val cachedHeroBitmap =
    remember(artworkUrl) {
      artworkUrl?.let { ViturImageLoader.getCachedPreviewBitmap(context, it)?.asImageBitmap() }
    }
  var asyncHeroEntry by remember(artworkUrl) {
    mutableStateOf<Pair<String, ImageBitmap>?>(null)
  }
  LaunchedEffect(artworkUrl, cachedHeroBitmap) {
    if (artworkUrl.isNullOrBlank() || cachedHeroBitmap != null) {
      asyncHeroEntry = null
      return@LaunchedEffect
    }
    val bmp = loadPreviewSoftwareBitmap(context, artworkUrl)
    if (bmp != null) {
      asyncHeroEntry = artworkUrl to bmp.asImageBitmap()
    }
  }
  val heroBitmap =
    cachedHeroBitmap
      ?: if (artworkUrl != null && asyncHeroEntry?.first == artworkUrl) asyncHeroEntry?.second else null

  val leftFadeScrim = remember {
    Brush.horizontalGradient(
      0f to baseColor,
      0.30f to baseColor.copy(alpha = 0.94f),
      0.56f to baseColor.copy(alpha = 0.42f),
      0.86f to baseColor.copy(alpha = 0.14f),
      1f to baseColor.copy(alpha = 0.34f),
    )
  }
  val bottomFadeScrim = remember {
    Brush.verticalGradient(
      0f to baseColor.copy(alpha = 0.48f),
      0.18f to Color.Transparent,
      0.60f to baseColor.copy(alpha = 0.16f),
      0.86f to baseColor.copy(alpha = 0.86f),
      1f to baseColor,
    )
  }

  Box(modifier = modifier.fillMaxSize().background(baseColor)) {
    val activeState = Pair(heroBitmap, if (!hasPreviews && heroBitmap == null) fallbackApp?.id else null)
    Crossfade(
      targetState = activeState,
      animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
      label = "ps_hero_crossfade",
      modifier = Modifier.fillMaxSize(),
    ) { (bmp, fallbackId) ->
      when {
        bmp != null -> {
          Box(modifier = Modifier.fillMaxSize()) {
            Image(
              bitmap = bmp,
              contentDescription = null,
              contentScale = ContentScale.Crop,
              filterQuality = FilterQuality.Low,
              alpha = 0.92f,
              modifier =
                Modifier.fillMaxWidth(0.76f)
                  .fillMaxHeight(0.88f)
                  .align(Alignment.TopEnd),
            )
            // Single merged drawWithCache pass cuts 2 full-screen 4K scrim layers to 1
            Spacer(
              modifier =
                Modifier.fillMaxSize().drawWithCache {
                  onDrawBehind {
                    drawRect(brush = leftFadeScrim)
                    drawRect(brush = bottomFadeScrim)
                  }
                }
            )
          }
        }
        fallbackId != null && fallbackApp != null -> {
          // Subtle glowing icon showcase on the right when an app has no previews (e.g. Vitur TV in Video 2)
          Box(modifier = Modifier.fillMaxSize()) {
            val iconGlowBrush = remember {
              Brush.radialGradient(listOf(Color(0x383B82F6), Color.Transparent))
            }
            Box(
              modifier =
                Modifier.align(Alignment.CenterEnd)
                  .padding(end = 130.dp, bottom = 36.dp)
                  .size(164.dp)
                  .background(iconGlowBrush, CircleShape),
              contentAlignment = Alignment.Center,
            ) {
              SquareAppIconArtwork(
                app = fallbackApp,
                cornerRadius = 26.dp,
                modifier =
                  Modifier.size(116.dp)
                    .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(26.dp)),
              )
            }
            Box(modifier = Modifier.fillMaxSize().background(bottomFadeScrim))
          }
        }
        else -> {
          val emptyBgBrush = remember(baseColor) {
            Brush.horizontalGradient(
              0f to baseColor,
              0.65f to Color(0xFF10192D),
              1f to Color(0xFF162442),
            )
          }
          Box(modifier = Modifier.fillMaxSize().background(emptyBgBrush))
        }
      }
    }
  }
}

/**
 * Crisp square app icon artwork tailored for the floating MacOS Dock and PlayStatoon top-left strip.
 * Uses cached launcher icon bitmaps for installed apps and authentic square badges for presets.
 */
@Composable
fun SquareAppIconArtwork(
  app: AppItem,
  cornerRadius: Dp = 14.dp,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val pkg = app.packageName

  // Synchronous hit skips produceState entirely (huge win when flipping Launchpad pages on 4K TV)
  val syncCached =
    remember(pkg) {
      pkg?.let { SquareIconBitmapCache.roundedCache.get(it) }
    }
  var asyncLoadedEntry by remember(pkg) { mutableStateOf<Pair<String, ImageBitmap>?>(null) }
  LaunchedEffect(pkg, syncCached, app.isCamera) {
    if (syncCached != null || pkg == null || app.isCamera) {
      asyncLoadedEntry = null
      return@LaunchedEffect
    }
    val loaded = loadRoundedSquareIconImageBitmap(context, pkg)
    if (loaded != null) {
      asyncLoadedEntry = pkg to loaded
    }
  }
  val roundedIconBitmap =
    syncCached
      ?: if (pkg != null && asyncLoadedEntry?.first == pkg) asyncLoadedEntry?.second else null

  if (roundedIconBitmap != null && !app.isCamera) {
    // Zero GPU clip path, zero border overdraw — pre-rounded 128×128 bitmap draws at locked 60 FPS on 4K!
    Image(
      bitmap = roundedIconBitmap,
      contentDescription = app.title,
      contentScale = ContentScale.Crop,
      filterQuality = FilterQuality.Low,
      modifier = modifier,
    )
    return
  }

  val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
  Box(modifier = modifier.clip(shape), contentAlignment = Alignment.Center) {
    when {
      app.isCamera -> {
        Box(
          modifier = Modifier.fillMaxSize().background(SquareIconBrushes.camera),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.Videocam,
            contentDescription = app.title,
            tint = Color(0xFF38BDF8),
            modifier = Modifier.fillMaxSize(0.54f),
          )
        }
      }
      app.presetKey == "smarttube" -> {
        Box(
          modifier = Modifier.fillMaxSize().background(SquareIconBrushes.smartTube),
          contentAlignment = Alignment.Center,
        ) {
          Text("S", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
        }
      }
      app.presetKey == "lampa" -> {
        Box(
          modifier = Modifier.fillMaxSize().background(Color(0xFF0B0E14)),
          contentAlignment = Alignment.Center,
        ) {
          Canvas(modifier = Modifier.fillMaxSize(0.68f)) {
            val c = Offset(size.width / 2f, size.height / 2f)
            drawCircle(Color.White, radius = size.minDimension * 0.45f, center = c, style = Stroke(4.5.dp.toPx()))
            drawCircle(Color.White, radius = size.minDimension * 0.25f, center = c, style = Stroke(3.dp.toPx()))
            drawCircle(Color.White, radius = size.minDimension * 0.11f, center = c)
          }
        }
      }
      app.presetKey == "kinopoisk" -> {
        Box(
          modifier = Modifier.fillMaxSize().background(Color(0xFF0C0C0C)),
          contentAlignment = Alignment.Center,
        ) {
          Text("K", color = Color(0xFFFF6600), fontSize = 26.sp, fontWeight = FontWeight.Black)
        }
      }
      app.presetKey == "tv_bro" -> {
        Box(
          modifier = Modifier.fillMaxSize().background(SquareIconBrushes.tvBro),
          contentAlignment = Alignment.Center,
        ) {
          Text("TV\nBRO", color = Color.White, fontSize = 11.sp, lineHeight = 12.sp, fontWeight = FontWeight.ExtraBold)
        }
      }
      else -> {
        Box(
          modifier = Modifier.fillMaxSize().background(SquareIconBrushes.fallback),
          contentAlignment = Alignment.Center,
        ) {
          Text(
            text = app.title.take(2).uppercase(Locale.getDefault()),
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

private object SquareIconBrushes {
  val camera = Brush.linearGradient(listOf(Color(0xFF0F172A), Color(0xFF1E3A5F)))
  val smartTube = Brush.verticalGradient(listOf(Color(0xFFEF4444), Color(0xFFB91C1C)))
  val tvBro = Brush.verticalGradient(listOf(Color(0xFF1D4ED8), Color(0xFF1E3A8A)))
  val fallback = Brush.linearGradient(listOf(Color(0xFF1E293B), Color(0xFF0F172A)))
}

private enum class ThemedZone {
  DOCK,
  PREVIEW,
  QUICK,
}

private fun formatAppRange(windowStart: Int, visibleCount: Int, total: Int): String {
  if (total <= 0) return ""
  if (total == 1) return "1 / 1"
  val start = (windowStart + 1).coerceIn(1, total)
  val end = (windowStart + visibleCount).coerceIn(start, total)
  return "$start–$end / $total"
}

private fun appHeroSubtitle(app: AppItem?): String =
  when {
    app == null -> ""
    app.presetKey == "lampa" || app.title.contains("lampa", ignoreCase = true) ->
      "Фильмы и сериалы — выбирай, что посмотреть"
    app.isCamera -> "Прямой эфир с камер наблюдения"
    else -> "Всё любимое в «${app.title}» — на большом экране"
  }

@Composable
private fun rememberLiveClockStrings(): Triple<String, String, Long> {
  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(Unit) {
    while (true) {
      nowMillis = System.currentTimeMillis()
      delay(15_000L)
    }
  }
  val ruLocale = remember { Locale.forLanguageTag("ru-RU") }
  val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.US) }
  val dateFormatter = remember(ruLocale) { SimpleDateFormat("EEE, d MMMM", ruLocale) }
  val timeText = remember(nowMillis) { timeFormatter.format(Date(nowMillis)) }
  val dateText = remember(nowMillis) { dateFormatter.format(Date(nowMillis)).lowercase(ruLocale) }
  return Triple(timeText, dateText, nowMillis)
}

private fun weatherCompactLine(weather: WeatherInfo): String {
  val sign = if (weather.temperatureCelsius > 0) "+" else ""
  return "${weather.city} $sign${weather.temperatureCelsius}° ${weather.conditionText}"
}

/**
 * Reference Video 1 — MacOS Theme Home Screen.
 */
@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
@Composable
fun MacOsHomeContent(
  state: LauncherUiState,
  appsTabFocusRequester: FocusRequester,
  returnFromTopBarTick: Int,
  isOverlayOpen: Boolean,
  onAppFocused: (AppItem) -> Unit,
  onAppActivated: (AppItem) -> Unit,
  onOpenTileConfig: (AppItem) -> Unit,
  onOpenAddTile: () -> Unit,
  onCarouselEntered: () -> Unit,
  onPreviewFocused: (String?) -> Unit,
  onPreviewActivated: (PreviewItem) -> Unit,
  onOpenCameraFullscreen: () -> Unit,
  onRetryCamera: () -> Unit,
  onPrevCamera: () -> Unit,
  onNextCamera: () -> Unit,
  quickInputsSlot: @Composable (onNavigateUp: () -> Unit, dockRequesters: List<FocusRequester>, targetIdx: Int, canFocusInputs: Boolean) -> Unit,
  quickInputFocusRequesters: List<FocusRequester>,
  quickInputCount: Int,
  onAmbientArtworkChanged: (String?, AppItem?) -> Unit,
  onHomeBack: () -> Unit,
  onOpenYandexSmartHome: () -> Unit = {},
  onRefreshYandex: () -> Unit = {},
  onSelectYandexRoom: (String?) -> Unit = {},
  onToggleYandexDevice: (YandexSmartDevice) -> Unit = {},
  onChangeYandexBrightness: (YandexSmartDevice, Int) -> Unit = { _, _ -> },
  onRunYandexScenario: (YandexScenario) -> Unit = {},
  onRefreshSystemStats: () -> Unit = {},
  onBoostTv: () -> Unit = {},
  canOpenSourceMenu: Boolean = false,
  onOpenSourceMenu: () -> Unit = {},
  spotlightBridgeFocusRequester: FocusRequester = remember { FocusRequester() },
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isCompact = maxWidth < 680.dp
    val maxDockPerPage = if (isCompact) 5 else 6
    val visibleCardCount = if (isCompact) 2 else 3
    val (timeText, dateText) = rememberLiveClockStrings()
    val weatherLine = remember(state.weather) { weatherCompactLine(state.weather) }

    val favoritePages = remember(state.favoriteApps, maxDockPerPage) {
      val chunks = state.favoriteApps.chunked(maxDockPerPage)
      if (chunks.isEmpty()) listOf(emptyList()) else chunks
    }
    var currentPage by remember { mutableIntStateOf(0) }
    val totalPages = favoritePages.size.coerceAtLeast(1)
    if (currentPage >= totalPages) currentPage = (totalPages - 1).coerceAtLeast(0)
    val pageItems = favoritePages.getOrElse(currentPage) { emptyList() }

    val settledApp = state.settledApp ?: state.favoriteApps.firstOrNull()
    var localBrowsingApp by remember { mutableStateOf<AppItem?>(settledApp) }
    val hasPinnedCameraHero = !state.settings.disableCamera && state.settings.cameraInsteadOfCarousel
    val hasPinnedYandexHero = state.settings.yandexInsteadOfCarousel
    val hasPinnedSpecialHeroInit = hasPinnedCameraHero || hasPinnedYandexHero
    var heroGroupState by remember { mutableStateOf(HeroGroupState.CAMERA_FOCUSED) }
    var rightHeroPage by remember { mutableIntStateOf(0) }
    var rightCardFocusTick by remember { mutableIntStateOf(0) }
    var enterRightInnerTick by remember { mutableIntStateOf(0) }
    var holdingGroupBridgeFocus by remember { mutableStateOf(false) }
    var rightCardFocused by remember { mutableStateOf(false) }
    val rightCardFocusRequester = remember { FocusRequester() }
    val cameraHeroFocusRequester = remember { FocusRequester() }

    val showSpecialHeroNow =
      hasPinnedSpecialHeroInit && heroGroupState != HeroGroupState.APP_PREVIEW
    val forceCameraHero = hasPinnedCameraHero
    val forceYandexHero = showSpecialHeroNow && hasPinnedYandexHero
    val isCameraMode =
      if (showSpecialHeroNow) forceCameraHero
      else !state.settings.disableCamera && settledApp?.isCamera == true
    val isYandexSplitMode = forceYandexHero && isCameraMode
    val previews = state.activePreviews
    val hasPreviewArea = forceYandexHero || isCameraMode || previews.isNotEmpty() || state.isCarouselLoading

    var focusedZone by remember { mutableStateOf(ThemedZone.DOCK) }
    val lastDockAppIdRef = remember { arrayOf(settledApp?.id) }
    val lastDockSlotRef = remember { intArrayOf(0) }
    var initialFocusDone by remember { mutableStateOf(false) }
    var wasOverlayOpen by remember { mutableStateOf(isOverlayOpen) }
    var lastTopBarTick by remember { mutableIntStateOf(returnFromTopBarTick) }
    var lastResumeTick by remember { mutableIntStateOf(state.resumeFocusTick) }
    var lastHomeResetTick by remember { mutableIntStateOf(state.homeResetTick) }
    var dockResetTick by remember { mutableIntStateOf(0) }

    val dockFocusRequester = remember { FocusRequester() }
    val dockRequesterList = remember(dockFocusRequester, maxDockPerPage) {
      List(maxDockPerPage) { dockFocusRequester }
    }
    val spotlightFocusRequester = remember { FocusRequester() }
    var allowSpotlightBridgeFocus by remember { mutableStateOf(false) }
    var spotlightBridgeHasFocus by remember { mutableStateOf(false) }
    var pendingSpotlightFocusAfterLoad by remember { mutableStateOf(false) }
    var pendingSourceMenuFocus by remember { mutableStateOf(false) }
    val sourceMenuClosedAtMs = remember { longArrayOf(0L) }
    var spotlightEnterTick by remember { mutableIntStateOf(0) }

    val cameraRestoreTick = remember { mutableIntStateOf(0) }
    val cameraEnterTick = remember { mutableIntStateOf(0) }
    val statsEnterTick = remember { mutableIntStateOf(0) }
    val statsRestoreTick = remember { mutableIntStateOf(0) }
    val yandexEnterTick = remember { mutableIntStateOf(0) }
    val yandexRestoreTick = remember { mutableIntStateOf(0) }

    val latestHasPinnedCameraHero by rememberUpdatedState(hasPinnedCameraHero)
    val latestHasPinnedYandexHero by rememberUpdatedState(hasPinnedYandexHero)
    val latestHasPinnedSpecialHero by rememberUpdatedState(hasPinnedSpecialHeroInit)
    val latestHeroGroupState by rememberUpdatedState(heroGroupState)
    val latestRightHeroPage by rememberUpdatedState(rightHeroPage)
    val latestRightCardFocused by rememberUpdatedState(rightCardFocused)
    val latestHoldingGroupBridge by rememberUpdatedState(holdingGroupBridgeFocus)
    val latestAllowSpotlightBridge by rememberUpdatedState(allowSpotlightBridgeFocus)
    val latestPendingSpotlight by rememberUpdatedState(pendingSpotlightFocusAfterLoad)
    val latestPreviews by rememberUpdatedState(previews)
    val latestIsCarouselLoading by rememberUpdatedState(state.isCarouselLoading)
    val latestSettledApp by rememberUpdatedState(settledApp)
    val latestCanEnterAppPreview by rememberUpdatedState(
      previews.isNotEmpty() ||
        state.isCarouselLoading ||
        (!state.settings.disableCamera && settledApp?.isCamera == true)
    )

    val lockDockAndQuickInputs =
      hasPinnedSpecialHeroInit &&
        (heroGroupState == HeroGroupState.INNER_CONTROL ||
          heroGroupState == HeroGroupState.RIGHT_CARD_INNER ||
          holdingGroupBridgeFocus)

    suspend fun requestRightCardOutlineFocus() {
      repeat(5) { attempt ->
        withFrameNanos {}
        if (attempt == 0) withFrameNanos {}
        if (!latestHasPinnedSpecialHero ||
          latestHeroGroupState != HeroGroupState.RIGHT_CARD_OUTLINE
        ) {
          holdingGroupBridgeFocus = false
          return
        }
        val requested = runCatching { rightCardFocusRequester.requestFocus() }.isSuccess
        if (requested && latestRightCardFocused) {
          withFrameNanos {}
          holdingGroupBridgeFocus = false
          return
        }
        delay(40L)
      }
      holdingGroupBridgeFocus = false
    }

    val exitRightInnerToOutline = remember {
      {
        holdingGroupBridgeFocus = true
        heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
        focusedZone = ThemedZone.PREVIEW
        rightCardFocusTick++
      }
    }

    val focusDock = remember {
      {
        allowSpotlightBridgeFocus = false
        pendingSpotlightFocusAfterLoad = false
        pendingSourceMenuFocus = false
        focusedZone = ThemedZone.DOCK
        runCatching { dockFocusRequester.requestFocus() }
        Unit
      }
    }

    val focusInitialPinnedHero = remember {
      {
        val inSourceMenuGuard =
          pendingSourceMenuFocus ||
            (sourceMenuClosedAtMs[0] > 0L &&
              android.os.SystemClock.uptimeMillis() - sourceMenuClosedAtMs[0] < 650L)
        if (!inSourceMenuGuard) {
          holdingGroupBridgeFocus = false
          allowSpotlightBridgeFocus = false
          pendingSpotlightFocusAfterLoad = false
          pendingSourceMenuFocus = false
          currentPage = 0
          rightHeroPage = if (latestHasPinnedYandexHero) 0 else 1
          focusedZone = ThemedZone.PREVIEW
          if (latestHasPinnedCameraHero) {
            runCatching { cameraHeroFocusRequester.requestFocus() }
            heroGroupState = HeroGroupState.CAMERA_FOCUSED
            cameraEnterTick.intValue++
          } else {
            heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
            rightCardFocusTick++
          }
        }
        Unit
      }
    }

    val focusAppPreviewFromDock = remember {
      {
        focusedZone = ThemedZone.PREVIEW
        onCarouselEntered()
        when {
          !state.settings.disableCamera && latestSettledApp?.isCamera == true -> {
            cameraEnterTick.intValue++
          }
          latestIsCarouselLoading -> {
            allowSpotlightBridgeFocus = true
            pendingSpotlightFocusAfterLoad = true
            runCatching { spotlightBridgeFocusRequester.requestFocus() }
          }
          latestPreviews.isNotEmpty() -> {
            spotlightEnterTick++
            runCatching { spotlightFocusRequester.requestFocus() }
          }
        }
        Unit
      }
    }

    val focusPreviewArea = remember {
      {
        if (latestHasPinnedSpecialHero && latestHeroGroupState != HeroGroupState.APP_PREVIEW) {
          when (latestHeroGroupState) {
            HeroGroupState.RIGHT_CARD_OUTLINE -> {
              focusedZone = ThemedZone.PREVIEW
              rightCardFocusTick++
            }
            HeroGroupState.RIGHT_CARD_INNER -> {
              focusedZone = ThemedZone.PREVIEW
              if (latestHasPinnedYandexHero && latestRightHeroPage == 0) yandexRestoreTick.intValue++
              else statsRestoreTick.intValue++
            }
            else -> {
              focusedZone = ThemedZone.PREVIEW
              onCarouselEntered()
              cameraEnterTick.intValue++
            }
          }
        } else {
          focusAppPreviewFromDock()
        }
        Unit
      }
    }

    val onNavigateUpFromHero = remember {
      {
        if (latestHasPinnedSpecialHero &&
          (latestHeroGroupState == HeroGroupState.INNER_CONTROL ||
            latestHeroGroupState == HeroGroupState.RIGHT_CARD_INNER)
        ) {
          Unit
        } else {
          allowSpotlightBridgeFocus = false
          pendingSpotlightFocusAfterLoad = false
          pendingSourceMenuFocus = false
          runCatching { appsTabFocusRequester.requestFocus() }
          Unit
        }
      }
    }

    val onReturnToDockFromHero = remember {
      {
        if (latestHasPinnedSpecialHero &&
          (latestHeroGroupState == HeroGroupState.INNER_CONTROL ||
            latestHeroGroupState == HeroGroupState.RIGHT_CARD_INNER)
        ) {
          Unit
        } else {
          if (latestHasPinnedSpecialHero) {
            heroGroupState = HeroGroupState.APP_PREVIEW
            onCarouselEntered()
          }
          focusDock()
        }
      }
    }

    val triggerHomeBackReset = remember {
      {
        val inSourceMenuGuard =
          pendingSourceMenuFocus ||
            (sourceMenuClosedAtMs[0] > 0L &&
              android.os.SystemClock.uptimeMillis() - sourceMenuClosedAtMs[0] < 650L)
        if (!inSourceMenuGuard) {
          if (latestHasPinnedSpecialHero) {
            when (latestHeroGroupState) {
              HeroGroupState.INNER_CONTROL -> {
                runCatching { cameraHeroFocusRequester.requestFocus() }
                heroGroupState = HeroGroupState.CAMERA_FOCUSED
                cameraEnterTick.intValue++
              }
              HeroGroupState.RIGHT_CARD_INNER -> {
                exitRightInnerToOutline()
              }
              HeroGroupState.RIGHT_CARD_OUTLINE -> {
                if (latestHasPinnedYandexHero && latestRightHeroPage == 1) {
                  rightHeroPage = 0
                } else if (latestHasPinnedCameraHero) {
                  runCatching { cameraHeroFocusRequester.requestFocus() }
                  heroGroupState = HeroGroupState.CAMERA_FOCUSED
                  cameraEnterTick.intValue++
                } else {
                  focusInitialPinnedHero()
                  onHomeBack()
                }
              }
              HeroGroupState.CAMERA_FOCUSED -> {
                onHomeBack()
              }
              HeroGroupState.APP_PREVIEW -> {
                focusInitialPinnedHero()
                onHomeBack()
              }
            }
          } else {
            focusedZone = ThemedZone.DOCK
            dockResetTick++
            runCatching { dockFocusRequester.requestFocus() }
            onHomeBack()
          }
        }
        Unit
      }
    }

    BackHandler(enabled = !isOverlayOpen) {
      triggerHomeBackReset()
    }

    val focusQuickInputsFromDock = { slot: Int ->
      lastDockSlotRef[0] = slot.coerceIn(0, maxDockPerPage - 1)
      focusedZone = ThemedZone.QUICK
      val targetQuickIdx = mapDockSlotToQuickIndex(lastDockSlotRef[0], quickInputCount)
      runCatching { quickInputFocusRequesters[targetQuickIdx].requestFocus() }
      Unit
    }

    val browsingApp = localBrowsingApp ?: state.focusedApp
    val showDockBrowsingPlaceholder =
      shouldShowDockBrowsingPlaceholder(
        showSpecialHeroNow = showSpecialHeroNow,
        isDockZoneActive = focusedZone == ThemedZone.DOCK,
        browsingApp = browsingApp,
        settledApp = settledApp,
        isCarouselLoading = state.isCarouselLoading,
        forceCameraHero = forceCameraHero,
        forceYandexHero = forceYandexHero,
        activePreviews = previews,
      )

    // Ambient wallpaper update ONLY when user explicitly selects AMBIENT mode
    val ambientEnabled =
      remember(state.settings.macOsWallpaperMode) {
        MacOsWallpaperMode.fromId(state.settings.macOsWallpaperMode) == MacOsWallpaperMode.AMBIENT
      }
    LaunchedEffect(ambientEnabled, isCameraMode, settledApp?.id, previews.firstOrNull()?.id, focusedZone, showDockBrowsingPlaceholder) {
      if (!ambientEnabled || isCameraMode || focusedZone == ThemedZone.PREVIEW || showDockBrowsingPlaceholder) {
        return@LaunchedEffect
      }
      delay(320L)
      val firstPreview = previews.firstOrNull()
      val url =
        firstPreview?.imageUrl?.takeIf { it.isNotBlank() }
          ?: firstPreview?.fallbackImageUrl?.takeIf { it.isNotBlank() }
      onAmbientArtworkChanged(url, settledApp)
    }

    LaunchedEffect(rightCardFocusTick) {
      if (rightCardFocusTick > 0) {
        requestRightCardOutlineFocus()
      }
    }

    LaunchedEffect(enterRightInnerTick) {
      if (enterRightInnerTick > 0) {
        withFrameNanos {}
        withFrameNanos {}
        if (latestHeroGroupState == HeroGroupState.RIGHT_CARD_INNER) {
          if (latestHasPinnedYandexHero && latestRightHeroPage == 0) {
            yandexEnterTick.intValue++
          } else {
            statsEnterTick.intValue++
          }
        }
        delay(160L)
        holdingGroupBridgeFocus = false
      }
    }

    LaunchedEffect(hasPinnedSpecialHeroInit, hasPinnedCameraHero, hasPinnedYandexHero) {
      if (hasPinnedSpecialHeroInit) {
        focusInitialPinnedHero()
      }
    }

    LaunchedEffect(pageItems.isNotEmpty(), hasPinnedSpecialHeroInit) {
      if (!initialFocusDone && (pageItems.isNotEmpty() || hasPinnedSpecialHeroInit)) {
        initialFocusDone = true
        if (hasPinnedSpecialHeroInit) {
          focusInitialPinnedHero()
        } else {
          withFrameNanos {}
          runCatching { dockFocusRequester.requestFocus() }
        }
      }
    }

    LaunchedEffect(returnFromTopBarTick) {
      if (returnFromTopBarTick > lastTopBarTick) {
        lastTopBarTick = returnFromTopBarTick
        if (latestHasPinnedSpecialHero) {
          if (latestHeroGroupState == HeroGroupState.APP_PREVIEW) {
            if (latestCanEnterAppPreview) {
              focusAppPreviewFromDock()
            } else {
              focusDock()
            }
          } else if (latestHeroGroupState == HeroGroupState.RIGHT_CARD_OUTLINE) {
            focusedZone = ThemedZone.PREVIEW
            requestRightCardOutlineFocus()
          } else if (latestHasPinnedCameraHero) {
            heroGroupState = HeroGroupState.CAMERA_FOCUSED
            focusedZone = ThemedZone.PREVIEW
            cameraRestoreTick.intValue++
          } else {
            heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
            focusedZone = ThemedZone.PREVIEW
            requestRightCardOutlineFocus()
          }
        } else if (hasPreviewArea) {
          focusPreviewArea()
        } else {
          focusDock()
        }
      }
    }

    LaunchedEffect(state.homeResetTick) {
      if (state.homeResetTick > lastHomeResetTick) {
        lastHomeResetTick = state.homeResetTick
        if (latestHasPinnedSpecialHero) {
          val alreadyOnInitialHero =
            focusedZone == ThemedZone.PREVIEW &&
              ((latestHasPinnedCameraHero && latestHeroGroupState == HeroGroupState.CAMERA_FOCUSED) ||
                (!latestHasPinnedCameraHero && latestHeroGroupState == HeroGroupState.RIGHT_CARD_OUTLINE))
          if (!alreadyOnInitialHero) {
            focusInitialPinnedHero()
          }
        } else {
          currentPage = 0
          lastDockAppIdRef[0] = state.favoriteApps.firstOrNull()?.id
          lastDockSlotRef[0] = 0
          dockResetTick++
          focusedZone = ThemedZone.DOCK
          withFrameNanos {}
          runCatching { dockFocusRequester.requestFocus() }
        }
      }
    }

    LaunchedEffect(isOverlayOpen) {
      val closed = wasOverlayOpen && !isOverlayOpen
      wasOverlayOpen = isOverlayOpen
      if (closed) {
        if (pendingSourceMenuFocus) {
          sourceMenuClosedAtMs[0] = android.os.SystemClock.uptimeMillis()
          if (latestHasPinnedSpecialHero) {
            heroGroupState = HeroGroupState.APP_PREVIEW
          }
        }
        val inAppPreviewMode =
          !latestHasPinnedSpecialHero ||
            latestHeroGroupState == HeroGroupState.APP_PREVIEW ||
            pendingSourceMenuFocus
        if (focusedZone == ThemedZone.PREVIEW && inAppPreviewMode && latestIsCarouselLoading) {
          allowSpotlightBridgeFocus = true
          pendingSpotlightFocusAfterLoad = true
          runCatching { spotlightBridgeFocusRequester.requestFocus() }
          return@LaunchedEffect
        }
        if (pendingSourceMenuFocus && focusedZone == ThemedZone.PREVIEW && !latestIsCarouselLoading && latestPreviews.isNotEmpty()) {
          pendingSourceMenuFocus = false
          pendingSpotlightFocusAfterLoad = false
          spotlightEnterTick++
          var waited = 0
          repeat(2) { withFrameNanos {} }
          while (spotlightBridgeHasFocus && waited < 8) {
            withFrameNanos {}
            waited++
          }
          allowSpotlightBridgeFocus = false
          return@LaunchedEffect
        }
        delay(60L)
        if (focusedZone == ThemedZone.PREVIEW) {
          if (latestHasPinnedSpecialHero && latestHeroGroupState != HeroGroupState.APP_PREVIEW && !pendingSourceMenuFocus) {
            when (latestHeroGroupState) {
              HeroGroupState.RIGHT_CARD_OUTLINE -> requestRightCardOutlineFocus()
              HeroGroupState.RIGHT_CARD_INNER ->
                if (latestHasPinnedYandexHero && latestRightHeroPage == 0) yandexRestoreTick.intValue++
                else statsRestoreTick.intValue++
              else -> cameraRestoreTick.intValue++
            }
          } else if (latestIsCarouselLoading) {
            allowSpotlightBridgeFocus = true
            pendingSpotlightFocusAfterLoad = true
            runCatching { spotlightBridgeFocusRequester.requestFocus() }
          } else if (!state.settings.disableCamera && latestSettledApp?.isCamera == true) {
            cameraRestoreTick.intValue++
          } else if (latestPreviews.isNotEmpty()) {
            if (pendingSourceMenuFocus) {
              pendingSourceMenuFocus = false
              pendingSpotlightFocusAfterLoad = false
              spotlightEnterTick++
              var waited = 0
              repeat(2) { withFrameNanos {} }
              while (spotlightBridgeHasFocus && waited < 8) {
                withFrameNanos {}
                waited++
              }
              allowSpotlightBridgeFocus = false
            } else {
              runCatching { spotlightFocusRequester.requestFocus() }
              allowSpotlightBridgeFocus = false
            }
          } else {
            focusDock()
          }
        } else {
          focusDock()
        }
      }
    }

    LaunchedEffect(state.resumeFocusTick) {
      if (state.resumeFocusTick > lastResumeTick) {
        lastResumeTick = state.resumeFocusTick
        if (!isOverlayOpen) {
          delay(80L)
          if (focusedZone == ThemedZone.PREVIEW && hasPreviewArea) focusPreviewArea()
          else focusDock()
        }
      }
    }

    LaunchedEffect(state.isCarouselLoading, settledApp?.id, previews.size, isOverlayOpen) {
      if (isOverlayOpen) {
        if (pendingSourceMenuFocus && state.isCarouselLoading && focusedZone == ThemedZone.PREVIEW) {
          allowSpotlightBridgeFocus = true
          pendingSpotlightFocusAfterLoad = true
        }
        return@LaunchedEffect
      }
      if (latestHasPinnedSpecialHero && latestHeroGroupState != HeroGroupState.APP_PREVIEW && !pendingSourceMenuFocus) {
        allowSpotlightBridgeFocus = false
        pendingSpotlightFocusAfterLoad = false
        pendingSourceMenuFocus = false
        return@LaunchedEffect
      }
      if (state.isCarouselLoading) {
        if (focusedZone == ThemedZone.PREVIEW) {
          allowSpotlightBridgeFocus = true
          pendingSpotlightFocusAfterLoad = true
          withFrameNanos {}
          runCatching { spotlightBridgeFocusRequester.requestFocus() }
        }
      } else if (focusedZone == ThemedZone.PREVIEW) {
        if (previews.isNotEmpty() || (!state.settings.disableCamera && settledApp?.isCamera == true)) {
          // Wait 2 frames so MacOsSpotlightRow is mounted before spotlightEnterTick fires
          withFrameNanos {}
          withFrameNanos {}
          if (pendingSpotlightFocusAfterLoad || pendingSourceMenuFocus) {
            if (!state.settings.disableCamera && settledApp?.isCamera == true) {
              cameraEnterTick.intValue++
            } else {
              spotlightEnterTick++
            }
            pendingSpotlightFocusAfterLoad = false
            pendingSourceMenuFocus = false
          } else {
            if (!state.settings.disableCamera && settledApp?.isCamera == true) {
              cameraRestoreTick.intValue++
            } else {
              runCatching { spotlightFocusRequester.requestFocus() }
            }
          }
          withFrameNanos {}
          withFrameNanos {}
          allowSpotlightBridgeFocus = false
        } else {
          focusDock()
        }
      } else {
        allowSpotlightBridgeFocus = false
        pendingSpotlightFocusAfterLoad = false
        pendingSourceMenuFocus = false
      }
    }

    val triggerOpenSourceMenu = remember {
      {
        if (latestHasPinnedSpecialHero) {
          heroGroupState = HeroGroupState.APP_PREVIEW
        }
        focusedZone = ThemedZone.PREVIEW
        pendingSourceMenuFocus = true
        pendingSpotlightFocusAfterLoad = true
        allowSpotlightBridgeFocus = true
        runCatching { spotlightBridgeFocusRequester.requestFocus() }
        onOpenSourceMenu()
      }
    }

    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // 1. Giant Centered Clock + Date + Weather (more compact while camera/split hero is visible so dock always fits)
      val compactHeroHeader = isCompact || isCameraMode || isYandexSplitMode || forceYandexHero
      val isRandomBg = LocalIsRandomWallpaperActive.current
      val randomShadow =
        remember(isRandomBg) {
          if (isRandomBg) Shadow(color = Color(0xEB000000), offset = Offset(0f, 2f), blurRadius = 3f)
          else null
        }
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.graphicsLayer {}.padding(top = if (compactHeroHeader) 2.dp else 10.dp),
      ) {
        Text(
          text = dateText,
          color = if (isRandomBg) Color.White else Color.White.copy(alpha = 0.85f),
          fontSize = if (isCompact) 13.sp else if (compactHeroHeader) 15.sp else 18.sp,
          fontWeight = FontWeight.Medium,
          style = TextStyle(shadow = randomShadow),
        )
        Text(
          text = timeText,
          color = Color.White,
          fontSize = if (isCompact) 44.sp else if (compactHeroHeader) 58.sp else 92.sp,
          lineHeight = if (isCompact) 48.sp else if (compactHeroHeader) 62.sp else 96.sp,
          fontWeight = if (isRandomBg) FontWeight.Normal else FontWeight.Light,
          letterSpacing = (-2.2).sp,
          style = TextStyle(shadow = randomShadow),
        )
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          if (!state.isWifiConnected) {
            Icon(
              imageVector = Icons.Rounded.WifiOff,
              contentDescription = "Нет подключения по Wi-Fi",
              tint = Color(0xFFEF4444),
              modifier = Modifier.size(14.dp),
            )
          }
          Text(
            text = weatherLine,
            color = if (isRandomBg) Color(0xFFF1F5F9) else Color.White.copy(alpha = 0.76f),
            fontSize = if (isCompact) 12.sp else 14.sp,
            fontWeight = if (isRandomBg) FontWeight.Medium else FontWeight.Normal,
            style = TextStyle(shadow = randomShadow),
          )
        }
      }

      // 2. Isolated Spotlight Carousel Row (or Pinned Camera / RightHeroPagerCard with Smart Home & System Stats)
      Box(
        modifier = Modifier.fillMaxWidth().weight(1f).graphicsLayer {},
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier =
            Modifier.size(1.dp)
              .focusProperties {
                canFocus =
                  allowSpotlightBridgeFocus ||
                    (state.isCarouselLoading && focusedZone == ThemedZone.PREVIEW)
              }
              .focusRequester(spotlightBridgeFocusRequester)
              .onFocusChanged { spotlightBridgeHasFocus = it.isFocused }
              .onPreviewKeyEvent { keyEvent ->
                if (keyEvent.type == KeyEventType.KeyDown) {
                  when (keyEvent.key) {
                    Key.DirectionUp -> {
                      onNavigateUpFromHero()
                      true
                    }
                    Key.DirectionDown -> {
                      onReturnToDockFromHero()
                      true
                    }
                    Key.Back -> {
                      allowSpotlightBridgeFocus = false
                      pendingSpotlightFocusAfterLoad = false
                      pendingSourceMenuFocus = false
                      triggerHomeBackReset()
                      true
                    }
                    Key.DirectionLeft, Key.DirectionRight -> true
                    else -> false
                  }
                } else {
                  false
                }
              }
              .focusable()
        )

        val renderMacOsRightHeroPagerCard: @Composable (Boolean, Modifier) -> Unit = { hasYandexPage, cardMod ->
          RightHeroPagerCard(
            hasYandexPage = hasYandexPage,
            rightHeroPage = if (hasYandexPage) rightHeroPage else 1,
            isOutlineMode = showSpecialHeroNow && heroGroupState == HeroGroupState.RIGHT_CARD_OUTLINE,
            isInnerMode = showSpecialHeroNow && heroGroupState == HeroGroupState.RIGHT_CARD_INNER,
            holdingBridgeFocus = showSpecialHeroNow && holdingGroupBridgeFocus,
            focusRequester = rightCardFocusRequester,
            onOutlineFocusChanged = { focused ->
              rightCardFocused = focused
              if (focused) {
                focusedZone = ThemedZone.PREVIEW
              }
            },
            onPageChange = { newPage -> rightHeroPage = newPage },
            onEnterInner = {
              holdingGroupBridgeFocus = true
              focusedZone = ThemedZone.PREVIEW
              heroGroupState = HeroGroupState.RIGHT_CARD_INNER
              enterRightInnerTick++
            },
            onNavigateLeftToCamera =
              if (hasPinnedCameraHero) {
                {
                  runCatching { cameraHeroFocusRequester.requestFocus() }
                  heroGroupState = HeroGroupState.CAMERA_FOCUSED
                  focusedZone = ThemedZone.PREVIEW
                  cameraEnterTick.intValue++
                }
              } else {
                null
              },
            onNavigateUp = onNavigateUpFromHero,
            onNavigateDown = onReturnToDockFromHero,
            onBackFromOutline = {
              if (hasYandexPage && rightHeroPage == 1) {
                rightHeroPage = 0
              } else if (hasPinnedCameraHero) {
                runCatching { cameraHeroFocusRequester.requestFocus() }
                heroGroupState = HeroGroupState.CAMERA_FOCUSED
                focusedZone = ThemedZone.PREVIEW
                cameraEnterTick.intValue++
              } else {
                triggerHomeBackReset()
              }
            },
            modifier = cardMod,
            yandexContent = {
              HomeYandexSmartHomePanel(
                state = state.yandexSmartHome,
                isSplitMode = hasPinnedCameraHero,
                isCompact = isCompact,
                enterTick = yandexEnterTick.intValue,
                restoreTick = yandexRestoreTick.intValue,
                onOpenDialog = onOpenYandexSmartHome,
                onRefresh = onRefreshYandex,
                onSelectRoom = onSelectYandexRoom,
                onToggleDevice = onToggleYandexDevice,
                onChangeBrightness = onChangeYandexBrightness,
                onRunScenario = onRunYandexScenario,
                onNavigateUp = onNavigateUpFromHero,
                onNavigateDown = onReturnToDockFromHero,
                onNavigateLeft = null,
                onHomeBack = { exitRightInnerToOutline() },
                onPanelFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
                showPageIndicator = true,
                activePageIndex = 0,
                suppressOuterBorder = true,
                lockNavigationInside = true,
                isVisible = showSpecialHeroNow && rightHeroPage == 0,
                modifier = Modifier.fillMaxSize(),
              )
            },
            statsContent = {
              HomeSystemStatsBoostPanel(
                snapshot = state.systemMonitor.snapshot,
                isBoosting = state.systemMonitor.isCleaningRam || state.systemMonitor.isClearingCovers,
                boostCompleteTick = state.systemMonitor.homeBoostCompleteTick,
                lastFreedBytes = state.systemMonitor.lastHomeBoostFreedBytes,
                isCompact = isCompact,
                enterTick = statsEnterTick.intValue,
                restoreTick = statsRestoreTick.intValue,
                onRefresh = onRefreshSystemStats,
                onBoost = onBoostTv,
                onNavigateUp = onNavigateUpFromHero,
                onNavigateDown = onReturnToDockFromHero,
                onNavigateLeft = null,
                onHomeBack = { exitRightInnerToOutline() },
                onPanelFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
                showPageIndicator = hasYandexPage,
                activePageIndex = 1,
                suppressOuterBorder = true,
                lockNavigationInside = true,
                isVisible = showSpecialHeroNow && (!hasYandexPage || rightHeroPage == 1),
                modifier = Modifier.fillMaxSize(),
              )
            },
          )
        }

        var isHeroToCarouselSettling by remember { mutableStateOf(false) }
        var prevShowSpecialHero by remember { mutableStateOf(showSpecialHeroNow) }
        LaunchedEffect(showSpecialHeroNow) {
          val switchedToCarousel = prevShowSpecialHero && !showSpecialHeroNow
          prevShowSpecialHero = showSpecialHeroNow
          if (switchedToCarousel) {
            isHeroToCarouselSettling = true
            delay(260L)
            isHeroToCarouselSettling = false
          } else {
            isHeroToCarouselSettling = false
          }
        }

        if (hasPinnedSpecialHeroInit) {
          val latestShowSpecialHero by rememberUpdatedState(showSpecialHeroNow)
          Box(
            modifier =
              Modifier.fillMaxSize()
                .zIndex(if (showSpecialHeroNow) 1f else 0f)
                .graphicsLayer { alpha = if (showSpecialHeroNow) 1f else 0f }
                .focusProperties {
                  enter = {
                    if (latestShowSpecialHero) FocusRequester.Default else FocusRequester.Cancel
                  }
                }
                .focusGroup(),
          ) {
            when {
              hasPinnedCameraHero && hasPinnedYandexHero -> {
                Row(
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(vertical = if (isCompact) 4.dp else 6.dp)
                      .testTag("home_yandex_split_container"),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CameraPreviewHero(
                      cameraResolution = state.cameraResolution,
                      activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
                      activeCameraIndex = state.activeCameraIndex,
                      selectedCameraCount = state.selectedCameras.size,
                      hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
                      suppressStream =
                        state.isCameraSelectionOpen ||
                          state.isCameraReorderOpen ||
                          state.isCameraFullscreen ||
                          state.fullscreenPreview != null,
                      pauseStream = !showSpecialHeroNow,
                      isStreamDeferred = !state.isCameraStreamReady,
                      enterCarouselTick = if (showSpecialHeroNow) cameraEnterTick.intValue else 0,
                      restoreCarouselTick = if (showSpecialHeroNow) cameraRestoreTick.intValue else 0,
                      onOpenFullscreen = onOpenCameraFullscreen,
                      onRetry = onRetryCamera,
                      onPrevCamera = onPrevCamera,
                      onNextCamera = onNextCamera,
                      onNavigateUpToTopBar = onNavigateUpFromHero,
                      onReturnToDock = onReturnToDockFromHero,
                      onHomeBack = triggerHomeBackReset,
                      onCarouselFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
                      isCompact = isCompact,
                      isSplitCompact = true,
                      isCameraFocused = showSpecialHeroNow && heroGroupState == HeroGroupState.CAMERA_FOCUSED,
                      isInnerControlActive = showSpecialHeroNow && heroGroupState == HeroGroupState.INNER_CONTROL,
                      onEnterInnerControl = { heroGroupState = HeroGroupState.INNER_CONTROL },
                      onExitInnerControl = {
                        heroGroupState = HeroGroupState.CAMERA_FOCUSED
                        cameraEnterTick.intValue++
                      },
                      onExitCameraFocus = null,
                      onNavigateRight = {
                        rightHeroPage = 0
                        heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
                        focusedZone = ThemedZone.PREVIEW
                        rightCardFocusTick++
                      },
                      focusRequester = cameraHeroFocusRequester,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  renderMacOsRightHeroPagerCard(true, Modifier.weight(1f).fillMaxHeight())
                }
              }
              hasPinnedYandexHero -> {
                renderMacOsRightHeroPagerCard(
                  true,
                  Modifier.fillMaxSize().padding(vertical = if (isCompact) 4.dp else 6.dp),
                )
              }
              else -> {
                Row(
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(vertical = if (isCompact) 4.dp else 6.dp)
                      .testTag("macos_camera_stats_split_container"),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CameraPreviewHero(
                      cameraResolution = state.cameraResolution,
                      activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
                      activeCameraIndex = state.activeCameraIndex,
                      selectedCameraCount = state.selectedCameras.size,
                      hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
                      suppressStream =
                        state.isCameraSelectionOpen ||
                          state.isCameraReorderOpen ||
                          state.isCameraFullscreen ||
                          state.fullscreenPreview != null,
                      pauseStream = !showSpecialHeroNow,
                      isStreamDeferred = !state.isCameraStreamReady,
                      enterCarouselTick = if (showSpecialHeroNow) cameraEnterTick.intValue else 0,
                      restoreCarouselTick = if (showSpecialHeroNow) cameraRestoreTick.intValue else 0,
                      onOpenFullscreen = onOpenCameraFullscreen,
                      onRetry = onRetryCamera,
                      onPrevCamera = onPrevCamera,
                      onNextCamera = onNextCamera,
                      onNavigateUpToTopBar = onNavigateUpFromHero,
                      onReturnToDock = onReturnToDockFromHero,
                      onHomeBack = triggerHomeBackReset,
                      onCarouselFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
                      isCompact = isCompact,
                      isSplitCompact = true,
                      isCameraFocused = showSpecialHeroNow && heroGroupState == HeroGroupState.CAMERA_FOCUSED,
                      isInnerControlActive = showSpecialHeroNow && heroGroupState == HeroGroupState.INNER_CONTROL,
                      onEnterInnerControl = { heroGroupState = HeroGroupState.INNER_CONTROL },
                      onExitInnerControl = {
                        heroGroupState = HeroGroupState.CAMERA_FOCUSED
                        cameraEnterTick.intValue++
                      },
                      onExitCameraFocus = null,
                      onNavigateRight = {
                        rightHeroPage = 1
                        heroGroupState = HeroGroupState.RIGHT_CARD_OUTLINE
                        focusedZone = ThemedZone.PREVIEW
                        rightCardFocusTick++
                      },
                      focusRequester = cameraHeroFocusRequester,
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  renderMacOsRightHeroPagerCard(false, Modifier.weight(1f).fillMaxHeight())
                }
              }
            }
          }
        }

        if (!showSpecialHeroNow) {
          Box(
            modifier = Modifier.fillMaxSize().zIndex(2f),
            contentAlignment = Alignment.Center,
          ) {
            when {
              showDockBrowsingPlaceholder && browsingApp != null -> {
                DockBrowsingCompactPlaceholder(
                  app = browsingApp,
                  isCompact = isCompact,
                  alignBottom = false,
                )
              }
              !state.settings.disableCamera && settledApp?.isCamera == true -> {
                Row(
                  modifier =
                    Modifier.fillMaxSize()
                      .padding(vertical = if (isCompact) 4.dp else 6.dp)
                      .testTag("macos_camera_stats_dock_split_container"),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    CameraPreviewHero(
                      cameraResolution = state.cameraResolution,
                      activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
                      activeCameraIndex = state.activeCameraIndex,
                      selectedCameraCount = state.selectedCameras.size,
                      hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
                      suppressStream =
                        state.isCameraSelectionOpen ||
                          state.isCameraReorderOpen ||
                          state.isCameraFullscreen ||
                          state.fullscreenPreview != null,
                      isStreamDeferred = !state.isCameraStreamReady,
                      enterCarouselTick = cameraEnterTick.intValue,
                      restoreCarouselTick = cameraRestoreTick.intValue,
                      onOpenFullscreen = onOpenCameraFullscreen,
                      onRetry = onRetryCamera,
                      onPrevCamera = onPrevCamera,
                      onNextCamera = onNextCamera,
                      onNavigateUpToTopBar = onNavigateUpFromHero,
                      onReturnToDock = onReturnToDockFromHero,
                      onHomeBack = triggerHomeBackReset,
                      onCarouselFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
                      isCompact = isCompact,
                      isSplitCompact = true,
                      onNavigateRight = { statsEnterTick.intValue++ },
                      modifier = Modifier.fillMaxSize(),
                    )
                  }
                  HomeSystemStatsBoostPanel(
                    snapshot = state.systemMonitor.snapshot,
                    isBoosting = state.systemMonitor.isCleaningRam || state.systemMonitor.isClearingCovers,
                    boostCompleteTick = state.systemMonitor.homeBoostCompleteTick,
                    lastFreedBytes = state.systemMonitor.lastHomeBoostFreedBytes,
                    isCompact = isCompact,
                    enterTick = statsEnterTick.intValue,
                    restoreTick = statsRestoreTick.intValue,
                    onRefresh = onRefreshSystemStats,
                    onBoost = onBoostTv,
                    onNavigateUp = onNavigateUpFromHero,
                    onNavigateDown = onReturnToDockFromHero,
                    onNavigateLeft = { cameraEnterTick.intValue++ },
                    onHomeBack = triggerHomeBackReset,
                    onPanelFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
                    modifier = Modifier.weight(1f),
                  )
                }
              }
              state.isCarouselLoading && previews.isEmpty() -> {
                Column(
                  modifier = Modifier.fillMaxWidth().padding(vertical = if (isCompact) 4.dp else 6.dp),
                  verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = settledApp?.title ?: "",
                    color = Color.White,
                    fontSize = if (isCompact) 14.sp else 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 4.dp),
                  )
                  Row(
                    modifier = Modifier.fillMaxWidth().height(if (isCompact) 90.dp else 112.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                  ) {
                    repeat(visibleCardCount) {
                      Box(
                        modifier =
                          Modifier.weight(1f)
                            .fillMaxHeight()
                            .background(Color(0xFF131722), MacOsSpotlightCardShape)
                            .border(1.dp, Color(0x1FFFFFFF), MacOsSpotlightCardShape)
                      )
                    }
                  }
                }
              }
              previews.isNotEmpty() -> {
                val activeDockSlot =
                  remember(pageItems, settledApp?.id) {
                    pageItems.indexOfFirst { it.id == settledApp?.id }.takeIf { it >= 0 } ?: 0
                  }
                val dockCount = pageItems.size.coerceAtLeast(1)
                val geniePivotX =
                  remember(activeDockSlot, dockCount) {
                    val normInDock = ((activeDockSlot + 0.5f) / dockCount.toFloat()) - 0.5f
                    (0.5f + normInDock * 0.44f).coerceIn(0.24f, 0.76f)
                  }
                val activeSourceLabel =
                  remember(state.activePreviewSources, state.activePreviewSourceId) {
                    state.activePreviewSources.firstOrNull { it.id == state.activePreviewSourceId }?.label
                  }
                MacOsSpotlightRow(
                  appId = settledApp?.id.orEmpty(),
                  appTitle = settledApp?.title.orEmpty(),
                  sourceLabel = activeSourceLabel,
                  activeSourceId = state.activePreviewSourceId,
                  previews = previews,
                  visibleCardCount = visibleCardCount,
                  isCompact = isCompact,
                  ambientEnabled = ambientEnabled,
                  geniePivotX = geniePivotX,
                  enterTick = spotlightEnterTick,
                  focusRequester = spotlightFocusRequester,
                  canOpenSourceMenu = canOpenSourceMenu,
                  onOpenSourceMenu = triggerOpenSourceMenu,
                  deferInitialNetworkLoad = isHeroToCarouselSettling,
                  isLoading = state.isCarouselLoading,
                  onEnterZone = { focusedZone = ThemedZone.PREVIEW },
                  onNavigateUp = onNavigateUpFromHero,
                  onNavigateDown = focusDock,
                  onPreviewActivated = onPreviewActivated,
                  onAmbientUrlSettled = { url ->
                    onAmbientArtworkChanged(url, latestSettledApp)
                  },
                  modifier = Modifier.fillMaxWidth().padding(vertical = if (isCompact) 4.dp else 6.dp),
                )
              }
              else -> {
                Spacer(modifier = Modifier.height(if (isCompact) 76.dp else 104.dp))
              }
            }
          }
        }
      }

      // 3. Isolated Opaque MacOS Dock Capsule (single focusable node, decoupled from Spotlight)
      Box(modifier = Modifier.graphicsLayer {}) {
        MacOsDockCapsule(
          pageItems = pageItems,
          currentPage = currentPage,
          totalPages = totalPages,
          maxDockPerPage = maxDockPerPage,
          activeAppId = settledApp?.id,
          canFocusDock = !lockDockAndQuickInputs && !allowSpotlightBridgeFocus,
          isCompact = isCompact,
          focusRequester = dockFocusRequester,
          resetTick = dockResetTick,
          onPageChange = { targetPage -> currentPage = targetPage.coerceIn(0, totalPages - 1) },
          onAppFocused = { slot, app ->
            localBrowsingApp = app
            if (!latestHoldingGroupBridge && !latestAllowSpotlightBridge && !latestPendingSpotlight) {
              focusedZone = ThemedZone.DOCK
              if (latestHasPinnedSpecialHero) {
                heroGroupState = HeroGroupState.APP_PREVIEW
              }
              lastDockAppIdRef[0] = app.id
              lastDockSlotRef[0] = slot
            }
            onAppFocused(app)
          },
          onAppActivated = onAppActivated,
          onOpenTileConfig = onOpenTileConfig,
          onOpenAddTile = onOpenAddTile,
          onNavigateUp = {
            when {
              latestHasPinnedSpecialHero &&
                latestHeroGroupState == HeroGroupState.APP_PREVIEW &&
                latestCanEnterAppPreview -> {
                focusAppPreviewFromDock()
              }
              latestHasPinnedSpecialHero -> {
                focusInitialPinnedHero()
              }
              hasPreviewArea -> focusPreviewArea()
              else -> runCatching { appsTabFocusRequester.requestFocus() }
            }
          },
          onNavigateDown = focusQuickInputsFromDock,
        )
      }

      // 4. Slim Bottom Control Bar (real HDMI/Volume/Wi-Fi quick inputs)
      Box(modifier = Modifier.graphicsLayer {}) {
        quickInputsSlot(focusDock, dockRequesterList, lastDockSlotRef[0], !lockDockAndQuickInputs)
      }
    }
  }
}

@Composable
private fun MacOsSpotlightRow(
  appId: String,
  appTitle: String,
  sourceLabel: String? = null,
  activeSourceId: String = "",
  previews: List<PreviewItem>,
  visibleCardCount: Int,
  isCompact: Boolean,
  ambientEnabled: Boolean,
  geniePivotX: Float,
  enterTick: Int = 0,
  focusRequester: FocusRequester,
  canOpenSourceMenu: Boolean = false,
  onOpenSourceMenu: () -> Unit = {},
  deferInitialNetworkLoad: Boolean = false,
  isLoading: Boolean = false,
  onEnterZone: () -> Unit,
  onNavigateUp: () -> Unit,
  onNavigateDown: () -> Unit,
  onPreviewActivated: (PreviewItem) -> Unit,
  onAmbientUrlSettled: (String?) -> Unit,
  modifier: Modifier = Modifier,
) {
  val singleFallbackItem =
    if (previews.size == 1 && previews[0].isEmptyFallback) previews[0] else null
  if (singleFallbackItem != null) {
    Column(
      modifier = modifier,
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Text(
        text = appTitle,
        color = Color.White,
        fontSize = if (isCompact) 14.sp else 16.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.padding(horizontal = 4.dp),
      )
      SingleAppFallbackHeroCard(
        item = singleFallbackItem,
        enterCarouselTick = enterTick,
        restoreCarouselTick = 0,
        onActivated = { onPreviewActivated(singleFallbackItem) },
        onNavigateUp = onNavigateUp,
        onNavigateDown = onNavigateDown,
        onHomeBack = onNavigateDown,
        onFocusChanged = { if (it) onEnterZone() },
        canOpenSourceMenu = canOpenSourceMenu,
        onOpenSourceMenu = onOpenSourceMenu,
        isLoading = isLoading,
        alignBottom = false,
        isCinemaStyle = true,
        isCompact = isCompact,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    return
  }

  val appBadge = remember(appTitle) { appTitle.uppercase(Locale.getDefault()) }
  var selectedIndex by remember { mutableIntStateOf(0) }
  var windowStart by remember { mutableIntStateOf(0) }
  var rowFocused by remember { mutableStateOf(false) }
  var lastHandledEnterTick by remember { mutableIntStateOf(enterTick) }
  var isFastPreviewScrolling by remember { mutableStateOf(false) }
  val lastStepMsRef = remember { longArrayOf(0L) }
  val contentKey = previews.firstOrNull()?.id.orEmpty()
  var prevContentKey by remember { mutableStateOf(contentKey) }
  var prevAppId by remember { mutableStateOf(appId) }
  var prevSourceId by remember { mutableStateOf(activeSourceId) }

  LaunchedEffect(appId, activeSourceId, contentKey) {
    if (prevAppId != appId || prevSourceId != activeSourceId || prevContentKey != contentKey) {
      prevAppId = appId
      prevSourceId = activeSourceId
      prevContentKey = contentKey
      selectedIndex = 0
      windowStart = 0
      isFastPreviewScrolling = false
    }
  }

  LaunchedEffect(enterTick) {
    if (enterTick > lastHandledEnterTick && previews.isNotEmpty()) {
      lastHandledEnterTick = enterTick
      selectedIndex = 0
      windowStart = 0
      repeat(3) { attempt ->
        withFrameNanos {}
        val ok = runCatching { focusRequester.requestFocus() }.isSuccess
        if (ok && rowFocused) return@LaunchedEffect
        if (attempt < 2) delay(35L)
      }
    }
  }

  if (selectedIndex >= previews.size) selectedIndex = previews.lastIndex.coerceAtLeast(0)
  val maxWindowStart = (previews.size - visibleCardCount).coerceAtLeast(0)
  if (windowStart > maxWindowStart) windowStart = maxWindowStart

  val latestPreviews by rememberUpdatedState(previews)
  val latestOnActivated by rememberUpdatedState(onPreviewActivated)
  val latestOnUp by rememberUpdatedState(onNavigateUp)
  val latestOnDown by rememberUpdatedState(onNavigateDown)
  val latestOnEnter by rememberUpdatedState(onEnterZone)
  val latestOnAmbient by rememberUpdatedState(onAmbientUrlSettled)
  val latestCanOpenSourceMenu by rememberUpdatedState(canOpenSourceMenu)
  val latestOnOpenSourceMenu by rememberUpdatedState(onOpenSourceMenu)

  // Single poller coroutine only while rapid hold-scroll is active (zero cancel/launch churn)
  LaunchedEffect(isFastPreviewScrolling) {
    if (!isFastPreviewScrolling) return@LaunchedEffect
    while (true) {
      delay(70L)
      if (SystemClock.uptimeMillis() - lastStepMsRef[0] >= CAROUSEL_FAST_SCROLL_IDLE_MS) {
        isFastPreviewScrolling = false
        break
      }
    }
  }

  // Optional ambient artwork update strictly after settling in AMBIENT mode
  LaunchedEffect(ambientEnabled, rowFocused, selectedIndex, isFastPreviewScrolling, appId) {
    if (!ambientEnabled || !rowFocused || isFastPreviewScrolling) return@LaunchedEffect
    delay(320L)
    val item = latestPreviews.getOrNull(selectedIndex)
    val url =
      item?.imageUrl?.takeIf { it.isNotBlank() }
        ?: item?.fallbackImageUrl?.takeIf { it.isNotBlank() }
    latestOnAmbient(url)
  }

  fun stepCarousel(delta: Int, isRepeat: Boolean) {
    val list = latestPreviews
    if (list.isEmpty()) return
    val now = SystemClock.uptimeMillis()
    if (isRepeat && (now - lastStepMsRef[0]) in 0L until CAROUSEL_REPEAT_STEP_MIN_INTERVAL_MS) {
      if (!isFastPreviewScrolling) isFastPreviewScrolling = true
      return
    }
    val next = (selectedIndex + delta).coerceIn(0, list.lastIndex)
    if (next == selectedIndex) return

    val rapid = isRepeat || (now - lastStepMsRef[0]) in 1L..240L
    lastStepMsRef[0] = now
    if (rapid && !isFastPreviewScrolling) {
      isFastPreviewScrolling = true
    }

    selectedIndex = next
    if (next < windowStart) {
      windowStart = next
    } else if (next >= windowStart + visibleCardCount) {
      windowStart = (next - visibleCardCount + 1).coerceAtMost((list.size - visibleCardCount).coerceAtLeast(0))
    }
  }

  Column(
    modifier = modifier,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.weight(1f),
      ) {
        Text(
          text = appTitle,
          color = Color.White,
          fontSize = if (isCompact) 14.sp else 16.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (!sourceLabel.isNullOrBlank()) {
          Text(
            text = "•  $sourceLabel",
            color = Color(0x99CBD5E1),
            fontSize = if (isCompact) 11.5.sp else 12.5.sp,
            fontWeight = FontWeight.Normal,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
      val visibleNow = (previews.size - windowStart).coerceIn(1, visibleCardCount)
      Text(
        text = formatAppRange(windowStart, visibleNow, previews.size),
        color = Color(0xFFA8B3C7),
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
      )
    }

    Row(
      modifier =
        Modifier.fillMaxWidth()
          .focusRequester(focusRequester)
          .onFocusChanged {
            rowFocused = it.isFocused
            if (it.isFocused) {
              latestOnEnter()
            } else if (isFastPreviewScrolling) {
              isFastPreviewScrolling = false
            }
          }
          .focusable()
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val isSelect =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            when {
              (k == Key.DirectionLeft || k == Key.DirectionRight) && keyEvent.type == KeyEventType.KeyDown -> {
                val isRepeat = keyEvent.nativeKeyEvent.repeatCount > 0
                if (k == Key.DirectionLeft && !isRepeat && selectedIndex == 0 && latestCanOpenSourceMenu) {
                  isFastPreviewScrolling = false
                  latestOnOpenSourceMenu()
                  true
                } else {
                  val delta = if (k == Key.DirectionLeft) -1 else 1
                  stepCarousel(delta, isRepeat)
                  true
                }
              }
              (k == Key.DirectionLeft || k == Key.DirectionRight) && keyEvent.type == KeyEventType.KeyUp -> {
                true
              }
              isSelect && keyEvent.type == KeyEventType.KeyDown -> true
              isSelect && keyEvent.type == KeyEventType.KeyUp -> {
                latestPreviews.getOrNull(selectedIndex)?.let { latestOnActivated(it) }
                true
              }
              k == Key.DirectionUp && keyEvent.type == KeyEventType.KeyDown -> {
                isFastPreviewScrolling = false
                latestOnUp()
                true
              }
              k == Key.DirectionDown && keyEvent.type == KeyEventType.KeyDown -> {
                isFastPreviewScrolling = false
                latestOnDown()
                true
              }
              else -> false
            }
          }
          .testTag("macos_preview_row"),
      horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      for (slot in 0 until visibleCardCount) {
        val globalIndex = windowStart + slot
        val preview = previews.getOrNull(globalIndex)
        if (preview != null) {
          key(slot) {
            MacOsSpotlightCard(
              preview = preview,
              appBadge = preview.badge?.takeIf { it.isNotBlank() } ?: appBadge,
              selected = rowFocused && selectedIndex == globalIndex,
              isCompact = isCompact,
              forcePlaceholder = isFastPreviewScrolling,
              deferNetworkLoad = isFastPreviewScrolling || deferInitialNetworkLoad || isLoading,
              loadDelayMs = if (windowStart == 0) slot * 65L else 0L,
              onClick = {
                selectedIndex = globalIndex
                latestOnActivated(preview)
              },
              modifier = Modifier.weight(1f).testTag("macos_preview_card_$slot"),
            )
          }
        } else {
          Spacer(modifier = Modifier.weight(1f))
        }
      }
    }
  }
}

@Composable
private fun MacOsSpotlightCard(
  preview: PreviewItem,
  appBadge: String,
  selected: Boolean,
  isCompact: Boolean,
  forcePlaceholder: Boolean,
  deferNetworkLoad: Boolean = forcePlaceholder,
  loadDelayMs: Long = 0L,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestOnClick by rememberUpdatedState(onClick)
  val interactionSource = remember { MutableInteractionSource() }
  val bgColor = if (selected) Color(0xFFEEF2F7) else Color(0xFF131722)
  val borderColor = if (selected) Color.White else Color(0x24FFFFFF)
  val titleColor = if (selected) Color(0xFF0F172A) else Color.White
  val subColor = if (selected) Color(0xFF475569) else Color(0xFFB0B8C9)
  val badgeColor = if (selected) Color(0xFF64748B) else Color(0xFF94A3B8)

  val cardHeight = if (isCompact) 88.dp else 110.dp
  val thumbWidth = if (isCompact) 114.dp else 142.dp

  if (forcePlaceholder) {
    Box(
      modifier =
        modifier
          .height(cardHeight)
          .background(bgColor, MacOsSpotlightCardShape)
          .border(1.dp, borderColor, MacOsSpotlightCardShape)
          .focusProperties { canFocus = false }
          .clickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { latestOnClick() },
          )
          .padding(horizontal = 14.dp, vertical = 10.dp),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = "Загрузка...",
        color = titleColor.copy(alpha = 0.85f),
        fontSize = if (isCompact) 12.sp else 13.5.sp,
        fontWeight = FontWeight.SemiBold,
        maxLines = 1,
      )
    }
    return
  }

  Row(
    modifier =
      modifier
        .height(cardHeight)
        .background(bgColor, MacOsSpotlightCardShape)
        .border(1.dp, borderColor, MacOsSpotlightCardShape)
        .focusProperties { canFocus = false }
        .clickable(
          interactionSource = interactionSource,
          indication = null,
          onClick = { latestOnClick() },
        )
        .padding(8.dp),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Box(
      modifier =
        Modifier.width(thumbWidth)
          .fillMaxHeight()
          .clip(MacOsSpotlightThumbShape)
    ) {
      PreviewCardBackdrop(
        preview = preview,
        deferNetworkLoad = deferNetworkLoad,
        forcePlaceholder = false,
        loadDelayMs = loadDelayMs,
        modifier = Modifier.fillMaxSize(),
      )
    }
    Column(
      modifier = Modifier.weight(1f).fillMaxHeight().padding(vertical = 2.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
          text = appBadge,
          color = badgeColor,
          fontSize = 9.sp,
          fontWeight = FontWeight.Bold,
          letterSpacing = 0.6.sp,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = preview.title,
          color = titleColor,
          fontSize = if (isCompact) 12.sp else 13.5.sp,
          lineHeight = if (isCompact) 15.sp else 17.sp,
          fontWeight = FontWeight.Bold,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = preview.subtitle,
        color = subColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun MacOsDockCapsule(
  pageItems: List<AppItem>,
  currentPage: Int,
  totalPages: Int,
  maxDockPerPage: Int,
  activeAppId: String?,
  canFocusDock: Boolean = true,
  isCompact: Boolean,
  focusRequester: FocusRequester,
  resetTick: Int,
  onPageChange: (Int) -> Unit,
  onAppFocused: (Int, AppItem) -> Unit,
  onAppActivated: (AppItem) -> Unit,
  onOpenTileConfig: (AppItem) -> Unit,
  onOpenAddTile: () -> Unit,
  onNavigateUp: () -> Unit,
  onNavigateDown: (Int) -> Unit,
) {
  val showAddInDock = currentPage == totalPages - 1 && pageItems.size < maxDockPerPage
  val totalSlots = pageItems.size + if (showAddInDock) 1 else 0
  val dockIconSize = if (isCompact) 48.dp else 58.dp

  var dockFocused by remember { mutableStateOf(false) }
  var selectedSlot by remember { mutableIntStateOf(0) }
  var pendingSlotAfterPage by remember { mutableIntStateOf(-1) }
  var longPressJob by remember { mutableStateOf<Job?>(null) }
  var longPressTriggered by remember { mutableStateOf(false) }
  var sawSelectDown by remember { mutableStateOf(false) }
  val scope = rememberCoroutineScope()

  if (totalSlots > 0 && selectedSlot >= totalSlots) {
    selectedSlot = (totalSlots - 1).coerceAtLeast(0)
  }

  LaunchedEffect(resetTick) {
    if (resetTick > 0) selectedSlot = 0
  }

  LaunchedEffect(currentPage, pageItems.size) {
    if (pendingSlotAfterPage >= 0 && totalSlots > 0) {
      val clamped = pendingSlotAfterPage.coerceIn(0, totalSlots - 1)
      selectedSlot = clamped
      pendingSlotAfterPage = -1
      pageItems.getOrNull(clamped)?.let { onAppFocused(clamped, it) }
    }
  }

  val latestItems by rememberUpdatedState(pageItems)
  val latestOnAppFocused by rememberUpdatedState(onAppFocused)
  val latestOnAppActivated by rememberUpdatedState(onAppActivated)
  val latestOnOpenTileConfig by rememberUpdatedState(onOpenTileConfig)
  val latestOnOpenAddTile by rememberUpdatedState(onOpenAddTile)
  val latestOnPageChange by rememberUpdatedState(onPageChange)
  val latestOnUp by rememberUpdatedState(onNavigateUp)
  val latestOnDown by rememberUpdatedState(onNavigateDown)

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
    modifier = Modifier.padding(vertical = if (isCompact) 2.dp else 4.dp),
  ) {
    if (totalPages > 1) {
      DockNavMiniArrow(
        icon = Icons.Rounded.ChevronLeft,
        enabled = currentPage > 0,
        onClick = {
          pendingSlotAfterPage = 0
          latestOnPageChange(currentPage - 1)
        },
      )
    }

    Box(
      modifier =
        Modifier.background(Color(0xFF121622), MacOsDockCapsuleShape)
          .border(1.dp, Color(0x28FFFFFF), MacOsDockCapsuleShape)
          .padding(horizontal = 16.dp, vertical = 10.dp)
          .focusRequester(focusRequester)
          .focusProperties { canFocus = canFocusDock }
          .onFocusChanged {
            dockFocused = it.isFocused
            if (it.isFocused) {
              latestItems.getOrNull(selectedSlot)?.let { app -> latestOnAppFocused(selectedSlot, app) }
            } else {
              longPressJob?.cancel()
              longPressTriggered = false
              sawSelectDown = false
            }
          }
          .focusable()
          .onPreviewKeyEvent { keyEvent ->
            val k = keyEvent.key
            val isSelect =
              k == Key.DirectionCenter ||
                k == Key.Enter ||
                k == Key.NumPadEnter ||
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            val list = latestItems
            val maxSlots = list.size + if (showAddInDock) 1 else 0
            when {
              k == Key.DirectionLeft && keyEvent.type == KeyEventType.KeyDown -> {
                if (selectedSlot > 0) {
                  val next = selectedSlot - 1
                  selectedSlot = next
                  list.getOrNull(next)?.let { latestOnAppFocused(next, it) }
                } else if (currentPage > 0) {
                  pendingSlotAfterPage = maxDockPerPage - 1
                  latestOnPageChange(currentPage - 1)
                }
                true
              }
              k == Key.DirectionRight && keyEvent.type == KeyEventType.KeyDown -> {
                if (selectedSlot + 1 < maxSlots) {
                  val next = selectedSlot + 1
                  selectedSlot = next
                  list.getOrNull(next)?.let { latestOnAppFocused(next, it) }
                } else if (currentPage < totalPages - 1) {
                  pendingSlotAfterPage = 0
                  latestOnPageChange(currentPage + 1)
                }
                true
              }
              (k == Key.DirectionLeft || k == Key.DirectionRight) && keyEvent.type == KeyEventType.KeyUp -> true
              k == Key.DirectionUp && keyEvent.type == KeyEventType.KeyDown -> {
                latestOnUp()
                true
              }
              k == Key.DirectionDown && keyEvent.type == KeyEventType.KeyDown -> {
                latestOnDown(selectedSlot)
                true
              }
              keyEvent.type == KeyEventType.KeyDown &&
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
                longPressJob?.cancel()
                list.getOrNull(selectedSlot)?.let { latestOnOpenTileConfig(it) }
                true
              }
              isSelect && keyEvent.type == KeyEventType.KeyDown -> {
                val app = list.getOrNull(selectedSlot)
                if (!sawSelectDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                  sawSelectDown = true
                  longPressTriggered = false
                  longPressJob?.cancel()
                  if (app != null) {
                    longPressJob = scope.launch {
                      delay(480L)
                      if (!longPressTriggered) {
                        longPressTriggered = true
                        latestOnOpenTileConfig(app)
                      }
                    }
                  }
                } else if (app != null && keyEvent.nativeKeyEvent.repeatCount >= 4 && !longPressTriggered) {
                  longPressJob?.cancel()
                  longPressTriggered = true
                  latestOnOpenTileConfig(app)
                }
                true
              }
              isSelect && keyEvent.type == KeyEventType.KeyUp -> {
                longPressJob?.cancel()
                val wasDown = sawSelectDown
                sawSelectDown = false
                if (longPressTriggered) {
                  longPressTriggered = false
                } else if (wasDown) {
                  val app = list.getOrNull(selectedSlot)
                  if (app != null) latestOnAppActivated(app)
                  else if (showAddInDock && selectedSlot == list.size) latestOnOpenAddTile()
                }
                true
              }
              else -> false
            }
          }
          .testTag("macos_dock_capsule"),
    ) {
      val dockSpacing = if (isCompact) 10.dp else 14.dp
      val ringPad = 4.dp
      val density = androidx.compose.ui.platform.LocalDensity.current
      val stepPx = with(density) { (dockIconSize + dockSpacing).toPx() }
      val indicatorSlotState =
        animateFloatAsState(
          targetValue = selectedSlot.coerceIn(0, (totalSlots - 1).coerceAtLeast(0)).toFloat(),
          animationSpec = tween(durationMillis = 75, easing = FastOutSlowInEasing),
          label = "macos_dock_ring_slot",
        )
      Box(contentAlignment = Alignment.TopStart) {
        if (dockFocused && totalSlots > 0) {
          Box(
            modifier =
              Modifier.offset(x = -ringPad, y = -ringPad)
                .size(dockIconSize + ringPad * 2)
                .graphicsLayer {
                  translationX = indicatorSlotState.value * stepPx
                }
                .border(
                  width = 2.5.dp,
                  color = Color.White,
                  shape = MacOsSpotlightCardShape,
                )
          )
        }
        Row(
          horizontalArrangement = Arrangement.spacedBy(dockSpacing),
          verticalAlignment = Alignment.Top,
        ) {
          pageItems.forEachIndexed { slot, app ->
            key(app.id) {
              MacOsDockIconTile(
                app = app,
                isActiveApp = app.id == activeAppId,
                iconSize = dockIconSize,
                onClick = {
                  selectedSlot = slot
                  latestOnAppFocused(slot, app)
                  latestOnAppActivated(app)
                },
                onLongClick = {
                  selectedSlot = slot
                  latestOnOpenTileConfig(app)
                },
                modifier = Modifier.testTag("macos_dock_${app.id}"),
              )
            }
          }

          if (showAddInDock) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Box(
                modifier =
                  Modifier.size(dockIconSize)
                    .background(Color(0xFF1E293B), MacOsDockIconShape)
                    .border(
                      width = 1.dp,
                      color = Color(0x33FFFFFF),
                      shape = MacOsDockIconShape,
                    )
                    .focusProperties { canFocus = false }
                    .clickable(
                      interactionSource = remember { MutableInteractionSource() },
                      indication = null,
                      onClick = { latestOnOpenAddTile() },
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = Icons.Rounded.Add,
                  contentDescription = "Добавить приложение",
                  tint = Color.White,
                  modifier = Modifier.size(22.dp),
                )
              }
              Spacer(modifier = Modifier.height(9.5.dp))
            }
          }
        }
      }
    }

    if (totalPages > 1) {
      DockNavMiniArrow(
        icon = Icons.Rounded.ChevronRight,
        enabled = currentPage < totalPages - 1,
        onClick = {
          pendingSlotAfterPage = 0
          latestOnPageChange(currentPage + 1)
        },
      )
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MacOsDockIconTile(
  app: AppItem,
  isActiveApp: Boolean,
  iconSize: Dp,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val latestOnClick by rememberUpdatedState(onClick)
  val latestOnLongClick by rememberUpdatedState(onLongClick)
  val interactionSource = remember { MutableInteractionSource() }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier,
  ) {
    Box(
      modifier =
        Modifier.size(iconSize)
          .focusProperties { canFocus = false }
          .combinedClickable(
            interactionSource = interactionSource,
            indication = null,
            onClick = { latestOnClick() },
            onLongClick = { latestOnLongClick() },
          ),
    ) {
      SquareAppIconArtwork(app = app, cornerRadius = 14.dp, modifier = Modifier.fillMaxSize())
    }
    Spacer(modifier = Modifier.height(5.dp))
    Box(
      modifier =
        Modifier.size(4.5.dp)
          .background(if (isActiveApp) Color.White else Color.Transparent, CircleShape)
    )
  }
}

@Composable
private fun MacOsDockAddTile(
  iconSize: Dp,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val shape = RoundedCornerShape(14.dp)
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Box(
      modifier =
        modifier
          .size(iconSize)
          .clip(shape)
          .background(Color.White.copy(alpha = if (isFocused) 0.22f else 0.08f))
          .border(
            width = if (isFocused) 2.5.dp else 1.dp,
            color = if (isFocused) Color.White else Color.White.copy(alpha = 0.20f),
            shape = shape,
          )
          .onFocusChanged { isFocused = it.isFocused }
          .clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
          ),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.Add,
        contentDescription = "Добавить приложение",
        tint = Color.White,
        modifier = Modifier.size(22.dp),
      )
    }
    Spacer(modifier = Modifier.height(9.5.dp))
  }
}

@Composable
private fun DockNavMiniArrow(
  icon: androidx.compose.ui.graphics.vector.ImageVector,
  enabled: Boolean,
  onClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier.size(32.dp)
        .clip(CircleShape)
        .background(Color.White.copy(alpha = if (enabled) 0.14f else 0.05f))
        .clickable(enabled = enabled, onClick = onClick)
        .focusProperties { canFocus = false },
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = Color.White.copy(alpha = if (enabled) 0.9f else 0.3f),
      modifier = Modifier.size(18.dp),
    )
  }
}

/**
 * Reference Video 2 — PlayStatoon Theme Home Screen (authentic PS5 dashboard layout).
 */
@Composable
fun PlayStatoonHomeContent(
  state: LauncherUiState,
  appsTabFocusRequester: FocusRequester,
  returnFromTopBarTick: Int,
  isOverlayOpen: Boolean,
  onAppFocused: (AppItem) -> Unit,
  onAppActivated: (AppItem) -> Unit,
  onOpenTileConfig: (AppItem) -> Unit,
  onOpenAddTile: () -> Unit,
  onCarouselEntered: () -> Unit,
  onPreviewFocused: (String?) -> Unit,
  onPreviewActivated: (PreviewItem) -> Unit,
  onOpenCameraFullscreen: () -> Unit,
  onRetryCamera: () -> Unit,
  onPrevCamera: () -> Unit,
  onNextCamera: () -> Unit,
  quickInputsSlot: @Composable (onNavigateUp: () -> Unit, expandAsCards: Boolean) -> Unit,
  quickInputFocusRequesters: List<FocusRequester>,
  quickInputCount: Int,
  onAmbientArtworkChanged: (String?, AppItem?, Boolean) -> Unit,
  onHomeBack: () -> Unit,
  onOpenYandexSmartHome: () -> Unit = {},
  onRefreshYandex: () -> Unit = {},
  onSelectYandexRoom: (String?) -> Unit = {},
  onToggleYandexDevice: (YandexSmartDevice) -> Unit = {},
  onChangeYandexBrightness: (YandexSmartDevice, Int) -> Unit = { _, _ -> },
  onRunYandexScenario: (YandexScenario) -> Unit = {},
  canOpenSourceMenu: Boolean = false,
  onOpenSourceMenu: () -> Unit = {},
  modifier: Modifier = Modifier,
) {
  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isCompact = maxWidth < 680.dp
    val maxDockPerPage = if (isCompact) 5 else 7
    val visibleCardCount = if (isCompact) 2 else 3
    val (timeText) = rememberLiveClockStrings()
    val weatherLine = remember(state.weather) { weatherCompactLine(state.weather) }

    val favoritePages = remember(state.favoriteApps, maxDockPerPage) {
      val chunks = state.favoriteApps.chunked(maxDockPerPage)
      if (chunks.isEmpty()) listOf(emptyList()) else chunks
    }
    var currentPage by remember { mutableIntStateOf(0) }
    val totalPages = favoritePages.size.coerceAtLeast(1)
    if (currentPage >= totalPages) currentPage = (totalPages - 1).coerceAtLeast(0)
    val pageItems = favoritePages.getOrElse(currentPage) { emptyList() }

    val settledApp = state.settledApp ?: state.favoriteApps.firstOrNull()
    var localBrowsingApp by remember { mutableStateOf<AppItem?>(settledApp) }
    val forceCameraHero = !state.settings.disableCamera && state.settings.cameraInsteadOfCarousel
    val forceYandexHero = state.settings.yandexInsteadOfCarousel
    val isCameraMode = !state.settings.disableCamera && (forceCameraHero || settledApp?.isCamera == true)
    val isYandexSplitMode = forceYandexHero && isCameraMode
    val previews = state.activePreviews
    val hasPreviews = forceYandexHero || previews.isNotEmpty() || isCameraMode || state.isCarouselLoading

    var focusedZone by remember { mutableStateOf(ThemedZone.DOCK) }
    var lastDockAppId by remember { mutableStateOf(settledApp?.id) }
    var lastDockSlot by remember { mutableIntStateOf(0) }
    var previewFocusedIndex by remember { mutableIntStateOf(0) }
    var previewWindowStart by remember { mutableIntStateOf(0) }
    var initialFocusDone by remember { mutableStateOf(false) }
    var pendingDockFocusSlot by remember { mutableIntStateOf(-1) }
    var dockFocusTick by remember { mutableIntStateOf(0) }
    var pendingPreviewFocusSlot by remember { mutableIntStateOf(-1) }
    var previewFocusTick by remember { mutableIntStateOf(0) }
    var wasOverlayOpen by remember { mutableStateOf(isOverlayOpen) }
    var lastTopBarTick by remember { mutableIntStateOf(returnFromTopBarTick) }
    var lastResumeTick by remember { mutableIntStateOf(state.resumeFocusTick) }
    var lastHomeResetTick by remember { mutableIntStateOf(state.homeResetTick) }

    val dockRequesters = remember(maxDockPerPage) { List(maxDockPerPage) { FocusRequester() } }
    val previewRequesters = remember(visibleCardCount) { List(visibleCardCount) { FocusRequester() } }
    val cameraEnterTick = remember { mutableIntStateOf(0) }
    val cameraRestoreTick = remember { mutableIntStateOf(0) }
    val yandexEnterTick = remember { mutableIntStateOf(0) }
    val yandexRestoreTick = remember { mutableIntStateOf(0) }

    LaunchedEffect(settledApp?.id, previews.size) {
      previewFocusedIndex = 0
      previewWindowStart = 0
    }

    val activePreview =
      if (!isCameraMode && previews.isNotEmpty()) {
        if (focusedZone == ThemedZone.PREVIEW) previews.getOrNull(previewFocusedIndex) ?: previews.first()
        else previews.first()
      } else {
        null
      }

    val browsingApp = localBrowsingApp ?: state.focusedApp
    val showDockBrowsingPlaceholder =
      shouldShowDockBrowsingPlaceholder(
        showSpecialHeroNow = forceCameraHero || forceYandexHero,
        isDockZoneActive = focusedZone == ThemedZone.DOCK,
        browsingApp = browsingApp,
        settledApp = settledApp,
        isCarouselLoading = state.isCarouselLoading,
        forceCameraHero = forceCameraHero,
        forceYandexHero = forceYandexHero,
        activePreviews = previews,
      )

    // Update full-screen PlayStatoon right-side poster backdrop
    val activeBackdropUrl =
      activePreview?.imageUrl?.takeIf { it.isNotBlank() }
        ?: activePreview?.fallbackImageUrl?.takeIf { it.isNotBlank() }
    LaunchedEffect(activeBackdropUrl, settledApp?.id, hasPreviews, showDockBrowsingPlaceholder) {
      if (showDockBrowsingPlaceholder) return@LaunchedEffect
      onAmbientArtworkChanged(activeBackdropUrl, settledApp, hasPreviews)
    }

    val currentPageItems by rememberUpdatedState(pageItems)
    val currentPreviews by rememberUpdatedState(previews)

    val focusDockByAppId = {
      focusedZone = ThemedZone.DOCK
      val list = currentPageItems
      if (list.isNotEmpty()) {
        val idx = list.indexOfFirst { it.id == lastDockAppId }.takeIf { it >= 0 } ?: 0
        runCatching { dockRequesters[idx.coerceIn(0, list.lastIndex)].requestFocus() }
      }
    }

    val focusPreviewArea = {
      if (isYandexSplitMode || isCameraMode) {
        focusedZone = ThemedZone.PREVIEW
        onCarouselEntered()
        cameraEnterTick.intValue++
      } else if (forceYandexHero) {
        focusedZone = ThemedZone.PREVIEW
        onCarouselEntered()
        yandexEnterTick.intValue++
      } else if (currentPreviews.isNotEmpty()) {
        focusedZone = ThemedZone.PREVIEW
        onCarouselEntered()
        val slot = (previewFocusedIndex - previewWindowStart).coerceIn(0, (visibleCardCount - 1).coerceAtMost(currentPreviews.lastIndex))
        pendingPreviewFocusSlot = slot
        previewFocusTick++
      } else {
        Unit
      }
    }

    val focusQuickInputs = { slot: Int ->
      lastDockSlot = slot.coerceIn(0, maxDockPerPage - 1)
      focusedZone = ThemedZone.QUICK
      val idx = mapDockSlotToQuickIndex(lastDockSlot, quickInputCount)
      runCatching { quickInputFocusRequesters[idx].requestFocus() }
      Unit
    }

    LaunchedEffect(pageItems.size) {
      if (!initialFocusDone && pageItems.isNotEmpty()) {
        initialFocusDone = true
        withFrameNanos {}
        runCatching { dockRequesters[0].requestFocus() }
      }
    }

    LaunchedEffect(dockFocusTick) {
      if (dockFocusTick > 0 && pendingDockFocusSlot >= 0) {
        withFrameNanos {}
        val list = currentPageItems
        if (list.isNotEmpty()) {
          val clamped = pendingDockFocusSlot.coerceIn(0, list.lastIndex)
          runCatching { dockRequesters[clamped].requestFocus() }
        }
        pendingDockFocusSlot = -1
      }
    }

    LaunchedEffect(previewFocusTick) {
      if (previewFocusTick > 0 && pendingPreviewFocusSlot >= 0) {
        withFrameNanos {}
        val visibleSize = (currentPreviews.size - previewWindowStart).coerceIn(0, visibleCardCount)
        if (visibleSize > 0) {
          val clamped = pendingPreviewFocusSlot.coerceIn(0, visibleSize - 1)
          runCatching { previewRequesters[clamped].requestFocus() }
        }
        pendingPreviewFocusSlot = -1
      }
    }

    LaunchedEffect(returnFromTopBarTick) {
      if (returnFromTopBarTick > lastTopBarTick) {
        lastTopBarTick = returnFromTopBarTick
        focusDockByAppId()
      }
    }

    LaunchedEffect(state.homeResetTick) {
      if (state.homeResetTick > lastHomeResetTick) {
        lastHomeResetTick = state.homeResetTick
        currentPage = 0
        lastDockAppId = state.favoriteApps.firstOrNull()?.id
        focusedZone = ThemedZone.DOCK
        pendingDockFocusSlot = 0
        dockFocusTick++
      }
    }

    LaunchedEffect(isOverlayOpen) {
      val closed = wasOverlayOpen && !isOverlayOpen
      wasOverlayOpen = isOverlayOpen
      if (closed) {
        if (focusedZone == ThemedZone.PREVIEW && hasPreviews && !state.isCarouselLoading) {
          focusPreviewArea()
          return@LaunchedEffect
        }
        delay(60L)
        if (focusedZone == ThemedZone.PREVIEW && (hasPreviews || state.isCarouselLoading)) {
          if (!state.isCarouselLoading) focusPreviewArea()
        } else {
          focusDockByAppId()
        }
      }
    }

    LaunchedEffect(state.isCarouselLoading, previews.size, isOverlayOpen) {
      if (!isOverlayOpen && !state.isCarouselLoading && focusedZone == ThemedZone.PREVIEW && previews.isNotEmpty()) {
        withFrameNanos {}
        withFrameNanos {}
        focusPreviewArea()
      }
    }

    LaunchedEffect(state.resumeFocusTick) {
      if (state.resumeFocusTick > lastResumeTick) {
        lastResumeTick = state.resumeFocusTick
        if (!isOverlayOpen) {
          delay(80L)
          if (focusedZone == ThemedZone.PREVIEW && hasPreviews) focusPreviewArea()
          else focusDockByAppId()
        }
      }
    }

    val showingPreviewHero = focusedZone == ThemedZone.PREVIEW && activePreview != null
    val heroKicker =
      when {
        isCameraMode -> "ВИДЕОНАБЛЮДЕНИЕ"
        showingPreviewHero -> "СМОТРЕТЬ В ${(settledApp?.title ?: "").uppercase(Locale.getDefault())}"
        previews.isNotEmpty() -> "ТВОИ РЕКОМЕНДАЦИИ"
        else -> "ПРИЛОЖЕНИЕ"
      }
    val heroTitle =
      when {
        isCameraMode -> state.activeCameraEntry?.title?.takeIf { it.isNotBlank() } ?: "Камеры"
        showingPreviewHero -> activePreview!!.title
        else -> settledApp?.title ?: "PlayStatoon"
      }
    val heroSubtitle =
      when {
        isCameraMode -> "Прямой эфир с камер наблюдения"
        showingPreviewHero -> activePreview!!.subtitle
        else -> appHeroSubtitle(settledApp)
      }

    val openHeroAction = {
      when {
        isCameraMode -> onOpenCameraFullscreen()
        showingPreviewHero && activePreview != null -> onPreviewActivated(activePreview)
        settledApp != null -> onAppActivated(settledApp)
        else -> Unit
      }
    }

    val iconSize = if (isCompact) 44.dp else 54.dp

    Column(
      modifier = Modifier.fillMaxSize(),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      // 1. Top row: Bare PS5 square app strip on left + crisp clock & weather on right
      Row(
        modifier = Modifier.fillMaxWidth().graphicsLayer {}.padding(top = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
      ) {
        Row(
          modifier = Modifier.weight(1f).focusGroup(),
          horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 10.dp),
          verticalAlignment = Alignment.Top,
        ) {
          pageItems.forEachIndexed { slot, app ->
            key(app.id) {
              PlayStatoonAppIconTile(
                app = app,
                iconSize = iconSize,
                isSettled = app.id == settledApp?.id,
                onFocused = {
                  localBrowsingApp = app
                  focusedZone = ThemedZone.DOCK
                  lastDockAppId = app.id
                  lastDockSlot = slot
                  onAppFocused(app)
                },
                onClick = { onAppActivated(app) },
                onLongClick = { onOpenTileConfig(app) },
                modifier =
                  Modifier.focusRequester(dockRequesters[slot])
                    .onPreviewKeyEvent { keyEvent ->
                      if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                      when (keyEvent.key) {
                        Key.DirectionUp -> {
                          runCatching { appsTabFocusRequester.requestFocus() }
                          true
                        }
                        Key.DirectionDown -> {
                          if (hasPreviews) focusPreviewArea()
                          else focusQuickInputs(slot)
                          true
                        }
                        Key.DirectionLeft -> {
                          if (slot == 0 && currentPage > 0) {
                            currentPage--
                            pendingDockFocusSlot = favoritePages[currentPage].lastIndex
                            dockFocusTick++
                            true
                          } else {
                            false
                          }
                        }
                        Key.DirectionRight -> {
                          val showAdd = currentPage == totalPages - 1 && pageItems.size < maxDockPerPage
                          if (slot == pageItems.lastIndex && currentPage < totalPages - 1 && !showAdd) {
                            currentPage++
                            pendingDockFocusSlot = 0
                            dockFocusTick++
                            true
                          } else {
                            false
                          }
                        }
                        else -> false
                      }
                    }
                    .testTag("ps_dock_${app.id}"),
              )
            }
          }
          if (currentPage == totalPages - 1 && pageItems.size < maxDockPerPage) {
            Box(
              modifier =
                Modifier.size(iconSize)
                  .clip(RoundedCornerShape(14.dp))
                  .background(Color.White.copy(alpha = 0.08f))
                  .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp))
                  .clickable(onClick = onOpenAddTile)
                  .onPreviewKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when (keyEvent.key) {
                      Key.DirectionUp -> {
                        runCatching { appsTabFocusRequester.requestFocus() }
                        true
                      }
                      Key.DirectionDown -> {
                        if (hasPreviews) focusPreviewArea() else focusQuickInputs(pageItems.size)
                        true
                      }
                      else -> false
                    }
                  },
              contentAlignment = Alignment.Center,
            ) {
              Icon(Icons.Rounded.Add, contentDescription = "Добавить", tint = Color.White, modifier = Modifier.size(20.dp))
            }
          }
        }

        Column(horizontalAlignment = Alignment.End, modifier = Modifier.padding(start = 12.dp)) {
          Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            if (!state.isWifiConnected) {
              Icon(
                imageVector = Icons.Rounded.WifiOff,
                contentDescription = "Нет подключения по Wi-Fi",
                tint = Color(0xFFEF4444),
                modifier = Modifier.size(16.dp),
              )
            }
            Text(
              text = timeText,
              color = Color.White,
              fontSize = if (isCompact) 22.sp else 28.sp,
              fontWeight = FontWeight.Light,
              letterSpacing = (-0.5).sp,
            )
          }
          Text(
            text = weatherLine,
            color = Color.White.copy(alpha = 0.70f),
            fontSize = 11.5.sp,
            maxLines = 1,
          )
        }
      }

      // 2. Left-aligned Dynamic Hero Info Block + hollow pill button "Открыть" (hidden when Yandex panel takes hero space)
      if (!forceYandexHero) {
        AnimatedContent(
          targetState = Triple(heroKicker, heroTitle, heroSubtitle),
          transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(110))) },
          label = "ps_hero_text",
          modifier = Modifier.fillMaxWidth(0.62f).graphicsLayer {}.padding(vertical = 4.dp),
        ) { (kicker, title, subtitle) ->
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
              text = kicker,
              color = Color.White.copy(alpha = 0.62f),
              fontSize = 10.5.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = 1.2.sp,
              maxLines = 1,
            )
            Text(
              text = title,
              color = Color.White,
              fontSize = if (isCompact) 24.sp else 36.sp,
              lineHeight = if (isCompact) 28.sp else 40.sp,
              fontWeight = FontWeight.SemiBold,
              letterSpacing = (-0.6).sp,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            if (subtitle.isNotBlank()) {
              Text(
                text = subtitle,
                color = Color.White.copy(alpha = 0.76f),
                fontSize = if (isCompact) 12.sp else 14.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
              shape = RoundedCornerShape(50),
              color = Color(0x5A121826),
              border = BorderStroke(1.dp, Color.White.copy(alpha = 0.42f)),
              modifier =
                Modifier.height(40.dp)
                  .focusProperties { canFocus = false }
                  .clickable(onClick = openHeroAction)
                  .testTag("ps_hero_open_button"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.PlayArrow,
                  contentDescription = null,
                  tint = Color.White,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Открыть",
                  color = Color.White,
                  fontSize = 13.5.sp,
                  fontWeight = FontWeight.SemiBold,
                )
              }
            }
          }
        }
      }

      // 3. Bottom area: Yandex Smart Home (alone or split with Camera), Camera, or 3-Card Preview Row
      if (isYandexSplitMode) {
        Row(
          modifier =
            Modifier.fillMaxWidth()
              .weight(1f)
              .padding(vertical = 8.dp)
              .testTag("home_yandex_split_container"),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          CameraPreviewHero(
            cameraResolution = state.cameraResolution,
            activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
            activeCameraIndex = state.activeCameraIndex,
            selectedCameraCount = state.selectedCameras.size,
            hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
            suppressStream =
              state.isCameraSelectionOpen ||
                state.isCameraReorderOpen ||
                state.isCameraFullscreen ||
                state.fullscreenPreview != null,
            isStreamDeferred = !state.isCameraStreamReady,
            enterCarouselTick = cameraEnterTick.intValue,
            restoreCarouselTick = cameraRestoreTick.intValue,
            onOpenFullscreen = onOpenCameraFullscreen,
            onRetry = onRetryCamera,
            onPrevCamera = onPrevCamera,
            onNextCamera = onNextCamera,
            onNavigateUpToTopBar = { focusDockByAppId() },
            onReturnToDock = { focusQuickInputs(lastDockSlot) },
            onHomeBack = onHomeBack,
            onCarouselFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
            isCompact = isCompact,
            isSplitCompact = true,
            onNavigateRight = { yandexEnterTick.intValue++ },
            modifier = Modifier.weight(0.47f),
          )
          HomeYandexSmartHomePanel(
            state = state.yandexSmartHome,
            isSplitMode = true,
            isCompact = isCompact,
            enterTick = yandexEnterTick.intValue,
            restoreTick = yandexRestoreTick.intValue,
            onOpenDialog = onOpenYandexSmartHome,
            onRefresh = onRefreshYandex,
            onSelectRoom = onSelectYandexRoom,
            onToggleDevice = onToggleYandexDevice,
            onChangeBrightness = onChangeYandexBrightness,
            onRunScenario = onRunYandexScenario,
            onNavigateUp = { focusDockByAppId() },
            onNavigateDown = { focusQuickInputs(lastDockSlot) },
            onNavigateLeft = { cameraEnterTick.intValue++ },
            onHomeBack = onHomeBack,
            onPanelFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
            modifier = Modifier.weight(0.53f),
          )
        }
      } else if (forceYandexHero) {
        HomeYandexSmartHomePanel(
          state = state.yandexSmartHome,
          isSplitMode = false,
          isCompact = isCompact,
          enterTick = yandexEnterTick.intValue,
          restoreTick = yandexRestoreTick.intValue,
          onOpenDialog = onOpenYandexSmartHome,
          onRefresh = onRefreshYandex,
          onSelectRoom = onSelectYandexRoom,
          onToggleDevice = onToggleYandexDevice,
          onChangeBrightness = onChangeYandexBrightness,
          onRunScenario = onRunYandexScenario,
          onNavigateUp = { focusDockByAppId() },
          onNavigateDown = { focusQuickInputs(lastDockSlot) },
          onHomeBack = onHomeBack,
          onPanelFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
          modifier = Modifier.fillMaxWidth().weight(1f).padding(vertical = 8.dp),
        )
      } else if (showDockBrowsingPlaceholder && browsingApp != null) {
        Box(
          modifier = Modifier.fillMaxWidth().height(if (isCompact) 98.dp else 132.dp).graphicsLayer {},
          contentAlignment = Alignment.CenterStart,
        ) {
          DockBrowsingCompactPlaceholder(
            app = browsingApp,
            isCompact = isCompact,
            alignBottom = false,
          )
        }
      } else if (isCameraMode) {
        CameraPreviewHero(
          cameraResolution = state.cameraResolution,
          activeCameraTitle = state.activeCameraEntry?.title.orEmpty(),
          activeCameraIndex = state.activeCameraIndex,
          selectedCameraCount = state.selectedCameras.size,
          hasCustomCameraSelection = state.settings.hasCustomCameraSelection,
          suppressStream =
            state.isCameraSelectionOpen ||
              state.isCameraReorderOpen ||
              state.isCameraFullscreen ||
              state.fullscreenPreview != null,
          isStreamDeferred = !state.isCameraStreamReady,
          enterCarouselTick = cameraEnterTick.intValue,
          restoreCarouselTick = cameraRestoreTick.intValue,
          onOpenFullscreen = onOpenCameraFullscreen,
          onRetry = onRetryCamera,
          onPrevCamera = onPrevCamera,
          onNextCamera = onNextCamera,
          onNavigateUpToTopBar = { focusDockByAppId() },
          onReturnToDock = { focusQuickInputs(lastDockSlot) },
          onHomeBack = onHomeBack,
          onCarouselFocusChanged = { if (it) focusedZone = ThemedZone.PREVIEW },
          isCompact = isCompact,
        )
      } else if (state.isCarouselLoading) {
        Row(
          modifier = Modifier.fillMaxWidth().height(if (isCompact) 98.dp else 132.dp),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          repeat(visibleCardCount) {
            Box(
              modifier =
                Modifier.weight(1f)
                  .fillMaxHeight()
                  .background(Color(0x55121B2E), RoundedCornerShape(14.dp))
                  .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            )
          }
        }
      } else if (previews.isNotEmpty()) {
        val windowSlice = previews.drop(previewWindowStart).take(visibleCardCount)
        Row(
          modifier = Modifier.fillMaxWidth().graphicsLayer {}.focusGroup(),
          horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          windowSlice.forEachIndexed { slot, preview ->
            val globalIndex = previewWindowStart + slot
            key(slot) {
              PlayStatoonPreviewCard(
                preview = preview,
                isCompact = isCompact,
                onFocused = {
                  focusedZone = ThemedZone.PREVIEW
                  previewFocusedIndex = globalIndex
                  onPreviewFocused(preview.id)
                },
                onClick = { onPreviewActivated(preview) },
                modifier =
                  Modifier.weight(1f)
                    .focusRequester(previewRequesters[slot])
                    .onPreviewKeyEvent { keyEvent ->
                      if (keyEvent.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                      when (keyEvent.key) {
                        Key.DirectionUp -> {
                          focusDockByAppId()
                          true
                        }
                        Key.DirectionDown -> {
                          focusQuickInputs(slot)
                          true
                        }
                        Key.DirectionRight -> {
                          if (globalIndex < previews.lastIndex) {
                            previewFocusedIndex = globalIndex + 1
                            if (slot == visibleCardCount - 1 && previewWindowStart + visibleCardCount < previews.size) {
                              previewWindowStart++
                              pendingPreviewFocusSlot = slot
                              previewFocusTick++
                            } else {
                              pendingPreviewFocusSlot = (slot + 1).coerceAtMost(windowSlice.lastIndex)
                              previewFocusTick++
                            }
                          }
                          true
                        }
                        Key.DirectionLeft -> {
                          if (globalIndex == 0 && keyEvent.nativeKeyEvent.repeatCount == 0 && canOpenSourceMenu) {
                            onOpenSourceMenu()
                          } else if (globalIndex > 0) {
                            previewFocusedIndex = globalIndex - 1
                            if (slot == 0 && previewWindowStart > 0) {
                              previewWindowStart--
                              pendingPreviewFocusSlot = 0
                              previewFocusTick++
                            } else {
                              pendingPreviewFocusSlot = (slot - 1).coerceAtLeast(0)
                              previewFocusTick++
                            }
                          }
                          true
                        }
                        else -> false
                      }
                    }
                    .testTag("ps_preview_card_$slot"),
              )
            }
          }
          repeat((visibleCardCount - windowSlice.size).coerceAtLeast(0)) {
            Spacer(modifier = Modifier.weight(1f))
          }
        }
      }

      // 4. Bottom PS5 Control Center Pills (expanded tall cards when app has no previews!)
      Box(modifier = Modifier.graphicsLayer {}) {
        quickInputsSlot(
          {
            if (hasPreviews) focusPreviewArea()
            else focusDockByAppId()
          },
          !hasPreviews,
        )
      }
    }
  }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PlayStatoonAppIconTile(
  app: AppItem,
  iconSize: Dp,
  isSettled: Boolean,
  onFocused: () -> Unit,
  onClick: () -> Unit,
  onLongClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val active = isFocused
  val coroutineScope = rememberCoroutineScope()
  var longPressJob by remember { mutableStateOf<Job?>(null) }
  var longPressTriggered by remember { mutableStateOf(false) }
  var sawSelectDown by remember { mutableStateOf(false) }

  val focusProgress = animateFloatAsState(
    targetValue = if (active) 1f else 0f,
    animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing),
    label = "ps_icon_halo",
  )
  val tileShape = remember { RoundedCornerShape(14.dp) }

  Column(
    horizontalAlignment = Alignment.CenterHorizontally,
    modifier = modifier.widthIn(min = iconSize).zIndex(if (active) 3f else 0f),
  ) {
    Box(
      modifier =
        Modifier.size(iconSize)
          .graphicsLayer {
            val s = 1f + 0.18f * focusProgress.value
            scaleX = s
            scaleY = s
          }
          .border(
            width = if (isSettled && !active) 1.5.dp else 1.dp,
            color = if (isSettled && !active) Color.White.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.14f),
            shape = tileShape,
          )
          .onFocusChanged {
            isFocused = it.isFocused
            if (it.isFocused) {
              onFocused()
            } else {
              longPressJob?.cancel()
              longPressTriggered = false
              sawSelectDown = false
            }
          }
          .onPreviewKeyEvent { keyEvent ->
            val key = keyEvent.key
            val isSelect =
              key == Key.DirectionCenter ||
                key == Key.Enter ||
                key == Key.NumPadEnter ||
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_DPAD_CENTER
            when {
              isSelect && keyEvent.type == KeyEventType.KeyDown -> {
                if (!sawSelectDown && keyEvent.nativeKeyEvent.repeatCount == 0) {
                  sawSelectDown = true
                  longPressTriggered = false
                  longPressJob?.cancel()
                  longPressJob = coroutineScope.launch {
                    delay(480L)
                    if (!longPressTriggered) {
                      longPressTriggered = true
                      onLongClick()
                    }
                  }
                } else if (keyEvent.nativeKeyEvent.repeatCount >= 4 && !longPressTriggered) {
                  longPressJob?.cancel()
                  longPressTriggered = true
                  onLongClick()
                }
                true
              }
              isSelect && keyEvent.type == KeyEventType.KeyUp -> {
                longPressJob?.cancel()
                val wasDown = sawSelectDown
                sawSelectDown = false
                if (longPressTriggered) longPressTriggered = false
                else if (wasDown) onClick()
                true
              }
              keyEvent.type == KeyEventType.KeyDown &&
                keyEvent.nativeKeyEvent.keyCode == AndroidKeyEvent.KEYCODE_MENU -> {
                longPressJob?.cancel()
                onLongClick()
                true
              }
              else -> false
            }
          }
          .combinedClickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onClick,
            onLongClick = onLongClick,
          ),
    ) {
      SquareAppIconArtwork(app = app, cornerRadius = 14.dp, modifier = Modifier.fillMaxSize())
      FocusHighlightOverlay(
        focusProgressState = focusProgress,
        cornerRadius = 14.dp,
        accentColor = Color(0xFFDBEAFE),
        borderColor = Color.White,
        borderWidth = 2.5.dp,
        focusFillColor = Color.White.copy(alpha = 0.08f),
        outerHaloColor = Color(0x8893C5FD),
      )
    }
    Spacer(modifier = Modifier.height(6.dp))
    if (active) {
      Text(
        text = app.title,
        color = Color.White,
        fontSize = 11.sp,
        fontWeight = FontWeight.Medium,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.widthIn(max = 96.dp),
      )
    } else {
      Spacer(modifier = Modifier.height(14.dp))
    }
  }
}

@Composable
private fun PlayStatoonPreviewCard(
  preview: PreviewItem,
  isCompact: Boolean,
  onFocused: () -> Unit,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isFocused by remember { mutableStateOf(false) }
  val active = isFocused
  val focusProgress = animateFloatAsState(
    targetValue = if (active) 1f else 0f,
    animationSpec = tween(durationMillis = 95, easing = FastOutSlowInEasing),
    label = "ps_card_focus",
  )
  val shape = remember { RoundedCornerShape(14.dp) }
  val cardHeight = if (isCompact) 96.dp else 132.dp
  val scrim = remember {
    Brush.verticalGradient(
      0f to Color.Transparent,
      0.42f to Color(0x28050810),
      1f to Color(0xD8050810),
    )
  }

  Box(
    modifier =
      modifier
        .height(cardHeight)
        .zIndex(if (active) 2f else 0f)
        .graphicsLayer {
          val s = 1f + 0.045f * focusProgress.value
          scaleX = s
          scaleY = s
        }
        .clip(shape)
        .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
        .onFocusChanged {
          isFocused = it.isFocused
          if (it.isFocused) onFocused()
        }
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = onClick,
        ),
  ) {
    PreviewCardBackdrop(preview = preview, modifier = Modifier.fillMaxSize())
    Box(modifier = Modifier.fillMaxSize().background(scrim))
    Column(
      modifier =
        Modifier.align(Alignment.BottomStart)
          .padding(
            start = 12.dp,
            end = 12.dp,
            top = 10.dp,
            bottom = 10.dp,
          ),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = preview.title,
        color = Color.White,
        fontSize = if (isCompact) 11.5.sp else 13.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = preview.subtitle,
        color = Color.White.copy(alpha = 0.72f),
        fontSize = 10.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
    FocusHighlightOverlay(
      focusProgressState = focusProgress,
      cornerRadius = 14.dp,
      accentColor = Color(0xFFDBEAFE),
      borderColor = Color.White,
      borderWidth = 2.5.dp,
      focusFillColor = Color.White.copy(alpha = 0.05f),
      outerHaloColor = Color(0x7093C5FD),
    )
  }
}
