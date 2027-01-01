package com.example.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.model.AppItem
import com.example.model.CameraEntry
import com.example.model.HdmiInputItem
import com.example.model.InputIconType
import com.example.model.PreviewArtKind
import com.example.model.PreviewItem
import com.example.model.PreviewSourceOption
import com.example.model.QuickActionKind
import com.example.model.StreamKind
import com.example.model.StreamResolution
import com.example.model.WeatherDayPoint
import com.example.model.WeatherHourPoint
import com.example.model.WeatherInfo
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.CacheControl
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory

class TvAppRepository(private val context: Context) {

  private val httpClient: OkHttpClient by lazy {
    SharedHttpClient.base.newBuilder()
      .connectTimeout(3, TimeUnit.SECONDS)
      .readTimeout(4, TimeUnit.SECONDS)
      .writeTimeout(4, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  private data class CachedPool(
    val sources: List<PreviewSourceOption>,
    val items: List<PreviewItem>,
    val timestampMs: Long,
  )

  private val previewPoolCache = ConcurrentHashMap<String, CachedPool>()
  private val diskCache by lazy { CarouselDiskCache(context.applicationContext) }
  private val titleTrailerCache = ConcurrentHashMap<String, String>()
  private val normalizedTitleVideoCache = ConcurrentHashMap<String, String>()
  private val lastDisplayedOrderSignature = ConcurrentHashMap<String, String>()
  private val ruToEnTitleCache = ConcurrentHashMap<String, String>()
  private val itunesSearchSemaphore = Semaphore(4)
  private val wikiSearchSemaphore = Semaphore(4)
  private val cacheTtlMs = 180_000L
  private val emptyFallbackCacheTtlMs = 8_000L

  fun clearPreviewCache() {
    previewPoolCache.clear()
    normalizedTitleVideoCache.clear()
    lastDisplayedOrderSignature.clear()
    diskCache.clearAll()
  }

  private fun seedTrailerCacheFromItems(items: List<PreviewItem>) {
    for (item in items) {
      val video = item.videoUrl?.takeIf { it.isNotBlank() } ?: continue
      val norm = normalizeTitleForMatch(item.title)
      if (norm.length >= 2) {
        normalizedTitleVideoCache.putIfAbsent(norm, video)
      }
      val yearHint = YEAR_HINT_REGEX.find("${item.title} ${item.subtitle}")?.value.orEmpty()
      val key = "${item.title.lowercase(Locale.ROOT).trim()}|$yearHint"
      titleTrailerCache.putIfAbsent(key, video)
    }
  }

  private fun applyCachedTrailers(items: List<PreviewItem>): List<PreviewItem> =
    items.map { item ->
      if (!item.videoUrl.isNullOrBlank()) {
        item
      } else {
        val norm = normalizeTitleForMatch(item.title)
        val yearHint = YEAR_HINT_REGEX.find("${item.title} ${item.subtitle}")?.value.orEmpty()
        val exactKey = "${item.title.lowercase(Locale.ROOT).trim()}|$yearHint"
        val cachedVideo =
          titleTrailerCache[exactKey]?.takeIf { it.isNotBlank() }
            ?: normalizedTitleVideoCache[norm]?.takeIf { it.isNotBlank() }
        if (!cachedVideo.isNullOrBlank()) {
          item.copy(videoUrl = cachedVideo, badge = item.badge ?: "TRAILER")
        } else {
          item
        }
      }
    }

  private fun selectDisplayItems(
    pool: List<PreviewItem>,
    appId: String,
    appPresetKey: String?,
    targetCount: Int,
    randomVideos: Boolean,
  ): List<PreviewItem> {
    val distinctPool = pool.distinctBy { it.id }
    if (distinctPool.isEmpty()) return emptyList()
    if (!randomVideos) {
      return distinctPool.take(targetCount)
    }

    val pinnedTip =
      if (appPresetKey == "lazymedia") {
        distinctPool.firstOrNull {
          it.intentUri?.startsWith("vitur://request_tv_access") == true ||
            it.intentUri?.startsWith("vitur://home_settings") == true
        }
      } else {
        null
      }

    val rest = if (pinnedTip != null) distinctPool.filter { it.id != pinnedTip.id } else distinctPool
    val needed = if (pinnedTip != null) (targetCount - 1).coerceAtLeast(1) else targetCount
    var candidate = rest.shuffled().take(needed)
    val prevSig = lastDisplayedOrderSignature[appId]
    if (rest.size > 1 && candidate.take(3).joinToString("|") { it.id } == prevSig) {
      candidate = rest.shuffled().take(needed)
    }
    lastDisplayedOrderSignature[appId] = candidate.take(3).joinToString("|") { it.id }

    return if (pinnedTip != null) {
      (listOf(pinnedTip) + candidate).distinctBy { it.id }
    } else {
      candidate.distinctBy { it.id }
    }
  }

  private fun isSmartTubeApp(app: AppItem): Boolean =
    app.presetKey == "smarttube" ||
      app.packageName?.contains("smarttube", ignoreCase = true) == true ||
      app.title.contains("smarttube", ignoreCase = true)

  private fun isHistoryOrWatchNextSource(
    sourceId: String,
    sources: List<PreviewSourceOption>,
  ): Boolean {
    if (sourceId == PreviewSourceOption.ID_WATCH_NEXT || sourceId == PreviewSourceOption.ID_HISTORY) {
      return true
    }
    val label = sources.firstOrNull { it.id == sourceId }?.label ?: return false
    return label.contains("истор", ignoreCase = true) ||
      label.contains("history", ignoreCase = true) ||
      label.contains("продолж", ignoreCase = true) ||
      label.contains("watch next", ignoreCase = true)
  }

  fun purgeExpiredCarouselCache(nowMs: Long = System.currentTimeMillis()): Int =
    diskCache.purgeExpired(nowMs)

  private data class KnownAppMetadata(
    val titleOverride: String?,
    val presetKey: String,
    val candidatePackages: List<String>,
    val category: String,
  )

  private val knownAppMetadata =
    listOf(
      KnownAppMetadata(
        titleOverride = "SmartTube",
        presetKey = "smarttube",
        candidatePackages =
          listOf(
            "org.smarttube.stable",
            "org.smarttube.beta",
            "app.smarttube.fdroid",
            "com.teamsmart.videomanager.tv",
            "com.liskovsoft.smarttubetv.beta",
            "com.liskovsoft.smarttubetv",
            "com.liskovsoft.smartyoutubetv2",
          ),
        category = "Видео и каналы",
      ),
      KnownAppMetadata(
        titleOverride = null,
        presetKey = "smarttube",
        candidatePackages =
          listOf("com.google.android.youtube.tv", "com.google.android.youtube"),
        category = "YouTube",
      ),
      KnownAppMetadata(
        titleOverride = "LAMPA",
        presetKey = "lampa",
        candidatePackages = listOf("top.rootu.lampa", "io.lampa.app", "com.lampa.tv"),
        category = "Фильмы и сериалы",
      ),
      KnownAppMetadata(
        titleOverride = null,
        presetKey = "lazymedia",
        candidatePackages =
          listOf(
            "com.lazycatsoftware.lmd",
            "com.lazycatsoftware.lmd.pro",
            "com.lazycatsoftware.lazymedia",
            "com.lmd.tv",
          ),
        category = "Фильмы, сериалы и торренты",
      ),
      KnownAppMetadata(
        titleOverride = null,
        presetKey = "kinopoisk",
        candidatePackages =
          listOf(
            "ru.kinopoisk.tv",
            "ru.kinopoisk",
            "ru.yandex.kinopoisk",
            "com.yandex.tv.kinopoisk",
          ),
        category = "Онлайн-кинотеатр",
      ),
      KnownAppMetadata(
        titleOverride = null,
        presetKey = "hdrezka",
        candidatePackages =
          listOf(
            "com.hdrezka.app",
            "com.hdrezka",
            "org.hdrezka.app",
            "com.rezka.tv",
            "ru.hdrezka.tv",
            "tv.hdrezka.app",
            "com.falcone.hdrezka",
          ),
        category = "Фильмы и сериалы",
      ),
      KnownAppMetadata(
        titleOverride = null,
        presetKey = "tv_bro",
        candidatePackages = listOf("com.phlox.tvwebbrowser"),
        category = "Браузер для ТВ",
      ),
      KnownAppMetadata(
        titleOverride = null,
        presetKey = "live_tv",
        candidatePackages =
          listOf("com.google.android.tv", "com.android.tv", "com.xiaomi.mitv.tvplayer"),
        category = "Прямой эфир",
      ),
    )

  suspend fun loadAllApps(): List<AppItem> =
    withContext(Dispatchers.IO) {
      val pm = context.packageManager
      val ownPackage = context.packageName

      val installedByPkg = LinkedHashMap<String, ResolveInfo>()

      val leanbackIntent =
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
      queryActivitiesCompat(pm, leanbackIntent).forEach { info ->
        val pkg = info.activityInfo?.packageName ?: return@forEach
        if (pkg != ownPackage) installedByPkg[pkg] = info
      }

      val launcherIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
      queryActivitiesCompat(pm, launcherIntent).forEach { info ->
        val pkg = info.activityInfo?.packageName ?: return@forEach
        if (pkg != ownPackage && !installedByPkg.containsKey(pkg)) {
          installedByPkg[pkg] = info
        }
      }

      val result = mutableListOf<AppItem>()

      result.add(
        AppItem(
          id = LauncherDefaults.CAMERA_APP_ID,
          title = "Camera",
          packageName = null,
          isCamera = true,
          isInstalled = true,
          isSystemApp = true,
          presetKey = "camera",
          categoryLabel = "Видеонаблюдение • Прямой эфир",
        )
      )

      installedByPkg.entries
        .mapNotNull { (pkg, info) ->
          val realLabel = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
          if (isHiddenSystemUtility(pkg, realLabel)) return@mapNotNull null
          val known = knownAppMetadata.firstOrNull { it.candidatePackages.contains(pkg) }
          if (known == null && !hasValidAppIcon(pm, pkg, info)) return@mapNotNull null
          val isSystem =
            ((info.activityInfo?.applicationInfo?.flags ?: 0) and ApplicationInfo.FLAG_SYSTEM) != 0
          AppItem(
            id = pkg,
            title = known?.titleOverride ?: realLabel,
            packageName = pkg,
            isCamera = false,
            isInstalled = true,
            isSystemApp = isSystem,
            presetKey = known?.presetKey ?: guessPresetForApp(pkg, realLabel),
            categoryLabel = known?.category ?: "Приложение Android TV",
          )
        }
        .sortedBy { it.title.lowercase() }
        .let { result.addAll(it) }

      result
    }

  internal fun isHiddenSystemUtility(pkg: String, label: String): Boolean {
    val p = pkg.lowercase(Locale.ROOT)
    val l = label.lowercase(Locale.ROOT)
    val cleanLabel = l.replace(" ", "").replace("_", "").replace("-", "")
    return cleanLabel.contains("systemupdater") ||
      p.contains("systemupdater") ||
      p == "com.android.updater" ||
      p.contains("mitv.upgrade") ||
      p.contains("tv.updater") ||
      p == "com.mediatek.calman" ||
      p.startsWith("com.mediatek.calman.") ||
      cleanLabel.contains("calman") ||
      cleanLabel.contains("disclaimer") ||
      p.contains("disclaimer") ||
      cleanLabel.contains("tvservices") ||
      l.contains("tv services") ||
      p.contains("tvservices") ||
      p == "com.android.tv.services" ||
      p.contains(".tv.services") ||
      cleanLabel.contains("webview") ||
      p.contains("webview") ||
      p == "com.android.htmlviewer"
  }

  private fun hasValidAppIcon(
    pm: PackageManager,
    pkg: String,
    info: ResolveInfo,
  ): Boolean {
    val hasBanner = runCatching { pm.getApplicationBanner(pkg) }.getOrNull() != null
    if (hasBanner) return true

    val activityIconRes = info.activityInfo?.icon ?: 0
    val appIconRes = info.activityInfo?.applicationInfo?.icon ?: 0
    val appLogoRes = info.activityInfo?.applicationInfo?.logo ?: 0
    val activityBannerRes = info.activityInfo?.banner ?: 0
    val appBannerRes = info.activityInfo?.applicationInfo?.banner ?: 0
    if (activityIconRes == 0 && appIconRes == 0 && appLogoRes == 0 && activityBannerRes == 0 && appBannerRes == 0) {
      return false
    }

    val defaultState = runCatching { pm.defaultActivityIcon.constantState }.getOrNull()
    val appDrawableState =
      runCatching {
        info.loadIcon(pm)?.constantState ?: pm.getApplicationIcon(pkg).constantState
      }.getOrNull()
    if (appDrawableState == null) return false
    if (defaultState != null && appDrawableState == defaultState) return false

    return true
  }

  private fun guessPresetForApp(pkg: String, title: String): String? {
    val p = pkg.lowercase()
    val t = title.lowercase()
    return when {
      p.contains("smarttube") ||
        p.contains("teamsmart") ||
        p.contains("liskovsoft") ||
        p.contains("youtube") ||
        t.contains("smarttube") ||
        t.contains("youtube") -> "smarttube"
      p.contains("kinopoisk") ||
        p.contains("kino") ||
        t.contains("кинопоиск") ||
        t.contains("kinopoisk") -> "kinopoisk"
      p.contains("lampa") || t.contains("lampa") -> "lampa"
      p.contains("hdrezka") ||
        p.contains("rezka") ||
        t.contains("hdrezka") ||
        t.contains("rezka") ||
        t.contains("резка") -> "hdrezka"
      p.contains("lazycat") ||
        p.contains("lazymedia") ||
        p.endsWith(".lmd") ||
        p.contains(".lmd.") ||
        t.contains("lazymedia") -> "lazymedia"
      p.contains("tvwebbrowser") || p == "com.phlox.tvwebbrowser" -> "tv_bro"
      p.contains("tvplayer") || t == "live tv" -> "live_tv"
      else -> null
    }
  }

  @Suppress("DEPRECATION")
  private fun queryActivitiesCompat(pm: PackageManager, intent: Intent): List<ResolveInfo> =
    runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
          pm.queryIntentActivities(intent, 0)
        }
      }
      .getOrDefault(emptyList())

  fun launchApp(app: AppItem): Boolean {
    val pkg = app.packageName ?: return false
    val pm = context.packageManager
    val intent =
      pm.getLeanbackLaunchIntentForPackage(pkg)
        ?: pm.getLaunchIntentForPackage(pkg)
        ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun openAppSystemInfo(app: AppItem): Boolean {
    val pkg = app.packageName ?: return false
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$pkg"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  @Suppress("DEPRECATION")
  fun uninstallApp(app: AppItem): Boolean {
    val pkg = app.packageName ?: return false
    if (app.isSystemApp) return false
    val intent =
      Intent(Intent.ACTION_DELETE, Uri.parse("package:$pkg"))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  private fun tryStartActivity(intent: Intent): Boolean =
    runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)

  private fun parseAndroidIntentUri(uriStr: String): Intent? =
    runCatching {
        Intent.parseUri(uriStr, Intent.URI_INTENT_SCHEME).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
      }
      .getOrNull()

  fun launchSmartTubeVideo(preview: PreviewItem, app: AppItem?): Boolean {
    val pkg = preview.targetPackage ?: app?.packageName
    val uriStr = preview.intentUri?.trim()
    val ytId =
      preview.youtubeVideoId?.takeIf { it.isNotBlank() }
        ?: extractYouTubeVideoId(uriStr)
        ?: extractYouTubeVideoId(preview.imageUrl)

    if (!uriStr.isNullOrBlank() &&
      (uriStr.startsWith("intent:", true) || uriStr.startsWith("intent://", true))
    ) {
      parseAndroidIntentUri(uriStr)?.let { parsedIntent ->
        if (!pkg.isNullOrBlank() && parsedIntent.`package`.isNullOrBlank() && parsedIntent.component == null) {
          parsedIntent.setPackage(pkg)
        }
        if (tryStartActivity(parsedIntent)) return true
      }
    }

    val watchUrl =
      uriStr?.takeIf { it.startsWith("http", true) }
        ?: ytId?.let { "https://www.youtube.com/watch?v=$it" }

    val candidates = mutableListOf<Intent>()
    if (!pkg.isNullOrBlank()) {
      if (!watchUrl.isNullOrBlank()) {
        candidates +=
          Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        candidates +=
          Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))
            .setClassName(pkg, "com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      }
      if (!ytId.isNullOrBlank()) {
        candidates +=
          Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube://$ytId"))
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        candidates +=
          Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube:$ytId"))
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        candidates +=
          Intent(Intent.ACTION_VIEW, Uri.parse("vnd.youtube://$ytId"))
            .setClassName(pkg, "com.liskovsoft.smartyoutubetv2.tv.ui.main.SplashActivity")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      }
      if (!uriStr.isNullOrBlank() && !uriStr.startsWith("vitur://", true) && uriStr != watchUrl) {
        candidates +=
          Intent(Intent.ACTION_VIEW, Uri.parse(uriStr))
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      }
      val cleanTitle = preview.title.trim()
      if (cleanTitle.isNotBlank() && !cleanTitle.startsWith("Открыть ", true)) {
        candidates +=
          Intent(Intent.ACTION_SEARCH)
            .putExtra(android.app.SearchManager.QUERY, cleanTitle)
            .putExtra("query", cleanTitle)
            .setPackage(pkg)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      }
    } else if (!watchUrl.isNullOrBlank()) {
      candidates +=
        Intent(Intent.ACTION_VIEW, Uri.parse(watchUrl))
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
    }

    for (candidate in candidates) {
      if (tryStartActivity(candidate)) return true
    }
    return app?.let { launchApp(it) } ?: false
  }

  fun openPreviewInTargetApp(preview: PreviewItem, app: AppItem?): Boolean {
    val pkg = preview.targetPackage ?: app?.packageName
    val uriStr = preview.intentUri?.trim()

    if (!uriStr.isNullOrBlank() && !uriStr.startsWith("vitur://", true)) {
      if (uriStr.startsWith("intent:", true) || uriStr.startsWith("intent://", true)) {
        parseAndroidIntentUri(uriStr)?.let { parsedIntent ->
          if (!pkg.isNullOrBlank() && parsedIntent.`package`.isNullOrBlank() && parsedIntent.component == null) {
            parsedIntent.setPackage(pkg)
          }
          if (tryStartActivity(parsedIntent)) return true
        }
      } else {
        val parsed = Uri.parse(uriStr)
        val viewIntent =
          Intent(Intent.ACTION_VIEW, parsed)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        if (!pkg.isNullOrBlank()) {
          viewIntent.setPackage(pkg)
        }
        if (tryStartActivity(viewIntent)) return true
      }
    }

    val searchQuery =
      if (!uriStr.isNullOrBlank() && uriStr.startsWith("vitur://search_in_app", true)) {
        Uri.parse(uriStr).getQueryParameter("q")?.takeIf { it.isNotBlank() }
      } else {
        null
      } ?: preview.title
        .replace(Regex("""\s*\([^)]*\)\s*$"""), "")
        .trim()
        .ifBlank { preview.title.trim() }

    if (!pkg.isNullOrBlank() && searchQuery.isNotBlank()) {
      val searchIntent =
        Intent(Intent.ACTION_SEARCH)
          .putExtra(android.app.SearchManager.QUERY, searchQuery)
          .putExtra("query", searchQuery)
          .setPackage(pkg)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      if (searchIntent.resolveActivity(context.packageManager) != null && tryStartActivity(searchIntent)) {
        return true
      }

      val mediaSearchIntent =
        Intent(android.provider.MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH)
          .putExtra(android.app.SearchManager.QUERY, searchQuery)
          .putExtra("query", searchQuery)
          .setPackage(pkg)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      if (mediaSearchIntent.resolveActivity(context.packageManager) != null && tryStartActivity(mediaSearchIntent)) {
        return true
      }

      val sendIntent =
        Intent(Intent.ACTION_SEND)
          .setType("text/plain")
          .putExtra(Intent.EXTRA_TEXT, searchQuery)
          .putExtra(android.app.SearchManager.QUERY, searchQuery)
          .setPackage(pkg)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      if (sendIntent.resolveActivity(context.packageManager) != null && tryStartActivity(sendIntent)) {
        return true
      }

      val pm = context.packageManager
      val launchIntent =
        (pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg))?.apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
          putExtra(android.app.SearchManager.QUERY, searchQuery)
          putExtra("query", searchQuery)
        }
      if (launchIntent != null && tryStartActivity(launchIntent)) {
        return true
      }
    }

    return app?.let { launchApp(it) } ?: false
  }

  fun launchPreviewIntent(preview: PreviewItem): Boolean {
    val uriStr = preview.intentUri ?: return false
    if (uriStr.startsWith("vitur://search_in_app", ignoreCase = true)) {
      val pkg = preview.targetPackage ?: return false
      val query = Uri.parse(uriStr).getQueryParameter("q")?.takeIf { it.isNotBlank() } ?: return false
      val searchIntent =
        Intent(Intent.ACTION_SEARCH)
          .putExtra(android.app.SearchManager.QUERY, query)
          .putExtra("query", query)
          .setPackage(pkg)
          .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
      if (tryStartActivity(searchIntent)) {
        return true
      }
      return false
    }
    if (uriStr.startsWith("vitur://", ignoreCase = true)) return false
    if (uriStr.startsWith("intent:", true) || uriStr.startsWith("intent://", true)) {
      parseAndroidIntentUri(uriStr)?.let { parsedIntent ->
        if (!preview.targetPackage.isNullOrBlank() &&
          parsedIntent.`package`.isNullOrBlank() &&
          parsedIntent.component == null
        ) {
          parsedIntent.setPackage(preview.targetPackage)
        }
        if (tryStartActivity(parsedIntent)) return true
      }
      return false
    }
    val parsed = Uri.parse(uriStr)
    val intent = Intent(Intent.ACTION_VIEW, parsed).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (!preview.targetPackage.isNullOrBlank()) {
      intent.setPackage(preview.targetPackage)
      if (tryStartActivity(intent)) return true
      intent.setPackage(null)
    }
    return tryStartActivity(intent)
  }

  fun hasTvListingsPermission(): Boolean {
    val permStd =
      androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        "android.permission.READ_TV_LISTINGS",
      ) == PackageManager.PERMISSION_GRANTED
    val permProvider =
      androidx.core.content.ContextCompat.checkSelfPermission(
        context,
        "com.android.providers.tv.permission.READ_TV_LISTINGS",
      ) == PackageManager.PERMISSION_GRANTED
    return permStd || permProvider
  }

  fun isDefaultHomeLauncher(): Boolean =
    runCatching {
      val homeIntent =
        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
      val resolved =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          context.packageManager.resolveActivity(
            homeIntent,
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()),
          )
        } else {
          @Suppress("DEPRECATION")
          context.packageManager.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
      resolved?.activityInfo?.packageName == context.packageName
    }.getOrDefault(false)

  fun openHomeLauncherSettings(): Boolean {
    val intents =
      listOf(
        Intent(Settings.ACTION_HOME_SETTINGS),
        Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS),
        Intent(Settings.ACTION_SETTINGS),
      )
    for (intent in intents) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (runCatching { context.startActivity(intent); true }.getOrDefault(false)) {
        return true
      }
    }
    return false
  }

  fun loadHdmiInputs(): List<HdmiInputItem> {
    val detected = mutableListOf<TvInputInfo>()
    val manager =
      runCatching { context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager }
        .getOrNull()

    runCatching {
      manager?.tvInputList?.forEach { input ->
        val inputType = runCatching { input.type }.getOrDefault(-1)
        val isPassthrough = runCatching { input.isPassthroughInput }.getOrDefault(false)
        val idLooksLikeDigitalInput =
          input.id.contains("hdmi", ignoreCase = true) ||
            input.id.contains("hw", ignoreCase = true)

        val isExcludedAnalogOrTuner =
          inputType == TvInputInfo.TYPE_TUNER ||
            inputType == TvInputInfo.TYPE_COMPOSITE ||
            inputType == TvInputInfo.TYPE_SVIDEO ||
            inputType == TvInputInfo.TYPE_SCART

        val isDigitalExternalInput =
          !isExcludedAnalogOrTuner &&
            (inputType == TvInputInfo.TYPE_HDMI ||
              inputType == TvInputInfo.TYPE_DISPLAY_PORT ||
              inputType == TvInputInfo.TYPE_COMPONENT ||
              inputType == TvInputInfo.TYPE_DVI ||
              inputType == TvInputInfo.TYPE_VGA ||
              isPassthrough ||
              idLooksLikeDigitalInput)

        if (isDigitalExternalInput) {
          detected.add(input)
        }
      }
    }

    if (detected.isNotEmpty()) {
      val mapped =
        detected
          .mapIndexedNotNull { index, info ->
            val inputType = runCatching { info.type }.getOrDefault(-1)
            val customLabel =
              if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                runCatching { info.loadCustomLabel(context)?.toString()?.trim() }
                  .getOrNull()
                  ?.takeIf { it.isNotBlank() }
              } else {
                null
              }
            val baseLabel =
              runCatching { info.loadLabel(context)?.toString()?.trim() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: "HDMI ${index + 1}"

            val displayTitle = customLabel ?: baseLabel
            if (isAvOrAnalogLabel(displayTitle) || isAvOrAnalogLabel(baseLabel) || isAvOrAnalogLabel(info.id)) {
              return@mapIndexedNotNull null
            }

            val isConsole =
              displayTitle.contains("PlayStation", ignoreCase = true) ||
                displayTitle.contains("PS", ignoreCase = true) ||
                displayTitle.contains("Xbox", ignoreCase = true) ||
                displayTitle.contains("Nintendo", ignoreCase = true) ||
                displayTitle.contains("Switch", ignoreCase = true)

            val state =
              runCatching { manager?.getInputState(info.id) }
                .getOrDefault(TvInputManager.INPUT_STATE_DISCONNECTED)

            val (subtitle, connected) =
              when (state) {
                TvInputManager.INPUT_STATE_CONNECTED -> {
                  val extra =
                    if (customLabel != null && customLabel != baseLabel) baseLabel else "Подключён"
                  extra to true
                }
                TvInputManager.INPUT_STATE_CONNECTED_STANDBY -> "Ожидание сигнала" to false
                else -> "Нет сигнала" to false
              }

            val isHdmiPriority =
              inputType == TvInputInfo.TYPE_HDMI ||
                displayTitle.contains("hdmi", ignoreCase = true) ||
                baseLabel.contains("hdmi", ignoreCase = true) ||
                info.id.contains("hdmi", ignoreCase = true) ||
                isConsole

            val item =
              HdmiInputItem(
                id = "tv_input_${info.id}",
                title = displayTitle,
                subtitle = subtitle,
                tvInputId = info.id,
                actionKind = QuickActionKind.TV_INPUT,
                isConnected = connected,
                iconType = if (isConsole) InputIconType.CONSOLE else InputIconType.HDMI,
              )
            Triple(item, isHdmiPriority, baseLabel)
          }

      val prioritized = sortAndFilterHdmiInputs(mapped)
      if (prioritized.isNotEmpty()) {
        return prioritized.take(3)
      }
    }

    val isLiveTvDevice =
      runCatching {
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_LIVE_TV) ||
          queryTvInputServicesCount() > 0
      }.getOrDefault(false)

    return if (isLiveTvDevice) {
      listOf(
        HdmiInputItem(
          id = "tv_sources",
          title = "Источники ТВ",
          subtitle = "Выбор HDMI / ТВ",
          tvInputId = null,
          actionKind = QuickActionKind.TV_INPUT,
          iconType = InputIconType.HDMI,
        ),
        HdmiInputItem(
          id = "quick_system",
          title = "Система ТВ",
          subtitle = "Настройки Android",
          actionKind = QuickActionKind.OPEN_SYSTEM_SETTINGS,
          iconType = InputIconType.SYSTEM_SETTINGS,
        ),
      )
    } else {
      listOf(
        HdmiInputItem(
          id = "quick_camera",
          title = "Камера",
          subtitle = "Прямой эфир",
          actionKind = QuickActionKind.OPEN_CAMERA,
          isConnected = true,
          iconType = InputIconType.CAMERA,
        ),
        HdmiInputItem(
          id = "quick_system",
          title = "Система ТВ",
          subtitle = "Настройки Android",
          actionKind = QuickActionKind.OPEN_SYSTEM_SETTINGS,
          iconType = InputIconType.SYSTEM_SETTINGS,
        ),
      )
    }
  }

  internal fun isAvOrAnalogLabel(label: String): Boolean {
    val clean = label.trim()
    return clean.equals("AV", ignoreCase = true) ||
      clean.startsWith("AV ", ignoreCase = true) ||
      clean.startsWith("AV-", ignoreCase = true) ||
      clean.endsWith("/AV", ignoreCase = true) ||
      clean.contains("composite", ignoreCase = true) ||
      clean.contains("композит", ignoreCase = true) ||
      clean.contains("scart", ignoreCase = true) ||
      clean.contains("svideo", ignoreCase = true) ||
      clean.contains("s-video", ignoreCase = true)
  }

  internal fun sortAndFilterHdmiInputs(
    candidates: List<Triple<HdmiInputItem, Boolean, String>>
  ): List<HdmiInputItem> {
    val portNumberRegex = Regex("""(\d+)""")
    return candidates
      .filter { (item, _, baseLabel) -> !isAvOrAnalogLabel(item.title) && !isAvOrAnalogLabel(baseLabel) }
      .sortedWith(
        compareBy<Triple<HdmiInputItem, Boolean, String>>(
          { !it.second },
          {
            val portStr =
              portNumberRegex.find(it.third)?.groupValues?.getOrNull(1)
                ?: portNumberRegex.find(it.first.title)?.groupValues?.getOrNull(1)
            portStr?.toIntOrNull() ?: Int.MAX_VALUE
          },
          { it.third.lowercase() },
          { it.first.title.lowercase() },
        )
      )
      .map { it.first }
  }

  @Suppress("DEPRECATION")
  private fun queryTvInputServicesCount(): Int =
    runCatching {
        val intent = Intent("android.media.tv.TvInputService")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          context.packageManager
            .queryIntentServices(intent, PackageManager.ResolveInfoFlags.of(0L))
            .size
        } else {
          context.packageManager.queryIntentServices(intent, 0).size
        }
      }
      .getOrDefault(0)

  fun launchQuickAction(item: HdmiInputItem): Boolean {
    return when (item.actionKind) {
      QuickActionKind.OPEN_WIFI_SETTINGS -> {
        runCatching {
          context.startActivity(
            Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
          true
        }.getOrElse {
          runCatching {
            context.startActivity(
              Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
            true
          }.getOrDefault(false)
        }
      }
      QuickActionKind.OPEN_SYSTEM_SETTINGS -> {
        runCatching {
          context.startActivity(
            Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
          )
          true
        }.getOrDefault(false)
      }
      QuickActionKind.OPEN_CAMERA -> true
      QuickActionKind.TV_INPUT -> launchTvInput(item.tvInputId)
    }
  }

  fun openSystemSettings(): Boolean {
    return runCatching {
      context.startActivity(
        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
      true
    }.getOrDefault(false)
  }

  fun openWifiSettings(): Boolean {
    return runCatching {
      context.startActivity(
        Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
      true
    }.getOrElse { openSystemSettings() }
  }

  fun openBluetoothSettings(): Boolean {
    return runCatching {
      context.startActivity(
        Intent(Settings.ACTION_BLUETOOTH_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      )
      true
    }.getOrElse { openSystemSettings() }
  }

  private fun launchTvInput(tvId: String?): Boolean {
    val pm = context.packageManager

    if (!tvId.isNullOrBlank()) {
      val passthroughUri = TvContract.buildChannelUriForPassthroughInput(tvId)
      val viewIntent =
        Intent(Intent.ACTION_VIEW, passthroughUri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      if (viewIntent.resolveActivity(pm) != null) {
        if (runCatching { context.startActivity(viewIntent); true }.getOrDefault(false)) {
          return true
        }
      }

      val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager
      val info = runCatching { manager?.getTvInputInfo(tvId) }.getOrNull()
      val setupIntent =
        runCatching { info?.createSetupIntent()?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
          .getOrNull()
      if (setupIntent != null &&
        runCatching { context.startActivity(setupIntent); true }.getOrDefault(false)
      ) {
        return true
      }
    }

    val channelsIntent =
      Intent(Intent.ACTION_VIEW, TvContract.Channels.CONTENT_URI)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (channelsIntent.resolveActivity(pm) != null &&
      runCatching { context.startActivity(channelsIntent); true }.getOrDefault(false)
    ) {
      return true
    }

    val tvPlayerPackages =
      listOf(
        "com.google.android.tv",
        "com.android.tv",
        "com.xiaomi.mitv.tvplayer",
        "com.mitv.tvhome",
      )
    for (pkg in tvPlayerPackages) {
      val launch = pm.getLeanbackLaunchIntentForPackage(pkg) ?: pm.getLaunchIntentForPackage(pkg)
      if (launch != null) {
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (runCatching { context.startActivity(launch); true }.getOrDefault(false)) {
          return true
        }
      }
    }
    return false
  }

  @Suppress("DEPRECATION")
  private fun hasTvProvider(): Boolean =
    runCatching {
        val pm = context.packageManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          pm.resolveContentProvider(
            TvContract.AUTHORITY,
            PackageManager.ComponentInfoFlags.of(0L),
          ) != null
        } else {
          pm.resolveContentProvider(TvContract.AUTHORITY, 0) != null
        }
      }
      .getOrDefault(false)

  private data class TvAppChannelInfo(
    val id: Long,
    val displayName: String,
    val programs: List<PreviewItem>,
  )

  private data class TvQueryResult(
    val channels: List<TvAppChannelInfo>,
    val watchNext: List<PreviewItem>,
    val accessDenied: Boolean,
  )

  private fun queryAppTvChannelsAndWatchNext(app: AppItem): TvQueryResult {
    if (!hasTvProvider()) return TvQueryResult(emptyList(), emptyList(), accessDenied = false)
    val pkg = app.packageName ?: return TvQueryResult(emptyList(), emptyList(), accessDenied = false)
    var accessDenied = false

    val watchNextItems = mutableListOf<PreviewItem>()
    try {
      context.contentResolver
        .query(TvContract.WatchNextPrograms.CONTENT_URI, null, null, null, null)
        ?.use { cursor ->
          val idIdx = cursor.getColumnIndex(TvContract.WatchNextPrograms._ID)
          val titleIdx = cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_TITLE)
          val descIdx =
            cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_SHORT_DESCRIPTION)
          val posterIdx =
            cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_POSTER_ART_URI)
          val thumbIdx =
            cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_THUMBNAIL_URI)
          val logoIdx = cursor.getColumnIndex("logo_uri")
          val vidIdx =
            cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_PREVIEW_VIDEO_URI)
          val intentIdx =
            cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_INTENT_URI)
          val authorIdx = cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_AUTHOR)
          val pkgIdx = cursor.getColumnIndex("package_name")
          val contentIdIdx = cursor.getColumnIndex("content_id")
          val internalIdIdx = cursor.getColumnIndex("internal_provider_id")
          val endTimeIdx = cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_END_TIME_UTC_MILLIS)
          val availIdx = cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_AVAILABILITY)
          val browsableIdx = cursor.getColumnIndex(TvContract.WatchNextPrograms.COLUMN_BROWSABLE)
          val nowMs = System.currentTimeMillis()

          while (cursor.moveToNext() && watchNextItems.size < 20) {
            val rowPkg = if (pkgIdx >= 0) cursor.getString(pkgIdx) else null
            val intentUri = if (intentIdx >= 0) cursor.getString(intentIdx) else null
            val matchesPkg =
              matchesAppIdentifiers(
                app = app,
                targetPkg = pkg,
                rowPkg = rowPkg,
                intentUri = intentUri,
                displayName = null,
                providerId = null,
              )
            if (!matchesPkg) continue
            if (browsableIdx >= 0 && !cursor.isNull(browsableIdx) && cursor.getInt(browsableIdx) == 0) continue
            if (availIdx >= 0 && !cursor.isNull(availIdx) && cursor.getInt(availIdx) == 3) continue
            if (endTimeIdx >= 0 && !cursor.isNull(endTimeIdx)) {
              val endMs = cursor.getLong(endTimeIdx)
              if (endMs > 0L && endMs < nowMs) continue
            }
            val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
            if (title.isNullOrBlank()) continue
            val author = if (authorIdx >= 0) cursor.getString(authorIdx) else null
            val desc = if (descIdx >= 0) cursor.getString(descIdx) else null
            val posterUri =
              com.example.ui.components.normalizePreviewImageUrl(
                if (posterIdx >= 0) cursor.getString(posterIdx) else null
              )
            val thumbUri =
              com.example.ui.components.normalizePreviewImageUrl(
                if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
              )
            val rawVideo = if (vidIdx >= 0) cursor.getString(vidIdx) else null
            val videoYtId = extractYouTubeVideoId(rawVideo)
            val video = if (videoYtId != null) null else rawVideo
            val ytId = videoYtId ?: extractYouTubeVideoId(intentUri) ?: extractYouTubeVideoId(posterUri)
            if (intentUri.isNullOrBlank() && video.isNullOrBlank() && ytId.isNullOrBlank()) continue

            val extraArtUri =
              if (posterUri.isNullOrBlank() && thumbUri.isNullOrBlank()) {
                extractExtraArtworkUrlFromCursor(cursor, logoIdx)
              } else {
                null
              }
            val primaryArt =
              posterUri?.takeIf { it.isNotBlank() }
                ?: ytId?.let { "https://i.ytimg.com/vi/$it/hq720.jpg" }
                ?: thumbUri
                ?: extraArtUri
            val fallbackArt =
              thumbUri?.takeIf { it.isNotBlank() && it != primaryArt }
                ?: ytId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

            watchNextItems.add(
              PreviewItem(
                id = "wn_${if (idIdx >= 0) cursor.getLong(idIdx) else watchNextItems.size}",
                appId = app.id,
                title = title,
                subtitle =
                  listOfNotNull(author, desc).joinToString(" • ").ifBlank {
                    "${app.title} • Продолжить"
                  },
                badge = if (!video.isNullOrBlank()) "VIDEO" else "ДАЛЕЕ",
                imageUrl = primaryArt,
                fallbackImageUrl = fallbackArt,
                videoUrl = video,
                youtubeVideoId = ytId,
                intentUri = intentUri,
                targetPackage = pkg,
                providerContentId =
                  listOfNotNull(
                    if (contentIdIdx >= 0 && !cursor.isNull(contentIdIdx)) cursor.getString(contentIdIdx)?.trim() else null,
                    if (internalIdIdx >= 0 && !cursor.isNull(internalIdIdx)) cursor.getString(internalIdIdx)?.trim() else null,
                  ).filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { null },
                accentStartHex = 0xFF0F294A,
                accentEndHex = 0xFF1E3A8A,
                artKind = PreviewArtKind.GENERIC,
              )
            )
          }
        }
    } catch (_: SecurityException) {
      accessDenied = true
    } catch (_: Throwable) {
      // Non-fatal
    }

    val channelsById = LinkedHashMap<Long, String>()
    try {
      context.contentResolver
        .query(TvContract.Channels.CONTENT_URI, null, null, null, null)
        ?.use { cursor ->
          val idIdx = cursor.getColumnIndex(TvContract.Channels._ID)
          val pkgIdx = cursor.getColumnIndex(TvContract.Channels.COLUMN_PACKAGE_NAME)
          val nameIdx = cursor.getColumnIndex(TvContract.Channels.COLUMN_DISPLAY_NAME)
          val linkIdx = cursor.getColumnIndex(TvContract.Channels.COLUMN_APP_LINK_INTENT_URI)
          val providerIdx = cursor.getColumnIndex(TvContract.Channels.COLUMN_INTERNAL_PROVIDER_ID)
          while (cursor.moveToNext()) {
            val chPkg = if (pkgIdx >= 0) cursor.getString(pkgIdx) else null
            val chLink = if (linkIdx >= 0) cursor.getString(linkIdx) else null
            val chProv = if (providerIdx >= 0) cursor.getString(providerIdx) else null
            val rawName = if (nameIdx >= 0) cursor.getString(nameIdx) else null
            val belongsToApp =
              matchesAppIdentifiers(
                app = app,
                targetPkg = pkg,
                rowPkg = chPkg,
                intentUri = chLink,
                displayName = rawName,
                providerId = chProv,
              )
            if (belongsToApp && idIdx >= 0) {
              val chId = cursor.getLong(idIdx)
              val chName =
                rawName?.takeIf { it.isNotBlank() }
                  ?: "Канал ${channelsById.size + 1}"
              channelsById[chId] = chName
            }
          }
        }
    } catch (_: SecurityException) {
      accessDenied = true
    } catch (_: Throwable) {
      // Non-fatal
    }

    val programsByChannel = LinkedHashMap<Long, MutableList<PreviewItem>>()
    for ((chId, channelName) in channelsById) {
      val list = programsByChannel.getOrPut(chId) { mutableListOf() }
      try {
        val channelProgramsUri = TvContract.buildPreviewProgramsUriForChannel(chId)
        context.contentResolver
          .query(channelProgramsUri, null, null, null, null)
          ?.use { cursor ->
            collectPreviewProgramsFromCursor(cursor, chId, channelName, app, pkg, list)
          }
      } catch (_: SecurityException) {
        accessDenied = true
      } catch (_: Throwable) {
        // Non-fatal
      }
    }

    if (channelsById.isEmpty() || programsByChannel.values.all { it.isEmpty() }) {
      val directFallbackChannelId = -9001L
      try {
        context.contentResolver
          .query(TvContract.PreviewPrograms.CONTENT_URI, null, null, null, null)
          ?.use { cursor ->
            val chanIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_CHANNEL_ID)
            val idIdx = cursor.getColumnIndex(TvContract.PreviewPrograms._ID)
            val titleIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_TITLE)
            val descIdx =
              cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_SHORT_DESCRIPTION)
            val posterIdx =
              cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_POSTER_ART_URI)
            val thumbIdx =
              cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_THUMBNAIL_URI)
            val logoIdx = cursor.getColumnIndex("logo_uri")
            val vidIdx =
              cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_PREVIEW_VIDEO_URI)
            val intentIdx =
              cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_INTENT_URI)
            val authorIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_AUTHOR)
            val pkgIdx = cursor.getColumnIndex("package_name")
            val contentIdIdx = cursor.getColumnIndex("content_id")
            val internalIdIdx = cursor.getColumnIndex("internal_provider_id")
            val endTimeIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_END_TIME_UTC_MILLIS)
            val availIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_AVAILABILITY)
            val browsableIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_BROWSABLE)
            val nowMs = System.currentTimeMillis()

            while (cursor.moveToNext()) {
              val chId = if (chanIdx >= 0) cursor.getLong(chanIdx) else -1L
              val rowPkg = if (pkgIdx >= 0) cursor.getString(pkgIdx) else null
              val intentUri = if (intentIdx >= 0) cursor.getString(intentIdx) else null
              val matchedKnownChannel = channelsById[chId]
              val matchesAppDirectly =
                matchesAppIdentifiers(
                  app = app,
                  targetPkg = pkg,
                  rowPkg = rowPkg,
                  intentUri = intentUri,
                  displayName = null,
                  providerId = null,
                ) ||
                  (channelsById.isEmpty() &&
                    app.presetKey == "smarttube" &&
                    extractYouTubeVideoId(intentUri) != null)

              if (matchedKnownChannel == null && !matchesAppDirectly) continue
              if (browsableIdx >= 0 && !cursor.isNull(browsableIdx) && cursor.getInt(browsableIdx) == 0) continue
              if (availIdx >= 0 && !cursor.isNull(availIdx) && cursor.getInt(availIdx) == 3) continue
              if (endTimeIdx >= 0 && !cursor.isNull(endTimeIdx)) {
                val endMs = cursor.getLong(endTimeIdx)
                if (endMs > 0L && endMs < nowMs) continue
              }

              val targetChanId = if (matchedKnownChannel != null) chId else directFallbackChannelId
              val channelName =
                matchedKnownChannel
                  ?: when (app.presetKey) {
                    "smarttube" -> "Рекомендованные"
                    "lampa" -> "Избранное"
                    "lazymedia" -> "История и избранное"
                    else -> app.title
                  }
              channelsById.putIfAbsent(targetChanId, channelName)

              val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
              if (title.isNullOrBlank()) continue
              val author = if (authorIdx >= 0) cursor.getString(authorIdx) else null
              val desc = if (descIdx >= 0) cursor.getString(descIdx) else null
              val posterUri =
                com.example.ui.components.normalizePreviewImageUrl(
                  if (posterIdx >= 0) cursor.getString(posterIdx) else null
                )
              val thumbUri =
                com.example.ui.components.normalizePreviewImageUrl(
                  if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
                )
              val rawVideo = if (vidIdx >= 0) cursor.getString(vidIdx) else null
              val videoYtId = extractYouTubeVideoId(rawVideo)
              val video = if (videoYtId != null) null else rawVideo
              val ytId = videoYtId ?: extractYouTubeVideoId(intentUri) ?: extractYouTubeVideoId(posterUri)
              if (intentUri.isNullOrBlank() && video.isNullOrBlank() && ytId.isNullOrBlank()) continue

              val extraArtUri =
                if (posterUri.isNullOrBlank() && thumbUri.isNullOrBlank()) {
                  extractExtraArtworkUrlFromCursor(cursor, logoIdx)
                } else {
                  null
                }
              val primaryArt =
                posterUri?.takeIf { it.isNotBlank() }
                  ?: ytId?.let { "https://i.ytimg.com/vi/$it/hq720.jpg" }
                  ?: thumbUri
                  ?: extraArtUri
              val fallbackArt =
                thumbUri?.takeIf { it.isNotBlank() && it != primaryArt }
                  ?: ytId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

              val list = programsByChannel.getOrPut(targetChanId) { mutableListOf() }
              list.add(
                PreviewItem(
                  id = "tvp_${if (idIdx >= 0) cursor.getLong(idIdx) else list.size}",
                  appId = app.id,
                  title = title,
                  subtitle =
                    listOfNotNull(author, desc).joinToString(" • ").ifBlank {
                      "${app.title} • $channelName"
                    },
                  badge = if (!video.isNullOrBlank()) "VIDEO" else null,
                  imageUrl = primaryArt,
                  fallbackImageUrl = fallbackArt,
                  videoUrl = video,
                  youtubeVideoId = ytId,
                  intentUri = intentUri,
                  targetPackage = pkg,
                  providerContentId =
                    listOfNotNull(
                      if (contentIdIdx >= 0 && !cursor.isNull(contentIdIdx)) cursor.getString(contentIdIdx)?.trim() else null,
                      if (internalIdIdx >= 0 && !cursor.isNull(internalIdIdx)) cursor.getString(internalIdIdx)?.trim() else null,
                    ).filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { null },
                  accentStartHex = 0xFF0F294A,
                  accentEndHex = 0xFF1E3A8A,
                  artKind = PreviewArtKind.GENERIC,
                )
              )
            }
          }
      } catch (_: SecurityException) {
        accessDenied = true
      } catch (_: Throwable) {
        // Non-fatal
      }
    }

    val sortedWatchNext = watchNextItems.sortedByDescending { !it.imageUrl.isNullOrBlank() }
    val populatedChannels =
      channelsById.entries.mapNotNull { (chId, name) ->
        val progs = programsByChannel[chId].orEmpty().sortedByDescending { !it.imageUrl.isNullOrBlank() }
        if (progs.isEmpty()) null else TvAppChannelInfo(chId, name, progs)
      }
    return TvQueryResult(populatedChannels, sortedWatchNext, accessDenied)
  }

  private fun collectPreviewProgramsFromCursor(
    cursor: android.database.Cursor,
    channelId: Long,
    channelName: String,
    app: AppItem,
    pkg: String,
    out: MutableList<PreviewItem>,
  ) {
    val idIdx = cursor.getColumnIndex(TvContract.PreviewPrograms._ID)
    val titleIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_TITLE)
    val descIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_SHORT_DESCRIPTION)
    val posterIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_POSTER_ART_URI)
    val thumbIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_THUMBNAIL_URI)
    val logoIdx = cursor.getColumnIndex("logo_uri")
    val vidIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_PREVIEW_VIDEO_URI)
    val intentIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_INTENT_URI)
    val authorIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_AUTHOR)
    val contentIdIdx = cursor.getColumnIndex("content_id")
    val internalIdIdx = cursor.getColumnIndex("internal_provider_id")
    val endTimeIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_END_TIME_UTC_MILLIS)
    val availIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_AVAILABILITY)
    val browsableIdx = cursor.getColumnIndex(TvContract.PreviewPrograms.COLUMN_BROWSABLE)
    val nowMs = System.currentTimeMillis()

    while (cursor.moveToNext()) {
      if (browsableIdx >= 0 && !cursor.isNull(browsableIdx) && cursor.getInt(browsableIdx) == 0) continue
      if (availIdx >= 0 && !cursor.isNull(availIdx) && cursor.getInt(availIdx) == 3) continue
      if (endTimeIdx >= 0 && !cursor.isNull(endTimeIdx)) {
        val endMs = cursor.getLong(endTimeIdx)
        if (endMs > 0L && endMs < nowMs) continue
      }
      val title = if (titleIdx >= 0) cursor.getString(titleIdx) else null
      if (title.isNullOrBlank()) continue
      val author = if (authorIdx >= 0) cursor.getString(authorIdx) else null
      val desc = if (descIdx >= 0) cursor.getString(descIdx) else null
      val posterUri =
        com.example.ui.components.normalizePreviewImageUrl(
          if (posterIdx >= 0) cursor.getString(posterIdx) else null
        )
      val thumbUri =
        com.example.ui.components.normalizePreviewImageUrl(
          if (thumbIdx >= 0) cursor.getString(thumbIdx) else null
        )
      val rawVideo = if (vidIdx >= 0) cursor.getString(vidIdx) else null
      val videoYtId = extractYouTubeVideoId(rawVideo)
      val video = if (videoYtId != null) null else rawVideo
      val intentUri = if (intentIdx >= 0) cursor.getString(intentIdx) else null
      val ytId = videoYtId ?: extractYouTubeVideoId(intentUri) ?: extractYouTubeVideoId(posterUri)
      if (intentUri.isNullOrBlank() && video.isNullOrBlank() && ytId.isNullOrBlank()) continue

      val extraArtUri =
        if (posterUri.isNullOrBlank() && thumbUri.isNullOrBlank()) {
          extractExtraArtworkUrlFromCursor(cursor, logoIdx)
        } else {
          null
        }
      val primaryArt =
        posterUri?.takeIf { it.isNotBlank() }
          ?: ytId?.let { "https://i.ytimg.com/vi/$it/hq720.jpg" }
          ?: thumbUri
          ?: extraArtUri
      val fallbackArt =
        thumbUri?.takeIf { it.isNotBlank() && it != primaryArt }
          ?: ytId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

      out.add(
        PreviewItem(
          id = "tvp_${channelId}_${if (idIdx >= 0) cursor.getLong(idIdx) else out.size}",
          appId = app.id,
          title = title,
          subtitle =
            listOfNotNull(author, desc).joinToString(" • ").ifBlank {
              "${app.title} • $channelName"
            },
          badge = if (!video.isNullOrBlank()) "VIDEO" else null,
          imageUrl = primaryArt,
          fallbackImageUrl = fallbackArt,
          videoUrl = video,
          youtubeVideoId = ytId,
          intentUri = intentUri,
          targetPackage = pkg,
          providerContentId =
            listOfNotNull(
              if (contentIdIdx >= 0 && !cursor.isNull(contentIdIdx)) cursor.getString(contentIdIdx)?.trim() else null,
              if (internalIdIdx >= 0 && !cursor.isNull(internalIdIdx)) cursor.getString(internalIdIdx)?.trim() else null,
            ).filter { it.isNotBlank() }.distinct().joinToString(" ").ifBlank { null },
          accentStartHex = 0xFF0F294A,
          accentEndHex = 0xFF1E3A8A,
          artKind = PreviewArtKind.GENERIC,
        )
      )
    }
  }

  private fun extractExtraArtworkUrlFromCursor(
    cursor: android.database.Cursor,
    logoIdx: Int,
  ): String? {
    if (logoIdx >= 0 && !cursor.isNull(logoIdx)) {
      val normalized =
        com.example.ui.components.normalizePreviewImageUrl(
          runCatching { cursor.getString(logoIdx) }.getOrNull()
        )
      if (!normalized.isNullOrBlank()) return normalized
    }

    val skipColumns =
      setOf(
        "intent_uri",
        "preview_video_uri",
        "preview_audio_uri",
        "title",
        "short_description",
        "long_description",
        "author",
        "package_name",
        "content_id",
        "genre",
      )
    val imageUrlRegex =
      Regex(
        """((?:https?:)?//[^\s"'<>\\]+|thumbs\.dfs\.ivi\.ru/[^\s"'<>\\]+|avatars\.mds\.yandex\.net/[^\s"'<>\\]+)""",
        RegexOption.IGNORE_CASE,
      )
    val colCount = runCatching { cursor.columnCount }.getOrDefault(0)
    for (i in 0 until colCount) {
      if (runCatching { cursor.isNull(i) }.getOrDefault(true)) continue
      val colName = runCatching { cursor.getColumnName(i)?.lowercase(Locale.ROOT).orEmpty() }.getOrDefault("")
      if (colName in skipColumns) continue
      val colType = runCatching { cursor.getType(i) }.getOrDefault(android.database.Cursor.FIELD_TYPE_NULL)
      val textCandidates =
        when (colType) {
          android.database.Cursor.FIELD_TYPE_STRING ->
            listOfNotNull(runCatching { cursor.getString(i) }.getOrNull())
          android.database.Cursor.FIELD_TYPE_BLOB -> {
            val bytes = runCatching { cursor.getBlob(i) }.getOrNull()
            if (bytes != null && bytes.isNotEmpty() && bytes.size <= 65_536) {
              listOfNotNull(
                runCatching { String(bytes, Charsets.UTF_8) }.getOrNull(),
                // Android Parcel writes strings inside internal_provider_data as UTF-16LE
                runCatching {
                  String(bytes, Charsets.UTF_16LE).replace(Regex("[\\u0000-\\u001F]"), " ")
                }.getOrNull(),
              )
            } else {
              emptyList()
            }
          }
          else -> emptyList()
        }
      for (rawText in textCandidates) {
        if (rawText.length < 8) continue
        val direct =
          if (colName.contains("art") || colName.contains("thumb") || colName.contains("poster") || colName.contains("image") || colName.contains("cover") || colName.contains("logo")) {
            com.example.ui.components.normalizePreviewImageUrl(rawText)
          } else {
            null
          }
        if (!direct.isNullOrBlank()) return direct
        for (match in imageUrlRegex.findAll(rawText)) {
          val candidate = match.groupValues[1].trimEnd(')', ']', '}', ',', ';', '\u0000')
          val lower = candidate.lowercase(Locale.ROOT)
          val looksLikeImage =
            lower.contains(".jpg") ||
              lower.contains(".jpeg") ||
              lower.contains(".png") ||
              lower.contains(".webp") ||
              lower.contains(".avif") ||
              lower.contains("thumbs.dfs.ivi.ru") ||
              lower.contains("avatars.mds.yandex.net") ||
              lower.contains("ytimg.com") ||
              lower.contains("image.tmdb.org") ||
              lower.contains("rutube") ||
              lower.contains("poster") ||
              lower.contains("thumb") ||
              lower.contains("cover")
          val looksLikeVideo =
            lower.contains(".m3u8") || lower.contains(".mp4") || lower.contains(".mpd")
          if (looksLikeImage && !looksLikeVideo) {
            val normalized = com.example.ui.components.normalizePreviewImageUrl(candidate)
            if (!normalized.isNullOrBlank()) return normalized
          }
        }
      }
    }
    return null
  }

  private fun matchesAppIdentifiers(
    app: AppItem,
    targetPkg: String,
    rowPkg: String?,
    intentUri: String?,
    displayName: String?,
    providerId: String?,
  ): Boolean {
    if (rowPkg == targetPkg) return true
    if (intentUri?.contains(targetPkg, ignoreCase = true) == true) return true
    if (providerId?.contains(targetPkg, ignoreCase = true) == true) return true
    return when (app.presetKey) {
      "smarttube" ->
        rowPkg?.contains("smarttube", true) == true ||
          rowPkg?.contains("teamsmart", true) == true ||
          rowPkg?.contains("liskovsoft", true) == true ||
          intentUri?.contains("smarttube", true) == true ||
          intentUri?.contains("teamsmart", true) == true ||
          intentUri?.contains("liskovsoft", true) == true ||
          displayName?.contains("smarttube", true) == true ||
          (rowPkg.isNullOrBlank() &&
            displayName != null &&
            (displayName.contains("рекоменд", true) ||
              displayName.contains("подписк", true) ||
              displayName.contains("истор", true) ||
              displayName.contains("subscriptions", true) ||
              displayName.contains("recommended", true)))
      "lazymedia" ->
        rowPkg?.contains("lazycat", true) == true ||
          rowPkg?.contains("lazymedia", true) == true ||
          rowPkg?.contains(".lmd", true) == true ||
          intentUri?.contains("lazycat", true) == true ||
          intentUri?.contains("lazymedia", true) == true ||
          intentUri?.contains("lmd://", true) == true ||
          displayName?.contains("lazymedia", true) == true ||
          displayName?.contains("lmd", true) == true
      "lampa" ->
        rowPkg?.contains("lampa", true) == true ||
          rowPkg?.contains("rootu", true) == true ||
          intentUri?.contains("lampa", true) == true ||
          intentUri?.contains("cub.", true) == true ||
          displayName?.contains("lampa", true) == true ||
          displayName?.contains("лампа", true) == true
      else -> false
    }
  }

  suspend fun discoverSourcesForApp(
    app: AppItem,
  ): List<PreviewSourceOption> =
    withContext(Dispatchers.IO) {
      if (app.isCamera) return@withContext emptyList()
      try {
        val tvQuery = queryAppTvChannelsAndWatchNext(app)

        if (tvQuery.channels.isNotEmpty() || tvQuery.watchNext.isNotEmpty()) {
          return@withContext buildList {
            add(PreviewSourceOption.ALL)
            tvQuery.channels.forEach { ch ->
              add(
                PreviewSourceOption(
                  id = "ch_${ch.id}",
                  label = ch.displayName,
                  channelId = ch.id,
                )
              )
            }
            if (tvQuery.watchNext.isNotEmpty()) {
              add(
                PreviewSourceOption(
                  id = PreviewSourceOption.ID_WATCH_NEXT,
                  label = "Продолжить просмотр",
                )
              )
            }
          }
        }

        when (app.presetKey) {
          "lampa", "lazymedia", "kinopoisk" ->
            listOf(
              PreviewSourceOption.ALL,
              PreviewSourceOption(PreviewSourceOption.ID_POPULAR, "Популярное"),
              PreviewSourceOption(PreviewSourceOption.ID_NEW, "Новинки"),
            )
          else -> emptyList()
        }
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        emptyList()
      }
    }

  fun pickDefaultSourceId(app: AppItem, sources: List<PreviewSourceOption>): String {
    if (sources.isEmpty()) return PreviewSourceOption.ID_ALL
    when (app.presetKey) {
      "smarttube" -> {
        val recChannel =
          sources.firstOrNull {
            it.id != PreviewSourceOption.ID_ALL &&
              (it.label.contains("рекоменд", ignoreCase = true) ||
                it.label.contains("recommend", ignoreCase = true))
          }
        if (recChannel != null) return recChannel.id
      }
      "lampa" -> {
        val favChannel =
          sources.firstOrNull {
            it.id != PreviewSourceOption.ID_ALL &&
              (it.label.contains("избран", ignoreCase = true) ||
                it.label.contains("заклад", ignoreCase = true) ||
                it.label.contains("favorite", ignoreCase = true) ||
                it.label.contains("bookmark", ignoreCase = true))
          }
        if (favChannel != null) return favChannel.id
      }
      "lazymedia" -> {
        val histOrFav =
          sources.firstOrNull {
            it.id == PreviewSourceOption.ID_WATCH_NEXT ||
              (it.id != PreviewSourceOption.ID_ALL &&
                (it.label.contains("истор", ignoreCase = true) ||
                  it.label.contains("history", ignoreCase = true) ||
                  it.label.contains("избран", ignoreCase = true) ||
                  it.label.contains("favorite", ignoreCase = true)))
          }
        if (histOrFav != null) return histOrFav.id
      }
    }
    return sources.first().id
  }

  fun readMemoryPreviewsFast(
    app: AppItem,
    requestedSourceId: String?,
    maxCount: Int = 15,
    showTrailers: Boolean = true,
    randomVideos: Boolean = false,
  ): Triple<List<PreviewSourceOption>, String, List<PreviewItem>>? {
    if (app.isCamera) return null
    val targetCount = maxCount.coerceIn(10, 25)
    val defaultDiskKey = "${app.id}:__default__:st_$showTrailers"
    val candidateKeys =
      buildList {
        if (!requestedSourceId.isNullOrBlank()) {
          add("${app.id}:$requestedSourceId:st_$showTrailers")
        }
        add(defaultDiskKey)
        add("${app.id}:${PreviewSourceOption.ID_ALL}:st_$showTrailers")
      }.distinct()

    for (key in candidateKeys) {
      val mem = previewPoolCache[key]
      if (mem != null && mem.items.any { !it.isEmptyFallback }) {
        seedTrailerCacheFromItems(mem.items)
        val effId =
          requestedSourceId?.takeIf { it.isNotBlank() }
            ?: pickDefaultSourceId(app, mem.sources)
        val isStHistory = isSmartTubeApp(app) && isHistoryOrWatchNextSource(effId, mem.sources)
        return Triple(
          mem.sources,
          effId,
          selectDisplayItems(mem.items, app.id, app.presetKey, targetCount, if (isStHistory) false else randomVideos),
        )
      }
    }
    return null
  }

  fun readCachedPreviewsFast(
    app: AppItem,
    requestedSourceId: String?,
    maxCount: Int = 15,
    showTrailers: Boolean = true,
    randomVideos: Boolean = false,
  ): Triple<List<PreviewSourceOption>, String, List<PreviewItem>>? {
    if (app.isCamera) return null
    val targetCount = maxCount.coerceIn(10, 25)
    val now = System.currentTimeMillis()
    val defaultDiskKey = "${app.id}:__default__:st_$showTrailers"
    val candidateKeys =
      buildList {
        if (!requestedSourceId.isNullOrBlank()) {
          add("${app.id}:$requestedSourceId:st_$showTrailers")
        }
        add(defaultDiskKey)
      }

    for (key in candidateKeys) {
      val mem = previewPoolCache[key]
      if (mem != null && mem.items.isNotEmpty()) {
        seedTrailerCacheFromItems(mem.items)
        val effId = requestedSourceId?.takeIf { it.isNotBlank() } ?: PreviewSourceOption.ID_ALL
        val isStHistory = isSmartTubeApp(app) && isHistoryOrWatchNextSource(effId, mem.sources)
        return Triple(
          mem.sources,
          effId,
          selectDisplayItems(mem.items, app.id, app.presetKey, targetCount, if (isStHistory) false else randomVideos),
        )
      }
      val disk = diskCache.readIfValid(key, now)
      if (disk != null && disk.items.isNotEmpty()) {
        seedTrailerCacheFromItems(disk.items)
        val resolvedKey = "${app.id}:${disk.effectiveSourceId}:st_$showTrailers"
        previewPoolCache[resolvedKey] = CachedPool(disk.sources, disk.items, disk.updatedAtMs)
        val isStHistory = isSmartTubeApp(app) && isHistoryOrWatchNextSource(disk.effectiveSourceId, disk.sources)
        return Triple(
          disk.sources,
          disk.effectiveSourceId,
          selectDisplayItems(disk.items, app.id, app.presetKey, targetCount, if (isStHistory) false else randomVideos),
        )
      }
    }
    return null
  }

  suspend fun loadPreviewsForApp(
    app: AppItem,
    requestedSourceId: String?,
    maxCount: Int = 15,
    forceRefresh: Boolean = false,
    showTrailers: Boolean = true,
    randomVideos: Boolean = false,
  ): Triple<List<PreviewSourceOption>, String, List<PreviewItem>> =
    withContext(Dispatchers.IO) {
      if (app.isCamera) {
        return@withContext Triple(emptyList(), PreviewSourceOption.ID_ALL, emptyList())
      }

      try {
        val targetCount = maxCount.coerceIn(10, 25)
        val now = System.currentTimeMillis()
        val defaultDiskKey = "${app.id}:__default__:st_$showTrailers"

        // Fast-path cache lookup before any ContentResolver or network calls
        if (!forceRefresh) {
          if (!requestedSourceId.isNullOrBlank()) {
            val fastKey = "${app.id}:$requestedSourceId:st_$showTrailers"
            val fastMem = previewPoolCache[fastKey]
            val fastMemTtl =
              if (fastMem?.items?.any { !it.isEmptyFallback } == true) cacheTtlMs
              else emptyFallbackCacheTtlMs
            if (fastMem != null && (now - fastMem.timestampMs) < fastMemTtl && fastMem.items.isNotEmpty()) {
              seedTrailerCacheFromItems(fastMem.items)
              val resolvedSources = if (fastMem.sources.isNotEmpty()) fastMem.sources else discoverSourcesForApp(app)
              val isStHistory = isSmartTubeApp(app) && isHistoryOrWatchNextSource(requestedSourceId, resolvedSources)
              return@withContext Triple(
                resolvedSources,
                requestedSourceId,
                selectDisplayItems(fastMem.items, app.id, app.presetKey, targetCount, if (isStHistory) false else randomVideos),
              )
            }
            val fastDisk = diskCache.readIfValid(fastKey, now)
            if (fastDisk != null && fastDisk.items.isNotEmpty()) {
              seedTrailerCacheFromItems(fastDisk.items)
              previewPoolCache[fastKey] = CachedPool(fastDisk.sources, fastDisk.items, fastDisk.updatedAtMs)
              val isStHistory = isSmartTubeApp(app) && isHistoryOrWatchNextSource(fastDisk.effectiveSourceId, fastDisk.sources)
              return@withContext Triple(
                fastDisk.sources,
                fastDisk.effectiveSourceId,
                selectDisplayItems(fastDisk.items, app.id, app.presetKey, targetCount, if (isStHistory) false else randomVideos),
              )
            }
          } else {
            val defaultDisk = diskCache.readIfValid(defaultDiskKey, now)
            if (defaultDisk != null && defaultDisk.items.isNotEmpty()) {
              seedTrailerCacheFromItems(defaultDisk.items)
              val cacheKey = "${app.id}:${defaultDisk.effectiveSourceId}:st_$showTrailers"
              previewPoolCache[cacheKey] =
                CachedPool(defaultDisk.sources, defaultDisk.items, defaultDisk.updatedAtMs)
              val isStHistory = isSmartTubeApp(app) && isHistoryOrWatchNextSource(defaultDisk.effectiveSourceId, defaultDisk.sources)
              return@withContext Triple(
                defaultDisk.sources,
                defaultDisk.effectiveSourceId,
                selectDisplayItems(defaultDisk.items, app.id, app.presetKey, targetCount, if (isStHistory) false else randomVideos),
              )
            }
          }
        }

        val tvQuery = queryAppTvChannelsAndWatchNext(app)
        val sources =
          if (tvQuery.channels.isNotEmpty() || tvQuery.watchNext.isNotEmpty()) {
            buildList {
              add(PreviewSourceOption.ALL)
              tvQuery.channels.forEach { ch ->
                add(PreviewSourceOption(id = "ch_${ch.id}", label = ch.displayName, channelId = ch.id))
              }
              if (tvQuery.watchNext.isNotEmpty()) {
                add(PreviewSourceOption(id = PreviewSourceOption.ID_WATCH_NEXT, label = "Продолжить просмотр"))
              }
            }
          } else {
            discoverSourcesForApp(app)
          }

        val effectiveSourceId =
          if (!requestedSourceId.isNullOrBlank() && sources.any { it.id == requestedSourceId }) {
            requestedSourceId
          } else {
            pickDefaultSourceId(app, sources)
          }

        val isStHistoryEffective =
          isSmartTubeApp(app) && isHistoryOrWatchNextSource(effectiveSourceId, sources)
        val effectiveRandomVideos = if (isStHistoryEffective) false else randomVideos

        val cacheKey = "${app.id}:$effectiveSourceId:st_$showTrailers"
        val cached = previewPoolCache[cacheKey]
        val cachedTtl =
          if (cached?.items?.any { !it.isEmptyFallback } == true) cacheTtlMs
          else emptyFallbackCacheTtlMs
        if (!forceRefresh && cached != null && (now - cached.timestampMs) < cachedTtl && cached.items.isNotEmpty()) {
          seedTrailerCacheFromItems(cached.items)
          val resolvedSources = if (sources.isNotEmpty()) sources else cached.sources
          return@withContext Triple(
            resolvedSources,
            effectiveSourceId,
            selectDisplayItems(cached.items, app.id, app.presetKey, targetCount, effectiveRandomVideos),
          )
        }

        if (!forceRefresh) {
          val diskEntry =
            diskCache.readIfValid(cacheKey, now)
              ?: if (requestedSourceId.isNullOrBlank()) diskCache.readIfValid(defaultDiskKey, now) else null
          if (diskEntry != null && diskEntry.items.isNotEmpty()) {
            seedTrailerCacheFromItems(diskEntry.items)
            val resolvedSources = if (sources.isNotEmpty()) sources else diskEntry.sources
            previewPoolCache[cacheKey] = CachedPool(resolvedSources, diskEntry.items, diskEntry.updatedAtMs)
            return@withContext Triple(
              resolvedSources,
              diskEntry.effectiveSourceId,
              selectDisplayItems(diskEntry.items, app.id, app.presetKey, targetCount, effectiveRandomVideos),
            )
          }
        }

        val tvPool: List<PreviewItem> =
          when {
            effectiveSourceId == PreviewSourceOption.ID_WATCH_NEXT -> tvQuery.watchNext
            effectiveSourceId.startsWith("ch_") -> {
              val chId = effectiveSourceId.removePrefix("ch_").toLongOrNull()
              tvQuery.channels.firstOrNull { it.id == chId }?.programs.orEmpty()
            }
            effectiveSourceId == PreviewSourceOption.ID_ALL -> {
              (tvQuery.channels.flatMap { it.programs } + tvQuery.watchNext)
                .distinctBy { it.id }
                .distinctBy { it.title }
            }
            else -> emptyList()
          }

        if (tvPool.isNotEmpty()) {
          val isMovieCarouselApp = isMovieCarouselApp(app)
          val cachedAppliedPool = applyCachedTrailers(tvPool.distinctBy { it.id })
          val enrichedTvPool =
            if (isMovieCarouselApp && showTrailers) {
              val shuffledCandidates =
                if (effectiveRandomVideos) cachedAppliedPool.shuffled() else cachedAppliedPool
              val batchSize = minOf(targetCount, 16)
              val headEnriched = enrichMovieTrailers(shuffledCandidates.take(batchSize))
              val combined = (headEnriched + shuffledCandidates.drop(batchSize)).distinctBy { it.id }
              if (effectiveRandomVideos) combined else combined.sortedByDescending { !it.videoUrl.isNullOrBlank() }
            } else {
              cachedAppliedPool
            }
          seedTrailerCacheFromItems(enrichedTvPool)
          previewPoolCache[cacheKey] = CachedPool(sources, enrichedTvPool, now)
          diskCache.write(cacheKey, sources, effectiveSourceId, enrichedTvPool, now)
          if (requestedSourceId.isNullOrBlank()) {
            diskCache.write(defaultDiskKey, sources, effectiveSourceId, enrichedTvPool, now)
          }
          return@withContext Triple(
            sources,
            effectiveSourceId,
            selectDisplayItems(enrichedTvPool, app.id, app.presetKey, targetCount, effectiveRandomVideos),
          )
        }

        val liveFeed =
          when (app.presetKey) {
            "smarttube" -> fetchYouTubeRssPreviews(app, effectiveSourceId)
            "lampa", "hdrezka", "kinopoisk" ->
              fetchTopMoviesFeedPreviews(app, effectiveSourceId, showTrailers)
            "lazymedia" -> {
              val infoCard =
                PreviewItem(
                  id = "${app.id}_tv_channels_tip",
                  appId = app.id,
                  title =
                    if (tvQuery.accessDenied) "Открыть доступ к Истории LazyMedia"
                    else "История и Избранное LazyMedia",
                  subtitle =
                    if (tvQuery.accessDenied) "Нажмите OK, чтобы разрешить чтение ТВ-каналов"
                    else "Включите каналы в Настройках Android TV → Главный экран → Настройка каналов",
                  badge = "ИСТОРИЯ",
                  intentUri =
                    if (tvQuery.accessDenied) "vitur://request_tv_access"
                    else "vitur://home_settings",
                  targetPackage = app.packageName,
                  accentStartHex = 0xFF0F294A,
                  accentEndHex = 0xFF0D9488,
                  artKind = PreviewArtKind.CINEMA_C,
                )
              listOf(infoCard) + fetchTopMoviesFeedPreviews(app, effectiveSourceId, showTrailers)
            }
            else ->
              if (isMovieCarouselApp(app)) {
                fetchTopMoviesFeedPreviews(app, effectiveSourceId, showTrailers)
              } else {
                emptyList()
              }
          }

        val hasLiveFeed = liveFeed.isNotEmpty()
        val pool =
          applyCachedTrailers(liveFeed.distinctBy { it.id })
            .ifEmpty { buildHonestFallbackPreviews(app, tvQuery.accessDenied) }
        seedTrailerCacheFromItems(pool)
        previewPoolCache[cacheKey] = CachedPool(sources, pool, now)
        if (hasLiveFeed) {
          diskCache.write(cacheKey, sources, effectiveSourceId, pool, now)
          if (requestedSourceId.isNullOrBlank()) {
            diskCache.write(defaultDiskKey, sources, effectiveSourceId, pool, now)
          }
        }
        val displayItems =
          selectDisplayItems(pool, app.id, app.presetKey, targetCount, effectiveRandomVideos)
        Triple(sources, effectiveSourceId, displayItems)
      } catch (ce: CancellationException) {
        throw ce
      } catch (_: Throwable) {
        Triple(emptyList(), PreviewSourceOption.ID_ALL, buildHonestFallbackPreviews(app, accessDenied = false))
      }
    }

  suspend fun refreshStaleRandomPoolIfNeeded(
    app: AppItem,
    requestedSourceId: String?,
    maxCount: Int,
    showTrailers: Boolean,
  ) =
    withContext(Dispatchers.IO) {
      if (app.isCamera) return@withContext
      val keyId = requestedSourceId?.takeIf { it.isNotBlank() } ?: PreviewSourceOption.ID_ALL
      val cached = previewPoolCache["${app.id}:$keyId:st_$showTrailers"]
      val now = System.currentTimeMillis()
      if (cached != null && (now - cached.timestampMs) < cacheTtlMs) {
        return@withContext
      }
      runCatching {
        loadPreviewsForApp(
          app = app,
          requestedSourceId = requestedSourceId,
          maxCount = maxCount,
          forceRefresh = true,
          showTrailers = showTrailers,
          randomVideos = true,
        )
      }
    }

  internal fun parseCubBookmarksJson(
    jsonBody: String,
    app: AppItem,
  ): List<PreviewItem> =
    runCatching {
      val trimmed = jsonBody.trim()
      val array =
        if (trimmed.startsWith("[")) {
          org.json.JSONArray(trimmed)
        } else {
          val root = JSONObject(trimmed)
          root.optJSONArray("bookmarks") ?: root.optJSONArray("data") ?: return@runCatching emptyList()
        }

      val favorites = mutableListOf<PreviewItem>()
      val others = mutableListOf<PreviewItem>()

      for (i in 0 until array.length()) {
        val entry = array.optJSONObject(i) ?: continue
        val type = entry.optString("type").lowercase()
        val cardObj =
          entry.optJSONObject("card")
            ?: entry.optString("data").takeIf { it.trim().startsWith("{") }?.let {
              runCatching { JSONObject(it) }.getOrNull()
            }
            ?: entry

        val title =
          cardObj.optString("title").ifBlank {
            cardObj.optString("name").ifBlank { cardObj.optString("original_title") }
          }
        if (title.isBlank()) continue

        val posterPath = cardObj.optString("poster_path").trim()
        val backdropPath = cardObj.optString("backdrop_path").trim()
        val directImg = cardObj.optString("img").trim()

        val imageUrl =
          when {
            backdropPath.startsWith("http") -> backdropPath
            backdropPath.startsWith("/") -> "https://image.tmdb.org/t/p/w780$backdropPath"
            posterPath.startsWith("http") -> posterPath
            posterPath.startsWith("/") -> "https://image.tmdb.org/t/p/w500$posterPath"
            directImg.startsWith("http") -> directImg
            else -> null
          }
        val fallbackImg =
          when {
            posterPath.startsWith("/") -> "https://image.tmdb.org/t/p/w342$posterPath"
            else -> directImg.takeIf { it.startsWith("http") }
          }

        val release =
          cardObj.optString("release_date").ifBlank { cardObj.optString("first_air_date") }
            .take(4)
        val rating = cardObj.optDouble("vote_average", 0.0)
        val ratingLabel = if (rating > 0.1) "★ ${String.format("%.1f", rating)}" else ""
        val isFav =
          type.isBlank() ||
            type == "favorite" ||
            type == "book" ||
            type == "like" ||
            type == "wath"

        val badgeText =
          when (type) {
            "favorite", "book", "like" -> "ИЗБРАННОЕ"
            "history", "look" -> "ИСТОРИЯ"
            "wath" -> "ПОЗЖЕ"
            else -> "LAMPA"
          }
        val encodedQuery = URLEncoder.encode(title, "UTF-8")
        val item =
          PreviewItem(
            id = "cub_${app.id}_${cardObj.optString("id", i.toString())}_$i",
            appId = app.id,
            title = title,
            subtitle =
              listOf(ratingLabel, release, "Избранное LAMPA")
                .filter { it.isNotBlank() }
                .joinToString(" • "),
            badge = badgeText,
            imageUrl = imageUrl,
            fallbackImageUrl = fallbackImg,
            intentUri = "vitur://search_in_app?q=$encodedQuery",
            targetPackage = app.packageName,
            accentStartHex = 0xFF172554,
            accentEndHex = 0xFF0284C7,
            artKind = PreviewArtKind.CINEMA_A,
          )
        if (isFav) favorites.add(item) else others.add(item)
      }

      if (favorites.isNotEmpty()) favorites else others
    }.getOrDefault(emptyList())

  private fun fetchLampaCubBookmarks(app: AppItem, cubToken: String): List<PreviewItem> {
    val cleanToken = cubToken.trim()
    if (cleanToken.isEmpty()) return emptyList()
    val endpoints =
      listOf(
        "https://cub.red/api/bookmarks/all",
        "https://cub.best/api/bookmarks/all",
        "https://cub.black/api/bookmarks/all",
      )
    for (url in endpoints) {
      val parsed =
        runCatching {
          val req =
            Request.Builder()
              .url(url)
              .header("token", cleanToken)
              .header("content-type", "application/json")
              .header("User-Agent", "Mozilla/5.0 (Linux; Android TV) Vitur/1.0")
              .build()
          httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return@runCatching emptyList()
            val body = resp.body?.string().orEmpty()
            parseCubBookmarksJson(body, app)
          }
        }.getOrDefault(emptyList())
      if (parsed.isNotEmpty()) return parsed
    }
    return emptyList()
  }

  private fun extractYouTubeVideoId(uriStr: String?): String? {
    if (uriStr.isNullOrBlank()) return null
    val match =
      Regex("""(?:v=|youtu\.be/|/embed/|/shorts/)([A-Za-z0-9_-]{11})""").find(uriStr)
    return match?.groupValues?.getOrNull(1)
  }

  private suspend fun fetchYouTubeRssPreviews(
    app: AppItem,
    sourceId: String,
  ): List<PreviewItem> = coroutineScope {
    val channels =
      when (sourceId) {
        PreviewSourceOption.ID_POPULAR ->
          listOf(
            "UCq0OueAsdxH6b8nyAspwViw",
            "UCBJycsmduvYEL83R_U4JriQ",
            "UCXuqSBlHAE6Xw-yeJA0Tunw",
          )
        PreviewSourceOption.ID_RECOMMENDED ->
          listOf(
            "UCsXVk37bltHxD1rDPwtNM8Q",
            "UC295-Dw_tDNtZXFeAPAW6Aw",
            "UCddiUEpeqJcYeBxX1IVBKvQ",
            "UCW2oY5w9vX7e9v9w2k8w8Zg",
          )
        else ->
          listOf(
            "UCq0OueAsdxH6b8nyAspwViw",
            "UC295-Dw_tDNtZXFeAPAW6Aw",
            "UCsXVk37bltHxD1rDPwtNM8Q",
            "UCBJycsmduvYEL83R_U4JriQ",
            "UCXuqSBlHAE6Xw-yeJA0Tunw",
          )
      }

    val buckets =
      channels
        .map { channelId ->
          async(Dispatchers.IO) {
            val xml =
              runCatching {
                  val req =
                    Request.Builder()
                      .url("https://www.youtube.com/feeds/videos.xml?channel_id=$channelId")
                      .header("User-Agent", "Mozilla/5.0")
                      .build()
                  httpClient.newCall(req).execute().use { resp ->
                    if (resp.isSuccessful) resp.body?.string() else null
                  }
                }
                .getOrNull() ?: return@async emptyList()
            parseYouTubeEntries(xml = xml, app = app, maxEntries = 5)
          }
        }
        .awaitAll()

    buckets.flatten().distinctBy { it.id }.shuffled()
  }

  private fun parseYouTubeEntries(
    xml: String,
    app: AppItem,
    maxEntries: Int,
  ): List<PreviewItem> =
    runCatching {
        val factory = XmlPullParserFactory.newInstance()
        val parser = factory.newPullParser()
        parser.setInput(xml.reader())

        val results = mutableListOf<PreviewItem>()
        var inEntry = false
        var tag = ""
        var title = ""
        var author = ""
        var videoId = ""
        var link = ""
        var thumb = ""

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && results.size < maxEntries) {
          when (event) {
            XmlPullParser.START_TAG -> {
              tag = parser.name
              if (tag == "entry") {
                inEntry = true
                title = ""
                author = ""
                videoId = ""
                link = ""
                thumb = ""
              } else if (inEntry) {
                if (tag == "link") {
                  val href = parser.getAttributeValue(null, "href")
                  if (!href.isNullOrBlank()) link = href
                } else if (tag == "media:thumbnail" || tag == "thumbnail") {
                  val url = parser.getAttributeValue(null, "url")
                  if (!url.isNullOrBlank()) thumb = url
                }
              }
            }
            XmlPullParser.TEXT -> {
              if (inEntry) {
                val text = parser.text?.trim().orEmpty()
                if (text.isNotEmpty()) {
                  when (tag) {
                    "title" -> if (title.isEmpty()) title = text
                    "name" -> if (author.isEmpty()) author = text
                    "yt:videoId", "videoId" -> if (videoId.isEmpty()) videoId = text
                  }
                }
              }
            }
            XmlPullParser.END_TAG -> {
              if (parser.name == "entry" && inEntry) {
                if (title.isNotBlank() && videoId.isNotBlank()) {
                  val watchUrl = link.ifBlank { "https://www.youtube.com/watch?v=$videoId" }
                  val hdThumb = "https://i.ytimg.com/vi/$videoId/hq720.jpg"
                  val fallbackThumb =
                    thumb.ifBlank { "https://i.ytimg.com/vi/$videoId/hqdefault.jpg" }
                  results.add(
                    PreviewItem(
                      id = "yt_$videoId",
                      appId = app.id,
                      title = title,
                      subtitle = "${author.ifBlank { app.title }} • ${app.title}",
                      badge = "HD",
                      imageUrl = hdThumb,
                      fallbackImageUrl = fallbackThumb,
                      videoUrl = null,
                      youtubeVideoId = videoId,
                      intentUri = watchUrl,
                      targetPackage = app.packageName,
                      accentStartHex = 0xFF1F2937,
                      accentEndHex = 0xFFDC2626,
                      artKind = PreviewArtKind.FIREPLACE,
                    )
                  )
                }
                inEntry = false
              }
            }
          }
          event = parser.next()
        }
        results
      }
      .getOrDefault(emptyList())

  private fun extractItunesVideoLink(item: JSONObject): String? {
    val linksArray = item.optJSONArray("link")
    if (linksArray != null) {
      for (j in 0 until linksArray.length()) {
        val linkObj = linksArray.optJSONObject(j) ?: continue
        val attrs = linkObj.optJSONObject("attributes")
        val type = attrs?.optString("type").orEmpty()
        val href = attrs?.optString("href").orEmpty()
        val rel = attrs?.optString("rel").orEmpty()
        val assetType = attrs?.optString("im:assetType").orEmpty()
        if (
          href.isNotBlank() &&
            (type.startsWith("video/") ||
              href.contains(".m4v", ignoreCase = true) ||
              href.contains(".mp4", ignoreCase = true) ||
              rel == "enclosure" ||
              assetType == "preview")
        ) {
          return href
        }
      }
    } else {
      val singleLink = item.optJSONObject("link")
      if (singleLink != null) {
        val attrs = singleLink.optJSONObject("attributes")
        val type = attrs?.optString("type").orEmpty()
        val href = attrs?.optString("href").orEmpty()
        if (href.isNotBlank() && (type.startsWith("video/") || href.contains(".m4v", true) || href.contains(".mp4", true))) {
          return href
        }
      }
    }
    return null
  }

  private fun parseItunesMoviesFeed(
    url: String,
    app: AppItem,
    sourceId: String,
    idPrefix: String = "rss",
  ): List<PreviewItem> =
    runCatching {
        val req =
          Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0")
            .build()
        val body =
          httpClient.newCall(req).execute().use { resp ->
            if (resp.isSuccessful) resp.body?.string() else null
          } ?: return@runCatching emptyList()

        val feed = JSONObject(body).optJSONObject("feed") ?: return@runCatching emptyList()
        val entries = feed.optJSONArray("entry") ?: return@runCatching emptyList()
        if (entries.length() == 0) return@runCatching emptyList()

        val indices = (0 until entries.length()).toList()
        val sliced =
          when (sourceId) {
            PreviewSourceOption.ID_NEW -> indices.reversed()
            PreviewSourceOption.ID_POPULAR -> indices
            else -> indices.shuffled()
          }

        buildList {
          for (idx in sliced) {
            val item = entries.getJSONObject(idx)
            val title = item.optJSONObject("im:name")?.optString("label").orEmpty()
            if (title.isBlank()) continue
            val genre =
              item.optJSONObject("category")?.optJSONObject("attributes")?.optString("label")
                ?: app.categoryLabel
            val release =
              item.optJSONObject("im:releaseDate")?.optJSONObject("attributes")?.optString("label")
                ?: ""
            val images = item.optJSONArray("im:image")
            val rawImageUrl =
              if (images != null && images.length() > 0) {
                images.getJSONObject(images.length() - 1).optString("label")
              } else null
            val hdImageUrl =
              rawImageUrl?.replace(Regex("""\d+x\d+bb"""), "600x600bb")
                ?.replace("170x170", "600x600")
            val previewVideoUrl = extractItunesVideoLink(item)

            add(
              PreviewItem(
                id = "movie_${app.id}_${idPrefix}_$idx",
                appId = app.id,
                title = title,
                subtitle =
                  listOf(genre, release)
                    .filter { it.isNotBlank() }
                    .joinToString(" • "),
                badge = "TRAILER",
                imageUrl = hdImageUrl,
                fallbackImageUrl = rawImageUrl,
                videoUrl = previewVideoUrl,
                targetPackage = app.packageName,
                accentStartHex = 0xFF172554,
                accentEndHex = 0xFF0284C7,
                artKind = PreviewArtKind.CINEMA_A,
              )
            )
          }
        }
      }
      .getOrDefault(emptyList())

  internal fun normalizeTitleForMatch(raw: String): String =
    runCatching {
      var cleaned =
        raw
          .replace(BRACKETED_SECTIONS_REGEX, " ")
          .replace(MOVIE_NOISE_TAGS_REGEX, " ")
          .replace(SEASON_TAG_REGEX, " ")
          .replace(TRAILING_YEAR_REGEX, "$1")
          .lowercase(Locale.ROOT)
          .replace('ё', 'е')
          .replace(NON_ALNUM_REGEX, " ")
          .replace(MULTI_SPACE_REGEX, " ")
          .trim()

      cleaned =
        cleaned
          .replace(PART_ONE_REGEX, " $1 1")
          .replace(PART_TWO_REGEX, " $1 2")
          .replace(PART_THREE_REGEX, " $1 3")
          .replace(PART_FOUR_REGEX, " $1 4")
          .replace(ROMAN_TWO_REGEX, " 2")
          .replace(ROMAN_THREE_REGEX, " 3")
          .replace(ROMAN_FOUR_REGEX, " 4")

      cleaned.replace(MULTI_SPACE_REGEX, " ").trim()
    }.getOrElse {
      raw.lowercase(Locale.ROOT).trim()
    }

  internal fun isMovieTitleMatch(queryTitle: String, candidateTitle: String): Boolean =
    runCatching {
      val qNorm = normalizeTitleForMatch(queryTitle)
      val cSegments =
        candidateTitle
          .split('/')
          .map { normalizeTitleForMatch(it) }
          .filter { it.length >= 2 }
      if (qNorm.length < 2 || cSegments.isEmpty()) return@runCatching false

      val qDigits = DIGITS_REGEX.findAll(qNorm).map { it.value }.toList()
      val qTokens = qNorm.split(' ').filter { it.isNotBlank() }

      cSegments.any { cNorm ->
        val cDigits = DIGITS_REGEX.findAll(cNorm).map { it.value }.toList()
        if (qDigits != cDigits) return@any false
        if (qNorm == cNorm) return@any true
        val cTokens = cNorm.split(' ').filter { it.isNotBlank() }
        qTokens.isNotEmpty() && qTokens == cTokens
      }
    }.getOrDefault(false)

  private fun cleanLookupSegment(raw: String): String =
    runCatching {
      raw
        .replace(BRACKETED_SECTIONS_REGEX, " ")
        .replace(LOOKUP_NOISE_TAGS_REGEX, " ")
        .replace(TRAILING_YEAR_REGEX, "$1")
        .replace(MULTI_SPACE_REGEX, " ")
        .trim()
        .take(64)
    }.getOrElse {
      raw.trim().take(64)
    }

  private data class TrailerQueryOutcome(
    val url: String?,
    val hadHttpError: Boolean,
  )

  private suspend fun queryItunesTrailerForSegment(
    segment: String,
    country: String,
    yearHint: String?,
  ): TrailerQueryOutcome {
    val encoded = URLEncoder.encode(segment, "UTF-8")
    val langParam = if (country == "ru") "&lang=ru_ru" else ""
    val url =
      "https://itunes.apple.com/search?term=$encoded&country=$country&media=all&limit=12$langParam"

    for (attempt in 0..1) {
      val outcome =
        itunesSearchSemaphore.withPermit {
          runCatching {
            val req =
              Request.Builder()
                .url(url)
                .header("User-Agent", "Mozilla/5.0 (Linux; Android TV) ViturTV/1.1")
                .build()
            httpClient.newCall(req).execute().use { resp ->
              if (resp.code == 403 || resp.code == 429 || !resp.isSuccessful) {
                return@use TrailerQueryOutcome(url = null, hadHttpError = true)
              }
              val body = resp.body?.string().orEmpty()
              val results = JSONObject(body).optJSONArray("results")
                ?: return@use TrailerQueryOutcome(url = null, hadHttpError = false)
              var firstVerifiedPreview: String? = null
              for (i in 0 until results.length()) {
                val obj = results.optJSONObject(i) ?: continue
                val kind = obj.optString("kind").trim()
                if (kind != "feature-movie" && kind != "tv-episode") continue

                val preview = obj.optString("previewUrl").trim()
                if (preview.isBlank()) continue
                val trackName = obj.optString("trackName").trim()
                val censoredName = obj.optString("trackCensoredName").trim()
                val collectionName = obj.optString("collectionName").trim()
                val matches =
                  if (kind == "tv-episode") {
                    (collectionName.isNotEmpty() && isMovieTitleMatch(segment, collectionName)) ||
                      (trackName.isNotEmpty() && isMovieTitleMatch(segment, trackName))
                  } else {
                    (trackName.isNotEmpty() && isMovieTitleMatch(segment, trackName)) ||
                      (censoredName.isNotEmpty() && isMovieTitleMatch(segment, censoredName))
                  }
                if (!matches) continue

                val releaseDate = obj.optString("releaseDate").trim()
                if (!yearHint.isNullOrBlank() && releaseDate.startsWith(yearHint)) {
                  return@use TrailerQueryOutcome(url = preview, hadHttpError = false)
                }
                if (firstVerifiedPreview == null) {
                  firstVerifiedPreview = preview
                }
              }
              TrailerQueryOutcome(url = firstVerifiedPreview, hadHttpError = false)
            }
          }.getOrElse {
            TrailerQueryOutcome(url = null, hadHttpError = true)
          }
        }
      if (!outcome.hadHttpError || outcome.url != null || attempt == 1) {
        return outcome
      }
      delay(250L)
    }
    return TrailerQueryOutcome(url = null, hadHttpError = true)
  }

  private suspend fun resolveEnglishTitleViaWikipedia(
    cyrillicTitle: String,
    yearHint: String?,
  ): String? {
    val cacheKey = "${cyrillicTitle.lowercase(Locale.ROOT)}|${yearHint.orEmpty()}"
    ruToEnTitleCache[cacheKey]?.let { cached ->
      return cached.takeIf { it.isNotBlank() }
    }

    val queries =
      listOfNotNull(
        if (!yearHint.isNullOrBlank()) "$cyrillicTitle $yearHint фильм" else "$cyrillicTitle фильм",
        cyrillicTitle,
      ).distinct()

    var resolvedEn: String? = null
    var hadNetworkError = false

    for (searchTerm in queries) {
      val result =
        wikiSearchSemaphore.withPermit {
          runCatching {
            val encoded = URLEncoder.encode(searchTerm, "UTF-8")
            val apiUrl =
              "https://ru.wikipedia.org/w/api.php?action=query&format=json&redirects=1" +
                "&generator=search&gsrsearch=$encoded&gsrlimit=5" +
                "&prop=langlinks|categories&lllang=en&cllimit=20"
            val req =
              Request.Builder()
                .url(apiUrl)
                .header("User-Agent", "ViturTV/1.1 (Android TV Launcher)")
                .build()
            httpClient.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) {
                return@use null to true
              }
              val root = JSONObject(resp.body?.string().orEmpty())
              val pages = root.optJSONObject("query")?.optJSONObject("pages")
                ?: return@use null to false
              val keys = pages.keys()
              var fallbackCandidate: String? = null
              while (keys.hasNext()) {
                val page = pages.optJSONObject(keys.next()) ?: continue
                val pageTitle = page.optString("title").trim()
                if (pageTitle.isBlank()) continue
                if (!isMovieTitleMatch(cyrillicTitle, pageTitle)) continue

                val langlinks = page.optJSONArray("langlinks") ?: continue
                val enRaw = langlinks.optJSONObject(0)?.optString("*")?.trim().orEmpty()
                if (enRaw.isBlank()) continue
                val enClean =
                  enRaw
                    .replace(WIKI_MEDIA_PARENS_REGEX, "")
                    .replace(TRAILING_PARENS_REGEX, "")
                    .trim()
                if (enClean.length < 2) continue

                val titleLooksMedia =
                  pageTitle.contains("фильм", ignoreCase = true) ||
                    pageTitle.contains("сериал", ignoreCase = true) ||
                    pageTitle.contains("мультфильм", ignoreCase = true)
                val cats = page.optJSONArray("categories")
                var catsLookMedia = false
                if (cats != null) {
                  for (cIdx in 0 until cats.length()) {
                    val cTitle = cats.optJSONObject(cIdx)?.optString("title").orEmpty()
                    if (
                      cTitle.contains("фильм", ignoreCase = true) ||
                        cTitle.contains("сериал", ignoreCase = true) ||
                        cTitle.contains("мультфильм", ignoreCase = true)
                    ) {
                      catsLookMedia = true
                      break
                    }
                  }
                }
                if (titleLooksMedia || catsLookMedia) {
                  return@use enClean to false
                }
                if (fallbackCandidate == null) {
                  fallbackCandidate = enClean
                }
              }
              fallbackCandidate to false
            }
          }.getOrElse {
            null to true
          }
        }
      if (result.second) hadNetworkError = true
      if (!result.first.isNullOrBlank()) {
        resolvedEn = result.first
        break
      }
    }

    if (!hadNetworkError || resolvedEn != null) {
      ruToEnTitleCache[cacheKey] = resolvedEn.orEmpty()
    }
    return resolvedEn
  }

  private suspend fun lookupItunesMovieTrailer(rawTitle: String, yearHint: String? = null): String? {
    val segments =
      rawTitle
        .split('/', '|')
        .map { cleanLookupSegment(it) }
        .filter { it.length >= 2 }
        .distinct()
    if (segments.isEmpty()) return null

    val cacheKey = "${rawTitle.lowercase(Locale.ROOT).trim()}|${yearHint.orEmpty()}"
    titleTrailerCache[cacheKey]?.let { cached ->
      return cached.takeIf { it.isNotBlank() }
    }
    for (seg in segments) {
      normalizedTitleVideoCache[normalizeTitleForMatch(seg)]?.let { cached ->
        titleTrailerCache[cacheKey] = cached
        return cached
      }
    }

    var foundUrl: String? = null
    var hadTransientError = false

    suspend fun searchStore(term: String, country: String): String? {
      val outcome = queryItunesTrailerForSegment(term, country, yearHint)
      if (outcome.hadHttpError) hadTransientError = true
      return outcome.url
    }

    for (segment in segments) {
      val hasCyrillic = segment.any { it in '\u0400'..'\u04FF' }
      if (hasCyrillic) {
        foundUrl = searchStore(segment, "ru")
        if (foundUrl.isNullOrBlank()) {
          val enTitle = resolveEnglishTitleViaWikipedia(segment, yearHint)
          if (!enTitle.isNullOrBlank()) {
            foundUrl = searchStore(enTitle, "us")
          }
        }
      } else {
        foundUrl = searchStore(segment, "us") ?: searchStore(segment, "ru")
      }
      if (!foundUrl.isNullOrBlank()) break
    }

    if (!hadTransientError || !foundUrl.isNullOrBlank()) {
      titleTrailerCache[cacheKey] = foundUrl.orEmpty()
      if (!foundUrl.isNullOrBlank()) {
        val norm = normalizeTitleForMatch(rawTitle)
        if (norm.length >= 2) normalizedTitleVideoCache[norm] = foundUrl
      }
    }
    return foundUrl
  }

  private suspend fun enrichMovieTrailers(items: List<PreviewItem>): List<PreviewItem> =
    try {
      coroutineScope {
        val prePopulated = applyCachedTrailers(items)
        if (prePopulated.all { !it.videoUrl.isNullOrBlank() }) return@coroutineScope prePopulated

        val resolvedDeferred =
          prePopulated.mapIndexed { idx, item ->
            async(Dispatchers.IO) {
              try {
                val isActionTip = item.intentUri?.startsWith("vitur://") == true
                if (!item.videoUrl.isNullOrBlank() || isActionTip || idx >= 20) {
                  item
                } else {
                  val yearHint = YEAR_HINT_REGEX.find("${item.title} ${item.subtitle}")?.value
                  val exact = lookupItunesMovieTrailer(item.title, yearHint)
                  if (!exact.isNullOrBlank()) {
                    item.copy(
                      videoUrl = exact,
                      badge = item.badge ?: "TRAILER",
                    )
                  } else {
                    item
                  }
                }
              } catch (ce: CancellationException) {
                throw ce
              } catch (_: Throwable) {
                item
              }
            }
          }
        resolvedDeferred.awaitAll()
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      items
    }

  internal fun isMovieCarouselApp(app: AppItem): Boolean =
    app.presetKey == "lampa" ||
      app.presetKey == "kinopoisk" ||
      app.presetKey == "hdrezka" ||
      app.title.contains("кинопоиск", ignoreCase = true) ||
      app.title.contains("kinopoisk", ignoreCase = true) ||
      app.title.contains("lampa", ignoreCase = true) ||
      app.title.contains("лампа", ignoreCase = true) ||
      app.title.contains("hdrezka", ignoreCase = true) ||
      app.title.contains("rezka", ignoreCase = true) ||
      app.title.contains("резка", ignoreCase = true) ||
      app.packageName?.contains("hdrezka", ignoreCase = true) == true ||
      app.packageName?.contains("rezka", ignoreCase = true) == true

  private data class CuratedMovieHit(
    val ruTitle: String,
    val enTitle: String,
    val genre: String,
    val year: String,
    val accentStartHex: Long = 0xFF172554,
    val accentEndHex: Long = 0xFF0284C7,
  )

  private data class ItunesResolvedMovie(
    val previewUrl: String?,
    val artworkUrl: String?,
    val hadHttpError: Boolean,
  )

  private suspend fun queryItunesMovieEntry(
    term: String,
    country: String,
    yearHint: String?,
  ): ItunesResolvedMovie {
    val encoded = URLEncoder.encode(term, "UTF-8")
    val langParam = if (country == "ru") "&lang=ru_ru" else ""
    val url =
      "https://itunes.apple.com/search?term=$encoded&country=$country&media=movie&entity=movie&limit=8$langParam"
    return itunesSearchSemaphore.withPermit {
      runCatching {
        val req =
          Request.Builder()
            .url(url)
            .header("User-Agent", "Mozilla/5.0 (Linux; Android TV) ViturTV/1.2")
            .build()
        httpClient.newCall(req).execute().use { resp ->
          if (resp.code == 403 || resp.code == 429 || !resp.isSuccessful) {
            return@use ItunesResolvedMovie(null, null, hadHttpError = true)
          }
          val body = resp.body?.string().orEmpty()
          val results = JSONObject(body).optJSONArray("results")
            ?: return@use ItunesResolvedMovie(null, null, hadHttpError = false)
          var bestPreview: String? = null
          var bestArtwork: String? = null
          for (i in 0 until results.length()) {
            val obj = results.optJSONObject(i) ?: continue
            val trackName = obj.optString("trackName").trim()
            val censoredName = obj.optString("trackCensoredName").trim()
            val matches =
              (trackName.isNotEmpty() && isMovieTitleMatch(term, trackName)) ||
                (censoredName.isNotEmpty() && isMovieTitleMatch(term, censoredName))
            if (!matches) continue
            val preview = obj.optString("previewUrl").trim().takeIf { it.isNotBlank() }
            val rawArt = obj.optString("artworkUrl100").trim().takeIf { it.isNotBlank() }
            val hdArt = rawArt?.replace(Regex("""\d+x\d+bb"""), "600x600bb")
            val releaseDate = obj.optString("releaseDate").trim()
            if (preview != null && !yearHint.isNullOrBlank() && releaseDate.startsWith(yearHint)) {
              return@use ItunesResolvedMovie(preview, hdArt, hadHttpError = false)
            }
            if (bestPreview == null && preview != null) {
              bestPreview = preview
              bestArtwork = hdArt
            } else if (bestArtwork == null && hdArt != null) {
              bestArtwork = hdArt
            }
          }
          ItunesResolvedMovie(bestPreview, bestArtwork, hadHttpError = false)
        }
      }.getOrElse {
        ItunesResolvedMovie(null, null, hadHttpError = true)
      }
    }
  }

  private suspend fun fetchCuratedMoviePreviews(
    app: AppItem,
    sourceId: String,
    showTrailers: Boolean,
  ): List<PreviewItem> =
    coroutineScope {
      val ordered =
        when (sourceId) {
          PreviewSourceOption.ID_NEW -> CURATED_MOVIE_CATALOG_2025_2026.sortedByDescending { it.year }
          PreviewSourceOption.ID_POPULAR -> CURATED_MOVIE_CATALOG_2025_2026
          else -> CURATED_MOVIE_CATALOG_2025_2026.shuffled()
        }.take(16)

      ordered.mapIndexed { idx, hit ->
        async(Dispatchers.IO) {
          runCatching {
            val ruEntry =
              if (hit.ruTitle.any { it in '\u0400'..'\u04FF' }) {
                queryItunesMovieEntry(hit.ruTitle, "ru", hit.year)
              } else {
                ItunesResolvedMovie(null, null, hadHttpError = false)
              }
            val usEntry =
              if (ruEntry.previewUrl.isNullOrBlank() || ruEntry.artworkUrl.isNullOrBlank()) {
                queryItunesMovieEntry(hit.enTitle, "us", hit.year)
              } else {
                ItunesResolvedMovie(null, null, hadHttpError = false)
              }
            val previewUrl = ruEntry.previewUrl ?: usEntry.previewUrl
            val artworkUrl = ruEntry.artworkUrl ?: usEntry.artworkUrl
            if (showTrailers && previewUrl.isNullOrBlank()) return@runCatching null
            if (artworkUrl.isNullOrBlank()) return@runCatching null
            PreviewItem(
              id = "curated_${app.id}_${hit.year}_${idx}_${normalizeTitleForMatch(hit.enTitle).replace(' ', '_')}",
              appId = app.id,
              title = hit.ruTitle,
              subtitle = "${hit.genre} • ${hit.year}",
              badge = if (!previewUrl.isNullOrBlank()) "TRAILER" else "ХИТ ${hit.year}",
              imageUrl = artworkUrl,
              fallbackImageUrl = artworkUrl.replace("600x600bb", "300x300bb"),
              videoUrl = if (showTrailers) previewUrl else null,
              targetPackage = app.packageName,
              accentStartHex = hit.accentStartHex,
              accentEndHex = hit.accentEndHex,
              artKind = when (idx % 3) {
                0 -> PreviewArtKind.CINEMA_A
                1 -> PreviewArtKind.CINEMA_B
                else -> PreviewArtKind.CINEMA_C
              },
            )
          }.getOrNull()
        }
      }.awaitAll().filterNotNull()
    }

  private suspend fun fetchTopMoviesFeedPreviews(
    app: AppItem,
    sourceId: String,
    showTrailers: Boolean = true,
  ): List<PreviewItem> =
    try {
      coroutineScope {
        val curatedDeferred =
          async(Dispatchers.IO) {
            fetchCuratedMoviePreviews(app = app, sourceId = sourceId, showTrailers = showTrailers)
          }
        val ruDeferred =
          async(Dispatchers.IO) {
            parseItunesMoviesFeed(
              url = "https://itunes.apple.com/ru/rss/topmovies/limit=30/json",
              app = app,
              sourceId = sourceId,
              idPrefix = "ru",
            )
          }
        val usDeferred =
          async(Dispatchers.IO) {
            parseItunesMoviesFeed(
              url = "https://itunes.apple.com/us/rss/topmovies/limit=30/json",
              app = app,
              sourceId = sourceId,
              idPrefix = "us",
            )
          }

        val curatedMovies = curatedDeferred.await()
        val ruMovies = ruDeferred.await()
        val usMovies = usDeferred.await()

        if (!showTrailers) {
          val combined =
            (curatedMovies + ruMovies + usMovies).distinctBy { normalizeTitleForMatch(it.title) }
          return@coroutineScope combined.distinctBy { it.id }.shuffled()
        }

        val enrichedRu =
          if (ruMovies.isNotEmpty()) {
            enrichMovieTrailers(ruMovies.take(12))
          } else {
            emptyList()
          }
        val verifiedRu = enrichedRu.filter { !it.videoUrl.isNullOrBlank() }

        val directUs = usMovies.filter { !it.videoUrl.isNullOrBlank() }
        val verifiedUs =
          if (directUs.isNotEmpty() || usMovies.isEmpty()) {
            directUs
          } else {
            enrichMovieTrailers(usMovies.take(14)).filter { !it.videoUrl.isNullOrBlank() }
          }

        val seenTitles = HashSet<String>()
        val combined =
          buildList {
            for (item in curatedMovies) {
              val key = normalizeTitleForMatch(item.title)
              if (seenTitles.add(key)) add(item)
            }
            for (ruItem in verifiedRu) {
              if (size >= 28) break
              val key = normalizeTitleForMatch(ruItem.title)
              if (seenTitles.add(key)) add(ruItem)
            }
            for (usItem in verifiedUs) {
              if (size >= 30) break
              val key = normalizeTitleForMatch(usItem.title)
              if (seenTitles.add(key)) add(usItem)
            }
          }

        if (combined.isNotEmpty()) {
          combined.distinctBy { it.id }.shuffled()
        } else {
          curatedMovies.ifEmpty { ruMovies.ifEmpty { usMovies } }.distinctBy { it.id }.shuffled()
        }
      }
    } catch (ce: CancellationException) {
      throw ce
    } catch (_: Throwable) {
      emptyList()
    }

  private fun buildHonestFallbackPreviews(
    app: AppItem,
    accessDenied: Boolean = false,
  ): List<PreviewItem> {
    if (app.presetKey == "smarttube") {
      return listOf(
        PreviewItem(
          id = "${app.id}_launch",
          appId = app.id,
          title = app.title,
          subtitle =
            if (accessDenied) {
              "Нет доступа к каналам ТВ — нажмите, чтобы разрешить READ_TV_LISTINGS"
            } else {
              "Нажмите OK, чтобы открыть SmartTube. Рекомендации включаются в настройках приложения."
            },
          badge = if (accessDenied) "ДОСТУП" else "SMARTTUBE",
          intentUri = if (accessDenied) "vitur://request_tv_access" else null,
          targetPackage = app.packageName,
          accentStartHex = 0xFF5C1515,
          accentEndHex = 0xFFB91C1C,
          artKind = PreviewArtKind.GENERIC,
          isEmptyFallback = true,
        )
      )
    }

    val subtitle =
      if (accessDenied) {
        "Доступ к каналам ТВ ограничен ОС — нажмите, чтобы настроить разрешение"
      } else {
        "Это приложение не публикует каналы предпросмотра для Android TV"
      }

    return listOf(
      PreviewItem(
        id = "${app.id}_launch",
        appId = app.id,
        title = app.title,
        subtitle = subtitle,
        badge = if (accessDenied) "ДОСТУП" else "ПРИЛОЖЕНИЕ",
        intentUri = if (accessDenied) "vitur://request_tv_access" else null,
        targetPackage = app.packageName,
        accentStartHex = 0xFF10243F,
        accentEndHex = 0xFF1D4ED8,
        artKind = PreviewArtKind.GENERIC,
        isEmptyFallback = true,
      )
    )
  }

  data class CameraPlaylistFetchResult(
    val entries: List<CameraEntry>,
    val fallbackResolution: StreamResolution,
  )

  fun buildStableCameraId(streamUrl: String, occurrenceIndex: Int = 0): String {
    val base = streamUrl.trim().substringBefore('?')
    return if (occurrenceIndex <= 0) base else "$base#$occurrenceIndex"
  }

  private fun inferStreamKindForUrl(streamUrl: String): StreamKind =
    if (streamUrl.contains(".m3u8", ignoreCase = true) ||
      (!streamUrl.endsWith(".mp4", ignoreCase = true) &&
        !streamUrl.endsWith(".webm", ignoreCase = true) &&
        !streamUrl.startsWith("rtsp://", ignoreCase = true))
    ) {
      StreamKind.EXOPLAYER_HLS
    } else {
      StreamKind.EXOPLAYER_MEDIA
    }

  suspend fun probeCameraPlaylist(url: String): CameraPlaylistFetchResult =
    withContext(Dispatchers.IO) {
      val trimmed = url.trim()
      if (trimmed.isEmpty()) {
        return@withContext CameraPlaylistFetchResult(
          entries = emptyList(),
          fallbackResolution =
            StreamResolution(
              url = trimmed,
              kind = StreamKind.ERROR,
              errorMessage = "URL камеры не задан",
            ),
        )
      }

      if (trimmed.startsWith("rtsp://", ignoreCase = true) ||
        trimmed.endsWith(".mp4", ignoreCase = true) ||
        trimmed.endsWith(".webm", ignoreCase = true) ||
        trimmed.endsWith(".ts", ignoreCase = true)
      ) {
        val entry = CameraEntry(id = buildStableCameraId(trimmed), title = "Камера 1", streamUrl = trimmed)
        return@withContext CameraPlaylistFetchResult(
          entries = listOf(entry),
          fallbackResolution =
            StreamResolution(
              url = trimmed,
              kind = StreamKind.EXOPLAYER_MEDIA,
              contentType = "video/stream",
            ),
        )
      }

      if (trimmed.contains(".m3u8", ignoreCase = true)) {
        val entry = CameraEntry(id = buildStableCameraId(trimmed), title = "Камера 1", streamUrl = trimmed)
        return@withContext CameraPlaylistFetchResult(
          entries = listOf(entry),
          fallbackResolution =
            StreamResolution(
              url = trimmed,
              kind = StreamKind.EXOPLAYER_HLS,
              contentType = "application/vnd.apple.mpegurl",
            ),
        )
      }

      runCatching {
          val request =
            Request.Builder()
              .url(trimmed)
              .cacheControl(CacheControl.FORCE_NETWORK)
              .header("User-Agent", "Mozilla/5.0 (Linux; Android TV) AeroTV/1.0")
              .header("Accept", "*/*")
              .header("Cache-Control", "no-cache")
              .get()
              .build()

          httpClient.newCall(request).execute().use { response ->
            val contentType = response.header("Content-Type")?.lowercase().orEmpty()
            val finalUrl = response.request.url.toString()

            val source = response.body?.source()
            val peekedBytes =
              if (source != null) {
                val peek = source.peek()
                peek.request(262_144L)
                val size = minOf(peek.buffer.size, 262_144L)
                peek.buffer.clone().readByteArray(size)
              } else {
                ByteArray(0)
              }
            val snippet = String(peekedBytes, Charsets.UTF_8)
            val trimmedSnippet = snippet.trimStart('\uFEFF', ' ', '\t', '\r', '\n')

            if (!trimmedSnippet.contains("#EXT-X-") &&
              (trimmedSnippet.startsWith("#EXTM3U", ignoreCase = true) ||
                trimmedSnippet.contains("#EXTINF:", ignoreCase = true) ||
                contentType.contains("mpegurl") ||
                contentType.contains("x-m3u"))
            ) {
              val playlist = parseCameraPlaylist(trimmedSnippet, finalUrl)
              if (playlist.isNotEmpty()) {
                val first = playlist.first()
                return@use CameraPlaylistFetchResult(
                  entries = playlist,
                  fallbackResolution =
                    StreamResolution(
                      url = first.streamUrl,
                      kind = inferStreamKindForUrl(first.streamUrl),
                      contentType = "application/vnd.apple.mpegurl",
                    ),
                )
              }
            }

            val resolved = parseStreamResponse(snippet = snippet, contentType = contentType, finalUrl = finalUrl)
            val entries =
              if (resolved.kind != StreamKind.ERROR && resolved.url.isNotBlank()) {
                listOf(
                  CameraEntry(
                    id = buildStableCameraId(resolved.url),
                    title = "Камера 1",
                    streamUrl = resolved.url,
                  )
                )
              } else {
                emptyList()
              }
            CameraPlaylistFetchResult(entries = entries, fallbackResolution = resolved)
          }
        }
        .getOrElse { err ->
          CameraPlaylistFetchResult(
            entries = emptyList(),
            fallbackResolution =
              StreamResolution(
                url = trimmed,
                kind = StreamKind.ERROR,
                errorMessage = "Не удалось получить поток камеры: ${err.localizedMessage ?: "ошибка сети"}",
              ),
          )
        }
    }

  fun parseCameraPlaylist(body: String, baseUrl: String): List<CameraEntry> {
    val base = baseUrl.toHttpUrlOrNull()
    val entries = mutableListOf<CameraEntry>()
    val idOccurrences = HashMap<String, Int>()
    var pendingTitle: String? = null

    for (rawLine in body.lineSequence()) {
      val line = rawLine.trim()
      if (line.isEmpty()) continue
      if (line.startsWith("#EXTINF:", ignoreCase = true)) {
        val commaIdx = line.indexOf(',')
        pendingTitle =
          if (commaIdx >= 0) {
            line.substring(commaIdx + 1).trim().takeIf { it.isNotEmpty() }
          } else {
            null
          }
        continue
      }
      if (line.startsWith("#")) continue

      val streamUrl =
        if (line.startsWith("http://", true) ||
          line.startsWith("https://", true) ||
          line.startsWith("rtsp://", true)
        ) {
          line
        } else {
          base?.resolve(line)?.toString()
        }

      if (streamUrl.isNullOrBlank()) {
        pendingTitle = null
        continue
      }

      val baseId = buildStableCameraId(streamUrl)
      val count = idOccurrences[baseId] ?: 0
      idOccurrences[baseId] = count + 1
      val stableId = buildStableCameraId(streamUrl, count)
      val title = pendingTitle ?: "Камера ${entries.size + 1}"
      pendingTitle = null

      entries.add(CameraEntry(id = stableId, title = title, streamUrl = streamUrl))
    }

    return entries
  }

  suspend fun probeCameraStream(url: String): StreamResolution =
    probeCameraPlaylist(url).fallbackResolution

  fun parseStreamResponse(snippet: String, contentType: String, finalUrl: String): StreamResolution {
    val trimmedSnippet = snippet.trimStart('\uFEFF', ' ', '\t', '\r', '\n')

    return when {
      trimmedSnippet.contains("#EXT-X-") -> {
        StreamResolution(
          url = finalUrl,
          kind = StreamKind.EXOPLAYER_HLS,
          contentType = contentType.ifBlank { "application/vnd.apple.mpegurl" },
        )
      }
      trimmedSnippet.startsWith("#EXTM3U", ignoreCase = true) ||
        contentType.contains("mpegurl") ||
        contentType.contains("x-m3u") -> {
        val extractedUrl = extractFirstStreamUrlFromM3u(trimmedSnippet, finalUrl)
        if (extractedUrl != null) {
          val kind =
            if (extractedUrl.contains(".m3u8", ignoreCase = true) ||
              !extractedUrl.endsWith(".mp4", ignoreCase = true)
            ) {
              StreamKind.EXOPLAYER_HLS
            } else {
              StreamKind.EXOPLAYER_MEDIA
            }
          StreamResolution(
            url = extractedUrl,
            kind = kind,
            contentType = "application/vnd.apple.mpegurl",
          )
        } else {
          StreamResolution(
            url = finalUrl,
            kind = StreamKind.EXOPLAYER_HLS,
            contentType = contentType.ifBlank { "application/vnd.apple.mpegurl" },
          )
        }
      }
      contentType.contains("mp4") ||
        contentType.contains("webm") ||
        contentType.contains("video/") ||
        contentType.contains("mp2t") -> {
        StreamResolution(
          url = finalUrl,
          kind = StreamKind.EXOPLAYER_MEDIA,
          contentType = contentType,
        )
      }
      else -> {
        val embeddedM3u8 =
          Regex("""https?://[^\s"'<>\\]+\.m3u8[^\s"'<>\\]*""", RegexOption.IGNORE_CASE)
            .find(trimmedSnippet)
            ?.value
        if (embeddedM3u8 != null) {
          StreamResolution(
            url = embeddedM3u8,
            kind = StreamKind.EXOPLAYER_HLS,
            contentType = "application/vnd.apple.mpegurl",
          )
        } else {
          StreamResolution(
            url = finalUrl,
            kind = StreamKind.WEB_PLAYER,
            contentType = contentType,
          )
        }
      }
    }
  }

  fun extractFirstStreamUrlFromM3u(body: String, baseUrl: String): String? {
    val base = baseUrl.toHttpUrlOrNull()
    val lines = body.lineSequence().map { it.trim() }
    for (line in lines) {
      if (line.isEmpty() || line.startsWith("#")) continue
      if (line.startsWith("http://", true) ||
        line.startsWith("https://", true) ||
        line.startsWith("rtsp://", true)
      ) {
        return line
      }
      val resolved = base?.resolve(line)?.toString()
      if (resolved != null) return resolved
    }
    return null
  }

  suspend fun fetchWeather(city: String): WeatherInfo =
    withContext(Dispatchers.IO) {
      val cleanCity = city.trim().ifEmpty { LauncherDefaults.DEFAULT_WEATHER_CITY }
      runCatching {
          val encodedCity = URLEncoder.encode(cleanCity, "UTF-8")
          val geoReq =
            Request.Builder()
              .url(
                "https://geocoding-api.open-meteo.com/v1/search?name=$encodedCity&count=1&language=ru&format=json"
              )
              .build()
          val geoJson =
            httpClient.newCall(geoReq).execute().use { resp ->
              if (!resp.isSuccessful) return@runCatching null
              JSONObject(resp.body?.string().orEmpty())
            } ?: return@runCatching null

          val results = geoJson.optJSONArray("results")
          if (results == null || results.length() == 0) return@runCatching null
          val first = results.getJSONObject(0)
          val lat = first.getDouble("latitude")
          val lon = first.getDouble("longitude")
          val resolvedName = first.optString("name", cleanCity)

          val weatherReq =
            Request.Builder()
              .url(
                "https://api.open-meteo.com/v1/forecast?latitude=$lat&longitude=$lon" +
                  "&current=temperature_2m,apparent_temperature,relative_humidity_2m,wind_speed_10m,weather_code,pressure_msl,cloud_cover" +
                  "&hourly=temperature_2m,weather_code,precipitation_probability,wind_speed_10m" +
                  "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,wind_speed_10m_max,uv_index_max,sunrise,sunset" +
                  "&wind_speed_unit=ms&forecast_days=7&timezone=auto"
              )
              .build()
          val weatherJson =
            httpClient.newCall(weatherReq).execute().use { resp ->
              if (!resp.isSuccessful) return@runCatching null
              JSONObject(resp.body?.string().orEmpty())
            } ?: return@runCatching null

          val current = weatherJson.optJSONObject("current") ?: return@runCatching null
          val temp = Math.round(current.optDouble("temperature_2m", -2.0)).toInt()
          val apparent = Math.round(current.optDouble("apparent_temperature", temp.toDouble())).toInt()
          val humidity = Math.round(current.optDouble("relative_humidity_2m", 78.0)).toInt().coerceIn(0, 100)
          val windMs = Math.round(current.optDouble("wind_speed_10m", 4.0)).toInt().coerceAtLeast(0)
          val code = current.optInt("weather_code", 3)
          val pressureHpa = current.optDouble("pressure_msl", Double.NaN)
          val pressureMmHg =
            if (!pressureHpa.isNaN() && pressureHpa > 0.0) {
              Math.round(pressureHpa * 0.750062).toInt()
            } else {
              0
            }
          val cloudCoverRaw = current.optDouble("cloud_cover", Double.NaN)
          val cloudCoverPercent =
            if (!cloudCoverRaw.isNaN()) Math.round(cloudCoverRaw).toInt().coerceIn(0, 100) else -1

          val ruLocale = Locale.forLanguageTag("ru-RU")
          val dateFmt = SimpleDateFormat("d MMM", ruLocale)
          val dayFmt = SimpleDateFormat("EEEE", ruLocale)
          val ymdFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
          val nowHourFmt = SimpleDateFormat("yyyy-MM-dd'T'HH", Locale.US)

          val hourlyPoints = mutableListOf<WeatherHourPoint>()
          val hourlyObj = weatherJson.optJSONObject("hourly")
          if (hourlyObj != null) {
            val hTimes = hourlyObj.optJSONArray("time")
            val hTemps = hourlyObj.optJSONArray("temperature_2m")
            val hCodes = hourlyObj.optJSONArray("weather_code")
            val hPops = hourlyObj.optJSONArray("precipitation_probability")
            val hWinds = hourlyObj.optJSONArray("wind_speed_10m")
            if (hTimes != null && hTemps != null && hCodes != null) {
              val nowStr = nowHourFmt.format(Date())
              var startIdx = 0
              for (i in 0 until hTimes.length()) {
                val tStr = hTimes.optString(i)
                if (tStr >= nowStr) {
                  startIdx = i
                  break
                }
              }
              val startPop = hPops?.optInt(startIdx, 0)?.coerceIn(0, 100) ?: 0
              val startWind =
                hWinds?.optDouble(startIdx, Double.NaN)
                  ?.takeIf { !it.isNaN() }
                  ?.let { Math.round(it).toInt().coerceAtLeast(0) }
                  ?: windMs
              hourlyPoints.add(
                WeatherHourPoint(
                  time = "Сейчас",
                  temp = temp,
                  condition = weatherCodeToRussian(code),
                  pop = startPop,
                  windSpeedMs = startWind,
                )
              )
              var idx = startIdx + 3
              while (idx < hTimes.length() && hourlyPoints.size < 9) {
                val rawTime = hTimes.optString(idx)
                val label = rawTime.substringAfter('T', rawTime).take(5)
                val hTemp = Math.round(hTemps.optDouble(idx, temp.toDouble())).toInt()
                val hCode = hCodes.optInt(idx, code)
                val hPop = hPops?.optInt(idx, 0)?.coerceIn(0, 100) ?: 0
                val hWind =
                  hWinds?.optDouble(idx, Double.NaN)
                    ?.takeIf { !it.isNaN() }
                    ?.let { Math.round(it).toInt().coerceAtLeast(0) }
                    ?: -1
                hourlyPoints.add(
                  WeatherHourPoint(
                    time = label,
                    temp = hTemp,
                    condition = weatherCodeToRussian(hCode),
                    pop = hPop,
                    windSpeedMs = hWind,
                  )
                )
                idx += 3
              }
            }
          }

          val dailyPoints = mutableListOf<WeatherDayPoint>()
          val dailyObj = weatherJson.optJSONObject("daily")
          if (dailyObj != null) {
            val dTimes = dailyObj.optJSONArray("time")
            val dCodes = dailyObj.optJSONArray("weather_code")
            val dMax = dailyObj.optJSONArray("temperature_2m_max")
            val dMin = dailyObj.optJSONArray("temperature_2m_min")
            val dPop = dailyObj.optJSONArray("precipitation_probability_max")
            val dPrecipSum = dailyObj.optJSONArray("precipitation_sum")
            val dWindMax = dailyObj.optJSONArray("wind_speed_10m_max")
            val dUvMax = dailyObj.optJSONArray("uv_index_max")
            val dSunrise = dailyObj.optJSONArray("sunrise")
            val dSunset = dailyObj.optJSONArray("sunset")
            if (dTimes != null && dCodes != null && dMax != null && dMin != null) {
              for (i in 0 until minOf(7, dTimes.length())) {
                val parsedDate = runCatching { ymdFmt.parse(dTimes.optString(i)) }.getOrNull()
                val dayLabel =
                  when (i) {
                    0 -> "Сегодня"
                    1 -> "Завтра"
                    else ->
                      parsedDate?.let { dayFmt.format(it).replaceFirstChar { ch -> ch.uppercase(ruLocale) } }
                        ?: "День ${i + 1}"
                  }
                val dateLabel = parsedDate?.let { dateFmt.format(it).trimEnd('.') } ?: dTimes.optString(i)
                val maxT = Math.round(dMax.optDouble(i, temp.toDouble())).toInt()
                val minT = Math.round(dMin.optDouble(i, (temp - 3).toDouble())).toInt()
                val dCode = dCodes.optInt(i, code)
                val pop = dPop?.optInt(i, 10) ?: 10
                val precipRaw = dPrecipSum?.optDouble(i, 0.0) ?: 0.0
                val precipMm = if (!precipRaw.isNaN() && precipRaw > 0.0) precipRaw.toFloat() else 0f
                val windMaxRaw = dWindMax?.optDouble(i, Double.NaN) ?: Double.NaN
                val windMaxMs =
                  if (!windMaxRaw.isNaN()) Math.round(windMaxRaw).toInt().coerceAtLeast(0) else -1
                val uvRaw = dUvMax?.optDouble(i, Double.NaN) ?: Double.NaN
                val uvIndex = if (!uvRaw.isNaN() && uvRaw >= 0.0) uvRaw.toFloat() else -1f
                val sunriseRaw = dSunrise?.optString(i).orEmpty()
                val sunrise = Regex("""(\d{2}:\d{2})""").find(sunriseRaw)?.value.orEmpty()
                val sunsetRaw = dSunset?.optString(i).orEmpty()
                val sunset = Regex("""(\d{2}:\d{2})""").find(sunsetRaw)?.value.orEmpty()
                dailyPoints.add(
                  WeatherDayPoint(
                    dayName = dayLabel,
                    date = dateLabel,
                    tempMax = maxT,
                    tempMin = minT,
                    condition = weatherCodeToRussian(dCode),
                    pop = pop.coerceIn(0, 100),
                    windSpeedMs = windMaxMs,
                    precipMm = precipMm,
                    uvIndex = uvIndex,
                    sunrise = sunrise,
                    sunset = sunset,
                  )
                )
              }
            }
          }

          WeatherInfo(
            city = resolvedName,
            temperatureCelsius = temp,
            conditionText = weatherCodeToRussian(code),
            isLive = true,
            apparentCelsius = apparent,
            windSpeedMs = windMs,
            humidityPercent = humidity,
            pressureMmHg = pressureMmHg,
            cloudCoverPercent = cloudCoverPercent,
            hourly = hourlyPoints,
            daily = dailyPoints,
          )
        }
        .getOrNull() ?: WeatherInfo(city = cleanCity, temperatureCelsius = -2, conditionText = "Облачно", isLive = false)
    }

  private fun weatherCodeToRussian(code: Int): String =
    when (code) {
      0 -> "Ясно"
      1, 2 -> "Малооблачно"
      3 -> "Облачно"
      45, 48 -> "Туман"
      51, 53, 55, 56, 57 -> "Морось"
      61, 63, 65, 66, 67, 80, 81, 82 -> "Дождь"
      71, 73, 75, 77, 85, 86 -> "Снег"
      95, 96, 99 -> "Гроза"
      else -> "Облачно"
    }

  private companion object {
    val BRACKETED_SECTIONS_REGEX = Regex("""\([^)]*\)|\[[^\]]*\]|\{[^\}]*\}""")
    val MOVIE_NOISE_TAGS_REGEX =
      Regex("""(?:^|\s)(?:смотреть\s+онлайн|4k|uhd|full\s*hd|fhd|1080p|720p)(?=$|\s)""", RegexOption.IGNORE_CASE)
    val LOOKUP_NOISE_TAGS_REGEX =
      Regex("""(?:^|\s)(?:смотреть\s+онлайн|фильм|сериал|мультфильм|4k|uhd|fhd|1080p|720p)(?=$|\s)""", RegexOption.IGNORE_CASE)
    val SEASON_TAG_REGEX = Regex(""",?\s*(?:season|сезон)\s*\d+(?=$|\s)""", RegexOption.IGNORE_CASE)
    val TRAILING_YEAR_REGEX = Regex("""^(.+?\p{L}.*?)\s*[,•\-–—]?\s*(19\d\d|20\d\d)\s*$""", RegexOption.IGNORE_CASE)
    val NON_ALNUM_REGEX = Regex("""[^\p{L}\p{N}]+""")
    val MULTI_SPACE_REGEX = Regex("""\s+""")
    val DIGITS_REGEX = Regex("""\d+""")
    val PART_ONE_REGEX = Regex("""(?:^| )(часть|part) (первая|один|one|i)(?=$| )""")
    val PART_TWO_REGEX = Regex("""(?:^| )(часть|part) (вторая|два|two|ii)(?=$| )""")
    val PART_THREE_REGEX = Regex("""(?:^| )(часть|part) (третья|три|three|iii)(?=$| )""")
    val PART_FOUR_REGEX = Regex("""(?:^| )(часть|part) (четвертая|четыре|four|iv)(?=$| )""")
    val ROMAN_TWO_REGEX = Regex("""(?:^| )ii(?=$| )""")
    val ROMAN_THREE_REGEX = Regex("""(?:^| )iii(?=$| )""")
    val ROMAN_FOUR_REGEX = Regex("""(?:^| )iv(?=$| )""")
    val WIKI_MEDIA_PARENS_REGEX =
      Regex("""\s*\([^)]*(?:film|movie|series|miniseries|franchise|show|animated|TV)[^)]*\)\s*$""", RegexOption.IGNORE_CASE)
    val TRAILING_PARENS_REGEX = Regex("""\([^)]*\)\s*$""")
    val YEAR_HINT_REGEX = Regex("""\b(19\d\d|20\d\d)\b""")
    // Curated 2025-2026 hits for Kinopoisk, Lampa & HDRezka TV.
    // Video previews & high-res posters are resolved live from Apple iTunes Search API (no fake URLs).
    val CURATED_MOVIE_CATALOG_2025_2026 =
      listOf(
        CuratedMovieHit("Проект «Конец света»", "Project Hail Mary", "Фантастика", "2026", 0xFF0C1F38, 0xFF0284C7),
        CuratedMovieHit("Одиссея", "The Odyssey", "Приключения • Эпос", "2026", 0xFF1E293B, 0xFFB45309),
        CuratedMovieHit("Марти Великолепный", "Marty Supreme", "Драма • Комедия", "2025", 0xFF2E1065, 0xFFDB2777),
        CuratedMovieHit("Горничная", "The Housemaid", "Триллер", "2025", 0xFF18181B, 0xFF9F1239),
        CuratedMovieHit("Пять ночей с Фредди 2", "Five Nights at Freddy's 2", "Ужасы • Триллер", "2025", 0xFF1E1B4B, 0xFF7C3AED),
        CuratedMovieHit("Иллюзия обмана 3", "Now You See Me: Now You Don't", "Криминал • Триллер", "2025", 0xFF0F172A, 0xFF2563EB),
        CuratedMovieHit("28 лет спустя", "28 Years Later", "Ужасы • Триллер", "2025", 0xFF1C1917, 0xFFDC2626),
        CuratedMovieHit("Супермен", "Superman", "Фантастика • Экшен", "2025", 0xFF172554, 0xFFEF4444),
        CuratedMovieHit("Фантастическая четвёрка: Первые шаги", "The Fantastic Four: First Steps", "Фантастика", "2025", 0xFF0C4A6E, 0xFF38BDF8),
        CuratedMovieHit("Мир Юрского периода: Возрождение", "Jurassic World Rebirth", "Приключения • Экшен", "2025", 0xFF064E3B, 0xFF10B981),
        CuratedMovieHit("Формула-1", "F1", "Драма • Спорт", "2025", 0xFF111827, 0xFFF59E0B),
        CuratedMovieHit("Миссия невыполнима: Финальная расплата", "Mission: Impossible - The Final Reckoning", "Боевик", "2025", 0xFF0F172A, 0xFF0EA5E9),
        CuratedMovieHit("Балерина", "Ballerina", "Боевик • Триллер", "2025", 0xFF1F2937, 0xFFE11D48),
        CuratedMovieHit("Громовержцы*", "Thunderbolts*", "Экшен • Фантастика", "2025", 0xFF1E293B, 0xFFF97316),
        CuratedMovieHit("Как приручить дракона", "How to Train Your Dragon", "Фэнтези • Семейный", "2025", 0xFF065F46, 0xFF0284C7),
        CuratedMovieHit("Зверополис 2", "Zootopia 2", "Анимация • Комедия", "2025", 0xFF1D4ED8, 0xFFFACC15),
        CuratedMovieHit("Аватар: Пламя и пепел", "Avatar: Fire and Ash", "Фантастика • Эпос", "2025", 0xFF082F49, 0xFFEA580C),
        CuratedMovieHit("История игрушек 5", "Toy Story 5", "Анимация • Семейный", "2026", 0xFF1E3A8A, 0xFF22C55E),
        CuratedMovieHit("Мстители: Доктор Дум", "Avengers: Doomsday", "Фантастика • Экшен", "2026", 0xFF052E16, 0xFF16A34A),
        CuratedMovieHit("Майкл", "Michael", "Драма • Музыка", "2026", 0xFF18181B, 0xFFEAB308),
        CuratedMovieHit("Кракен", "Кракен", "Фантастика • Экшен", "2025", 0xFF0F172A, 0xFF0D9488),
        CuratedMovieHit("Батя 2. Дед", "Батя 2. Дед", "Комедия • Семейный", "2025", 0xFF431407, 0xFFF59E0B),
        CuratedMovieHit("Август", "Август", "Триллер • Драма", "2025", 0xFF1C1917, 0xFF64748B),
        CuratedMovieHit("Грешники", "Sinners", "Триллер • Ужасы", "2025", 0xFF450A0A, 0xFFD97706),
      )
  }
}
