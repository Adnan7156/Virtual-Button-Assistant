package com.example.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settingsFlow = MutableStateFlow(loadSettings())
    val settingsFlow: StateFlow<AppSettings> = _settingsFlow.asStateFlow()

    fun getSettings(): AppSettings = _settingsFlow.value

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        val updated = transform(_settingsFlow.value)
        saveSettings(updated)
        _settingsFlow.value = updated
    }

    private fun loadSettings(): AppSettings {
        return AppSettings(
            isEnabled = prefs.getBoolean(KEY_IS_ENABLED, false),
            showVolumeUp = prefs.getBoolean(KEY_SHOW_VOL_UP, true),
            showVolumeDown = prefs.getBoolean(KEY_SHOW_VOL_DOWN, true),
            showPowerButton = prefs.getBoolean(KEY_SHOW_POWER, true),
            showMuteButton = prefs.getBoolean(KEY_SHOW_MUTE, false),
            showDirectLockButton = prefs.getBoolean(KEY_SHOW_DIRECT_LOCK, false),
            showScreenshotButton = prefs.getBoolean(KEY_SHOW_SCREENSHOT, false),
            showAppLauncherButton = prefs.getBoolean(KEY_SHOW_APP_LAUNCHER, false),
            showBackButton = prefs.getBoolean(KEY_SHOW_BACK, false),
            showHomeButton = prefs.getBoolean(KEY_SHOW_HOME, false),
            showRecentsButton = prefs.getBoolean(KEY_SHOW_RECENTS, false),
            powerTapAction = safePowerTapAction(prefs.getString(KEY_POWER_TAP_ACTION, PowerTapAction.LOCK_SCREEN.name)),
            powerLongPressAction = safePowerLongPressAction(prefs.getString(KEY_POWER_LONG_PRESS_ACTION, PowerLongPressAction.POWER_MENU.name)),
            powerTriggerRequirement = safePowerTriggerRequirement(prefs.getString(KEY_POWER_TRIGGER_REQ, PowerTriggerRequirement.LONG_PRESS_ONLY.name)),
            doubleTapTimeoutMs = prefs.getLong(KEY_DOUBLE_TAP_TIMEOUT_MS, 450L),
            buttonSizeDp = prefs.getInt(KEY_BUTTON_SIZE_DP, 50),
            overlayScalePercent = prefs.getInt(KEY_OVERLAY_SCALE_PERCENT, 100),
            transparencyPercent = prefs.getInt(KEY_TRANSPARENCY, 92),
            idleTransparencyPercent = prefs.getInt(KEY_IDLE_TRANSPARENCY, 25),
            transparentBackgroundOnly = prefs.getBoolean(KEY_TRANSPARENT_BG_ONLY, false),
            useCustomIconColor = prefs.getBoolean(KEY_USE_CUSTOM_ICON_COLOR, false),
            customIconColorHex = prefs.getString(KEY_CUSTOM_ICON_COLOR_HEX, "#FFFFFF") ?: "#FFFFFF",
            iconContrastShadow = prefs.getBoolean(KEY_ICON_CONTRAST_SHADOW, true),
            overlayShape = safeOverlayShape(prefs.getString(KEY_OVERLAY_SHAPE, OverlayShape.PILL_CAPSULE.name)),
            buttonAnimationStyle = safeButtonAnimation(prefs.getString(KEY_BUTTON_ANIMATION_STYLE, ButtonAnimationStyle.SCALE_BOUNCE.name)),
            backgroundStyle = safeBackgroundStyle(prefs.getString(KEY_BACKGROUND_STYLE, OverlayBackgroundStyle.FROSTED_GLASS.name)),
            buttonCornerRadiusDp = prefs.getInt(KEY_BUTTON_CORNER_RADIUS_DP, 18),
            customAccentColorHex = prefs.getString(KEY_CUSTOM_ACCENT_HEX, "#38BDF8") ?: "#38BDF8",
            glowIntensityPercent = prefs.getInt(KEY_GLOW_INTENSITY, 50),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION_ENABLED, true),
            vibrationStrengthMs = prefs.getInt(KEY_VIBRATION_STRENGTH, 25),
            longPressDurationMs = prefs.getLong(KEY_LONG_PRESS_MS, 600L),
            themeMode = safeTheme(prefs.getString(KEY_THEME_MODE, AppTheme.DARK_TITANIUM.name)),
            streamType = safeStream(prefs.getString(KEY_STREAM_TYPE, AudioStreamType.MEDIA.name)),
            autoStartOnBoot = prefs.getBoolean(KEY_AUTO_START, false),
            isTemporarilyHidden = prefs.getBoolean(KEY_TEMP_HIDDEN, false),
            orientation = safeOrientation(prefs.getString(KEY_ORIENTATION, OverlayOrientation.VERTICAL.name)),
            snapToEdges = prefs.getBoolean(KEY_SNAP_EDGES, true),
            positionX = prefs.getInt(KEY_POS_X, -1),
            positionY = prefs.getInt(KEY_POS_Y, -1),
            autoHideEnabled = prefs.getBoolean(KEY_AUTO_HIDE_ENABLED, false),
            autoHideSeconds = prefs.getInt(KEY_AUTO_HIDE_SECONDS, 3),
            autoHideStyle = safeAutoHideStyle(prefs.getString(KEY_AUTO_HIDE_STYLE, AutoHideStyle.FADE_AND_COLLAPSE.name)),
            autoHideAlphaPercent = prefs.getInt(KEY_AUTO_HIDE_ALPHA, 25),
            openAppGestureEnabled = prefs.getBoolean(KEY_OPEN_APP_GESTURE_ENABLED, true),
            openAppTapCount = prefs.getInt(KEY_OPEN_APP_TAP_COUNT, 4),
            longPressCollapsedOpensApp = prefs.getBoolean(KEY_LONG_PRESS_COLLAPSED_OPENS_APP, true),
            doubleTapCollapsedOpensApp = prefs.getBoolean(KEY_DOUBLE_TAP_COLLAPSED_OPENS_APP, false)
        )
    }

    fun savePosition(x: Int, y: Int) {
        prefs.edit()
            .putInt(KEY_POS_X, x)
            .putInt(KEY_POS_Y, y)
            .apply()
        _settingsFlow.value = _settingsFlow.value.copy(positionX = x, positionY = y)
    }

    private fun saveSettings(s: AppSettings) {
        prefs.edit()
            .putBoolean(KEY_IS_ENABLED, s.isEnabled)
            .putBoolean(KEY_SHOW_VOL_UP, s.showVolumeUp)
            .putBoolean(KEY_SHOW_VOL_DOWN, s.showVolumeDown)
            .putBoolean(KEY_SHOW_POWER, s.showPowerButton)
            .putBoolean(KEY_SHOW_MUTE, s.showMuteButton)
            .putBoolean(KEY_SHOW_DIRECT_LOCK, s.showDirectLockButton)
            .putBoolean(KEY_SHOW_SCREENSHOT, s.showScreenshotButton)
            .putBoolean(KEY_SHOW_APP_LAUNCHER, s.showAppLauncherButton)
            .putBoolean(KEY_SHOW_BACK, s.showBackButton)
            .putBoolean(KEY_SHOW_HOME, s.showHomeButton)
            .putBoolean(KEY_SHOW_RECENTS, s.showRecentsButton)
            .putString(KEY_POWER_TAP_ACTION, s.powerTapAction.name)
            .putString(KEY_POWER_LONG_PRESS_ACTION, s.powerLongPressAction.name)
            .putString(KEY_POWER_TRIGGER_REQ, s.powerTriggerRequirement.name)
            .putLong(KEY_DOUBLE_TAP_TIMEOUT_MS, s.doubleTapTimeoutMs)
            .putInt(KEY_BUTTON_SIZE_DP, s.buttonSizeDp)
            .putInt(KEY_OVERLAY_SCALE_PERCENT, s.overlayScalePercent)
            .putInt(KEY_TRANSPARENCY, s.transparencyPercent)
            .putInt(KEY_IDLE_TRANSPARENCY, s.idleTransparencyPercent)
            .putBoolean(KEY_TRANSPARENT_BG_ONLY, s.transparentBackgroundOnly)
            .putBoolean(KEY_USE_CUSTOM_ICON_COLOR, s.useCustomIconColor)
            .putString(KEY_CUSTOM_ICON_COLOR_HEX, s.customIconColorHex)
            .putBoolean(KEY_ICON_CONTRAST_SHADOW, s.iconContrastShadow)
            .putString(KEY_OVERLAY_SHAPE, s.overlayShape.name)
            .putString(KEY_BUTTON_ANIMATION_STYLE, s.buttonAnimationStyle.name)
            .putString(KEY_BACKGROUND_STYLE, s.backgroundStyle.name)
            .putInt(KEY_BUTTON_CORNER_RADIUS_DP, s.buttonCornerRadiusDp)
            .putString(KEY_CUSTOM_ACCENT_HEX, s.customAccentColorHex)
            .putInt(KEY_GLOW_INTENSITY, s.glowIntensityPercent)
            .putBoolean(KEY_VIBRATION_ENABLED, s.vibrationEnabled)
            .putInt(KEY_VIBRATION_STRENGTH, s.vibrationStrengthMs)
            .putLong(KEY_LONG_PRESS_MS, s.longPressDurationMs)
            .putString(KEY_THEME_MODE, s.themeMode.name)
            .putString(KEY_STREAM_TYPE, s.streamType.name)
            .putBoolean(KEY_AUTO_START, s.autoStartOnBoot)
            .putBoolean(KEY_TEMP_HIDDEN, s.isTemporarilyHidden)
            .putString(KEY_ORIENTATION, s.orientation.name)
            .putBoolean(KEY_SNAP_EDGES, s.snapToEdges)
            .putInt(KEY_POS_X, s.positionX)
            .putInt(KEY_POS_Y, s.positionY)
            .putBoolean(KEY_AUTO_HIDE_ENABLED, s.autoHideEnabled)
            .putInt(KEY_AUTO_HIDE_SECONDS, s.autoHideSeconds)
            .putString(KEY_AUTO_HIDE_STYLE, s.autoHideStyle.name)
            .putInt(KEY_AUTO_HIDE_ALPHA, s.autoHideAlphaPercent)
            .putBoolean(KEY_OPEN_APP_GESTURE_ENABLED, s.openAppGestureEnabled)
            .putInt(KEY_OPEN_APP_TAP_COUNT, s.openAppTapCount)
            .putBoolean(KEY_LONG_PRESS_COLLAPSED_OPENS_APP, s.longPressCollapsedOpensApp)
            .putBoolean(KEY_DOUBLE_TAP_COLLAPSED_OPENS_APP, s.doubleTapCollapsedOpensApp)
            .apply()
    }

    private fun safeAutoHideStyle(name: String?): AutoHideStyle {
        return try {
            AutoHideStyle.valueOf(name ?: AutoHideStyle.FADE_AND_COLLAPSE.name)
        } catch (_: Exception) {
            AutoHideStyle.FADE_AND_COLLAPSE
        }
    }

    private fun safeTheme(name: String?): AppTheme {
        return try {
            AppTheme.valueOf(name ?: AppTheme.DARK_TITANIUM.name)
        } catch (_: Exception) {
            AppTheme.DARK_TITANIUM
        }
    }

    private fun safeStream(name: String?): AudioStreamType {
        return try {
            AudioStreamType.valueOf(name ?: AudioStreamType.MEDIA.name)
        } catch (_: Exception) {
            AudioStreamType.MEDIA
        }
    }

    private fun safeOrientation(name: String?): OverlayOrientation {
        return try {
            OverlayOrientation.valueOf(name ?: OverlayOrientation.VERTICAL.name)
        } catch (_: Exception) {
            OverlayOrientation.VERTICAL
        }
    }

    private fun safePowerTapAction(name: String?): PowerTapAction {
        return try {
            PowerTapAction.valueOf(name ?: PowerTapAction.LOCK_SCREEN.name)
        } catch (_: Exception) {
            PowerTapAction.LOCK_SCREEN
        }
    }

    private fun safePowerLongPressAction(name: String?): PowerLongPressAction {
        return try {
            PowerLongPressAction.valueOf(name ?: PowerLongPressAction.POWER_MENU.name)
        } catch (_: Exception) {
            PowerLongPressAction.POWER_MENU
        }
    }

    private fun safePowerTriggerRequirement(name: String?): PowerTriggerRequirement {
        return try {
            PowerTriggerRequirement.valueOf(name ?: PowerTriggerRequirement.LONG_PRESS_ONLY.name)
        } catch (_: Exception) {
            PowerTriggerRequirement.LONG_PRESS_ONLY
        }
    }

    private fun safeOverlayShape(name: String?): OverlayShape {
        return try {
            OverlayShape.valueOf(name ?: OverlayShape.PILL_CAPSULE.name)
        } catch (_: Exception) {
            OverlayShape.PILL_CAPSULE
        }
    }

    private fun safeButtonAnimation(name: String?): ButtonAnimationStyle {
        return try {
            ButtonAnimationStyle.valueOf(name ?: ButtonAnimationStyle.SCALE_BOUNCE.name)
        } catch (_: Exception) {
            ButtonAnimationStyle.SCALE_BOUNCE
        }
    }

    private fun safeBackgroundStyle(name: String?): OverlayBackgroundStyle {
        return try {
            OverlayBackgroundStyle.valueOf(name ?: OverlayBackgroundStyle.FROSTED_GLASS.name)
        } catch (_: Exception) {
            OverlayBackgroundStyle.FROSTED_GLASS
        }
    }

    companion object {
        private const val PREFS_NAME = "virtual_buttons_prefs"
        private const val KEY_IS_ENABLED = "is_enabled"
        private const val KEY_SHOW_VOL_UP = "show_vol_up"
        private const val KEY_SHOW_VOL_DOWN = "show_vol_down"
        private const val KEY_SHOW_POWER = "show_power"
        private const val KEY_SHOW_MUTE = "show_mute"
        private const val KEY_SHOW_DIRECT_LOCK = "show_direct_lock"
        private const val KEY_SHOW_SCREENSHOT = "show_screenshot"
        private const val KEY_SHOW_APP_LAUNCHER = "show_app_launcher"
        private const val KEY_SHOW_BACK = "show_back"
        private const val KEY_SHOW_HOME = "show_home"
        private const val KEY_SHOW_RECENTS = "show_recents"
        private const val KEY_POWER_TAP_ACTION = "power_tap_action"
        private const val KEY_POWER_LONG_PRESS_ACTION = "power_long_press_action"
        private const val KEY_POWER_TRIGGER_REQ = "power_trigger_req"
        private const val KEY_DOUBLE_TAP_TIMEOUT_MS = "double_tap_timeout_ms"
        private const val KEY_BUTTON_SIZE_DP = "button_size_dp"
        private const val KEY_OVERLAY_SCALE_PERCENT = "overlay_scale_percent"
        private const val KEY_TRANSPARENCY = "transparency"
        private const val KEY_IDLE_TRANSPARENCY = "idle_transparency"
        private const val KEY_TRANSPARENT_BG_ONLY = "transparent_bg_only"
        private const val KEY_USE_CUSTOM_ICON_COLOR = "use_custom_icon_color"
        private const val KEY_CUSTOM_ICON_COLOR_HEX = "custom_icon_color_hex"
        private const val KEY_ICON_CONTRAST_SHADOW = "icon_contrast_shadow"
        private const val KEY_OVERLAY_SHAPE = "overlay_shape"
        private const val KEY_BUTTON_ANIMATION_STYLE = "button_animation_style"
        private const val KEY_BACKGROUND_STYLE = "background_style"
        private const val KEY_BUTTON_CORNER_RADIUS_DP = "button_corner_radius_dp"
        private const val KEY_CUSTOM_ACCENT_HEX = "custom_accent_hex"
        private const val KEY_GLOW_INTENSITY = "glow_intensity"
        private const val KEY_VIBRATION_ENABLED = "vibration_enabled"
        private const val KEY_VIBRATION_STRENGTH = "vibration_strength"
        private const val KEY_LONG_PRESS_MS = "long_press_ms"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_STREAM_TYPE = "stream_type"
        private const val KEY_AUTO_START = "auto_start"
        private const val KEY_TEMP_HIDDEN = "temp_hidden"
        private const val KEY_ORIENTATION = "orientation"
        private const val KEY_SNAP_EDGES = "snap_edges"
        private const val KEY_POS_X = "pos_x"
        private const val KEY_POS_Y = "pos_y"
        private const val KEY_AUTO_HIDE_ENABLED = "auto_hide_enabled"
        private const val KEY_AUTO_HIDE_SECONDS = "auto_hide_seconds"
        private const val KEY_AUTO_HIDE_STYLE = "auto_hide_style"
        private const val KEY_AUTO_HIDE_ALPHA = "auto_hide_alpha"
        private const val KEY_OPEN_APP_GESTURE_ENABLED = "open_app_gesture_enabled"
        private const val KEY_OPEN_APP_TAP_COUNT = "open_app_tap_count"
        private const val KEY_LONG_PRESS_COLLAPSED_OPENS_APP = "long_press_collapsed_opens_app"
        private const val KEY_DOUBLE_TAP_COLLAPSED_OPENS_APP = "double_tap_collapsed_opens_app"

        @Volatile
        private var instance: SettingsRepository? = null

        fun getInstance(context: Context): SettingsRepository {
            return instance ?: synchronized(this) {
                instance ?: SettingsRepository(context.applicationContext).also { instance = it }
            }
        }
    }
}
