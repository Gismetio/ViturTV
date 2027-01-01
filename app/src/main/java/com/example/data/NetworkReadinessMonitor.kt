package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import androidx.annotation.VisibleForTesting
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Lightweight, leak-free ConnectivityManager monitor exposing [isNetworkValidated]
 * so cold-start API calls and ExoPlayer camera reconnects wait for real internet access
 * instead of stalling on TV boot while Wi-Fi is still associating.
 */
object NetworkReadinessMonitor {

  private val lock = Any()
  private val _isNetworkValidated = MutableStateFlow(true)
  val isNetworkValidated: StateFlow<Boolean> = _isNetworkValidated.asStateFlow()

  private var registeredCm: ConnectivityManager? = null
  private var registeredCallback: ConnectivityManager.NetworkCallback? = null

  fun register(context: Context) {
    val appCtx = context.applicationContext
    val cm =
      runCatching {
          appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }
        .getOrNull() ?: return

    synchronized(lock) {
      _isNetworkValidated.value = checkValidated(cm)
      if (registeredCallback != null) return

      val callback =
        object : ConnectivityManager.NetworkCallback() {
          override fun onAvailable(network: Network) {
            updateFrom(cm, fallbackNetwork = network)
          }

          override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            _isNetworkValidated.value = isValidatedCapabilities(capabilities) || checkValidated(cm)
          }

          override fun onLost(network: Network) {
            updateFrom(cm, fallbackNetwork = null)
          }

          override fun onUnavailable() {
            _isNetworkValidated.value = false
          }
        }

      val registered =
        runCatching {
            cm.registerDefaultNetworkCallback(callback)
          }
          .isSuccess ||
          runCatching {
              val req =
                NetworkRequest.Builder()
                  .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                  .build()
              cm.registerNetworkCallback(req, callback)
            }
            .isSuccess

      if (registered) {
        registeredCm = cm
        registeredCallback = callback
      }
    }
  }

  fun unregister() {
    synchronized(lock) {
      val cm = registeredCm
      val cb = registeredCallback
      registeredCm = null
      registeredCallback = null
      if (cm != null && cb != null) {
        runCatching { cm.unregisterNetworkCallback(cb) }
      }
    }
  }

  fun refresh(context: Context): Boolean {
    val appCtx = context.applicationContext
    val cm =
      runCatching {
          appCtx.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }
        .getOrNull() ?: return _isNetworkValidated.value
    val validated = checkValidated(cm)
    _isNetworkValidated.value = validated
    return validated
  }

  private fun updateFrom(cm: ConnectivityManager, fallbackNetwork: Network?) {
    val validated =
      checkValidated(cm) ||
        (fallbackNetwork != null &&
          runCatching { isValidatedCapabilities(cm.getNetworkCapabilities(fallbackNetwork)) }
            .getOrDefault(false))
    _isNetworkValidated.value = validated
  }

  @Suppress("DEPRECATION")
  internal fun checkValidated(cm: ConnectivityManager): Boolean =
    runCatching {
        val active = cm.activeNetwork
        if (active != null) {
          val caps = cm.getNetworkCapabilities(active)
          if (caps != null) {
            return@runCatching isValidatedCapabilities(caps)
          }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
          false
        } else {
          cm.activeNetworkInfo?.isConnected == true
        }
      }
      .getOrDefault(false)

  private fun isValidatedCapabilities(capabilities: NetworkCapabilities?): Boolean {
    if (capabilities == null) return false
    val hasInternet = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
      hasInternet && capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    } else {
      hasInternet
    }
  }

  @VisibleForTesting
  internal fun setValidatedForTest(value: Boolean) {
    _isNetworkValidated.value = value
  }
}
