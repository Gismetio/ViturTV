package com.example.ui.components

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Thunderstorm
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbCloudy
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.request.CachePolicy
import coil.request.ImageRequest
import coil.request.SuccessResult
import coil.size.Scale
import com.example.data.AppIconDiskCache
import com.example.model.MacOsRandomWallpaperCategory
import com.example.model.RandomWallpaperCatalog
import com.example.model.WeatherInfo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.os.SystemClock
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext

internal object ScreensaverImageCache {
  @Volatile private var warmedUrl: String? = null
  @Volatile private var warmedBitmap: ImageBitmap? = null
  @Volatile private var secondaryUrl: String? = null
  @Volatile private var secondaryBitmap: ImageBitmap? = null

  fun peek(): Pair<String?, ImageBitmap?> = warmedUrl to warmedBitmap

  fun get(url: String?): ImageBitmap? {
    if (url.isNullOrBlank()) return null
    if (url == warmedUrl) return warmedBitmap
    if (url == secondaryUrl) return secondaryBitmap
    return null
  }

  fun put(url: String, bitmap: ImageBitmap) {
    if (url == warmedUrl) {
      warmedBitmap = bitmap
      return
    }
    secondaryUrl = warmedUrl
    secondaryBitmap = warmedBitmap
    warmedUrl = url
    warmedBitmap = bitmap
  }

  fun clear() {
    warmedUrl = null
    warmedBitmap = null
    secondaryUrl = null
    secondaryBitmap = null
  }

  suspend fun warmFirstPhoto(
    context: android.content.Context,
    randomCategoryId: String,
    selectedUrlsByCategory: Map<String, Set<String>>,
    customPoolsByCategory: Map<String, List<String>>,
  ) {
    if (warmedBitmap != null) return
    val appCtx = context.applicationContext
    withContext(Dispatchers.IO) {
      runCatching {
        val selectedCat = MacOsRandomWallpaperCategory.fromId(randomCategoryId)
        val categories =
          if (selectedCat == MacOsRandomWallpaperCategory.AUTO) {
            MacOsRandomWallpaperCategory.contentCategories
          } else {
            listOf(selectedCat)
          }
        val pool =
          buildList {
            categories.forEach { cat ->
              val catPool = RandomWallpaperCatalog.urlsForCategory(cat, customPoolsByCategory)
              val saved = selectedUrlsByCategory[cat.id]?.filter { catPool.contains(it) }?.toSet()
              addAll(if (!saved.isNullOrEmpty()) catPool.filter { saved.contains(it) } else catPool)
            }
          }.distinct()
        val firstUrl = pool.firstOrNull() ?: return@runCatching
        getCachedRandomWallpaperBitmapForUrl(firstUrl)?.let {
          put(firstUrl, it)
          return@runCatching
        }
        val dm = appCtx.resources.displayMetrics
        val lowRam = AppIconDiskCache.isLowRamDevice(appCtx)
        val maxW = if (lowRam) 1280 else 1920
        val maxH = if (lowRam) 720 else 1080
        val rawW = dm.widthPixels.coerceAtLeast(1)
        val rawH = dm.heightPixels.coerceAtLeast(1)
        val scale = minOf(maxW.toFloat() / rawW, maxH.toFloat() / rawH, 1f)
        val w = (rawW * scale).toInt().coerceIn(960, maxW)
        val h = (rawH * scale).toInt().coerceIn(540, maxH)
        val loader = ViturImageLoader.get(appCtx)

        val homeCacheReq =
          ImageRequest.Builder(appCtx)
            .data(firstUrl)
            .diskCacheKey("random_wp_4k_$firstUrl")
            .memoryCacheKey("ss_wp_$firstUrl")
            .size(w, h)
            .scale(Scale.FILL)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .diskCachePolicy(CachePolicy.READ_ONLY)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(false)
            .crossfade(false)
            .build()
        val homeRes = loader.execute(homeCacheReq)
        if (homeRes is SuccessResult) {
          val bmp =
            (homeRes.drawable as? android.graphics.drawable.BitmapDrawable)
              ?.bitmap
              ?.takeIf { !it.isRecycled }
              ?.asImageBitmap()
          if (bmp != null) {
            put(firstUrl, bmp)
            return@runCatching
          }
        }

        val req =
          ImageRequest.Builder(appCtx)
            .data(firstUrl)
            .diskCacheKey("ss_wp_$firstUrl")
            .memoryCacheKey("ss_wp_$firstUrl")
            .size(w, h)
            .scale(Scale.FILL)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(false)
            .crossfade(false)
            .build()
        val res = loader.execute(req)
        if (res is SuccessResult) {
          val bmp =
            (res.drawable as? android.graphics.drawable.BitmapDrawable)
              ?.bitmap
              ?.takeIf { !it.isRecycled }
              ?.asImageBitmap()
          if (bmp != null) {
            put(firstUrl, bmp)
          }
        }
      }
    }
  }
}

@Composable
fun ScreensaverOverlay(
  weather: WeatherInfo,
  randomCategoryId: String,
  selectedUrlsByCategory: Map<String, Set<String>>,
  customPoolsByCategory: Map<String, List<String>>,
  slideIntervalSeconds: Int,
  showClockWeather: Boolean,
  onDismiss: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val openedAtUptimeMs = remember { SystemClock.uptimeMillis() }
  val latestOnDismiss by rememberUpdatedState(onDismiss)
  val safeDismiss: () -> Unit = remember {
    {
      if (SystemClock.uptimeMillis() - openedAtUptimeMs >= 320L) {
        ScreensaverActivityTracker.markUserActivity()
        latestOnDismiss()
      }
    }
  }
  BackHandler(enabled = true, onBack = safeDismiss)
  DisposableEffect(Unit) {
    onDispose {
      ScreensaverActivityTracker.markUserActivity()
    }
  }
  val context = LocalContext.current

  val (warmedSsUrl, warmedSsBitmap) = remember { ScreensaverImageCache.peek() }
  val (cachedHomeUrl, cachedHomeBitmap) = remember { getCachedRandomWallpaperSnapshot() }
  val instantUrl = warmedSsUrl ?: cachedHomeUrl
  val instantBitmap = warmedSsBitmap ?: cachedHomeBitmap

  val photoPool: List<String> =
    remember(randomCategoryId, selectedUrlsByCategory, customPoolsByCategory) {
      val selectedCat = MacOsRandomWallpaperCategory.fromId(randomCategoryId)
      val categories =
        if (selectedCat == MacOsRandomWallpaperCategory.AUTO) {
          MacOsRandomWallpaperCategory.contentCategories
        } else {
          listOf(selectedCat)
        }
      val collected = LinkedHashSet<String>()
      categories.forEach { cat ->
        val pool = RandomWallpaperCatalog.urlsForCategory(cat, customPoolsByCategory)
        val saved = selectedUrlsByCategory[cat.id]?.filter { pool.contains(it) }?.toSet()
        val chosen = if (!saved.isNullOrEmpty()) pool.filter { saved.contains(it) } else pool
        collected.addAll(chosen)
      }
      val shuffled =
        if (collected.isEmpty()) {
          RandomWallpaperCatalog.urlsForCategory(
            MacOsRandomWallpaperCategory.NATURE,
            customPoolsByCategory,
          )
        } else {
          collected.toList()
        }.shuffled().toMutableList()
      // Move an already-cached photo to index 0 so frame 0 renders immediately with zero blank wait
      val preferredIdx =
        shuffled.indexOfFirst { it == warmedSsUrl }.takeIf { it >= 0 }
          ?: shuffled.indexOfFirst { it == cachedHomeUrl }.takeIf { it >= 0 }
          ?: shuffled.indexOfFirst { ScreensaverImageCache.get(it) != null }.takeIf { it >= 0 }
          ?: shuffled.indexOfFirst { getCachedRandomWallpaperBitmapForUrl(it) != null }
      if (preferredIdx > 0) {
        val first = shuffled.removeAt(preferredIdx)
        shuffled.add(0, first)
      }
      shuffled
    }

  var currentIndex by remember(photoPool) { mutableIntStateOf(0) }
  val loadedBitmaps = remember {
    mutableStateMapOf<String, ImageBitmap>().apply {
      val firstUrl = photoPool.firstOrNull()
      if (firstUrl != null) {
        val instant =
          ScreensaverImageCache.get(firstUrl)
            ?: getCachedRandomWallpaperBitmapForUrl(firstUrl)
            ?: if (firstUrl == warmedSsUrl) warmedSsBitmap
            else if (firstUrl == cachedHomeUrl) cachedHomeBitmap
            else null
        if (instant != null) put(firstUrl, instant)
      }
    }
  }

  val activeUrl = photoPool.getOrNull(currentIndex.coerceIn(0, (photoPool.size - 1).coerceAtLeast(0)))
  val nextUrl =
    if (photoPool.size > 1) photoPool[(currentIndex + 1) % photoPool.size] else null

  val targetSize =
    remember(context) {
      val dm = context.resources.displayMetrics
      val lowRam = AppIconDiskCache.isLowRamDevice(context)
      val maxW = if (lowRam) 1280 else 1920
      val maxH = if (lowRam) 720 else 1080
      val rawW = dm.widthPixels.coerceAtLeast(1)
      val rawH = dm.heightPixels.coerceAtLeast(1)
      val scale = minOf(maxW.toFloat() / rawW, maxH.toFloat() / rawH, 1f)
      val w = (rawW * scale).toInt().coerceIn(960, maxW)
      val h = (rawH * scale).toInt().coerceIn(540, maxH)
      w to h
    }

  suspend fun fetchThumbnailPreview(url: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      val thumbUrl = RandomWallpaperCatalog.thumbnailUrl(url)
      if (thumbUrl == url) return@withContext null
      runCatching {
        val loader = ViturImageLoader.get(context)
        val req =
          ImageRequest.Builder(context.applicationContext)
            .data(thumbUrl)
            .diskCacheKey("ss_thumb_$thumbUrl")
            .memoryCacheKey("ss_thumb_$thumbUrl")
            .size(640, 360)
            .scale(Scale.FILL)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(false)
            .crossfade(false)
            .build()
        val res = loader.execute(req)
        if (res is SuccessResult) {
          (res.drawable as? android.graphics.drawable.BitmapDrawable)
            ?.bitmap
            ?.takeIf { !it.isRecycled }
            ?.asImageBitmap()
        } else {
          null
        }
      }.getOrNull()
    }

  suspend fun fetchWallpaperBitmap(url: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      ScreensaverImageCache.get(url)?.let { return@withContext it }
      getCachedRandomWallpaperBitmapForUrl(url)?.let { return@withContext it }
      runCatching {
        val loader = ViturImageLoader.get(context)
        // Prefer the already-cached home wallpaper disk entry before downloading a new full-size copy
        val reqHomeCache =
          ImageRequest.Builder(context.applicationContext)
            .data(url)
            .diskCacheKey("random_wp_4k_$url")
            .memoryCacheKey("ss_wp_$url")
            .size(targetSize.first, targetSize.second)
            .scale(Scale.FILL)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .diskCachePolicy(CachePolicy.READ_ONLY)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(false)
            .crossfade(false)
            .build()
        val cachedRes = loader.execute(reqHomeCache)
        if (cachedRes is SuccessResult) {
          val cachedBmp =
            (cachedRes.drawable as? android.graphics.drawable.BitmapDrawable)
              ?.bitmap
              ?.takeIf { !it.isRecycled }
              ?.asImageBitmap()
          if (cachedBmp != null) {
            ScreensaverImageCache.put(url, cachedBmp)
            return@runCatching cachedBmp
          }
        }

        val req =
          ImageRequest.Builder(context.applicationContext)
            .data(url)
            .diskCacheKey("ss_wp_$url")
            .memoryCacheKey("ss_wp_$url")
            .size(targetSize.first, targetSize.second)
            .scale(Scale.FILL)
            .bitmapConfig(Bitmap.Config.RGB_565)
            .diskCachePolicy(CachePolicy.ENABLED)
            .memoryCachePolicy(CachePolicy.ENABLED)
            .allowHardware(false)
            .crossfade(false)
            .build()
        val res = loader.execute(req)
        if (res is SuccessResult) {
          (res.drawable as? android.graphics.drawable.BitmapDrawable)
            ?.bitmap
            ?.takeIf { !it.isRecycled }
            ?.asImageBitmap()
            ?.also { ScreensaverImageCache.put(url, it) }
        } else {
          null
        }
      }.getOrNull()
    }

  LaunchedEffect(activeUrl) {
    if (activeUrl != null && !loadedBitmaps.containsKey(activeUrl)) {
      if (instantBitmap == null) {
        fetchThumbnailPreview(activeUrl)?.let { thumb ->
          if (!loadedBitmaps.containsKey(activeUrl)) {
            loadedBitmaps[activeUrl] = thumb
          }
        }
      }
      val fetched = fetchWallpaperBitmap(activeUrl)
      if (fetched != null) {
        loadedBitmaps[activeUrl] = fetched
      } else if (photoPool.size > 1 && instantBitmap == null && !loadedBitmaps.containsKey(activeUrl)) {
        delay(600L)
        currentIndex = (currentIndex + 1) % photoPool.size
      }
    }
    if (nextUrl != null && !loadedBitmaps.containsKey(nextUrl)) {
      fetchWallpaperBitmap(nextUrl)?.let { loadedBitmaps[nextUrl] = it }
    }
    // Keep memory tidy
    if (loadedBitmaps.size > 4) {
      val keep = setOfNotNull(activeUrl, nextUrl)
      val toDrop = loadedBitmaps.keys.filterNot { it in keep }
      toDrop.forEach { loadedBitmaps.remove(it) }
    }
  }

  LaunchedEffect(photoPool, slideIntervalSeconds) {
    if (photoPool.size <= 1) return@LaunchedEffect
    val stepMs = slideIntervalSeconds.coerceIn(10, 120) * 1000L
    while (isActive) {
      delay(stepMs)
      currentIndex = (currentIndex + 1) % photoPool.size
    }
  }

  var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(showClockWeather) {
    if (!showClockWeather) return@LaunchedEffect
    while (isActive) {
      nowMillis = System.currentTimeMillis()
      val msToNextMinute = 60_000L - (nowMillis % 60_000L)
      delay(msToNextMinute.coerceAtLeast(1_000L))
    }
  }

  val infiniteTransition = rememberInfiniteTransition(label = "screensaver_ken_burns")
  val kenBurnsScale by
    infiniteTransition.animateFloat(
      initialValue = 1.0f,
      targetValue = 1.065f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 22_000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ss_kb_scale",
    )
  val kenBurnsDriftX by
    infiniteTransition.animateFloat(
      initialValue = -14f,
      targetValue = 14f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = 28_000, easing = LinearEasing),
          repeatMode = RepeatMode.Reverse,
        ),
      label = "ss_kb_dx",
    )

  val fallbackBrush = remember {
    Brush.linearGradient(
      listOf(Color(0xFF090D16), Color(0xFF10192B), Color(0xFF17223B))
    )
  }

  val displayedFallbackBitmap = instantBitmap

  Box(
    modifier =
      modifier
        .fillMaxSize()
        .background(Color.Black)
        .clickable(
          interactionSource = remember { MutableInteractionSource() },
          indication = null,
          onClick = safeDismiss,
        )
        .testTag("screensaver_overlay"),
  ) {
    // Frame-0 backdrop guarantees zero black/empty flash while full-resolution slide loads
    if (displayedFallbackBitmap != null) {
      Image(
        bitmap = displayedFallbackBitmap,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier =
          Modifier.fillMaxSize()
            .graphicsLayer {
              scaleX = kenBurnsScale
              scaleY = kenBurnsScale
              translationX = kenBurnsDriftX
            },
      )
    } else {
      Box(modifier = Modifier.fillMaxSize().background(fallbackBrush))
    }

    Crossfade(
      targetState = activeUrl?.takeIf { loadedBitmaps.containsKey(it) },
      animationSpec = tween(durationMillis = 1_200),
      label = "screensaver_photo_fade",
    ) { url ->
      val bmp = url?.let { loadedBitmaps[it] }
      if (bmp != null) {
        Image(
          bitmap = bmp,
          contentDescription = "Фото скринсейвера",
          contentScale = ContentScale.Crop,
          modifier =
            Modifier.fillMaxSize()
              .graphicsLayer {
                scaleX = kenBurnsScale
                scaleY = kenBurnsScale
                translationX = kenBurnsDriftX
              },
        )
      }
    }

    // Gentle vignette at bottom-right so clock/weather pill reads cleanly on bright photos
    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              0.0f to Color.Black.copy(alpha = 0.08f),
              0.60f to Color.Transparent,
              1.0f to Color.Black.copy(alpha = 0.42f),
            )
          )
    )

    if (showClockWeather) {
      ScreensaverClockWeatherWidget(
        nowMillis = nowMillis,
        weather = weather,
        modifier =
          Modifier.align(Alignment.BottomEnd)
            .padding(end = 36.dp, bottom = 32.dp)
            .testTag("screensaver_clock_weather_widget"),
      )
    }
  }
}

@Composable
private fun ScreensaverClockWeatherWidget(
  nowMillis: Long,
  weather: WeatherInfo,
  modifier: Modifier = Modifier,
) {
  val ruLocale = remember { Locale.forLanguageTag("ru-RU") }
  val timeFormatter = remember { SimpleDateFormat("HH:mm", ruLocale) }
  val dateFormatter = remember { SimpleDateFormat("EEEE, d MMMM", ruLocale) }
  val currentDate = remember(nowMillis) { Date(nowMillis) }
  val timeText = remember(currentDate) { timeFormatter.format(currentDate) }
  val dateText =
    remember(currentDate) {
      dateFormatter.format(currentDate).replaceFirstChar { it.uppercase(ruLocale) }
    }
  val (weatherIcon, weatherTint) =
    remember(weather.conditionText) { resolveScreensaverWeatherIcon(weather.conditionText) }
  val tempText =
    if (weather.temperatureCelsius > 0) "+${weather.temperatureCelsius}°"
    else "${weather.temperatureCelsius}°"

  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(22.dp),
    color = Color(0x9E0B101B),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      Column(horizontalAlignment = Alignment.End) {
        Text(
          text = timeText,
          color = Color.White,
          fontSize = 52.sp,
          lineHeight = 54.sp,
          fontWeight = FontWeight.ExtraLight,
          letterSpacing = (-1.5).sp,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
          text = dateText,
          color = Color.White.copy(alpha = 0.78f),
          style = MaterialTheme.typography.bodyMedium,
          fontWeight = FontWeight.Medium,
        )
      }

      Box(
        modifier =
          Modifier.width(1.dp)
            .height(52.dp)
            .background(Color.White.copy(alpha = 0.16f))
      )

      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = weatherIcon,
            contentDescription = weather.conditionText,
            tint = weatherTint,
            modifier = Modifier.size(30.dp),
          )
          Text(
            text = tempText,
            color = Color.White,
            fontSize = 32.sp,
            fontWeight = FontWeight.Light,
          )
        }
        Text(
          text = weather.conditionText,
          color = Color.White.copy(alpha = 0.74f),
          style = MaterialTheme.typography.labelMedium,
          fontWeight = FontWeight.Normal,
          maxLines = 1,
        )
      }
    }
  }
}

private fun resolveScreensaverWeatherIcon(condition: String): Pair<ImageVector, Color> {
  val c = condition.lowercase()
  return when {
    c.contains("ясно") || c.contains("солн") -> Icons.Rounded.WbSunny to Color(0xFFFBBF24)
    c.contains("снег") || c.contains("метель") || c.contains("мороз") ->
      Icons.Rounded.AcUnit to Color(0xFF67E8F9)
    c.contains("гроза") -> Icons.Rounded.Thunderstorm to Color(0xFFF59E0B)
    c.contains("дожд") || c.contains("ливень") || c.contains("морос") ->
      Icons.Rounded.WaterDrop to Color(0xFF38BDF8)
    c.contains("малооблачно") || c.contains("перемен") ->
      Icons.Rounded.WbCloudy to Color(0xFFFDE047)
    else -> Icons.Rounded.Cloud to Color(0xFFCBD5E1)
  }
}
