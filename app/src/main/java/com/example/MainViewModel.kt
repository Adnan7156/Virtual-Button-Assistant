package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppSettings
import com.example.data.SettingsRepository
import com.example.service.OverlayService
import com.example.service.VirtualButtonsAccessibilityService
import com.example.util.AudioManagerHelper
import com.example.util.PermissionHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val settingsRepository = SettingsRepository.getInstance(application)
    private val audioManager = AudioManagerHelper(application)

    val settings: StateFlow<AppSettings> = settingsRepository.settingsFlow

    private val _hasOverlayPermission = MutableStateFlow(PermissionHelper.hasOverlayPermission(application))
    val hasOverlayPermission: StateFlow<Boolean> = _hasOverlayPermission.asStateFlow()

    private val _isAccessibilityActive = MutableStateFlow(PermissionHelper.isAccessibilityServiceEnabled(application))
    val isAccessibilityActive: StateFlow<Boolean> = _isAccessibilityActive.asStateFlow()

    private val _isDeviceAdminActive = MutableStateFlow(PermissionHelper.isDeviceAdminActive(application))
    val isDeviceAdminActive: StateFlow<Boolean> = _isDeviceAdminActive.asStateFlow()

    private val _volumeLevel = MutableStateFlow(audioManager.getVolumeLevel(settings.value.streamType))
    val volumeLevel: StateFlow<Pair<Int, Int>> = _volumeLevel.asStateFlow()

    init {
        viewModelScope.launch {
            VirtualButtonsAccessibilityService.isServiceActive.collectLatest { active ->
                _isAccessibilityActive.value = active || PermissionHelper.isAccessibilityServiceEnabled(getApplication())
            }
        }
        viewModelScope.launch {
            settings.collectLatest { s ->
                _volumeLevel.value = audioManager.getVolumeLevel(s.streamType)
            }
        }
    }

    private var pendingEnableOnOverlayGranted = false

    fun setPendingEnableOnOverlayGranted(pending: Boolean) {
        pendingEnableOnOverlayGranted = pending
    }

    fun isPendingEnableOnOverlay(): Boolean = pendingEnableOnOverlayGranted

    fun refreshPermissions(onResult: ((Boolean) -> Unit)? = null) {
        val app = getApplication<Application>()
        val hasOverlayNow = PermissionHelper.hasOverlayPermission(app)
        val previouslyHadOverlay = _hasOverlayPermission.value
        _hasOverlayPermission.value = hasOverlayNow
        _isAccessibilityActive.value = PermissionHelper.isAccessibilityServiceEnabled(app)
        _isDeviceAdminActive.value = PermissionHelper.isDeviceAdminActive(app)
        _volumeLevel.value = audioManager.getVolumeLevel(settings.value.streamType)

        if (hasOverlayNow) {
            if (pendingEnableOnOverlayGranted) {
                pendingEnableOnOverlayGranted = false
                toggleMasterSwitch(true)
            } else if (settings.value.isEnabled) {
                // Ensure service is running if settings indicate enabled
                val serviceIntent = Intent(app, OverlayService::class.java).apply {
                    action = OverlayService.ACTION_START
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        app.startForegroundService(serviceIntent)
                    } else {
                        app.startService(serviceIntent)
                    }
                } catch (_: Exception) {}
            }
        }

        onResult?.invoke(hasOverlayNow)
    }

    /**
     * Polls for overlay permission updates after returning from System Settings.
     * Some Android versions and OEM skins (MIUI, ColorOS, OneUI) have a 100-500ms latency
     * before Settings.canDrawOverlays reflects the user's toggle.
     */
    fun refreshPermissionsWithRetry(onGranted: (() -> Unit)? = null) {
        viewModelScope.launch {
            refreshPermissions { granted ->
                if (granted) {
                    onGranted?.invoke()
                }
            }
            if (_hasOverlayPermission.value) return@launch

            kotlinx.coroutines.delay(250)
            refreshPermissions { granted ->
                if (granted) {
                    onGranted?.invoke()
                }
            }
            if (_hasOverlayPermission.value) return@launch

            kotlinx.coroutines.delay(400)
            refreshPermissions { granted ->
                if (granted) {
                    onGranted?.invoke()
                }
            }
            if (_hasOverlayPermission.value) return@launch

            kotlinx.coroutines.delay(600)
            refreshPermissions { granted ->
                if (granted) {
                    onGranted?.invoke()
                }
            }
        }
    }

    fun toggleMasterSwitch(enabled: Boolean) {
        val app = getApplication<Application>()
        settingsRepository.updateSettings { it.copy(isEnabled = enabled, isTemporarilyHidden = false) }

        val serviceIntent = Intent(app, OverlayService::class.java).apply {
            action = if (enabled) OverlayService.ACTION_START else OverlayService.ACTION_STOP
        }

        if (enabled && PermissionHelper.hasOverlayPermission(app)) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                app.startForegroundService(serviceIntent)
            } else {
                app.startService(serviceIntent)
            }
        } else if (!enabled) {
            app.startService(serviceIntent)
        }
    }

    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        settingsRepository.updateSettings(transform)
        val app = getApplication<Application>()
        if (settings.value.isEnabled && PermissionHelper.hasOverlayPermission(app)) {
            val serviceIntent = Intent(app, OverlayService::class.java).apply {
                action = OverlayService.ACTION_UPDATE
            }
            app.startService(serviceIntent)
        }
    }

    fun toggleTemporaryHide() {
        val current = settings.value.isTemporarilyHidden
        updateSettings { it.copy(isTemporarilyHidden = !current) }
    }
}
