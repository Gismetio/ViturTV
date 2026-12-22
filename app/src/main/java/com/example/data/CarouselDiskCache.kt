package com.example.data

import android.content.Context
import com.example.model.PreviewArtKind
import com.example.model.PreviewItem
import com.example.model.PreviewSourceOption
import java.io.File
import java.security.MessageDigest
import org.json.JSONArray
import org.json.JSONObject

class CarouselDiskCache(private val context: Context) {

  data class CachedCarouselEntry(
    val sources: List<PreviewSourceOption>,
    val effectiveSourceId: String,
    val items: List<PreviewItem>,
    val lastAccessedAtMs: Long,
    val updatedAtMs: Long,
  )

  private val cacheDir: File by lazy {
    File(context.cacheDir, "vitur_carousel_cache").apply { mkdirs() }
  }

  private val imageCacheDir: File by lazy {
    File(context.cacheDir, "vitur_image_cache").apply { mkdirs() }
  }

  private val lock = Any()

  fun readIfValid(
    cacheKey: String,
    nowMs: Long = System.currentTimeMillis(),
  ): CachedCarouselEntry? =
    synchronized(lock) {
      val file = fileForKey(cacheKey)
      if (!file.exists()) return null

      val parsed =
        runCatching {
            val root = JSONObject(file.readText(Charsets.UTF_8))
            val schemaVersion = root.optInt("schemaVersion", 1)
            if (schemaVersion < SCHEMA_VERSION) {
              file.delete()
              return@runCatching null
            }
            val lastAccess = root.optLong("lastAccessedAtMs", file.lastModified())
            if (nowMs - lastAccess > MAX_UNUSED_AGE_MS) {
              file.delete()
              return@runCatching null
            }
            val updatedAt = root.optLong("updatedAtMs", lastAccess)
            val effectiveSourceId =
              root.optString("effectiveSourceId", PreviewSourceOption.ID_ALL)
            val sourcesArray = root.optJSONArray("sources") ?: JSONArray()
            val sources =
              buildList {
                for (i in 0 until sourcesArray.length()) {
                  val obj = sourcesArray.optJSONObject(i) ?: continue
                  val id = obj.optString("id")
                  val label = obj.optString("label")
                  if (id.isNotBlank() && label.isNotBlank()) {
                    val chId = if (obj.has("channelId") && !obj.isNull("channelId")) obj.optLong("channelId") else null
                    add(PreviewSourceOption(id = id, label = label, channelId = chId))
                  }
                }
              }

            val itemsArray = root.optJSONArray("items") ?: JSONArray()
            val items =
              buildList {
                for (i in 0 until itemsArray.length()) {
                  val obj = itemsArray.optJSONObject(i) ?: continue
                  val id = obj.optString("id")
                  val appId = obj.optString("appId")
                  val title = obj.optString("title")
                  if (id.isBlank() || appId.isBlank() || title.isBlank()) continue
                  val artKindName = obj.optString("artKind", PreviewArtKind.GENERIC.name)
                  val artKind =
                    runCatching { PreviewArtKind.valueOf(artKindName) }
                      .getOrDefault(PreviewArtKind.GENERIC)
                  add(
                    PreviewItem(
                      id = id,
                      appId = appId,
                      title = title,
                      subtitle = obj.optString("subtitle", ""),
                      badge = obj.optString("badge").takeIf { it.isNotBlank() },
                      imageUrl = obj.optString("imageUrl").takeIf { it.isNotBlank() },
                      fallbackImageUrl = obj.optString("fallbackImageUrl").takeIf { it.isNotBlank() },
                      videoUrl = obj.optString("videoUrl").takeIf { it.isNotBlank() },
                      youtubeVideoId = obj.optString("youtubeVideoId").takeIf { it.isNotBlank() },
                      intentUri = obj.optString("intentUri").takeIf { it.isNotBlank() },
                      targetPackage = obj.optString("targetPackage").takeIf { it.isNotBlank() },
                      accentStartHex = obj.optLong("accentStartHex", 0xFF0F294A),
                      accentEndHex = obj.optLong("accentEndHex", 0xFF1E3A8A),
                      artKind = artKind,
                      durationMillis = obj.optLong("durationMillis", 0L).coerceAtLeast(0L),
                      playbackPositionMillis =
                        obj.optLong("playbackPositionMillis", 0L).coerceAtLeast(0L),
                    )
                  )
                }
              }

            if (items.isEmpty()) {
              file.delete()
              return@runCatching null
            }

            // Only refresh lastAccessedAtMs on disk periodically to avoid blocking cold boot on flash writes
            val effectiveAccessMs =
              if (nowMs - lastAccess >= TOUCH_UPDATE_INTERVAL_MS) {
                root.put("lastAccessedAtMs", nowMs)
                runCatching {
                  writeAtomically(file, root.toString(), nowMs)
                }
                nowMs
              } else {
                lastAccess
              }

            CachedCarouselEntry(
              sources = sources,
              effectiveSourceId = effectiveSourceId,
              items = items,
              lastAccessedAtMs = effectiveAccessMs,
              updatedAtMs = updatedAt,
            )
          }
          .getOrNull()

      if (parsed == null) {
        runCatching { file.delete() }
      }
      parsed
    }

  fun write(
    cacheKey: String,
    sources: List<PreviewSourceOption>,
    effectiveSourceId: String,
    items: List<PreviewItem>,
    nowMs: Long = System.currentTimeMillis(),
    lastAccessedAtMs: Long = nowMs,
  ) {
    if (items.isEmpty()) return
    synchronized(lock) {
      runCatching {
        val sourcesArray = JSONArray()
        sources.forEach { src ->
          sourcesArray.put(
            JSONObject().apply {
              put("id", src.id)
              put("label", src.label)
              if (src.channelId != null) put("channelId", src.channelId)
            }
          )
        }

        val itemsArray = JSONArray()
        items.forEach { item ->
          itemsArray.put(
            JSONObject().apply {
              put("id", item.id)
              put("appId", item.appId)
              put("title", item.title)
              put("subtitle", item.subtitle)
              if (!item.badge.isNullOrBlank()) put("badge", item.badge)
              if (!item.imageUrl.isNullOrBlank()) put("imageUrl", item.imageUrl)
              if (!item.fallbackImageUrl.isNullOrBlank()) put("fallbackImageUrl", item.fallbackImageUrl)
              if (!item.videoUrl.isNullOrBlank()) put("videoUrl", item.videoUrl)
              if (!item.youtubeVideoId.isNullOrBlank()) put("youtubeVideoId", item.youtubeVideoId)
              if (!item.intentUri.isNullOrBlank()) put("intentUri", item.intentUri)
              if (!item.targetPackage.isNullOrBlank()) put("targetPackage", item.targetPackage)
              put("accentStartHex", item.accentStartHex)
              put("accentEndHex", item.accentEndHex)
              put("artKind", item.artKind.name)
              if (item.durationMillis > 0L) put("durationMillis", item.durationMillis)
              if (item.playbackPositionMillis > 0L) {
                put("playbackPositionMillis", item.playbackPositionMillis)
              }
            }
          )
        }

        val root =
          JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("lastAccessedAtMs", lastAccessedAtMs)
            put("updatedAtMs", nowMs)
            put("effectiveSourceId", effectiveSourceId)
            put("sources", sourcesArray)
            put("items", itemsArray)
          }
        val file = fileForKey(cacheKey)
        writeAtomically(file, root.toString(), lastAccessedAtMs)
      }
    }
  }

  fun purgeExpired(nowMs: Long = System.currentTimeMillis()): Int =
    synchronized(lock) {
      var removed = 0
      runCatching {
        cacheDir.listFiles()?.forEach { file ->
          if (!file.isFile) return@forEach
          val lastAccess =
            runCatching {
                JSONObject(file.readText(Charsets.UTF_8))
                  .optLong("lastAccessedAtMs", file.lastModified())
              }
              .getOrElse { file.lastModified() }
          if (nowMs - lastAccess > MAX_UNUSED_AGE_MS) {
            if (file.delete()) removed++
          }
        }
      }
      runCatching {
        imageCacheDir.listFiles()?.forEach { file ->
          if (
            file.isFile &&
              !file.name.startsWith("journal") &&
              !file.name.endsWith(".tmp") &&
              (nowMs - file.lastModified() > MAX_UNUSED_AGE_MS)
          ) {
            if (file.delete()) removed++
          }
        }
      }
      removed
    }

  fun clearAll() {
    synchronized(lock) {
      runCatching {
        cacheDir.listFiles()?.forEach { if (it.isFile) it.delete() }
      }
    }
  }

  private fun writeAtomically(target: File, content: String, timestampMs: Long) {
    val tmpFile = File(target.parentFile, "${target.name}.tmp")
    tmpFile.writeText(content, Charsets.UTF_8)
    if (!tmpFile.renameTo(target)) {
      target.writeText(content, Charsets.UTF_8)
      runCatching { tmpFile.delete() }
    }
    target.setLastModified(timestampMs)
  }

  private fun fileForKey(key: String): File {
    val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
    val hex = digest.joinToString("") { "%02x".format(it) }.take(32)
    return File(cacheDir, "$hex.json")
  }

  companion object {
    private const val SCHEMA_VERSION: Int = 2
    const val MAX_UNUSED_AGE_MS: Long = 2L * 24L * 60L * 60L * 1000L
    private const val TOUCH_UPDATE_INTERVAL_MS: Long = 6L * 60L * 60L * 1000L
  }
}
