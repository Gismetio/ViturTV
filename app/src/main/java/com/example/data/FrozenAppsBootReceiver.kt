package com.example.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Lightweight receiver that immediately clears background processes of user-frozen apps
 * right after TV boot so unwanted bloatware does not linger in RAM on low-memory TVs.
 */
class FrozenAppsBootReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
      val appCtx = context.applicationContext
      val pendingResult = goAsync()
      Thread(
        {
          try {
            runCatching { SystemMonitorService.enforceFrozenPackages(appCtx) }
          } finally {
            runCatching { pendingResult.finish() }
          }
        },
        "vitur-boot-freeze",
      ).start()
    }
  }
}
