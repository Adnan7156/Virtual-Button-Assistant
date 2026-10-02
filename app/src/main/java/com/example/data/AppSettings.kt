package com.example.data

enum class AppTheme(val displayName: String, val hexAccent: String) {
    DARK_TITANIUM("Dark Titanium", "#38BDF8"),
    LIGHT_CRISP("Light Crisp", "#0EA5E9"),
    CYBER_CYAN("Cyber Cyan", "#06B6D4"),
    AMBER_GLOW("Amber Glow", "#F59E0B"),
    EMERALD_MATRIX("Emerald Matrix", "#10B981"),
    PURPLE_NEBULA("Purple Nebula", "#A855F7"),
    CRIMSON_PULSE("Crimson Pulse", "#EF4444"),
    SYSTEM("System Default", "#6366F1")
}

enum class OverlayShape(val displayName: String, val subtitle: String) {
    PILL_CAPSULE("Pill Capsule", "Continuous stadium capsule with round ends"),
    SQUIRCLE("Squircle", "Apple-style smooth super-ellipse curved box"),
    ROUNDED_RECT("Rounded Rectangle", "Classic soft-corner rectangle"),
    SEPARATE_CIRCLES("Floating Circles", "Discrete detached circular button tiles"),
    CHAMFER_TACTICAL("Tactical Chamfer", "Modern cyber-style 45° beveled corners")
}

enum class ButtonAnimationStyle(val displayName: String, val subtitle: String) {
    SCALE_BOUNCE("Scale & Bounce", "Tactile spring compression and release pop"),
    RIPPLE_EXPAND("Expanding Glow Wave", "Radial neon pulse spreading outward on touch"),
    FLASH_HIGHLIGHT("Neon Flash", "Instant energetic highlight flash on press"),
    SUBTLE_DEPTH("Tactile Inset", "Subtle inner shadow and surface depression"),
    NONE("Instant (No Animation)", "Immediate response with no visual motion")
}

enum class OverlayBackgroundStyle(val displayName: String, val subtitle: String) {
    FROSTED_GLASS("Frosted Glass", "Translucent surface with accent border"),
    SOLID_CONTRAST("Solid Surface", "High-contrast opaque backdrop"),
    NEON_BORDER("Neon Glow Border", "Deep dark canvas with vivid illuminated rim"),
    GRADIENT_SURFACE("Dual-Tone Gradient", "Sleek flowing gradient background")
}

enum class AudioStreamType(val streamInt: Int, val displayName: String) {
    MEDIA(android.media.AudioManager.STREAM_MUSIC, "Media"),
    RING(android.media.AudioManager.STREAM_RING, "Ring & Alerts"),
    NOTIFICATION(android.media.AudioManager.STREAM_NOTIFICATION, "Notification"),
    ALARM(android.media.AudioManager.STREAM_ALARM, "Alarm"),
    VOICE_CALL(android.media.AudioManager.STREAM_VOICE_CALL, "Voice Call")
}

enum class OverlayOrientation(val displayName: String) {
    VERTICAL("Vertical"),
    HORIZONTAL("Horizontal")
}

enum class AutoHideStyle(val displayName: String, val subtitle: String) {
    FADE_AND_COLLAPSE("Shrink & Fade", "Shrinks into a sleek edge pill and dims opacity"),
    COLLAPSE_ONLY("Shrink to Pill", "Shrinks into a small indicator handle"),
    FADE_ONLY("Dim Opacity Only", "Fades to faint translucency without changing size")
}

enum class PowerTapAction(val displayName: String, val subtitle: String) {
    LOCK_SCREEN("Lock Screen", "Instantly turn off display & lock (Accessibility)"),
    POWER_MENU("Power Menu", "Open custom virtual power & action sheet"),
    SYSTEM_POWER_DIALOG("System Power Dialog", "Open native reboot/shutdown dialog"),
    OPEN_APP("Open App", "Launch Virtual Buttons dashboard & settings"),
    SCREENSHOT("Screenshot", "Capture screen instantly"),
    QUICK_SETTINGS("Quick Settings", "Expand quick settings shade")
}

enum class PowerLongPressAction(val displayName: String, val subtitle: String) {
    POWER_MENU("Power Menu", "Open virtual power action sheet"),
    SYSTEM_POWER_DIALOG("System Power Dialog", "Open native reboot/shutdown dialog"),
    OPEN_APP("Open App", "Launch Virtual Buttons dashboard & settings"),
    LOCK_SCREEN("Lock Screen", "Instantly lock device screen")
}

enum class PowerTriggerRequirement(val displayName: String, val subtitle: String) {
    LONG_PRESS_ONLY("Long-Press Only (Hold)", "Requires holding the button with progress ring; ignores accidental single taps"),
    DOUBLE_TAP("Double-Tap Required", "Requires two quick taps within window to confirm action"),
    SINGLE_TAP("Instant Single Tap", "Triggers configured action immediately on a single tap")
}

data class AppSettings(
    val isEnabled: Boolean = false,
    val showVolumeUp: Boolean = true,
    val showVolumeDown: Boolean = true,
    val showPowerButton: Boolean = true,
    val showMuteButton: Boolean = false,
    val showDirectLockButton: Boolean = false,
    val showScreenshotButton: Boolean = false,
    val showAppLauncherButton: Boolean = false,
    val showBackButton: Boolean = false,
    val showHomeButton: Boolean = false,
    val showRecentsButton: Boolean = false,
    val powerTapAction: PowerTapAction = PowerTapAction.LOCK_SCREEN,
    val powerLongPressAction: PowerLongPressAction = PowerLongPressAction.POWER_MENU,
    val powerTriggerRequirement: PowerTriggerRequirement = PowerTriggerRequirement.LONG_PRESS_ONLY,
    val doubleTapTimeoutMs: Long = 450L,
    val buttonSizeDp: Int = 50, // 36 to 72 dp
    val overlayScalePercent: Int = 100, // 60% to 150%
    val transparencyPercent: Int = 92, // 10% to 100%
    val idleTransparencyPercent: Int = 25, // 5% to 60%
    val transparentBackgroundOnly: Boolean = false,
    val useCustomIconColor: Boolean = false,
    val customIconColorHex: String = "#FFFFFF",
    val iconContrastShadow: Boolean = true,
    val overlayShape: OverlayShape = OverlayShape.PILL_CAPSULE,
    val buttonAnimationStyle: ButtonAnimationStyle = ButtonAnimationStyle.SCALE_BOUNCE,
    val backgroundStyle: OverlayBackgroundStyle = OverlayBackgroundStyle.FROSTED_GLASS,
    val buttonCornerRadiusDp: Int = 18, // 4 to 30 dp
    val customAccentColorHex: String = "#38BDF8",
    val glowIntensityPercent: Int = 50, // 0 to 100%
    val vibrationEnabled: Boolean = true,
    val vibrationStrengthMs: Int = 25,
    val longPressDurationMs: Long = 600L, // 300 to 2000 ms
    val themeMode: AppTheme = AppTheme.DARK_TITANIUM,
    val streamType: AudioStreamType = AudioStreamType.MEDIA,
    val autoStartOnBoot: Boolean = false,
    val isTemporarilyHidden: Boolean = false,
    val orientation: OverlayOrientation = OverlayOrientation.VERTICAL,
    val snapToEdges: Boolean = true,
    val positionX: Int = -1,
    val positionY: Int = -1,
    val autoHideEnabled: Boolean = false,
    val autoHideSeconds: Int = 3, // 2, 3, 5, 8, 10, 15 seconds
    val autoHideStyle: AutoHideStyle = AutoHideStyle.FADE_AND_COLLAPSE,
    val autoHideAlphaPercent: Int = 25, // 10% to 50%
    val openAppGestureEnabled: Boolean = true,
    val openAppTapCount: Int = 4, // 3, 4, or 5 taps
    val longPressCollapsedOpensApp: Boolean = true,
    val doubleTapCollapsedOpensApp: Boolean = false
)


