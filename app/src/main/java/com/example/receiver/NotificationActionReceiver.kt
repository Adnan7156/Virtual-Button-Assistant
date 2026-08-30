package com.example.receiver

import android.app.admin.DevicePolicyManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.Toast
import com.example.data.SettingsRepository
import com.example.service.OverlayService
import com.example.service.VirtualButtonsAccessibilityService
import com.example.service.VirtualButtonsDeviceAdminReceiver
import com.example.util.AudioManagerHelper
import com.example.util.HapticHelper

class NotificationActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = SettingsRepository.getInstance(context)
        val settings = repo.getSettings()
        val audioManager = AudioManagerHelper(context)
        val haptic = HapticHelper(context)

        when (intent.action) {
            ACTION_VOL_UP -> {
                haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                audioManager.increaseVolume(settings.streamType)
            }
            ACTION_VOL_DOWN -> {
                haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                audioManager.decreaseVolume(settings.streamType)
            }
            ACTION_LOCK -> {
                haptic.performLongPressFeedback(settings.vibrationEnabled)
                val locked = VirtualButtonsAccessibilityService.lockScreen()
                if (!locked) {
                    val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    val comp = ComponentName(context, VirtualButtonsDeviceAdminReceiver::class.java)
                    if (dpm != null && dpm.isAdminActive(comp)) {
                        dpm.lockNow()
                    } else {
                        Toast.makeText(
                            context,
                            "Enable Accessibility Service or Device Admin to lock screen",
                            Toast.LENGTH_LONG
                        ).show()
                    }
                }
            }
            ACTION_TOGGLE_VISIBILITY -> {
                val nextHidden = !settings.isTemporarilyHidden
                repo.updateSettings { it.copy(isTemporarilyHidden = nextHidden) }
                val serviceIntent = Intent(context, OverlayService::class.java).apply {
                    action = OverlayService.ACTION_UPDATE
                }
                context.startService(serviceIntent)
            }
        }
    }

    companion object {
        const val ACTION_VOL_UP = "com.example.action.VOL_UP"
        const val ACTION_VOL_DOWN = "com.example.action.VOL_DOWN"
        const val ACTION_LOCK = "com.example.action.LOCK"
        const val ACTION_TOGGLE_VISIBILITY = "com.example.action.TOGGLE_VISIBILITY"
    }
}
