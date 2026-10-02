package com.example.service

import android.annotation.SuppressLint
import android.app.*
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppSettings
import com.example.data.SettingsRepository
import com.example.receiver.NotificationActionReceiver
import com.example.util.PermissionHelper
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.max
import kotlin.math.min

class OverlayService : Service() {

    private lateinit var windowManager: WindowManager
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var audioManager: com.example.util.AudioManagerHelper
    private lateinit var haptic: com.example.util.HapticHelper
    private var overlayView: FloatingOverlayView? = null
    private var layoutParams: WindowManager.LayoutParams? = null

    private val serviceScope = CoroutineScope(Dispatchers.Main + SupervisorJob())
    private var currentSettings: AppSettings = AppSettings()

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        settingsRepository = SettingsRepository.getInstance(this)
        audioManager = com.example.util.AudioManagerHelper(this)
        haptic = com.example.util.HapticHelper(this)
        createNotificationChannel()

        serviceScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                currentSettings = settings
                updateOverlayState()
                updateNotification()
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_VOL_UP -> {
                haptic.performClick(currentSettings.vibrationEnabled, currentSettings.vibrationStrengthMs)
                audioManager.increaseVolume(currentSettings.streamType)
            }
            ACTION_VOL_DOWN -> {
                haptic.performClick(currentSettings.vibrationEnabled, currentSettings.vibrationStrengthMs)
                audioManager.decreaseVolume(currentSettings.streamType)
            }
            ACTION_MUTE -> {
                haptic.performClick(currentSettings.vibrationEnabled, currentSettings.vibrationStrengthMs)
                audioManager.toggleMute(currentSettings.streamType)
            }
            ACTION_STOP -> {
                settingsRepository.updateSettings { it.copy(isEnabled = false) }
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START -> {
                startInForeground()
                updateOverlayState()
            }
            ACTION_UPDATE -> {
                updateOverlayState()
                updateNotification()
            }
            else -> {
                startInForeground()
                updateOverlayState()
            }
        }
        return START_STICKY
    }

    private fun startInForeground() {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            if (Build.VERSION.SDK_INT >= 34) {
                try {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                    )
                } catch (_: Exception) {
                    startForeground(NOTIFICATION_ID, notification)
                }
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun updateOverlayState() {
        if (!PermissionHelper.hasOverlayPermission(this) || !currentSettings.isEnabled || currentSettings.isTemporarilyHidden) {
            removeOverlay()
            return
        }

        if (overlayView == null) {
            createOverlay()
        } else {
            overlayView?.updateSettings(currentSettings)
            layoutParams?.let { lp ->
                windowManager.updateViewLayout(overlayView, lp)
            }
        }
    }

    private var snapAnimator: android.animation.ValueAnimator? = null

    private fun startSnapAnimation(view: FloatingOverlayView, params: WindowManager.LayoutParams, startX: Int, startY: Int, endX: Int, endY: Int) {
        snapAnimator?.cancel()
        snapAnimator = android.animation.ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 200
            interpolator = android.view.animation.DecelerateInterpolator(1.6f)
            addUpdateListener { animation ->
                val fraction = animation.animatedFraction
                params.x = (startX + (endX - startX) * fraction).toInt()
                params.y = (startY + (endY - startY) * fraction).toInt()
                try {
                    if (view.isAttachedToWindow) {
                        windowManager.updateViewLayout(view, params)
                    }
                } catch (_: Exception) {}
            }
            start()
        }
    }

    @SuppressLint("RtlHardcoded")
    private fun createOverlay() {
        if (overlayView != null) return

        val view = FloatingOverlayView(this).apply {
            updateSettings(currentSettings)
        }

        val overlayType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        val displayMetrics = resources.displayMetrics
        val screenWidth = displayMetrics.widthPixels
        val screenHeight = displayMetrics.heightPixels

        // Determine default position
        val initialX = if (currentSettings.positionX >= 0) currentSettings.positionX else screenWidth - 180
        val initialY = if (currentSettings.positionY >= 0) currentSettings.positionY else screenHeight / 3

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = initialX.coerceIn(0, (screenWidth - 100).coerceAtLeast(0))
            y = initialY.coerceIn(50, (screenHeight - 150).coerceAtLeast(50))
        }

        view.getLayoutPosition = {
            Pair(params.x, params.y)
        }

        view.onCollapseChanged = { isCollapsed ->
            view.requestLayout()
            try {
                if (view.isAttachedToWindow) {
                    val metrics = resources.displayMetrics
                    val density = metrics.density
                    val isPill = isCollapsed && (currentSettings.autoHideStyle == com.example.data.AutoHideStyle.COLLAPSE_ONLY || currentSettings.autoHideStyle == com.example.data.AutoHideStyle.FADE_AND_COLLAPSE)

                    val curW = if (isPill) {
                        if (currentSettings.orientation == com.example.data.OverlayOrientation.VERTICAL) (24 * density).toInt() else (52 * density).toInt()
                    } else {
                        val btnSize = (currentSettings.buttonSizeDp * density).toInt()
                        val count = view.getActiveButtonCount()
                        if (currentSettings.orientation == com.example.data.OverlayOrientation.VERTICAL) btnSize else btnSize * count
                    }

                    if (params.x > metrics.widthPixels / 2) {
                        // Anchored near right edge
                        params.x = (metrics.widthPixels - curW - 8).coerceAtLeast(0)
                    }
                    windowManager.updateViewLayout(view, params)
                }
            } catch (_: Exception) {}
        }

        view.onPositionChanged = { newX, newY ->
            val curW = view.width.coerceAtLeast(80)
            val curH = view.height.coerceAtLeast(80)
            val metrics = resources.displayMetrics

            params.x = newX.coerceIn(0, (metrics.widthPixels - curW).coerceAtLeast(0))
            params.y = newY.coerceIn(30, (metrics.heightPixels - curH - 30).coerceAtLeast(30))
            try {
                if (view.isAttachedToWindow) {
                    windowManager.updateViewLayout(view, params)
                }
            } catch (_: Exception) {}
        }

        view.onDragEnded = { finalX, finalY ->
            val curW = view.width.coerceAtLeast(80)
            val curH = view.height.coerceAtLeast(80)
            val metrics = resources.displayMetrics
            val maxX = (metrics.widthPixels - curW).coerceAtLeast(0)
            val maxY = (metrics.heightPixels - curH - 30).coerceAtLeast(30)

            var targetX = finalX.coerceIn(0, maxX)
            val targetY = finalY.coerceIn(30, maxY)

            if (currentSettings.snapToEdges) {
                targetX = if (targetX < metrics.widthPixels / 2) 16 else (maxX - 16).coerceAtLeast(0)
                startSnapAnimation(view, params, params.x, params.y, targetX, targetY)
            } else {
                params.x = targetX
                params.y = targetY
                try {
                    if (view.isAttachedToWindow) {
                        windowManager.updateViewLayout(view, params)
                    }
                } catch (_: Exception) {}
            }

            settingsRepository.savePosition(targetX, targetY)
        }

        try {
            windowManager.addView(view, params)
            overlayView = view
            layoutParams = params
        } catch (_: Exception) {}
    }

    private fun removeOverlay() {
        overlayView?.let { view ->
            try {
                if (view.isAttachedToWindow) {
                    windowManager.removeView(view)
                }
            } catch (_: Exception) {}
        }
        overlayView = null
        layoutParams = null
    }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        // Keep overlay within bounds after rotation
        overlayView?.let { view ->
            layoutParams?.let { params ->
                val metrics = resources.displayMetrics
                val curW = view.width.coerceAtLeast(80)
                val curH = view.height.coerceAtLeast(80)
                params.x = params.x.coerceIn(0, (metrics.widthPixels - curW).coerceAtLeast(0))
                params.y = params.y.coerceIn(30, (metrics.heightPixels - curH - 30).coerceAtLeast(30))
                try {
                    if (view.isAttachedToWindow) {
                        windowManager.updateViewLayout(view, params)
                    }
                } catch (_: Exception) {}
            }
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(): Notification {
        val openAppIntent = Intent(this, MainActivity::class.java).let {
            PendingIntent.getActivity(
                this,
                0,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val volUpIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_VOL_UP
        }.let {
            PendingIntent.getBroadcast(
                this,
                1,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val volDownIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_VOL_DOWN
        }.let {
            PendingIntent.getBroadcast(
                this,
                2,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val lockIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_LOCK
        }.let {
            PendingIntent.getBroadcast(
                this,
                3,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val toggleHideIntent = Intent(this, NotificationActionReceiver::class.java).apply {
            action = NotificationActionReceiver.ACTION_TOGGLE_VISIBILITY
        }.let {
            PendingIntent.getBroadcast(
                this,
                4,
                it,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        val hideText = if (currentSettings.isTemporarilyHidden) getString(R.string.action_show) else getString(R.string.action_hide)

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(getString(R.string.notification_title))
            .setContentText(getString(R.string.notification_content))
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .addAction(0, getString(R.string.action_vol_up), volUpIntent)
            .addAction(0, getString(R.string.action_vol_down), volDownIntent)
            .addAction(0, getString(R.string.action_lock), lockIntent)
            .addAction(0, getString(R.string.action_open_app), openAppIntent)
            .addAction(0, hideText, toggleHideIntent)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        manager?.notify(NOTIFICATION_ID, buildNotification())
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        serviceScope.cancel()
        removeOverlay()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "virtual_buttons_overlay_channel"
        const val NOTIFICATION_ID = 1001

        const val ACTION_START = "com.example.service.START"
        const val ACTION_STOP = "com.example.service.STOP"
        const val ACTION_UPDATE = "com.example.service.UPDATE"
        const val ACTION_VOL_UP = "com.example.service.VOL_UP"
        const val ACTION_VOL_DOWN = "com.example.service.VOL_DOWN"
        const val ACTION_MUTE = "com.example.service.MUTE"
    }
}
