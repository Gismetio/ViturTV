package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.os.BatteryManager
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
  val cpuTempCelsius: Float? = null,
  val tempSourceLabel: String = "Недоступно",
  val network: NetworkConnectionInfo = NetworkConnectionInfo(),
  val coverCacheBytes: Long = 0L,
  val iconsCacheBytes: Long = 0L,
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

  private val imageCacheDir: File
    get() = File(appContext.cacheDir, "vitur_image_cache")

  private val carouselCacheDir: File
    get() = File(appContext.cacheDir, "vitur_carousel_cache")

  // Preserved on purpose when clearing covers so cold-start icons stay instant.
  private val iconCacheDir: File
    get() = File(appContext.filesDir, "vitur_icon_cache")

  fun readSnapshot(): SystemMonitorSnapshot {
    val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    am?.getMemoryInfo(memInfo)

    val totalBytes = memInfo.totalMem.coerceAtLeast(0L)
    val availBytes = memInfo.availMem.coerceAtLeast(0L).coerceAtMost(totalBytes)
    val usedBytes = (totalBytes - availBytes).coerceAtLeast(0L)
    val totalMb = totalBytes / BYTES_PER_MB
    val availMb = availBytes / BYTES_PER_MB
    val usedMb = usedBytes / BYTES_PER_MB
    val usedPct =
      if (totalBytes > 0L) ((usedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100) else 0

    val (tempC, tempLabel) = readRealTemperature()
    val netInfo = runCatching { networkDiagnostics.readConnectionInfo() }.getOrDefault(NetworkConnectionInfo())
    val coversBytes = directorySizeBytes(imageCacheDir) + directorySizeBytes(carouselCacheDir)
    val iconsBytes = directorySizeBytes(iconCacheDir)

    return SystemMonitorSnapshot(
      totalRamMb = totalMb,
      usedRamMb = usedMb,
      availRamMb = availMb,
      usedPercent = usedPct,
      isLowMemory = memInfo.lowMemory,
      cpuTempCelsius = tempC,
      tempSourceLabel = tempLabel,
      network = netInfo,
      coverCacheBytes = coversBytes,
      iconsCacheBytes = iconsBytes,
    )
  }

  suspend fun freeBackgroundRam(): RamCleanupResult =
    withContext(Dispatchers.IO) {
      val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val beforeInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(beforeInfo)
      val availBefore = beforeInfo.availMem.coerceAtLeast(0L)

      val selfPkg = appContext.packageName
      val targets = LinkedHashSet<String>()

      if (am != null) {
        // 1. Any visible running processes allowed by the platform
        runCatching {
          am.runningAppProcesses?.forEach { proc ->
            proc.pkgList?.forEach { pkg ->
              if (pkg.isNotBlank() && pkg != selfPkg && !isProtectedPackage(pkg)) {
                targets.add(pkg)
              }
            }
          }
        }

        // 2. Installed user (non-system) apps that may sit cached in background on Android 8+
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
      }

      // Release in-memory Coil preview bitmaps only; disk icon atlas stays untouched.
      runCatching { ViturImageLoader.get(appContext).memoryCache?.clear() }
      runCatching { System.gc() }

      delay(300L)

      val afterSnapshot = readSnapshot()
      val afterInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(afterInfo)
      val availAfter = afterInfo.availMem.coerceAtLeast(0L)
      val freedBytes = (availAfter - availBefore).coerceAtLeast(0L)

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
          val loader = ViturImageLoader.get(appContext)
          loader.memoryCache?.clear()
          loader.diskCache?.clear()
        }.isSuccess
      runCatching { clearCarouselDisk() }

      // Keep Coil's DiskLruCache journal consistent; only manually wipe if Coil clear failed.
      // filesDir/vitur_icon_cache is intentionally NEVER touched.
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

  private fun readRealTemperature(): Pair<Float?, String> {
    // 1. Prefer real SoC/CPU thermal zones exposed by Linux kernel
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

    // 2. Fallback: battery/board sensor if firmware hides thermal_zone files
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

  private fun isProtectedPackage(pkg: String): Boolean =
    pkg == "android" ||
      pkg.startsWith("com.android.systemui") ||
      pkg.startsWith("com.android.inputmethod") ||
      pkg.startsWith("com.google.android.inputmethod") ||
      pkg.startsWith("com.android.providers.") ||
      pkg.startsWith("com.android.launcher")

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

    fun formatBytesAsMb(bytes: Long): String {
      val mb = bytes.coerceAtLeast(0L).toDouble() / BYTES_PER_MB.toDouble()
      return when {
        mb >= 100.0 -> String.format(Locale.US, "%.0f МБ", mb)
        else -> String.format(Locale.US, "%.1f МБ", mb)
      }
    }
  }
}
