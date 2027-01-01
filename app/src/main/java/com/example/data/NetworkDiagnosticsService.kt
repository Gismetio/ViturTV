package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.wifi.WifiInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import com.example.model.CameraEntry
import java.io.IOException
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

@Immutable
enum class CameraCheckStatus {
  PENDING,
  CHECKING,
  ONLINE,
  SLOW,
  OFFLINE,
}

@Immutable
data class CameraStatusItem(
  val id: String,
  val title: String,
  val status: CameraCheckStatus = CameraCheckStatus.PENDING,
  val latencyMs: Long? = null,
  val detail: String = "",
)

@Immutable
data class NetworkConnectionInfo(
  val isConnected: Boolean = false,
  val transportLabel: String = "Нет сети",
  val isEthernet: Boolean = false,
  val isWifi: Boolean = false,
  val ssidOrName: String? = null,
  val frequencyLabel: String? = null,
  val signalDbm: Int? = null,
  val signalQuality: String? = null,
  val linkSpeedMbps: Int? = null,
)

@Immutable
data class DiagnosticsState(
  val isOpen: Boolean = false,
  val isRunning: Boolean = false,
  val phaseLabel: String = "",
  val progressFraction: Float = 0f,
  val connectionInfo: NetworkConnectionInfo = NetworkConnectionInfo(),
  val pingMs: Long? = null,
  val downloadMbps: Double? = null,
  val liveSpeedMbps: Double? = null,
  val testedBytes: Long = 0L,
  val networkError: String? = null,
  val camerasDisabled: Boolean = false,
  val cameraStatuses: List<CameraStatusItem> = emptyList(),
  val lastUpdatedLabel: String = "",
)

class NetworkDiagnosticsService(context: Context) {

  private val appContext = context.applicationContext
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

  private val cameraProbeClient: OkHttpClient by lazy {
    SharedHttpClient.base.newBuilder()
      .connectTimeout(3, TimeUnit.SECONDS)
      .readTimeout(4, TimeUnit.SECONDS)
      .writeTimeout(4, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .followRedirects(true)
      .followSslRedirects(true)
      .build()
  }

  fun readConnectionInfo(): NetworkConnectionInfo {
    val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      ?: return NetworkConnectionInfo()
    val network = cm.activeNetwork ?: return NetworkConnectionInfo()
    val caps = cm.getNetworkCapabilities(network) ?: return NetworkConnectionInfo()
    val hasInternet = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    val isEthernet = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)

    val transportLabel =
      when {
        isEthernet -> "Ethernet (кабель)"
        isWifi -> "Wi-Fi"
        hasInternet -> "Сеть"
        else -> "Нет сети"
      }

    var ssid: String? = null
    var freqLabel: String? = null
    var rssiDbm: Int? = null
    var quality: String? = null
    var linkSpeed: Int? = null

    if (isWifi) {
      val wifiInfo: WifiInfo? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          (caps.transportInfo as? WifiInfo)
            ?: runCatching {
              val wm = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
              @Suppress("DEPRECATION") wm?.connectionInfo
            }.getOrNull()
        } else {
          runCatching {
            val wm = appContext.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            @Suppress("DEPRECATION") wm?.connectionInfo
          }.getOrNull()
        }

      if (wifiInfo != null) {
        val rawSsid = wifiInfo.ssid?.trim()?.removeSurrounding("\"")
        if (!rawSsid.isNullOrBlank() && rawSsid != "<unknown ssid>") {
          ssid = rawSsid
        }
        val freq = wifiInfo.frequency
        freqLabel =
          when {
            freq in 5925..7125 -> "6 ГГц"
            freq in 4900..5924 -> "5 ГГц"
            freq in 2400..2500 -> "2.4 ГГц"
            else -> null
          }
        val rssi = wifiInfo.rssi
        if (rssi in -120..-1) {
          rssiDbm = rssi
          quality =
            when {
              rssi >= -55 -> "Отличный"
              rssi >= -67 -> "Хороший"
              rssi >= -77 -> "Средний"
              else -> "Слабый"
            }
        }
        val speed = wifiInfo.linkSpeed
        if (speed > 0 && speed < 10_000) {
          linkSpeed = speed
        }
      }
    } else if (isEthernet) {
      val downKbps = caps.linkDownstreamBandwidthKbps
      if (downKbps >= 1000) {
        linkSpeed = downKbps / 1000
      }
    }

    return NetworkConnectionInfo(
      isConnected = hasInternet,
      transportLabel = transportLabel,
      isEthernet = isEthernet,
      isWifi = isWifi,
      ssidOrName = ssid,
      frequencyLabel = freqLabel,
      signalDbm = rssiDbm,
      signalQuality = quality,
      linkSpeedMbps = linkSpeed,
    )
  }

  suspend fun measurePingMs(): Long? =
    withContext(Dispatchers.IO) {
      val urls =
        listOf(
          "https://www.gstatic.com/generate_204",
          "https://1.1.1.1/cdn-cgi/trace",
        )
      var bestMs: Long? = null
      for (url in urls) {
        val samples = mutableListOf<Long>()
        repeat(3) {
          currentCoroutineContext().ensureActive()
          val req = Request.Builder().url(url).head().header("Cache-Control", "no-cache").build()
          val t0 = SystemClock.elapsedRealtime()
          val ok =
            runCatching {
              httpClient.newCall(req).execute().use { resp ->
                resp.isSuccessful || resp.code in 200..399
              }
            }.getOrDefault(false)
          if (ok) {
            samples.add((SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L))
          }
        }
        if (samples.isNotEmpty()) {
          bestMs = samples.minOrNull()
          break
        }
      }
      bestMs
    }

  suspend fun measureDownloadSpeed(
    onProgress: (fraction: Float, liveMbps: Double, bytesRead: Long) -> Unit,
  ): Result<Pair<Double, Long>> =
    withContext(Dispatchers.IO) {
      val endpoints =
        listOf(
          "https://speed.cloudflare.com/__down?bytes=5000000",
          "https://cachefly.cachefly.net/5mb.test",
          "https://proof.ovh.net/files/1Mb.dat",
        )
      val maxDurationMs = 3600L
      val warmupMs = 150L
      var lastError: Throwable? = null

      for (url in endpoints) {
        currentCoroutineContext().ensureActive()
        val req = Request.Builder().url(url).header("Cache-Control", "no-cache").build()
        val outcome =
          runCatching {
            httpClient.newCall(req).execute().use { resp ->
              if (!resp.isSuccessful) {
                throw IOException("HTTP ${resp.code}")
              }
              val body = resp.body ?: throw IOException("Empty body")
              val source = body.source()
              val buffer = ByteArray(16 * 1024)
              val startMs = SystemClock.elapsedRealtime()
              var measureStartMs = 0L
              var totalBytes = 0L
              var measuredBytes = 0L
              var lastEmitMs = startMs
              val input = source.inputStream()

              while (true) {
                currentCoroutineContext().ensureActive()
                val read = input.read(buffer)
                if (read == -1) break
                totalBytes += read
                val nowMs = SystemClock.elapsedRealtime()
                val elapsedTotalMs = nowMs - startMs
                if (measureStartMs == 0L && elapsedTotalMs >= warmupMs) {
                  measureStartMs = nowMs
                } else if (measureStartMs > 0L) {
                  measuredBytes += read
                }
                if (nowMs - lastEmitMs >= 160L) {
                  lastEmitMs = nowMs
                  val denomMs = if (measureStartMs > 0L) (nowMs - measureStartMs).coerceAtLeast(1L) else elapsedTotalMs.coerceAtLeast(1L)
                  val bytesForSpeed = if (measureStartMs > 0L) measuredBytes else totalBytes
                  val mbps = (bytesForSpeed * 8.0) / (denomMs * 1000.0)
                  val progress = (elapsedTotalMs.toFloat() / maxDurationMs.toFloat()).coerceIn(0.08f, 0.96f)
                  onProgress(progress, mbps, totalBytes)
                }
                if (elapsedTotalMs >= maxDurationMs) break
              }

              val endMs = SystemClock.elapsedRealtime()
              val finalBytes = if (measuredBytes >= 32 * 1024L) measuredBytes else totalBytes
              val finalMs =
                if (measuredBytes >= 32 * 1024L && measureStartMs > 0L) {
                  (endMs - measureStartMs).coerceAtLeast(1L)
                } else {
                  (endMs - startMs).coerceAtLeast(1L)
                }
              if (finalBytes <= 0L) throw IOException("No data received")
              val mbps = (finalBytes * 8.0) / (finalMs * 1000.0)
              onProgress(1f, mbps, totalBytes)
              mbps to totalBytes
            }
          }
        if (outcome.isSuccess) {
          return@withContext outcome
        } else {
          lastError = outcome.exceptionOrNull()
        }
      }
      Result.failure(lastError ?: IOException("Не удалось измерить скорость"))
    }

  suspend fun checkCamerasStatus(
    cameras: List<CameraEntry>,
    onItemUpdated: (CameraStatusItem) -> Unit,
  ): List<CameraStatusItem> =
    withContext(Dispatchers.IO) {
      if (cameras.isEmpty()) return@withContext emptyList()
      val semaphore = Semaphore(permits = 4)
      coroutineScope {
        cameras.map { cam ->
          async {
            semaphore.withPermit {
              currentCoroutineContext().ensureActive()
              onItemUpdated(
                CameraStatusItem(
                  id = cam.id,
                  title = cam.title,
                  status = CameraCheckStatus.CHECKING,
                  detail = "Проверка…",
                )
              )
              val result = probeSingleCamera(cam)
              onItemUpdated(result)
              result
            }
          }
        }.awaitAll()
      }
    }

  private fun probeSingleCamera(camera: CameraEntry): CameraStatusItem {
    val cleanUrl = camera.streamUrl.trim()
    if (!cleanUrl.startsWith("http://", ignoreCase = true) &&
      !cleanUrl.startsWith("https://", ignoreCase = true)
    ) {
      val isRtsp = cleanUrl.startsWith("rtsp://", ignoreCase = true)
      return CameraStatusItem(
        id = camera.id,
        title = camera.title,
        status = if (isRtsp) CameraCheckStatus.ONLINE else CameraCheckStatus.OFFLINE,
        detail = if (isRtsp) "RTSP поток" else "Неверный URL",
      )
    }

    val t0 = SystemClock.elapsedRealtime()
    return runCatching {
      val req =
        Request.Builder()
          .url(cleanUrl)
          .header("Range", "bytes=0-16383")
          .header("Cache-Control", "no-cache")
          .get()
          .build()
      cameraProbeClient.newCall(req).execute().use { resp ->
        val latency = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
        val code = resp.code
        val contentType = resp.header("Content-Type").orEmpty().lowercase(Locale.US)
        val isOk = resp.isSuccessful || code == 206 || code == 301 || code == 302
        val typeHint =
          when {
            cleanUrl.contains(".m3u8", ignoreCase = true) || contentType.contains("mpegurl") -> "HLS"
            contentType.contains("video/") || cleanUrl.endsWith(".mp4", ignoreCase = true) -> "Видео"
            contentType.contains("image/") -> "Кадр"
            else -> "HTTP $code"
          }
        when {
          !isOk ->
            CameraStatusItem(
              id = camera.id,
              title = camera.title,
              status = CameraCheckStatus.OFFLINE,
              latencyMs = latency,
              detail = "Ошибка HTTP $code",
            )
          latency >= 1800L ->
            CameraStatusItem(
              id = camera.id,
              title = camera.title,
              status = CameraCheckStatus.SLOW,
              latencyMs = latency,
              detail = "$typeHint • медленный ответ",
            )
          else ->
            CameraStatusItem(
              id = camera.id,
              title = camera.title,
              status = CameraCheckStatus.ONLINE,
              latencyMs = latency,
              detail = "$typeHint • доступна",
            )
        }
      }
    }.getOrElse { err ->
      val latency = (SystemClock.elapsedRealtime() - t0).coerceAtLeast(1L)
      val msg = err.message.orEmpty().lowercase(Locale.US)
      val shortDetail =
        when {
          msg.contains("timeout") -> "Таймаут ответа"
          msg.contains("refused") -> "Соединение отклонено"
          msg.contains("unable to resolve") -> "Нет DNS / сети"
          else -> "Недоступна"
        }
      CameraStatusItem(
        id = camera.id,
        title = camera.title,
        status = CameraCheckStatus.OFFLINE,
        latencyMs = latency,
        detail = shortDetail,
      )
    }
  }

  fun currentTimeLabel(): String =
    SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
}
