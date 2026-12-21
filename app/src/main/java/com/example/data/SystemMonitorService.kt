package com.example.data

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Debug
import android.os.Process
import androidx.compose.runtime.Immutable
import com.example.ui.components.ViturImageLoader
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

enum class CleanerTab(val label: String) {
  APPS("Приложения"),
  AUTOSTART("Автозагрузка"),
}

@Immutable
data class ManagedAppEntry(
  val packageName: String,
  val label: String,
  val isSystem: Boolean = false,
  val isSelf: Boolean = false,
  val isRunning: Boolean = false,
  val isForeground: Boolean = false,
  val pids: List<Int> = emptyList(),
  val ramMb: Int? = null,
  val hasBootReceiver: Boolean = false,
  val isFrozen: Boolean = false,
  val processName: String = packageName,
)

@Immutable
data class SystemMonitorSnapshot(
  val totalRamMb: Long = 0L,
  val usedRamMb: Long = 0L,
  val availRamMb: Long = 0L,
  val usedPercent: Int = 0,
  val isLowMemory: Boolean = false,
  val cpuPercent: Int? = null,
  val cpuCores: Int = 1,
  val cpuTempCelsius: Float? = null,
  val tempSourceLabel: String = "Недоступно",
  val network: NetworkConnectionInfo = NetworkConnectionInfo(),
  val coverCacheBytes: Long = 0L,
  val iconsCacheBytes: Long = 0L,
  val visibleProcessesCount: Int = 0,
  val userAppsCount: Int = 0,
  val frozenCount: Int = 0,
  val apps: List<ManagedAppEntry> = emptyList(),
  val autostartApps: List<ManagedAppEntry> = emptyList(),
  val systemAutostartCount: Int = 0,
  val osRestrictsAppRam: Boolean = false,
)

@Immutable
data class SystemMonitorState(
  val isOpen: Boolean = false,
  val snapshot: SystemMonitorSnapshot = SystemMonitorSnapshot(),
  val isCleaningRam: Boolean = false,
  val isClearingCovers: Boolean = false,
  val busyPackage: String? = null,
  val lastResultMessage: String? = null,
  val lastResultIsWarning: Boolean = false,
  val lastUpdatedLabel: String = "",
)

data class RamCleanupResult(
  val snapshot: SystemMonitorSnapshot,
  val freedBytes: Long,
  val killedTargetsCount: Int,
  val stillRunning: Boolean = false,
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

  private val imageCacheDir: File
    get() = File(appContext.cacheDir, "vitur_image_cache")

  private val carouselCacheDir: File
    get() = File(appContext.cacheDir, "vitur_carousel_cache")

  // Preserved on purpose when clearing covers so cold-start icons stay instant.
  private val iconCacheDir: File
    get() = File(appContext.filesDir, "vitur_icon_cache")

  fun readFrozenPackages(): Set<String> =
    frozenPrefs.getStringSet(KEY_FROZEN_SET, emptySet()).orEmpty().toSet()

  fun readSnapshot(
    includeLists: Boolean = true,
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
    val (tempC, tempLabel) = readRealTemperature()
    val netInfo =
      runCatching { networkDiagnostics.readConnectionInfo() }
        .getOrDefault(NetworkConnectionInfo())
    val coversBytes = directorySizeBytes(imageCacheDir) + directorySizeBytes(carouselCacheDir)
    val iconsBytes = directorySizeBytes(iconCacheDir)

    val frozenSet = readFrozenPackages()
    var apps = emptyList<ManagedAppEntry>()
    var autostartApps = emptyList<ManagedAppEntry>()
    var userAppsCount = 0
    var visibleProcCount = 0
    var sysAutostartCount = 0
    var osRestrictsAppRam = false

    if (includeLists) {
      val inspected = inspectAppsAndProcesses(am, frozenSet)
      apps = inspected.apps
      autostartApps = inspected.autostartApps
      userAppsCount = inspected.userAppsCount
      visibleProcCount = inspected.runningPackagesCount
      sysAutostartCount = autostartApps.count { it.isSystem && !it.isFrozen }
      val nonSelfAppsWithRam = apps.count { !it.isSelf && it.ramMb != null }
      osRestrictsAppRam = userAppsCount > 0 && nonSelfAppsWithRam == 0
    }

    return SystemMonitorSnapshot(
      totalRamMb = totalMb,
      usedRamMb = usedMb,
      availRamMb = availMb,
      usedPercent = usedPct,
      isLowMemory = memInfo.lowMemory,
      cpuPercent = cpuPct,
      cpuCores = cpuCores,
      cpuTempCelsius = tempC,
      tempSourceLabel = tempLabel,
      network = netInfo,
      coverCacheBytes = coversBytes,
      iconsCacheBytes = iconsBytes,
      visibleProcessesCount = visibleProcCount,
      userAppsCount = userAppsCount,
      frozenCount = frozenSet.size,
      apps = apps,
      autostartApps = autostartApps,
      systemAutostartCount = sysAutostartCount,
      osRestrictsAppRam = osRestrictsAppRam,
    )
  }

  private data class InspectionBundle(
    val apps: List<ManagedAppEntry>,
    val autostartApps: List<ManagedAppEntry>,
    val userAppsCount: Int,
    val runningPackagesCount: Int,
  )

  private fun inspectAppsAndProcesses(
    am: ActivityManager?,
    frozenSet: Set<String>,
  ): InspectionBundle {
    val pm = appContext.packageManager
    val selfPkg = appContext.packageName

    // 2. Installed applications catalog & BOOT_COMPLETED receivers
    val bootPackages = HashSet<String>()
    runCatching {
      val bootIntent = Intent(Intent.ACTION_BOOT_COMPLETED)
      val receivers = pm.queryBroadcastReceivers(bootIntent, 0)
      for (ri in receivers) {
        val pkg = ri.activityInfo?.packageName
        if (!pkg.isNullOrBlank()) bootPackages.add(pkg)
      }
    }

    val appInfoMap = LinkedHashMap<String, ApplicationInfo>()
    runCatching {
      @Suppress("DEPRECATION")
      val installed = pm.getInstalledApplications(0)
      for (ai in installed) {
        appInfoMap[ai.packageName] = ai
      }
    }

    // Ensure launchable apps discovered via Leanback/Launcher intents are present on Android 11+
    listOf(Intent.CATEGORY_LEANBACK_LAUNCHER, Intent.CATEGORY_LAUNCHER).forEach { cat ->
      runCatching {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(cat)
        val resolved = pm.queryIntentActivities(intent, 0)
        for (ri in resolved) {
          val ai = ri.activityInfo?.applicationInfo ?: continue
          appInfoMap.putIfAbsent(ai.packageName, ai)
        }
      }
    }

    // 3. Collect all real running PIDs exposed by Android TV ROM (self + runningAppProcesses + runningServices + readable /proc)
    val pidsByPkg = LinkedHashMap<String, MutableSet<Int>>()
    val fgByPkg = LinkedHashMap<String, Boolean>()
    val allPidsSet = LinkedHashSet<Int>()

    // Self process is always readable with exact PSS via Debug.MemoryInfo
    val myPid = Process.myPid()
    if (myPid > 0) {
      allPidsSet.add(myPid)
      pidsByPkg.getOrPut(selfPkg) { LinkedHashSet() }.add(myPid)
      fgByPkg[selfPkg] = true
    }

    val rawProcesses =
      runCatching { am?.runningAppProcesses.orEmpty() }.getOrDefault(emptyList())
    for (proc in rawProcesses) {
      val isFg =
        proc.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE
      if (proc.pid > 0) allPidsSet.add(proc.pid)
      proc.pkgList?.forEach { pkg ->
        if (pkg.isNotBlank()) {
          if (proc.pid > 0) pidsByPkg.getOrPut(pkg) { LinkedHashSet() }.add(proc.pid)
          if (isFg) fgByPkg[pkg] = true
        }
      }
    }

    // Legacy runningServices supplements PID visibility on Android 7–11 TV firmware
    @Suppress("DEPRECATION")
    val rawServices =
      runCatching { am?.getRunningServices(120).orEmpty() }.getOrDefault(emptyList())
    for (svc in rawServices) {
      val pkg = svc.service?.packageName
      if (!pkg.isNullOrBlank()) {
        val set = pidsByPkg.getOrPut(pkg) { LinkedHashSet() }
        if (svc.pid > 0) {
          set.add(svc.pid)
          allPidsSet.add(svc.pid)
        }
        if (svc.foreground) fgByPkg[pkg] = true
      }
    }

    // Permissive TV ROM fallback: scan readable /proc/<pid>/cmdline entries (fails silently if kernel enforces hidepid=2)
    val knownPackages = appInfoMap.keys
    val procRamFallbackKb = HashMap<Int, Int>()
    scanReadableProcPids(
      knownPackages = knownPackages,
      pidsByPkg = pidsByPkg,
      allPidsSet = allPidsSet,
      procRamFallbackKb = procRamFallbackKb,
    )

    // Read real PSS memory in MB for every exposed PID
    val ramByPid = HashMap<Int, Int>()
    if (myPid > 0) {
      val selfMem = Debug.MemoryInfo()
      runCatching { Debug.getMemoryInfo(selfMem) }
      val selfPssKb =
        selfMem.totalPss.takeIf { it > 0 }
          ?: (selfMem.totalPrivateDirty + selfMem.totalPrivateClean).takeIf { it > 0 }
          ?: 0
      if (selfPssKb > 0) ramByPid[myPid] = (selfPssKb / 1024).coerceAtLeast(1)
    }

    if (am != null && allPidsSet.isNotEmpty()) {
      val pidsToQuery = allPidsSet.filter { !ramByPid.containsKey(it) }
      pidsToQuery.chunked(20).forEach { chunk ->
        val infos = runCatching { am.getProcessMemoryInfo(chunk.toIntArray()) }.getOrNull()
        if (infos != null && infos.size == chunk.size) {
          chunk.forEachIndexed { idx, pid ->
            val info = infos[idx]
            val pssKb =
              info?.totalPss?.takeIf { it > 0 }
                ?: ((info?.totalPrivateDirty ?: 0) + (info?.totalPrivateClean ?: 0)).takeIf { it > 0 }
                ?: 0
            if (pssKb > 0) ramByPid[pid] = (pssKb / 1024).coerceAtLeast(1)
          }
        }
      }
    }

    // Apply /proc VmRSS / statm readings for any PID where ActivityManager returned 0/null
    for ((pid, rssKb) in procRamFallbackKb) {
      if (!ramByPid.containsKey(pid) && rssKb > 0) {
        ramByPid[pid] = (rssKb / 1024).coerceAtLeast(1)
      }
    }
    for (pid in allPidsSet) {
      if (!ramByPid.containsKey(pid)) {
        val rssKb = readProcPidRssKb(pid)
        if (rssKb > 0) {
          ramByPid[pid] = (rssKb / 1024).coerceAtLeast(1)
        }
      }
    }

    val labelCache = HashMap<String, String>()
    fun labelFor(pkg: String): String {
      labelCache[pkg]?.let { return it }
      val ai = appInfoMap[pkg]
      val label =
        if (ai != null) {
          runCatching { pm.getApplicationLabel(ai).toString() }.getOrDefault(pkg).ifBlank { pkg }
        } else {
          pkg
        }
      labelCache[pkg] = label
      return label
    }

    fun isSystemApp(pkg: String): Boolean {
      val ai = appInfoMap[pkg] ?: return pkg.startsWith("com.android.") || pkg == "android"
      return (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
        (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
    }

    val appsList = ArrayList<ManagedAppEntry>()
    val autostartList = ArrayList<ManagedAppEntry>()
    var userCount = 0

    for ((pkg, ai) in appInfoMap) {
      val isSys =
        (ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0 ||
          (ai.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
      val pids = pidsByPkg[pkg]?.toList().orEmpty()
      val isRunning = pidsByPkg.containsKey(pkg)
      val totalRamMb =
        if (pids.isNotEmpty()) {
          val sum = pids.mapNotNull { ramByPid[it] }.sum()
          if (sum > 0) sum else null
        } else {
          null
        }
      val isBoot = bootPackages.contains(pkg)
      val isFrozen = frozenSet.contains(pkg)
      val entry =
        ManagedAppEntry(
          packageName = pkg,
          label = labelFor(pkg),
          isSystem = isSys,
          isSelf = pkg == selfPkg,
          isRunning = isRunning,
          isForeground = fgByPkg[pkg] == true,
          pids = pids,
          ramMb = totalRamMb,
          hasBootReceiver = isBoot,
          isFrozen = isFrozen,
        )
      if (!isSys || pkg == selfPkg || isFrozen || isRunning) {
        appsList.add(entry)
      }
      if (!isSys && pkg != selfPkg) {
        userCount++
      }
      if ((isBoot || isFrozen) && pkg != selfPkg) {
        autostartList.add(entry)
      }
    }

    // Also include any frozen package that might not be in appInfoMap (visibility edge case)
    val existingAppPkgs = appsList.map { it.packageName }.toSet()
    val existingAutoPkgs = autostartList.map { it.packageName }.toSet()
    for (frozenPkg in frozenSet) {
      val entry =
        ManagedAppEntry(
          packageName = frozenPkg,
          label = labelFor(frozenPkg).ifBlank { frozenPkg.substringAfterLast('.') },
          isSystem = isSystemApp(frozenPkg),
          isRunning = pidsByPkg.containsKey(frozenPkg),
          pids = pidsByPkg[frozenPkg]?.toList().orEmpty(),
          isFrozen = true,
          hasBootReceiver = bootPackages.contains(frozenPkg),
        )
      if (!existingAppPkgs.contains(frozenPkg)) {
        appsList.add(entry)
      }
      if (!existingAutoPkgs.contains(frozenPkg) && frozenPkg != selfPkg) {
        autostartList.add(entry)
      }
    }

    val defaultComparator =
      compareByDescending<ManagedAppEntry> { it.ramMb ?: -1 }
        .thenByDescending { it.isFrozen }
        .thenByDescending { it.isForeground }
        .thenByDescending { it.isRunning }
        .thenBy { it.label.lowercase(Locale.ROOT) }

    return InspectionBundle(
      apps = appsList.sortedWith(defaultComparator),
      autostartApps = autostartList.distinctBy { it.packageName }.sortedWith(defaultComparator),
      userAppsCount = userCount,
      runningPackagesCount = pidsByPkg.size,
    )
  }

  private fun scanReadableProcPids(
    knownPackages: Set<String>,
    pidsByPkg: MutableMap<String, MutableSet<Int>>,
    allPidsSet: MutableSet<Int>,
    procRamFallbackKb: MutableMap<Int, Int>,
  ) {
    if (knownPackages.isEmpty()) return
    val procDir = File("/proc")
    val entries = runCatching { procDir.listFiles() }.getOrNull() ?: return
    for (dir in entries) {
      val name = dir.name
      if (name.isEmpty() || !name[0].isDigit()) continue
      val pid = name.toIntOrNull() ?: continue
      if (pid <= 0) continue
      val cmdlineFile = File(dir, "cmdline")
      if (!cmdlineFile.canRead()) continue
      val cmdline =
        runCatching {
          cmdlineFile.readBytes().takeWhile { it != 0.toByte() }.toByteArray().decodeToString().trim()
        }.getOrNull() ?: continue
      if (cmdline.isEmpty()) continue
      val pkg = cmdline.substringBefore(':').trim()
      if (!knownPackages.contains(pkg)) continue
      allPidsSet.add(pid)
      pidsByPkg.getOrPut(pkg) { LinkedHashSet() }.add(pid)
      val rssKb = readProcPidRssKb(pid)
      if (rssKb > 0) {
        procRamFallbackKb[pid] = rssKb
      }
    }
  }

  private fun readProcPidRssKb(pid: Int): Int {
    if (pid <= 0) return 0
    val statusFile = File("/proc/$pid/status")
    if (statusFile.canRead()) {
      val rssKb =
        runCatching {
          var found = 0
          statusFile.bufferedReader().useLines { lines ->
            for (line in lines) {
              if (line.startsWith("VmRSS:")) {
                val kb = line.removePrefix("VmRSS:").trim().substringBefore(' ').trim().toIntOrNull()
                if (kb != null && kb > 0) {
                  found = kb
                  break
                }
              }
            }
          }
          found
        }.getOrDefault(0)
      if (rssKb > 0) return rssKb
    }
    val statmFile = File("/proc/$pid/statm")
    if (statmFile.canRead()) {
      val rssKb =
        runCatching {
          val parts = statmFile.readText().trim().split(Regex("\\s+"))
          val residentPages = parts.getOrNull(1)?.toLongOrNull() ?: 0L
          ((residentPages * 4L)).toInt().coerceAtLeast(0)
        }.getOrDefault(0)
      if (rssKb > 0) return rssKb
    }
    return 0
  }

  private fun isPackageCurrentlyExposedAsRunning(am: ActivityManager?, packageName: String): Boolean {
    if (am == null || packageName.isBlank()) return false
    runCatching {
      if (am.runningAppProcesses?.any { proc -> proc.pkgList?.contains(packageName) == true } == true) {
        return true
      }
    }
    @Suppress("DEPRECATION")
    runCatching {
      if (am.getRunningServices(120)?.any { it.service?.packageName == packageName } == true) {
        return true
      }
    }
    val procDir = File("/proc")
    val entries = runCatching { procDir.listFiles() }.getOrNull().orEmpty()
    for (dir in entries) {
      val name = dir.name
      if (name.isEmpty() || !name[0].isDigit()) continue
      val cmdlineFile = File(dir, "cmdline")
      if (!cmdlineFile.canRead()) continue
      val pkg =
        runCatching {
          cmdlineFile.readBytes().takeWhile { it != 0.toByte() }.toByteArray().decodeToString().trim().substringBefore(':')
        }.getOrNull()
      if (pkg == packageName) return true
    }
    return false
  }

  suspend fun killSinglePackage(packageName: String): RamCleanupResult =
    withContext(Dispatchers.IO) {
      val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val beforeInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(beforeInfo)
      val availBefore = beforeInfo.availMem.coerceAtLeast(0L)

      val canKill =
        am != null &&
          packageName.isNotBlank() &&
          packageName != appContext.packageName &&
          !isProtectedPackage(packageName)

      if (canKill) {
        // Two-pass kill handles companion background services that respawn immediately
        runCatching { am.killBackgroundProcesses(packageName) }
        delay(200L)
        runCatching { am.killBackgroundProcesses(packageName) }
        delay(450L)
      }

      val afterInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(afterInfo)
      val availAfter = afterInfo.availMem.coerceAtLeast(0L)
      val freedBytes = (availAfter - availBefore).coerceAtLeast(0L)
      val stillRunning = canKill && isPackageCurrentlyExposedAsRunning(am, packageName)
      val afterSnapshot = readSnapshot(includeLists = true, preReadMemInfo = afterInfo)

      RamCleanupResult(
        snapshot = afterSnapshot,
        freedBytes = freedBytes,
        killedTargetsCount = if (canKill) 1 else 0,
        stillRunning = stillRunning,
      )
    }

  suspend fun toggleFreezePackage(packageName: String): Pair<Boolean, SystemMonitorSnapshot> =
    withContext(Dispatchers.IO) {
      if (packageName.isBlank() || packageName == appContext.packageName || isProtectedPackage(packageName)) {
        return@withContext false to readSnapshot(includeLists = true)
      }
      val updated = HashSet(readFrozenPackages())
      val nowFrozen =
        if (updated.contains(packageName)) {
          updated.remove(packageName)
          false
        } else {
          updated.add(packageName)
          true
        }
      // Use commit() with a fresh HashSet so SharedPreferences persists immediately and reliably
      frozenPrefs.edit().putStringSet(KEY_FROZEN_SET, updated).commit()
      if (nowFrozen) {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        runCatching { am?.killBackgroundProcesses(packageName) }
        delay(180L)
        runCatching { am?.killBackgroundProcesses(packageName) }
        delay(250L)
      }
      nowFrozen to readSnapshot(includeLists = true)
    }

  suspend fun freeBackgroundRam(): RamCleanupResult =
    withContext(Dispatchers.IO) {
      val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
      val beforeInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(beforeInfo)
      val availBefore = beforeInfo.availMem.coerceAtLeast(0L)

      val selfPkg = appContext.packageName
      val targets = LinkedHashSet<String>()

      // Always suppress user-frozen packages first (excluding core protected system packages).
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

        // First pass: release background processes and drop our own image caches
        for (pkg in targets) {
          runCatching { am.killBackgroundProcesses(pkg) }
        }
        runCatching { ViturImageLoader.clearMemoryCacheIfInitialized() }
        runCatching { System.gc() }

        // Second pass after 220ms catches companion services that auto-restart immediately
        delay(220L)
        for (pkg in targets) {
          runCatching { am.killBackgroundProcesses(pkg) }
        }
      }

      // Give Android LowMemoryKiller time to reclaim pages before reading availMem
      delay(650L)

      val afterInfo = ActivityManager.MemoryInfo()
      am?.getMemoryInfo(afterInfo)
      val availAfter = afterInfo.availMem.coerceAtLeast(0L)
      val freedBytes = (availAfter - availBefore).coerceAtLeast(0L)
      val afterSnapshot = readSnapshot(includeLists = true, preReadMemInfo = afterInfo)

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
      val snapshot = readSnapshot(includeLists = true)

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
    private const val FROZEN_PREFS_NAME = "vitur_frozen_apps_prefs"
    private const val KEY_FROZEN_SET = "frozen_packages"

    fun isProtectedPackage(pkg: String): Boolean =
      pkg == "android" ||
        pkg.startsWith("com.android.systemui") ||
        pkg.startsWith("com.android.inputmethod") ||
        pkg.startsWith("com.google.android.inputmethod") ||
        pkg.startsWith("com.android.providers.")

    /**
     * Immediately kills background processes of all packages marked as frozen by the user.
     * Safe to invoke from BOOT_COMPLETED receiver and on launcher startup.
     */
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

    fun formatMbSmart(mb: Long): String =
      if (mb >= 1024L) String.format(Locale.US, "%.1f ГБ", mb.toDouble() / 1024.0)
      else "$mb МБ"
  }
}
