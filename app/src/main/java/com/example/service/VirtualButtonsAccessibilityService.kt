package com.example.service

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.os.Build
import android.view.accessibility.AccessibilityEvent
import android.widget.Toast
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class VirtualButtonsAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        _isServiceActive.value = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // No event interception needed, we exclusively execute system global actions
    }

    override fun onInterrupt() {
        // Handle service interruption gracefully
    }

    override fun onUnbind(intent: Intent?): Boolean {
        instance = null
        _isServiceActive.value = false
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        instance = null
        _isServiceActive.value = false
        super.onDestroy()
    }

    companion object {
        @Volatile
        private var instance: VirtualButtonsAccessibilityService? = null

        private val _isServiceActive = MutableStateFlow(false)
        val isServiceActive: StateFlow<Boolean> = _isServiceActive.asStateFlow()

        fun isConnected(): Boolean = instance != null

        /**
         * Simulates pressing the physical Lock / Power button to turn off screen and lock.
         * Requires Android 9 (Pie, API 28) or above for GLOBAL_ACTION_LOCK_SCREEN.
         */
        fun lockScreen(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            } else {
                false
            }
        }

        /**
         * Opens the native Android System Power Off / Restart dialog.
         * Supported on Android 5.0 (Lollipop, API 21) or above.
         */
        fun showPowerDialog(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                service.performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
            } else {
                false
            }
        }

        /**
         * Expands the system Notification shade.
         */
        fun showNotifications(): Boolean {
            val service = instance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
        }

        /**
         * Expands the system Quick Settings panel.
         */
        fun showQuickSettings(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.JELLY_BEAN_MR1) {
                service.performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            } else {
                false
            }
        }

        /**
         * Takes a native screenshot. Requires Android 9 (API 28)+.
         */
        fun takeScreenshot(): Boolean {
            val service = instance ?: return false
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                service.performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            } else {
                false
            }
        }

        /**
         * Simulates the system Back navigation action.
         */
        fun goBack(): Boolean {
            val service = instance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_BACK)
        }

        /**
         * Simulates the system Home navigation action.
         */
        fun goHome(): Boolean {
            val service = instance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_HOME)
        }

        /**
         * Simulates opening the Recents / Overview multitasking screen.
         */
        fun showRecents(): Boolean {
            val service = instance ?: return false
            return service.performGlobalAction(GLOBAL_ACTION_RECENTS)
        }

        /**
         * Executes a system-level action with automatic fallback and user guidance toast.
         */
        fun performActionWithFallback(
            context: Context,
            actionName: String,
            action: () -> Boolean,
            fallback: (() -> Boolean)? = null
        ): Boolean {
            if (action()) {
                return true
            }
            if (fallback != null && fallback()) {
                return true
            }

            // Prompt user with notification/toast
            Toast.makeText(
                context,
                "Accessibility Service is required to $actionName. Tap in app to enable.",
                Toast.LENGTH_LONG
            ).show()
            return false
        }
    }
}
