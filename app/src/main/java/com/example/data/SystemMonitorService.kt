package com.example.data

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.ActivityManager
import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.net.TrafficStats
import android.net.Uri
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Process
import android.os.StatFs
import android.os.SystemClock
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Immutable
import com.example.ui.components.ViturImageLoader
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Immutable
data class SystemMonitorSnapshot(
  val totalRamMb: Long = 0L,
  val usedRamMb: Long = 0L,
  val availRamMb: Long = 0L,
  val usedPercent: Int = 0,
  val isLowMemory: Boolean = false,
  val cpuPercent: Int? = null,
  val cpuCores: Int = 1,
  val cpuAbi: String = "",
  val cpuTempCelsius: Float? = null,
  val tempSourceLabel: String = "Недоступно",
  val storageTotalBytes: Long = 0L,
  val storageUsedBytes: Long = 0L,
  val storageFreeBytes: Long = 0L,
  val storageUsedPercent: Int = 0,
  val network: NetworkConnectionInfo = NetworkConnectionInfo(),
  val networkRateBytesPerSec: Long? = null,
  val coverCacheBytes: Long = 0L,
  val iconsCacheBytes: Long = 0L,
  val deviceModel: String = "",
  val androidVersion: String = "",
  val uptimeMillis: Long = 0L,
  val hasUsageStatsAccess: Boolean = false,
  val activeBgAppsCount: Int = 0,
)

@Immutable
data class SystemMonitorState(
  val isOpen: Boolean = false,
  val snapshot: SystemMonitorSnapshot = SystemMonitorSnapshot(),
  val isCleaningRam: Boolean = false,
  val isClearingCovers: Boolean = false,
  val lastResultMessage: String? = null,
  val lastResultIsWarning: Boolean = false,
  val lastUpdatedLabel: String = "",
  val homeBoostCompleteTick: Int = 0,
  val lastHomeBoostFreedBytes: Long = 0L,
)

data class RamCleanupResult(
  val snapshot: SystemMonitorSnapshot,
  val freedBytes: Long,
  val cleanedTempBytes: Long,
  val killedTargetsCount: Int,
  val recentActiveCount: Int,
  val usedUsageStats: Boolean,
)

data class CoverCacheCleanupResult(
  val snapshot: SystemMonitorSnapshot,
  val freedBytes: Long,
)

class SystemMonitorService(
  context: Context,
  private val networkDiagnostics: NetworkDiagnosticsService,
) {
  private val appContext = context.applicationContext
  private val frozenPrefs by lazy(LazyThreadSafetyMode.PUBLICATION) {
    appContext.getSharedPreferences(FROZEN_PREFS_NAME, Context.MODE_PRIVATE)
  }

  @Volatile private var lastCpuTotal: Long = 0L
  @Volatile private var lastCpuIdle: Long = 0L
  @Volatile private var lastTrafficBytes: Long = -1L
  @Volatile private var lastTrafficTimeMs: Long = 0L

  private val imageCacheDir: File
    get() = File(appContext.cacheDir, "vitur_image_cache")

  private val carouselCacheDir: File
    get() = File(appContext.cacheDir, "vitur_carousel_cache")

  // Preserved on purpose when clearing covers so cold-start icons stay instant.
  private val iconCacheDir: File
    get() = File(appContext.filesDir, "vitur_icon_cache")

  private fun readFrozenPackages(): Set<String> =
    frozenPrefs.getStringSet(KEY_FROZEN_SET, emptySet()).orEmpty().toSet()

  fun hasUsageStatsAccess(): Boolean =
    runCatching {
      val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return@runCatching false
      val mode =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
          appOps.unsafeCheckOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            appContext.packageName,
          )
        } else {
          @Suppress("DEPRECATION")
          appOps.checkOpNoThrow(
            AppOpsManager.OPSTR_GET_USAGE_STATS,
            Process.myUid(),
            appContext.packageName,
          )
        }
      when (mode) {
        AppOpsManager.MODE_ALLOWED -> true
        AppOpsManager.MODE_DEFAULT -> {
          val usm = appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
          val now = System.currentTimeMillis()
          !usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 60_000L * 60L, now).isNullOrEmpty()
        }
        else -> false
      }
    }.getOrDefault(false)

  fun openUsageAccessSettings(): Boolean {
    val pkgUri = Uri.parse("package:${appContext.packageName}")
    val candidates =
      listOf(
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS, pkgUri),
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS),
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, pkgUri),
        Intent(Settings.ACTION_SETTINGS),
      )
    for (intent in candidates) {
      intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      val launched = runCatching { appContext.startActivity(intent); true }.getOrDefault(false)
      if (launched) return true
    }
    return false
  }

  private fun queryRecentBackgroundPackages(protectedSet: Set<String>): List<String> {
    if (!hasUsageStatsAccess()) return emptyList()
    return runCatching {
      val usm =
        appContext.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
          ?: return@runCatching emptyList()
      val now = System.currentTimeMillis()
      val windowMs = 4L * 60L * 60L * 1000L
      val lastCleanupMs = frozenPrefs.getLong(KEY_LAST_CLEANUP_TS, 0L)
      val cutoffMs = maxOf(now - windowMs, lastCleanupMs)
      val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - windowMs, now)
        .orEmpty()
      val selfPkg = appContext.packageName
      val pm = appContext.packageManager
      stats
        .filter { it.lastTimeUsed > cutoffMs && it.totalTimeInForeground > 0L }
        .sortedByDescending { it.lastTimeUsed }
        .map { it.packageName }
        .distinct()
        .filter { pkg ->
          if (pkg.isBlank() || pkg == selfPkg || pkg in protectedSet || isProtectedPackage(pkg)) {
            false
          } else {
            val ai = runCatching { pm.getApplicationInfo(pkg, 0) }.getOrNull()
            if (ai == null) {
              false
            } else {
              val isSystem =
                (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                  (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
              !isSystem
            }
          }
        }
    }.getOrDefault(emptyList())
  }

  private fun collectProtectedPackages(): Set<String> {
    val protected = LinkedHashSet<String>()
    protected.add(appContext.packageName)
    runCatching {
      val imm = appContext.getSystemService(Context.INPUT_METHOD_SERVICE) as? InputMethodManager
      imm?.enabledInputMethodList?.forEach { info ->
        info.packageName?.takeIf { it.isNotBlank() }?.let(protected::add)
      }
    }
    runCatching {
      val acc = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
      acc?.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        ?.forEach { info ->
          info.resolveInfo?.serviceInfo?.packageName?.takeIf { it.isNotBlank() }?.let(protected::add)
        }
    }
    return protected
  }

  fun readSnapshot(
    preReadMemInfo: ActivityManager.MemoryInfo? = null,
    includeCacheSizes: Boolean = true,
  ): SystemMonitorSnapshot {
    val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo =
      preReadMemInfo
        ?: ActivityManager.MemoryInfo().also { info -> am?.getMemoryInfo(info) }

    val totalBytes = memInfo.totalMem.coerceAtLeast(0L)
    val availBytes = memInfo.availMem.coerceAtLeast(0L).coerceAtMost(totalBytes)
    val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
    val totalMb = totalBytes / BYTES_PER_MB
    val availMb = availBytes / BYTES_PER_MB
    val usedMb = usedBytes / BYTES_PER_MB
    val usedPct =
      if (totalBytes > 0L) ((usedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0

    val cpuPct = readCpuUsagePercent()
    val cpuCores = Runtime.getRuntime().availableProcessors().coerceAtLeast(1)
    val cpuAbi = Build.SUPPORTED_ABIS?.firstOrNull().orEmpty()
    val (tempC, tempLabel) = if (includeCacheSizes) readRealTemperature() else (null to "Недоступно")

    val (stTotal, stUsed, stFree, stPct) = readInternalStorageStats()
    val netInfo =
      if (includeCacheSizes) {
        runCatching { networkDiagnostics.readConnectionInfo() }
          .getOrDefault(NetworkConnectionInfo())
      } else {
        NetworkConnectionInfo()
      }
    val netRateBps = if (includeCacheSizes) readNetworkRateBytesPerSec() else null
    val coversBytes =
      if (includeCacheSizes) {
        directorySizeBytes(imageCacheDir) + directorySizeBytes(carouselCacheDir)
      } else {
        0L
      }
    val iconsBytes = if (includeCacheSizes) directorySizeBytes(iconCacheDir) else 0L
    val usageAccess = hasUsageStatsAccess()
    val activeBgCount =
      if (includeCacheSizes && usageAccess) {
        queryRecentBackgroundPackages(collectProtectedPackages()).size
      } else {
        0
      }

    val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
    val model = Build.MODEL?.trim().orEmpty()
    val deviceModel =
      when {
        manufacturer.isNotEmpty() && model.startsWith(manufacturer, ignoreCase = true) -> model
        manufacturer.isNotEmpty() && model.isNotEmpty() -> "$manufacturer $model"
        else -> model.ifEmpty { manufacturer }
      }

    return SystemMonitorSnapshot(
      totalRamMb = totalMb,
      usedRamMb = usedMb,
      availRamMb = availMb,
      usedPercent = usedPct,
      isLowMemory = memInfo.lowMemory,
      cpuPercent = cpuPct,
      cpuCores = cpuCores,
      cpuAbi = cpuAbi,
      cpuTempCelsius = tempC,
      tempSourceLabel = tempLabel,
      storageTotalBytes = stTotal,
      storageUsedBytes = stUsed,
      storageFreeBytes = stFree,
      storageUsedPercent = stPct,
      network = netInfo,
      networkRateBytesPerSec = netRateBps,
      coverCacheBytes = coversBytes,
      iconsCacheBytes = iconsBytes,
      deviceModel = deviceModel,
      androidVersion = Build.VERSION.RELEASE.orEmpty(),
      uptimeMillis = SystemClock.elapsedRealtime().coerceAtLeast(0L),
      hasUsageStatsAccess = usageAccess,
      activeBgAppsCount = activeBgCount,
    )
  }

  private fun readNetworkRateBytesPerSec(): Long? {
    val rx = TrafficStats.getTotalRxBytes()
    val tx = TrafficStats.getTotalTxBytes()
    if (rx == TrafficStats.UNSUPPORTED.toLong() || tx == TrafficStats.UNSUPPORTED.toLong()) {
      return null
    }
    val total = (rx + tx).coerceAtLeast(0L)
    val nowMs = SystemClock.elapsedRealtime()
    val prevBytes = lastTrafficBytes
    val prevTimeMs = lastTrafficTimeMs
    lastTrafficBytes = total
    lastTrafficTimeMs = nowMs
    if (prevBytes < 0L || prevTimeMs <= 0L) return 0L
    val dtMs = (nowMs - prevTimeMs).coerceAtLeast(1L)
    val delta = (total - prevBytes).coerceAtLeast(0L)
    return (delta * 1000L) / dtMs
  }

  private data class StorageTuple(
    val total: Long,
    val used: Long,
    val free: Long,
    val usedPct: Int,
  )

  private fun readInternalStorageStats(): StorageTuple =
    runCatching {
      val stat = StatFs(Environment.getDataDirectory().path)
      val total = stat.totalBytes.coerceAtLeast(0L)
      val free = stat.availableBytes.coerceAtLeast(0L).coerceAtMost(total)
      val used = (total - free).coerceAtLeast(0L)
      val pct = if (total > 0L) ((used * 100L) / total).toInt().coerceIn(0, 100) else 0
      StorageTuple(total = total, used = used, free = free, usedPct = pct)
    }.getOrDefault(StorageTuple(0L, 0L, 0L, 0))

  private fun cleanStaleTempFiles(): Long {
    var freed = 0L
    val now = System.currentTimeMillis()
    val maxTempAgeMs = 24L * 60L * 60L * 1000L
    val cacheRoot = appContext.cacheDir ?: return 0L
    runCatching {
      cacheRoot.listFiles()?.forEach { child ->
        val name = child.name
        // Preserve active Coil image cache & carousel cache so 4K wallpapers and covers remain instant.
        if (name == "vitur_image_cache" || name == "vitur_carousel_cache") return@forEach
        val isApkLeftover = name.endsWith(".apk", ignoreCase = true) || name == "updates"
        val isOld = now - child.lastModified() > maxTempAgeMs
        if (isApkLeftover || isOld) {
          val sz = if (child.isFile) child.length().coerceAtLeast(0L) else directorySizeBytes(child)
          if (child.deleteRecursively()) {
            freed += sz
          }
        }
      }
    }
    return freed
  }

  suspend fun freeBackgroundRam(includeCacheSizesInResult: Boolean = true): RamCleanupResult =
    withContext(Dispatchers.IO) {
      val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val beforeInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(beforeInfo)
      val availBefore = beforeInfo.availMem.coerceAtLeast(0L)

      val selfPkg = appContext.packageName
      val protectedSet = collectProtectedPackages()
      val priorityTargets = LinkedHashSet<String>()
      val allTargets = LinkedHashSet<String>()

      // 1. User-frozen apps (highest priority)
      readFrozenPackages()
        .filter { it.isNotBlank() && it != selfPkg && it !in protectedSet && !isProtectedPackage(it) }
        .forEach {
          priorityTargets.add(it)
          allTargets.add(it)
        }

      // 2. Recently active background apps via UsageStatsManager (when user granted Usage Access)
      val usedUsageStats = hasUsageStatsAccess()
      val recentActive = if (usedUsageStats) queryRecentBackgroundPackages(protectedSet) else emptyList()
      recentActive.forEach {
        priorityTargets.add(it)
        allTargets.add(it)
      }

      if (am != null) {
        // 3. Running processes / services (for older TV firmwares where accessible)
        runCatching {
          am.runningAppProcesses?.forEach { proc ->
            proc.pkgList?.forEach { pkg ->
              if (pkg.isNotBlank() && pkg != selfPkg && pkg !in protectedSet && !isProtectedPackage(pkg)) {
                priorityTargets.add(pkg)
                allTargets.add(pkg)
              }
            }
          }
        }

        @Suppress("DEPRECATION")
        runCatching {
          am.getRunningServices(120)?.forEach { svc ->
            val pkg = svc.service?.packageName
            if (!pkg.isNullOrBlank() && pkg != selfPkg && pkg !in protectedSet && !isProtectedPackage(pkg)) {
              priorityTargets.add(pkg)
              allTargets.add(pkg)
            }
          }
        }

        // 4. All installed non-system user apps (excluding protected IMEs, accessibility, GMS, etc.)
        runCatching {
          val pm = appContext.packageManager
          @Suppress("DEPRECATION")
          val installed = pm.getInstalledApplications(0)
          for (app in installed) {
            val isSystem =
              (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val pkg = app.packageName
            if (!isSystem && pkg != selfPkg && pkg !in protectedSet && !isProtectedPackage(pkg)) {
              allTargets.add(pkg)
            }
          }
        }

        // Pass 1: Kill all background targets
        for (pkg in allTargets) {
          runCatching { am.killBackgroundProcesses(pkg) }
        }
      }

      // Trim transient RAM bitmaps (dock icon atlas stays intact!) & clean stale temp/APK leftovers
      runCatching { ViturImageLoader.clearMemoryCacheIfInitialized() }
      val cleanedTempBytes = cleanStaleTempFiles()
      runCatching { Runtime.getRuntime().gc() }

      // Pass 2: Re-kill priority targets that attempted to respawn right after pass 1
      if (am != null) {
        delay(200L)
        val secondPass = if (priorityTargets.isNotEmpty()) priorityTargets else allTargets
        for (pkg in secondPass) {
          runCatching { am.killBackgroundProcesses(pkg) }
        }
      }

      // Record cleanup timestamp so historical UsageStats entries for apps just killed
      // are no longer reported as active until the user launches them again.
      frozenPrefs.edit().putLong(KEY_LAST_CLEANUP_TS, System.currentTimeMillis()).apply()

      delay(480L)

      val afterInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(afterInfo)
      val availAfter = afterInfo.availMem.coerceAtLeast(0L)
      val freedBytes = (availAfter - availBefore).coerceAtLeast(0L)
      val afterSnapshot =
        readSnapshot(
          preReadMemInfo = afterInfo,
          includeCacheSizes = includeCacheSizesInResult,
        )

      RamCleanupResult(
        snapshot = afterSnapshot,
        freedBytes = freedBytes,
        cleanedTempBytes = cleanedTempBytes,
        killedTargetsCount = allTargets.size,
        recentActiveCount = recentActive.size,
        usedUsageStats = usedUsageStats,
      )
    }

  suspend fun clearCoverCacheKeepIcons(clearCarouselDisk: () -> Unit): CoverCacheCleanupResult =
    withContext(Dispatchers.IO) {
      val beforeBytes = directorySizeBytes(imageCacheDir) + directorySizeBytes(carouselCacheDir)

      val coilCleared =
        runCatching {
          ViturImageLoader.clearMemoryCacheIfInitialized()
          ViturImageLoader.get(appContext).diskCache?.clear()
        }.isSuccess
      runCatching { clearCarouselDisk() }

      if (!coilCleared) {
        clearDirectoryContents(imageCacheDir)
      }
      clearDirectoryContents(carouselCacheDir)

      val afterBytes = directorySizeBytes(imageCacheDir) + directorySizeBytes(carouselCacheDir)
      val freedBytes = (beforeBytes - afterBytes).coerceAtLeast(0L)
      val snapshot = readSnapshot()

      CoverCacheCleanupResult(
        snapshot = snapshot,
        freedBytes = freedBytes,
      )
    }

  fun currentTimeLabel(): String =
    runCatching { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()) }.getOrDefault("")

  private fun readCpuUsagePercent(): Int? {
    val statFile = File("/proc/stat")
    if (!statFile.exists() || !statFile.canRead()) return null
    val firstLine = runCatching { statFile.bufferedReader().use { it.readLine() } }.getOrNull() ?: return null
    if (!firstLine.startsWith("cpu ")) return null
    val parts = firstLine.trim().split(Regex("\\s+")).drop(1).mapNotNull { it.toLongOrNull() }
    if (parts.size < 4) return null
    val idle = parts[3] + (parts.getOrNull(4) ?: 0L)
    val total = parts.sum()
    val prevTotal = lastCpuTotal
    val prevIdle = lastCpuIdle
    lastCpuTotal = total
    lastCpuIdle = idle
    if (prevTotal <= 0L || total <= prevTotal) return null
    val deltaTotal = total - prevTotal
    val deltaIdle = (idle - prevIdle).coerceAtLeast(0L)
    return (((deltaTotal - deltaIdle) * 100L) / deltaTotal).toInt().coerceIn(0, 100)
  }

  private fun readRealTemperature(): Pair<Float?, String> {
    val thermalDir = File("/sys/class/thermal")
    if (thermalDir.exists() && thermalDir.canRead()) {
      val zones =
        runCatching {
          thermalDir.listFiles { f -> f.isDirectory && f.name.startsWith("thermal_zone") }
        }.getOrNull().orEmpty()

      var bestPriority = Int.MAX_VALUE
      var bestTemp: Float? = null

      for (zone in zones) {
        val rawTemp =
          runCatching { File(zone, "temp").readText().trim().toFloatOrNull() }.getOrNull()
            ?: continue
        val tempC = normalizeThermalReading(rawTemp) ?: continue
        val typeText =
          runCatching { File(zone, "type").readText().trim().lowercase(Locale.ROOT) }.getOrDefault("")

        val priority =
          when {
            typeText.contains("cpu") -> 0
            typeText.contains("soc") -> 1
            typeText.contains("tsens") -> 2
            typeText.contains("core") -> 3
            typeText.contains("ap") || typeText.contains("die") -> 4
            typeText.contains("thermal") -> 5
            else -> 6
          }
        if (priority < bestPriority) {
          bestPriority = priority
          bestTemp = tempC
        }
      }

      if (bestTemp != null) {
        return bestTemp to "Процессор"
      }
    }

    val batteryIntent =
      runCatching {
        appContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
      }.getOrNull()
    val rawBatteryTemp = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE)
    if (rawBatteryTemp != null && rawBatteryTemp > 0) {
      val tempC = rawBatteryTemp / 10f
      if (tempC in 5f..100f) {
        return tempC to "Плата"
      }
    }

    return null to "Недоступно"
  }

  private fun normalizeThermalReading(raw: Float): Float? {
    if (raw <= 0f) return null
    val normalized =
      when {
        raw > 1000f -> raw / 1000f
        raw > 150f -> raw / 10f
        else -> raw
      }
    return if (normalized in 15f..120f) normalized else null
  }

  private fun directorySizeBytes(dir: File): Long {
    if (!dir.exists()) return 0L
    var total = 0L
    runCatching {
      dir.walkTopDown().forEach { file ->
        if (file.isFile) {
          total += file.length().coerceAtLeast(0L)
        }
      }
    }
    return total
  }

  private fun clearDirectoryContents(dir: File) {
    if (!dir.exists()) return
    runCatching {
      dir.listFiles()?.forEach { child ->
        child.deleteRecursively()
      }
    }
  }

  companion object {
    private const val BYTES_PER_MB = 1024L * 1024L
    private const val BYTES_PER_GB = 1024L * 1024L * 1024L
    private const val FROZEN_PREFS_NAME = "vitur_frozen_apps_prefs"
    private const val KEY_FROZEN_SET = "frozen_packages"
    private const val KEY_LAST_CLEANUP_TS = "last_ram_cleanup_ts"

    fun isProtectedPackage(pkg: String): Boolean =
      pkg == "android" ||
        pkg.startsWith("com.android.systemui") ||
        pkg.startsWith("com.android.inputmethod") ||
        pkg.startsWith("com.google.android.inputmethod") ||
        pkg.startsWith("com.android.providers.") ||
        pkg == "com.android.tv.settings" ||
        pkg == "com.android.settings" ||
        pkg == "com.android.bluetooth" ||
        pkg == "com.google.android.gms" ||
        pkg == "com.android.vending"

    fun enforceFrozenPackages(context: Context): Int {
      val appCtx = context.applicationContext
      val prefs = appCtx.getSharedPreferences(FROZEN_PREFS_NAME, Context.MODE_PRIVATE)
      val frozen = prefs.getStringSet(KEY_FROZEN_SET, emptySet()).orEmpty()
      if (frozen.isEmpty()) return 0
      val am = appCtx.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return 0
      var count = 0
      for (pkg in frozen) {
        if (pkg.isNotBlank() && pkg != appCtx.packageName && !isProtectedPackage(pkg)) {
          runCatching {
            am.killBackgroundProcesses(pkg)
            count++
          }
        }
      }
      return count
    }

    fun formatBytesAsMb(bytes: Long): String {
      val mb = bytes.coerceAtLeast(0L).toDouble() / BYTES_PER_MB.toDouble()
      return when {
        mb >= 1024.0 -> String.format(Locale.US, "%.1f ГБ", mb / 1024.0)
        mb >= 100.0 -> String.format(Locale.US, "%.0f МБ", mb)
        else -> String.format(Locale.US, "%.1f МБ", mb)
      }
    }

    fun formatBytesGb(bytes: Long): String {
      val safe = bytes.coerceAtLeast(0L)
      return if (safe >= BYTES_PER_GB) {
        String.format(Locale.US, "%.1f ГБ", safe.toDouble() / BYTES_PER_GB.toDouble())
      } else {
        formatBytesAsMb(safe)
      }
    }

    fun formatMbSmart(mb: Long): String =
      if (mb >= 1024L) String.format(Locale.US, "%.1f ГБ", mb.toDouble() / 1024.0)
      else "$mb МБ"

    fun formatUptime(uptimeMillis: Long): String {
      val totalMin = (uptimeMillis / 60_000L).coerceAtLeast(0L)
      val days = totalMin / (60L * 24L)
      val hours = (totalMin % (60L * 24L)) / 60L
      val mins = totalMin % 60L
      return when {
        days > 0 -> "${days} д ${hours} ч"
        hours > 0 -> "${hours} ч ${mins} мин"
        else -> "${mins} мин"
      }
    }
    fun formatRate(bytesPerSec: Long): String {
      val safe = bytesPerSec.coerceAtLeast(0L).toDouble()
      return when {
        safe >= BYTES_PER_MB -> String.format(Locale.US, "%.1f МБ/с", safe / BYTES_PER_MB)
        safe >= 1024.0 -> String.format(Locale.US, "%.0f КБ/с", safe / 1024.0)
        else -> "0 КБ/с"
      }
    }
  }
}
