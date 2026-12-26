package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import com.example.ui.theme.LayoutThemeId
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

enum class NavSoundEvent {
  MOVE,
  CONFIRM,
  BACK,
}

/**
 * Low-latency SoundPool engine with lightweight synthesized PCM WAV cues
 * tailored to each Vitur TV layout theme (Standard, MacOS, PlayStatoon, Horizon).
 */
class NavSoundManager(context: Context) {

  private val appContext = context.applicationContext
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val poolLock = Any()
  @Volatile private var soundPool: SoundPool? = null

  private val loadedIds = ConcurrentHashMap<String, Int>()
  private val readySet = ConcurrentHashMap.newKeySet<Int>()
  private val warmedThemes = ConcurrentHashMap.newKeySet<String>()
  private val playThreadLock = Any()
  @Volatile private var playThread: HandlerThread? = null
  @Volatile private var playHandler: Handler? = null

  @Volatile private var initialized = false
  @Volatile private var released = false
  @Volatile private var lastMoveMs = 0L
  @Volatile private var lastActionMs = 0L

  private fun ensureSoundPool(): SoundPool? {
    if (released) return null
    soundPool?.let { return it }
    return synchronized(poolLock) {
      if (released) return null
      soundPool?.let { return it }
      runCatching {
        SoundPool.Builder()
          .setMaxStreams(4)
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build()
          )
          .build()
          .also { pool ->
            pool.setOnLoadCompleteListener { _, sampleId, status ->
              if (status == 0) {
                readySet.add(sampleId)
              }
            }
            soundPool = pool
          }
      }.getOrNull()
    }
  }

  private fun ensurePlayHandler(): Handler? {
    if (released) return null
    playHandler?.let { return it }
    return synchronized(playThreadLock) {
      if (released) return null
      playHandler?.let { return it }
      val thread = HandlerThread("vitur-nav-sound", android.os.Process.THREAD_PRIORITY_AUDIO)
      thread.start()
      playThread = thread
      Handler(thread.looper).also { playHandler = it }
    }
  }

  /**
   * Generates cached WAV samples and loads them asynchronously off the main thread.
   * Warms up only the active theme first (3 tiny cues instead of 12) for fast cold start.
   */
  fun warmUpAsync(priorityThemeId: String? = null) {
    if (released) return
    val targetTheme = themeIdEnum(priorityThemeId ?: LayoutThemeId.STANDARD.id)
    if (initialized && warmedThemes.contains(targetTheme.id)) return
    initialized = true
    if (!warmedThemes.add(targetTheme.id)) return
    scope.launch {
      val pool = ensureSoundPool() ?: return@launch
      val dir = File(appContext.cacheDir, CACHE_DIR_NAME)
      if (!dir.exists()) {
        dir.mkdirs()
      }
      for (event in NavSoundEvent.entries) {
        if (released) return@launch
        val key = soundKey(targetTheme, event)
        val file = File(dir, "${key}.wav")
        runCatching {
          if (!file.exists() || file.length() < 128L) {
            val pcm = synthesizePcm(targetTheme, event)
            writeWavFile(file, pcm, SAMPLE_RATE)
          }
          if (!released) {
            val sampleId = pool.load(file.absolutePath, 1)
            if (sampleId != 0) {
              loadedIds[key] = sampleId
            }
          }
        }
      }
    }
  }

  fun play(
    event: NavSoundEvent,
    layoutThemeId: String,
    muted: Boolean,
    volumePercent: Int,
  ) {
    if (muted || released) return
    val clampedVol = volumePercent.coerceIn(0, 100)
    if (clampedVol <= 0) return

    val now = SystemClock.uptimeMillis()
    when (event) {
      NavSoundEvent.MOVE -> {
        if (now - lastMoveMs < MOVE_MIN_INTERVAL_MS) return
        lastMoveMs = now
      }
      NavSoundEvent.CONFIRM,
      NavSoundEvent.BACK -> {
        if (now - lastActionMs < ACTION_MIN_INTERVAL_MS) return
        lastActionMs = now
      }
    }

    val theme = themeIdEnum(layoutThemeId)
    if (!initialized || !warmedThemes.contains(theme.id)) {
      warmUpAsync(theme.id)
      return
    }

    val pool = soundPool ?: return
    val sampleId = loadedIds[soundKey(theme, event)] ?: return
    if (!readySet.contains(sampleId)) return

    // Soft perceptual curve so 50% feels comfortable on living-room TVs
    val normalized = (clampedVol / 100f).let { it * it }
    val eventGain =
      when (event) {
        NavSoundEvent.MOVE -> 0.52f
        NavSoundEvent.CONFIRM -> 0.76f
        NavSoundEvent.BACK -> 0.62f
      }
    val volume = (normalized * eventGain).coerceIn(0.02f, 0.9f)
    // Offload SoundPool.play() IPC off the UI thread so dispatchKeyEvent never stalls a frame on TVs.
    val handler = ensurePlayHandler() ?: return
    handler.post {
      if (!released) {
        runCatching {
          pool.play(sampleId, volume, volume, 1, 0, 1f)
        }
      }
    }
  }

  fun release() {
    if (released) return
    released = true
    scope.cancel()
    synchronized(playThreadLock) {
      playHandler?.removeCallbacksAndMessages(null)
      playHandler = null
      playThread?.quitSafely()
      playThread = null
    }
    synchronized(poolLock) {
      runCatching { soundPool?.release() }
      soundPool = null
    }
    loadedIds.clear()
    readySet.clear()
    warmedThemes.clear()
  }

  private fun themeIdEnum(id: String): LayoutThemeId =
    LayoutThemeId.entries.firstOrNull { it.id == id } ?: LayoutThemeId.STANDARD

  private fun soundKey(theme: LayoutThemeId, event: NavSoundEvent): String =
    "${theme.id}_${event.name.lowercase()}"

  private fun synthesizePcm(theme: LayoutThemeId, event: NavSoundEvent): ShortArray =
    when (theme) {
      LayoutThemeId.PRISM -> synthesizePlayStatoon(event)
      LayoutThemeId.CINEMA -> synthesizeMacOs(event)
      LayoutThemeId.HORIZON -> synthesizeHorizon(event)
      LayoutThemeId.STANDARD -> synthesizeStandard(event)
    }

  /** PlayStatoon: crisp crystalline console navigation cues. */
  private fun synthesizePlayStatoon(event: NavSoundEvent): ShortArray =
    when (event) {
      NavSoundEvent.MOVE ->
        renderSamples(durationSec = 0.055) { t ->
          val env = attackDecay(t, 0.0025, 62.0)
          val f = 760.0 + 340.0 * (1.0 - exp(-t * 95.0))
          val body = 0.65 * sin(2.0 * PI * f * t) + 0.25 * sin(2.0 * PI * f * 2.0 * t)
          body * env * 0.48
        }
      NavSoundEvent.CONFIRM ->
        renderSamples(durationSec = 0.145) { t ->
          val env1 = attackDecay(t, 0.003, 24.0)
          val env2 = if (t > 0.032) attackDecay(t - 0.032, 0.003, 19.0) else 0.0
          val note1 = 0.55 * sin(2.0 * PI * 659.25 * t) * env1 // E5
          val note2 =
            if (t > 0.032) {
              (0.55 * sin(2.0 * PI * 987.77 * (t - 0.032)) +
                0.22 * sin(2.0 * PI * 1975.53 * (t - 0.032))) * env2 // B5
            } else {
              0.0
            }
          (note1 + note2) * 0.42
        }
      NavSoundEvent.BACK ->
        renderSamples(durationSec = 0.105) { t ->
          val env = attackDecay(t, 0.003, 30.0)
          val f = 620.0 * exp(-t * 6.5) + 190.0
          (0.75 * sin(2.0 * PI * f * t) + 0.18 * sin(2.0 * PI * (f * 1.5) * t)) * env * 0.44
        }
    }

  /** MacOS: ultra-clean muted glass/taptic minimalist ticks. */
  private fun synthesizeMacOs(event: NavSoundEvent): ShortArray =
    when (event) {
      NavSoundEvent.MOVE ->
        renderSamples(durationSec = 0.028) { t ->
          val env = attackDecay(t, 0.0012, 165.0)
          val click = 0.65 * sin(2.0 * PI * 1180.0 * t) + 0.35 * sin(2.0 * PI * 2320.0 * t)
          click * env * 0.38
        }
      NavSoundEvent.CONFIRM ->
        renderSamples(durationSec = 0.075) { t ->
          val env = attackDecay(t, 0.0018, 48.0)
          val body = 0.62 * sin(2.0 * PI * 880.0 * t) + 0.28 * sin(2.0 * PI * 1320.0 * t)
          body * env * 0.44
        }
      NavSoundEvent.BACK ->
        renderSamples(durationSec = 0.062) { t ->
          val env = attackDecay(t, 0.0018, 60.0)
          val f = 540.0 * exp(-t * 14.0) + 210.0
          0.8 * sin(2.0 * PI * f * t) * env * 0.40
        }
    }

  /** Horizon: sleek soft synth pluck with subtle upward sheen. */
  private fun synthesizeHorizon(event: NavSoundEvent): ShortArray =
    when (event) {
      NavSoundEvent.MOVE ->
        renderSamples(durationSec = 0.048) { t ->
          val env = attackDecay(t, 0.002, 74.0)
          val f = 520.0 + 180.0 * (1.0 - exp(-t * 70.0))
          (0.70 * sin(2.0 * PI * f * t) + 0.20 * sin(2.0 * PI * (f * 2.0) * t)) * env * 0.42
        }
      NavSoundEvent.CONFIRM ->
        renderSamples(durationSec = 0.13) { t ->
          val env = attackDecay(t, 0.003, 22.0)
          val f1 = 523.25 // C5
          val f2 = 783.99 // G5
          val sweep = if (t > 0.025) 0.50 * sin(2.0 * PI * f2 * (t - 0.025)) * attackDecay(t - 0.025, 0.002, 22.0) else 0.0
          (0.55 * sin(2.0 * PI * f1 * t) * env + sweep) * 0.42
        }
      NavSoundEvent.BACK ->
        renderSamples(durationSec = 0.095) { t ->
          val env = attackDecay(t, 0.0025, 34.0)
          val f = 460.0 * exp(-t * 8.0) + 150.0
          0.78 * sin(2.0 * PI * f * t) * env * 0.40
        }
    }

  /** Standard: warm soft rounded wooden pop ("пуньк / тунк"). */
  private fun synthesizeStandard(event: NavSoundEvent): ShortArray =
    when (event) {
      NavSoundEvent.MOVE ->
        renderSamples(durationSec = 0.044) { t ->
          val env = attackDecay(t, 0.0025, 82.0)
          val f = 310.0 + 140.0 * exp(-t * 55.0)
          0.85 * sin(2.0 * PI * f * t) * env * 0.52
        }
      NavSoundEvent.CONFIRM ->
        renderSamples(durationSec = 0.095) { t ->
          val env = attackDecay(t, 0.003, 35.0)
          val f = 440.0 + 160.0 * (1.0 - exp(-t * 36.0))
          (0.70 * sin(2.0 * PI * f * t) + 0.18 * sin(2.0 * PI * f * 2.0 * t)) * env * 0.48
        }
      NavSoundEvent.BACK ->
        renderSamples(durationSec = 0.080) { t ->
          val env = attackDecay(t, 0.003, 42.0)
          val f = 380.0 * exp(-t * 10.5) + 140.0
          0.82 * sin(2.0 * PI * f * t) * env * 0.48
        }
    }

  private inline fun renderSamples(durationSec: Double, sampleAt: (Double) -> Double): ShortArray {
    val count = (SAMPLE_RATE * durationSec).toInt().coerceAtLeast(16)
    val out = ShortArray(count)
    val fadeOutSamples = (SAMPLE_RATE * 0.006).toInt().coerceAtLeast(8)
    for (i in 0 until count) {
      val t = i.toDouble() / SAMPLE_RATE
      var v = sampleAt(t)
      if (i > count - fadeOutSamples) {
        val rem = (count - i).toDouble() / fadeOutSamples
        v *= rem
      }
      out[i] = (v.coerceIn(-0.98, 0.98) * Short.MAX_VALUE).toInt().toShort()
    }
    return out
  }

  private fun attackDecay(t: Double, attackSec: Double, decayRate: Double): Double {
    if (t < 0.0) return 0.0
    val attack = if (t < attackSec) (t / attackSec) else 1.0
    return attack * exp(-t * decayRate)
  }

  private fun writeWavFile(file: File, samples: ShortArray, sampleRate: Int) {
    val dataSize = samples.size * 2
    val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
    header.put("RIFF".toByteArray(Charsets.US_ASCII))
    header.putInt(36 + dataSize)
    header.put("WAVE".toByteArray(Charsets.US_ASCII))
    header.put("fmt ".toByteArray(Charsets.US_ASCII))
    header.putInt(16) // PCM chunk size
    header.putShort(1) // AudioFormat PCM
    header.putShort(1) // Mono
    header.putInt(sampleRate)
    header.putInt(sampleRate * 2) // ByteRate
    header.putShort(2) // BlockAlign
    header.putShort(16) // BitsPerSample
    header.put("data".toByteArray(Charsets.US_ASCII))
    header.putInt(dataSize)

    val pcmBytes = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
    for (s in samples) {
      pcmBytes.putShort(s)
    }

    FileOutputStream(file).use { out ->
      out.write(header.array())
      out.write(pcmBytes.array())
    }
  }

  companion object {
    private const val SAMPLE_RATE = 22_050
    private const val CACHE_DIR_NAME = "nav_sounds_v1"
    private const val MOVE_MIN_INTERVAL_MS = 80L
    private const val ACTION_MIN_INTERVAL_MS = 65L
  }
}
