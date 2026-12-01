package com.nexus.cli

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Push-to-talk policy: never start microphone listening automatically after reboot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        context.getSharedPreferences(VoiceForegroundService.PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(VoiceForegroundService.KEY_MIC_ENABLED, false)
            .apply()
    }
}
