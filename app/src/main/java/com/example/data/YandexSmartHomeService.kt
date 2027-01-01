package com.example.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.compose.runtime.Immutable
import java.io.IOException
import java.security.KeyStore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

@Immutable
data class YandexRoom(
  val id: String,
  val name: String,
)

@Immutable
data class YandexScenario(
  val id: String,
  val name: String,
  val isActive: Boolean = true,
)

@Immutable
data class YandexSmartDevice(
  val id: String,
  val name: String,
  val type: String,
  val roomId: String? = null,
  val roomName: String = "Без комнаты",
  val supportsOnOff: Boolean = false,
  val isOn: Boolean = false,
  val supportsBrightness: Boolean = false,
  val brightnessPercent: Int? = null,
  val brightnessMin: Int = 1,
  val brightnessMax: Int = 100,
)

@Immutable
data class YandexSmartHomeState(
  val isOpen: Boolean = false,
  val hasToken: Boolean = false,
  val showTokenSetup: Boolean = false,
  val isLoading: Boolean = false,
  val busyDeviceIds: Set<String> = emptySet(),
  val runningScenarioId: String? = null,
  val rooms: List<YandexRoom> = emptyList(),
  val selectedRoomId: String? = null,
  val devices: List<YandexSmartDevice> = emptyList(),
  val scenarios: List<YandexScenario> = emptyList(),
  val statusMessage: String? = null,
  val statusIsError: Boolean = false,
  val lastUpdatedLabel: String = "",
)

data class YandexSmartHomeSnapshot(
  val rooms: List<YandexRoom>,
  val devices: List<YandexSmartDevice>,
  val scenarios: List<YandexScenario>,
)

class YandexSmartHomeService(context: Context) {

  private val appContext = context.applicationContext
  private val prefs by lazy(LazyThreadSafetyMode.PUBLICATION) {
    appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  private val httpClient: OkHttpClient by lazy {
    SharedHttpClient.base.newBuilder()
      .connectTimeout(3, TimeUnit.SECONDS)
      .readTimeout(4, TimeUnit.SECONDS)
      .writeTimeout(4, TimeUnit.SECONDS)
      .retryOnConnectionFailure(true)
      .build()
  }

  @Volatile private var cachedToken: String? = null
  @Volatile private var tokenCacheLoaded: Boolean = false

  fun hasToken(): Boolean {
    if (tokenCacheLoaded) return !cachedToken.isNullOrBlank()
    return prefs.contains(KEY_TOKEN_ENC) || !prefs.getString(KEY_TOKEN_FALLBACK, null).isNullOrBlank()
  }

  suspend fun readTokenAsync(): String? = withContext(Dispatchers.IO) { readToken() }

  fun readToken(): String? {
    if (tokenCacheLoaded) return cachedToken
    val encrypted = prefs.getString(KEY_TOKEN_ENC, null)
    if (!encrypted.isNullOrBlank()) {
      val decrypted = decryptFromStorage(encrypted)
      if (!decrypted.isNullOrBlank()) {
        cachedToken = decrypted
        tokenCacheLoaded = true
        return decrypted
      }
    }
    val fallback = prefs.getString(KEY_TOKEN_FALLBACK, null)?.takeIf { it.isNotBlank() }
    cachedToken = fallback
    tokenCacheLoaded = true
    return fallback
  }

  fun saveToken(rawToken: String): Boolean {
    val cleaned = sanitizeToken(rawToken)
    if (cleaned.isBlank()) return false
    val encoded = encryptForStorage(cleaned)
    cachedToken = cleaned
    tokenCacheLoaded = true
    return if (!encoded.isNullOrBlank()) {
      prefs.edit().putString(KEY_TOKEN_ENC, encoded).remove(KEY_TOKEN_FALLBACK).apply()
      true
    } else {
      // Some low-end Android TV firmwares have broken AndroidKeyStore providers; keep local private fallback.
      prefs.edit().putString(KEY_TOKEN_FALLBACK, cleaned).remove(KEY_TOKEN_ENC).apply()
      true
    }
  }

  fun clearToken() {
    cachedToken = null
    tokenCacheLoaded = true
    prefs.edit().remove(KEY_TOKEN_ENC).remove(KEY_TOKEN_FALLBACK).apply()
  }

  fun currentTimeLabel(): String =
    runCatching { SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()) }.getOrDefault("")

  suspend fun fetchHomeInfo(tokenOverride: String? = null): Result<YandexSmartHomeSnapshot> =
    withContext(Dispatchers.IO) {
      val token = sanitizeToken(tokenOverride ?: readToken().orEmpty())
      if (token.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Не задан OAuth-токен Яндекса"))
      }
      if (isLikelyClientId(token)) {
        return@withContext Result.failure(
          IllegalStateException(
            "Вместо OAuth-токена (y0_...) указан ClientID приложения (32 символа). Откройте в браузере:\n${oauthAuthorizeUrl(token)}"
          )
        )
      }

      runCatching {
        val req =
          Request.Builder()
            .url("$BASE_URL/user/info")
            .header("Authorization", "Bearer $token")
            .get()
            .build()

        httpClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            throw IOException(friendlyHttpError(resp.code, body))
          }
          parseHomeInfo(body)
        }
      }.recoverCatching { err ->
        throw IOException(friendlyExceptionMessage(err), err)
      }
    }

  suspend fun setDeviceOnOff(deviceId: String, turnOn: Boolean): Result<Unit> =
    sendDeviceAction(
      deviceId = deviceId,
      actionType = "devices.capabilities.on_off",
      instance = "on",
      value = turnOn,
    )

  suspend fun setDeviceBrightness(deviceId: String, percent: Int): Result<Unit> =
    sendDeviceAction(
      deviceId = deviceId,
      actionType = "devices.capabilities.range",
      instance = "brightness",
      value = percent.coerceIn(1, 100),
    )

  suspend fun runScenario(scenarioId: String): Result<Unit> =
    withContext(Dispatchers.IO) {
      val token = sanitizeToken(readToken().orEmpty())
      if (token.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Не задан OAuth-токен Яндекса"))
      }
      runCatching {
        val req =
          Request.Builder()
            .url("$BASE_URL/scenarios/$scenarioId/actions")
            .header("Authorization", "Bearer $token")
            .post("{}".toRequestBody(JSON_MEDIA_TYPE))
            .build()
        httpClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            throw IOException(friendlyHttpError(resp.code, body))
          }
          val status = runCatching { JSONObject(body).optString("status") }.getOrDefault("")
          if (status.equals("error", ignoreCase = true)) {
            val msg = runCatching { JSONObject(body).optString("message") }.getOrDefault("")
            throw IOException(msg.ifBlank { "Не удалось запустить сценарий" })
          }
        }
      }.recoverCatching { err ->
        throw IOException(friendlyExceptionMessage(err), err)
      }
    }

  private suspend fun sendDeviceAction(
    deviceId: String,
    actionType: String,
    instance: String,
    value: Any,
  ): Result<Unit> =
    withContext(Dispatchers.IO) {
      val token = sanitizeToken(readToken().orEmpty())
      if (token.isBlank()) {
        return@withContext Result.failure(IllegalStateException("Не задан OAuth-токен Яндекса"))
      }

      runCatching {
        val payload =
          JSONObject().put(
            "devices",
            JSONArray().put(
              JSONObject()
                .put("id", deviceId)
                .put(
                  "actions",
                  JSONArray().put(
                    JSONObject()
                      .put("type", actionType)
                      .put(
                        "state",
                        JSONObject()
                          .put("instance", instance)
                          .put("value", value),
                      )
                  ),
                )
            ),
          )

        val req =
          Request.Builder()
            .url("$BASE_URL/devices/actions")
            .header("Authorization", "Bearer $token")
            .post(payload.toString().toRequestBody(JSON_MEDIA_TYPE))
            .build()

        httpClient.newCall(req).execute().use { resp ->
          val body = resp.body?.string().orEmpty()
          if (!resp.isSuccessful) {
            throw IOException(friendlyHttpError(resp.code, body))
          }
          val root = runCatching { JSONObject(body) }.getOrNull()
          val devicesArr = root?.optJSONArray("devices")
          val firstDevice = devicesArr?.optJSONObject(0)
          val firstCap = firstDevice?.optJSONArray("capabilities")?.optJSONObject(0)
          val actionResult = firstCap?.optJSONObject("state")?.optJSONObject("action_result")
          val actionStatus = actionResult?.optString("status").orEmpty()
          if (actionStatus.equals("ERROR", ignoreCase = true)) {
            val errMsg = actionResult?.optString("error_message").orEmpty()
            val errCode = actionResult?.optString("error_code").orEmpty()
            throw IOException(
              when {
                errMsg.isNotBlank() -> errMsg
                errCode == "DEVICE_UNREACHABLE" -> "Устройство не в сети"
                errCode.isNotBlank() -> "Ошибка устройства ($errCode)"
                else -> "Устройство не выполнило команду"
              }
            )
          }
        }
      }.recoverCatching { err ->
        throw IOException(friendlyExceptionMessage(err), err)
      }
    }

  private fun parseHomeInfo(rawJson: String): YandexSmartHomeSnapshot {
    val root = JSONObject(rawJson)
    val status = root.optString("status")
    if (status.equals("error", ignoreCase = true)) {
      val msg = root.optString("message")
      throw IOException(msg.ifBlank { "Ошибка API умного дома Яндекс" })
    }

    val roomMap = LinkedHashMap<String, String>()
    val rooms = ArrayList<YandexRoom>()
    val roomsArr = root.optJSONArray("rooms") ?: JSONArray()
    for (i in 0 until roomsArr.length()) {
      val r = roomsArr.optJSONObject(i) ?: continue
      val id = r.optString("id").trim()
      val name = r.optString("name").trim()
      if (id.isNotBlank() && name.isNotBlank()) {
        roomMap[id] = name
        rooms.add(YandexRoom(id = id, name = name))
      }
    }

    val devices = ArrayList<YandexSmartDevice>()
    val devArr = root.optJSONArray("devices") ?: JSONArray()
    for (i in 0 until devArr.length()) {
      val d = devArr.optJSONObject(i) ?: continue
      val id = d.optString("id").trim()
      val name = d.optString("name").trim()
      val type = d.optString("type").trim()
      if (id.isBlank() || name.isBlank()) continue
      val roomId = d.optString("room").takeIf { it.isNotBlank() && it != "null" }
      val roomName = roomId?.let { roomMap[it] } ?: "Без комнаты"

      var supportsOnOff = false
      var isOn = false
      var supportsBrightness = false
      var brightnessVal: Int? = null
      var brightMin = 1
      var brightMax = 100

      val caps = d.optJSONArray("capabilities") ?: JSONArray()
      for (c in 0 until caps.length()) {
        val cap = caps.optJSONObject(c) ?: continue
        val capType = cap.optString("type")
        val state = cap.optJSONObject("state")
        val params = cap.optJSONObject("parameters")
        when (capType) {
          "devices.capabilities.on_off" -> {
            supportsOnOff = true
            if (state != null && state.optString("instance") == "on") {
              isOn = state.optBoolean("value", false)
            }
          }
          "devices.capabilities.range" -> {
            val instance =
              params?.optString("instance")?.takeIf { it.isNotBlank() }
                ?: state?.optString("instance").orEmpty()
            if (instance == "brightness") {
              supportsBrightness = true
              val range = params?.optJSONObject("range")
              if (range != null) {
                brightMin = range.optInt("min", 1).coerceAtLeast(1)
                brightMax = range.optInt("max", 100).coerceAtLeast(brightMin)
              }
              if (state != null && !state.isNull("value")) {
                brightnessVal = state.optDouble("value", 100.0).toInt().coerceIn(brightMin, brightMax)
              }
            }
          }
        }
      }

      val isPassiveSpeaker =
        !supportsOnOff &&
          !supportsBrightness &&
          (type.contains("smart_speaker", ignoreCase = true) ||
            type.contains("station", ignoreCase = true) ||
            name.contains("яндекс станция", ignoreCase = true) ||
            name.contains("яндекс.станция", ignoreCase = true) ||
            name.contains("станция", ignoreCase = true))
      if (isPassiveSpeaker) continue

      devices.add(
        YandexSmartDevice(
          id = id,
          name = name,
          type = type,
          roomId = roomId,
          roomName = roomName,
          supportsOnOff = supportsOnOff,
          isOn = isOn,
          supportsBrightness = supportsBrightness,
          brightnessPercent = brightnessVal,
          brightnessMin = brightMin,
          brightnessMax = brightMax,
        )
      )
    }

    val scenarios = ArrayList<YandexScenario>()
    val scenArr = root.optJSONArray("scenarios") ?: JSONArray()
    for (i in 0 until scenArr.length()) {
      val s = scenArr.optJSONObject(i) ?: continue
      val id = s.optString("id").trim()
      val name = s.optString("name").trim()
      val active = s.optBoolean("is_active", true)
      if (id.isNotBlank() && name.isNotBlank() && active) {
        scenarios.add(YandexScenario(id = id, name = name, isActive = true))
      }
    }

    // Controllable devices first, then alphabetical for predictable TV remote navigation
    devices.sortWith(
      compareByDescending<YandexSmartDevice> { it.supportsOnOff }
        .thenBy { it.roomName.lowercase(Locale.ROOT) }
        .thenBy { it.name.lowercase(Locale.ROOT) }
    )

    return YandexSmartHomeSnapshot(
      rooms = rooms,
      devices = devices,
      scenarios = scenarios,
    )
  }

  private fun friendlyHttpError(code: Int, body: String): String {
    val apiMsg = runCatching { JSONObject(body).optString("message") }.getOrDefault("")
    return when (code) {
      401 -> "Ошибка 401: неверный или устаревший OAuth-токен"
      403 -> "Ошибка 403: у токена нет прав iot:view / iot:control"
      404 -> "Устройство или сценарий не найден (404)"
      429 -> "Слишком много запросов к Яндексу (429)"
      in 500..599 -> "Сервер умного дома Яндекс временно недоступен ($code)"
      else -> if (apiMsg.isNotBlank()) "$apiMsg ($code)" else "Ошибка сети ($code)"
    }
  }

  private fun friendlyExceptionMessage(err: Throwable): String {
    if (err is IOException && !err.message.isNullOrBlank()) return err.message!!
    return when (err) {
      is IllegalArgumentException -> "Токен содержит недопустимые символы — проверьте, что вставлен только сам токен"
      is java.net.UnknownHostException -> "Нет доступа к api.iot.yandex.net — проверьте интернет"
      is java.net.SocketTimeoutException -> "Превышено время ожидания ответа от Яндекса"
      else -> err.message?.takeIf { it.isNotBlank() } ?: "Ошибка соединения с Яндексом"
    }
  }

  private fun getOrCreateKey(): SecretKey? =
    runCatching {
      val ks = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
      (ks.getKey(KEYSTORE_ALIAS, null) as? SecretKey)?.let { return@runCatching it }
      val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
      val spec =
        KeyGenParameterSpec.Builder(
          KEYSTORE_ALIAS,
          KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
        )
          .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
          .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
          .setKeySize(256)
          .build()
      keyGen.init(spec)
      keyGen.generateKey()
    }.getOrNull()

  private fun encryptForStorage(plain: String): String? =
    runCatching {
      val key = getOrCreateKey() ?: return null
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.ENCRYPT_MODE, key)
      val iv = cipher.iv
      val ct = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
      val ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP)
      val ctB64 = Base64.encodeToString(ct, Base64.NO_WRAP)
      "$ivB64:$ctB64"
    }.getOrNull()

  private fun decryptFromStorage(stored: String): String? =
    runCatching {
      val parts = stored.split(":", limit = 2)
      if (parts.size != 2) return null
      val key = getOrCreateKey() ?: return null
      val iv = Base64.decode(parts[0], Base64.NO_WRAP)
      val ct = Base64.decode(parts[1], Base64.NO_WRAP)
      val cipher = Cipher.getInstance(TRANSFORMATION)
      cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
      String(cipher.doFinal(ct), Charsets.UTF_8)
    }.getOrNull()

  companion object {
    private const val BASE_URL = "https://api.iot.yandex.net/v1.0"
    private const val PREFS_NAME = "vitur_yandex_smart_home_prefs"
    private const val KEY_TOKEN_ENC = "oauth_token_enc"
    private const val KEY_TOKEN_FALLBACK = "oauth_token_fallback"
    private const val ANDROID_KEYSTORE = "AndroidKeyStore"
    private const val KEYSTORE_ALIAS = "vitur_yandex_iot_key_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
    private val WHITESPACE_AND_INVISIBLE = Regex("[\\s\\u200B-\\u200D\\uFEFF]+")
    private val CLIENT_ID_HEX_REGEX = Regex("^[0-9a-fA-F]{32}$")
    private val ACCESS_TOKEN_URL_REGEX = Regex("[#?&]access_token=([^&\\s]+)", RegexOption.IGNORE_CASE)
    private val AUTH_SCHEME_PREFIX_REGEX = Regex("^(?:bearer|oauth)\\s+", RegexOption.IGNORE_CASE)

    fun sanitizeToken(raw: String): String {
      val trimmed = raw.trim().trim('"', '\'')
      val urlMatch = ACCESS_TOKEN_URL_REGEX.find(trimmed)
      val extracted =
        if (urlMatch != null) {
          val encoded = urlMatch.groupValues[1]
          runCatching { java.net.URLDecoder.decode(encoded, "UTF-8") }.getOrDefault(encoded)
        } else {
          trimmed.replace(AUTH_SCHEME_PREFIX_REGEX, "")
        }
      return extracted
        .trim('"', '\'')
        .replace(WHITESPACE_AND_INVISIBLE, "")
    }

    fun isLikelyClientId(token: String): Boolean = CLIENT_ID_HEX_REGEX.matches(token)

    fun oauthAuthorizeUrl(clientId: String): String =
      "https://oauth.yandex.ru/authorize?response_type=token&client_id=$clientId"
  }
}
