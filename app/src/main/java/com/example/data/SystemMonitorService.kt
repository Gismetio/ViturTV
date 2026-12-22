package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.net.TrafficStats
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemClock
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
  val killedTargetsCount: Int,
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
  private val frozenPrefs =
    appContext.getSharedPreferences(FROZEN_PREFS_NAME, Context.MODE_PRIVATE)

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

  fun readSnapshot(
    preReadMemInfo: ActivityManager.MemoryInfo? = null,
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
    val (tempC, tempLabel) = readRealTemperature()

    val (stTotal, stUsed, stFree, stPct) = readInternalStorageStats()
    val netInfo =
      runCatching { networkDiagnostics.readConnectionInfo() }
        .getOrDefault(NetworkConnectionInfo())
    val netRateBps = readNetworkRateBytesPerSec()
    val coversBytes = directorySizeBytes(imageCacheDir) + directorySizeBytes(carouselCacheDir)
    val iconsBytes = directorySizeBytes(iconCacheDir)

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

  suspend fun freeBackgroundRam(): RamCleanupResult =
    withContext(Dispatchers.IO) {
      val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val beforeInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(beforeInfo)
      val availBefore = beforeInfo.availMem.coerceAtLeast(0L)

      val selfPkg = appContext.packageName
      val targets = LinkedHashSet<String>()

      targets.addAll(
        readFrozenPackages().filter {
          it.isNotBlank() && it != selfPkg && !isProtectedPackage(it)
        }
      )

      if (am != null) {
        runCatching {
          am.runningAppProcesses?.forEach { proc ->
            proc.pkgList?.forEach { pkg ->
              if (pkg.isNotBlank() && pkg != selfPkg && !isProtectedPackage(pkg)) {
                targets.add(pkg)
              }
            }
          }
        }

        @Suppress("DEPRECATION")
        runCatching {
          am.getRunningServices(120)?.forEach { svc ->
            val pkg = svc.service?.packageName
            if (!pkg.isNullOrBlank() && pkg != selfPkg && !isProtectedPackage(pkg)) {
              targets.add(pkg)
            }
          }
        }

        runCatching {
          val pm = appContext.packageManager
          @Suppress("DEPRECATION")
          val installed = pm.getInstalledApplications(0)
          for (app in installed) {
            val isSystem =
              (app.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
                (app.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
            val pkg = app.packageName
            if (!isSystem && pkg != selfPkg && !isProtectedPackage(pkg)) {
              targets.add(pkg)
            }
          }
        }

        for (pkg in targets) {
          runCatching { am.killBackgroundProcesses(pkg) }
        }
        runCatching { ViturImageLoader.clearMemoryCacheIfInitialized() }
        runCatching { System.gc() }

        delay(220L)
        for (pkg in targets) {
          runCatching { am.killBackgroundProcesses(pkg) }
        }
      }

      delay(650L)

      val afterInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(afterInfo)
      val availAfter = afterInfo.availMem.coerceAtLeast(0L)
      val freedBytes = (availAfter - availBefore).coerceAtLeast(0L)
      val afterSnapshot = readSnapshot(preReadMemInfo = afterInfo)

      RamCleanupResult(
        snapshot = afterSnapshot,
        freedBytes = freedBytes,
        killedTargetsCount = targets.size,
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

    fun isProtectedPackage(pkg: String): Boolean =
      pkg == "android" ||
        pkg.startsWith("com.android.systemui") ||
        pkg.startsWith("com.android.inputmethod") ||
        pkg.startsWith("com.google.android.inputmethod") ||
        pkg.startsWith("com.android.providers.")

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
