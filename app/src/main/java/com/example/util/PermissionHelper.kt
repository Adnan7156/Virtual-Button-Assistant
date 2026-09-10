package com.example.util

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.example.service.VirtualButtonsAccessibilityService
import com.example.service.VirtualButtonsDeviceAdminReceiver

object PermissionHelper {

    fun hasOverlayPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            Settings.canDrawOverlays(context)
        } else {
            true
        }
    }

    fun getOverlaySettingsIntent(context: Context): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val packageIntent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:${context.packageName}")
            )
            try {
                if (packageIntent.resolveActivity(context.packageManager) != null) {
                    packageIntent
                } else {
                    Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
                }
            } catch (_: Exception) {
                Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)
            }
        } else {
            Intent(Settings.ACTION_SETTINGS)
        }
    }

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        // Direct instance check from our running service
        if (VirtualButtonsAccessibilityService.isServiceActive.value) return true

        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val myService = ComponentName(context, VirtualButtonsAccessibilityService::class.java)
        for (service in enabledServices) {
            if (service.resolveInfo.serviceInfo.packageName == myService.packageName &&
                service.resolveInfo.serviceInfo.name == myService.className
            ) {
                return true
            }
        }
        return false
    }

    fun getAccessibilitySettingsIntent(): Intent {
        return Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
    }

    fun isDeviceAdminActive(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager ?: return false
        val adminComponent = ComponentName(context, VirtualButtonsDeviceAdminReceiver::class.java)
        return dpm.isAdminActive(adminComponent)
    }

    fun getDeviceAdminIntent(context: Context): Intent {
        val adminComponent = ComponentName(context, VirtualButtonsDeviceAdminReceiver::class.java)
        return Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN).apply {
            putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, adminComponent)
            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Enables Virtual Buttons to instantly lock the screen via hardware button simulation."
            )
        }
    }
}
