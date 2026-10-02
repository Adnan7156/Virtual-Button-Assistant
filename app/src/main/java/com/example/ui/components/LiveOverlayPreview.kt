package com.example.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AppSettings
import com.example.data.AppTheme
import com.example.data.OverlayBackgroundStyle
import com.example.data.OverlayOrientation
import com.example.data.OverlayShape
import com.example.data.PowerTriggerRequirement
import com.example.util.AudioManagerHelper
import com.example.util.HapticHelper
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun LiveOverlayPreview(
    settings: AppSettings,
    modifier: Modifier = Modifier,
    onPowerTriggered: () -> Unit
) {
    val context = LocalContext.current
    val haptic = remember { HapticHelper(context) }
    val audioManager = remember { AudioManagerHelper(context) }
    val coroutineScope = rememberCoroutineScope()

    var offsetX by remember { mutableFloatStateOf(160f) }
    var offsetY by remember { mutableFloatStateOf(80f) }

    var lastActionText by remember { mutableStateOf("Drag or tap buttons to test") }

    // Auto-hide simulation in preview
    var isPreviewCollapsed by remember { mutableStateOf(false) }

    LaunchedEffect(settings.autoHideEnabled, settings.autoHideSeconds) {
        if (!settings.autoHideEnabled) {
            isPreviewCollapsed = false
        } else {
            delay((settings.autoHideSeconds * 1000L).coerceAtLeast(1500L))
            isPreviewCollapsed = true
            lastActionText = "Auto-Hidden (Tap to Expand)"
        }
    }

    // Power holding & double tap states in preview
    var isHoldingPower by remember { mutableStateOf(false) }
    var holdProgress by remember { mutableFloatStateOf(0f) }
    var isDoubleTapPending by remember { mutableStateOf(false) }
    var lastPowerTapTime by remember { mutableLongStateOf(0L) }

    // Multi-tap gesture tracking in preview
    var previewTapCount by remember { mutableIntStateOf(0) }
    var previewLastTapTime by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isDoubleTapPending) {
        if (isDoubleTapPending) {
            delay(settings.doubleTapTimeoutMs)
            isDoubleTapPending = false
        }
    }

    LaunchedEffect(isHoldingPower) {
        if (isHoldingPower) {
            val startTime = System.currentTimeMillis()
            val target = settings.longPressDurationMs
            while (isHoldingPower) {
                val elapsed = System.currentTimeMillis() - startTime
                holdProgress = (elapsed.toFloat() / target).coerceIn(0f, 1f)
                if (elapsed >= target) {
                    isHoldingPower = false
                    holdProgress = 0f
                    haptic.performLongPressFeedback(settings.vibrationEnabled)
                    lastActionText = "Power Hold Confirmed (${settings.powerLongPressAction.displayName})"
                    onPowerTriggered()
                    break
                }
                delay(16)
            }
        } else {
            holdProgress = 0f
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF0F172A),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .background(Color(0xFF10B981), RoundedCornerShape(5.dp))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Interactive Live Preview",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color(0xFFF1F5F9)
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFF1E293B)
                ) {
                    Text(
                        text = lastActionText,
                        fontSize = 11.sp,
                        color = Color(0xFF38BDF8),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Simulated screen canvas
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xFF1E2433))
            ) {
                val maxW = constraints.maxWidth.toFloat()
                val maxH = constraints.maxHeight.toFloat()
                val density = LocalDensity.current

                // Decorative phone wallpaper gradient
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            androidx.compose.ui.graphics.Brush.linearGradient(
                                colors = listOf(Color(0xFF1E293B), Color(0xFF0F172A), Color(0xFF090D16))
                            )
                        )
                ) {
                    // Subtle grid lines
                    Text(
                        text = "Simulated Phone Screen",
                        fontSize = 11.sp,
                        color = Color(0xFF475569),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(bottom = 40.dp)
                    )
                }

                // Active Buttons
                val activeButtons = remember(settings) {
                    mutableListOf<ButtonKind>().apply {
                        if (settings.showVolumeUp) add(ButtonKind.VOL_UP)
                        if (settings.showVolumeDown) add(ButtonKind.VOL_DOWN)
                        if (settings.showPowerButton) add(ButtonKind.POWER)
                        if (settings.showMuteButton) add(ButtonKind.MUTE)
                        if (settings.showDirectLockButton) add(ButtonKind.LOCK)
                        if (settings.showScreenshotButton) add(ButtonKind.SCREENSHOT)
                        if (settings.showAppLauncherButton) add(ButtonKind.APP_LAUNCHER)
                        if (settings.showBackButton) add(ButtonKind.BACK)
                        if (settings.showHomeButton) add(ButtonKind.HOME)
                        if (settings.showRecentsButton) add(ButtonKind.RECENTS)
                        if (isEmpty()) {
                            add(ButtonKind.VOL_UP)
                            add(ButtonKind.VOL_DOWN)
                            add(ButtonKind.POWER)
                        }
                    }
                }

                val scaleFactor = (settings.overlayScalePercent / 100f).coerceIn(0.5f, 1.8f)
                val effectiveBtnSizeDp = settings.buttonSizeDp * scaleFactor
                val btnSizePx = with(density) { effectiveBtnSizeDp.dp.toPx() }
                val count = activeButtons.size
                val isVert = settings.orientation == OverlayOrientation.VERTICAL
                val isPill = isPreviewCollapsed && (settings.autoHideStyle == com.example.data.AutoHideStyle.COLLAPSE_ONLY || settings.autoHideStyle == com.example.data.AutoHideStyle.FADE_AND_COLLAPSE)

                val widgetWidthPx = if (isPill) {
                    if (isVert) with(density) { 24.dp.toPx() } else with(density) { 52.dp.toPx() }
                } else {
                    if (isVert) btnSizePx else btnSizePx * count
                }
                val widgetHeightPx = if (isPill) {
                    if (isVert) with(density) { 52.dp.toPx() } else with(density) { 24.dp.toPx() }
                } else {
                    if (isVert) btnSizePx * count else btnSizePx
                }

                // Draggable Widget Box
                Box(
                    modifier = Modifier
                        .offset {
                            val clampedX = offsetX.coerceIn(0f, (maxW - widgetWidthPx).coerceAtLeast(0f))
                            val clampedY = offsetY.coerceIn(0f, (maxH - widgetHeightPx).coerceAtLeast(0f))
                            IntOffset(clampedX.roundToInt(), clampedY.roundToInt())
                        }
                        .size(
                            width = with(density) { widgetWidthPx.toDp() },
                            height = with(density) { widgetHeightPx.toDp() }
                        )
                        .pointerInput(settings, maxW, maxH, widgetWidthPx, widgetHeightPx, isPreviewCollapsed) {
                            detectDragGestures(
                                onDragEnd = {
                                    if (settings.snapToEdges) {
                                        val maxX = (maxW - widgetWidthPx).coerceAtLeast(0f)
                                        offsetX = if (offsetX < maxW / 2) 16f else (maxX - 16f).coerceAtLeast(0f)
                                    }
                                    lastActionText = "Docked to Edge"
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    offsetX = (offsetX + dragAmount.x).coerceIn(0f, (maxW - widgetWidthPx).coerceAtLeast(0f))
                                    offsetY = (offsetY + dragAmount.y).coerceIn(0f, (maxH - widgetHeightPx).coerceAtLeast(0f))
                                    lastActionText = "Repositioning..."
                                }
                            )
                        }
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(settings, activeButtons, isPreviewCollapsed) {
                                detectTapGestures(
                                    onPress = { offset ->
                                        if (isPreviewCollapsed) {
                                            isPreviewCollapsed = false
                                            lastActionText = "Expanded from Auto-Hide"
                                            haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                                            return@detectTapGestures
                                        }

                                        val btnIndex = if (isVert) {
                                            (offset.y / (widgetHeightPx / count)).toInt().coerceIn(0, count - 1)
                                        } else {
                                            (offset.x / (widgetWidthPx / count)).toInt().coerceIn(0, count - 1)
                                        }
                                        val btn = activeButtons[btnIndex]

                                        if (btn == ButtonKind.POWER) {
                                            if (settings.powerTriggerRequirement == PowerTriggerRequirement.LONG_PRESS_ONLY ||
                                                settings.powerTriggerRequirement == PowerTriggerRequirement.SINGLE_TAP
                                            ) {
                                                isHoldingPower = true
                                                tryAwaitRelease()
                                                isHoldingPower = false
                                            }
                                        } else {
                                            haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                                            when (btn) {
                                                ButtonKind.VOL_UP -> {
                                                    audioManager.increaseVolume(settings.streamType)
                                                    lastActionText = "Volume Up (+)"
                                                }
                                                ButtonKind.VOL_DOWN -> {
                                                    audioManager.decreaseVolume(settings.streamType)
                                                    lastActionText = "Volume Down (−)"
                                                }
                                                ButtonKind.MUTE -> {
                                                    audioManager.toggleMute(settings.streamType)
                                                    lastActionText = "Mute Toggled"
                                                }
                                                ButtonKind.LOCK -> {
                                                    lastActionText = "Screen Locked (Accessibility)"
                                                }
                                                ButtonKind.SCREENSHOT -> {
                                                    lastActionText = "Screenshot (Accessibility)"
                                                }
                                                ButtonKind.APP_LAUNCHER -> {
                                                    lastActionText = "App Launcher: Open App"
                                                    haptic.performLongPressFeedback(settings.vibrationEnabled)
                                                    val intent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
                                                        flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                    }
                                                    context.startActivity(intent)
                                                }
                                                ButtonKind.BACK -> {
                                                    lastActionText = "Back (Accessibility)"
                                                }
                                                ButtonKind.HOME -> {
                                                    lastActionText = "Home (Accessibility)"
                                                }
                                                ButtonKind.RECENTS -> {
                                                    lastActionText = "Recents (Accessibility)"
                                                }
                                                else -> {}
                                            }
                                        }
                                    },
                                    onTap = { offset ->
                                        val now = System.currentTimeMillis()
                                        if (now - previewLastTapTime <= 500L) {
                                            previewTapCount++
                                        } else {
                                            previewTapCount = 1
                                        }
                                        previewLastTapTime = now

                                        if (settings.openAppGestureEnabled && previewTapCount >= settings.openAppTapCount) {
                                            previewTapCount = 0
                                            haptic.performLongPressFeedback(settings.vibrationEnabled)
                                            lastActionText = "🔥 ${settings.openAppTapCount}-Tap Gesture: Open App!"
                                            val intent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
                                                flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                                            }
                                            context.startActivity(intent)
                                            return@detectTapGestures
                                        }

                                        if (isPreviewCollapsed) {
                                            if (settings.doubleTapCollapsedOpensApp && previewTapCount >= 2) {
                                                lastActionText = "Double-Tap Pill: Open App!"
                                                haptic.performLongPressFeedback(settings.vibrationEnabled)
                                                val intent = android.content.Intent(context, com.example.MainActivity::class.java).apply {
                                                    flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP
                                                }
                                                context.startActivity(intent)
                                                return@detectTapGestures
                                            }
                                            isPreviewCollapsed = false
                                            lastActionText = "Expanded from Auto-Hide"
                                            haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                                            return@detectTapGestures
                                        }

                                        val btnIndex = if (isVert) {
                                            (offset.y / (widgetHeightPx / count)).toInt().coerceIn(0, count - 1)
                                        } else {
                                            (offset.x / (widgetWidthPx / count)).toInt().coerceIn(0, count - 1)
                                        }
                                        val btn = activeButtons[btnIndex]
                                        if (btn == ButtonKind.POWER && !isHoldingPower) {
                                            when (settings.powerTriggerRequirement) {
                                                PowerTriggerRequirement.LONG_PRESS_ONLY -> {
                                                    lastActionText = "Hold power (${settings.longPressDurationMs}ms) to activate"
                                                    haptic.performClick(settings.vibrationEnabled, 15)
                                                }
                                                PowerTriggerRequirement.DOUBLE_TAP -> {
                                                    val now = System.currentTimeMillis()
                                                    if (isDoubleTapPending && (now - lastPowerTapTime <= settings.doubleTapTimeoutMs)) {
                                                        isDoubleTapPending = false
                                                        lastPowerTapTime = 0L
                                                        lastActionText = "Confirmed (Double-Tap: ${settings.powerTapAction.displayName})"
                                                        haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                                                        onPowerTriggered()
                                                    } else {
                                                        isDoubleTapPending = true
                                                        lastPowerTapTime = now
                                                        lastActionText = "Tap power again to confirm"
                                                        haptic.performClick(settings.vibrationEnabled, (settings.vibrationStrengthMs / 2).coerceAtLeast(10))
                                                    }
                                                }
                                                PowerTriggerRequirement.SINGLE_TAP -> {
                                                    lastActionText = "Tap: ${settings.powerTapAction.displayName}"
                                                    haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                                                }
                                            }
                                        }
                                    }
                                )
                            }
                    ) {
                        drawPreviewWidget(
                            settings = settings,
                            activeButtons = activeButtons,
                            holdProgress = holdProgress,
                            isCollapsed = isPreviewCollapsed,
                            isDoubleTapPending = isDoubleTapPending
                        )
                    }
                }
            }
        }
    }
}

enum class ButtonKind {
    VOL_UP, VOL_DOWN, POWER, MUTE, LOCK, SCREENSHOT, APP_LAUNCHER, BACK, HOME, RECENTS
}

fun DrawScope.drawPreviewWidget(
    settings: AppSettings,
    activeButtons: List<ButtonKind>,
    holdProgress: Float,
    isCollapsed: Boolean = false,
    isDoubleTapPending: Boolean = false
) {
    val w = size.width
    val h = size.height
    val count = activeButtons.size
    val isVert = settings.orientation == OverlayOrientation.VERTICAL
    val shouldDim = isCollapsed && (settings.autoHideStyle == com.example.data.AutoHideStyle.FADE_ONLY || settings.autoHideStyle == com.example.data.AutoHideStyle.FADE_AND_COLLAPSE)
    val rawPercent = if (shouldDim) settings.idleTransparencyPercent else settings.transparencyPercent
    val alpha = (rawPercent / 100f).coerceIn(0.05f, 1f)

    val (baseBg, baseBorder, defaultIconColor, accentColor) = when (settings.themeMode) {
        AppTheme.DARK_TITANIUM -> Quad(
            Color(0xFF14181E),
            Color(0xFF3C4655),
            Color(0xFFF0F3F6),
            Color(0xFF38BDF8)
        )
        AppTheme.LIGHT_CRISP -> Quad(
            Color(0xFFF5F7FA),
            Color(0xFFC8D2E1),
            Color(0xFF1E293B),
            Color(0xFF0EA5E9)
        )
        AppTheme.CYBER_CYAN -> Quad(
            Color(0xFF0A1923),
            Color(0xFF06B6D4),
            Color(0xFF67E8F9),
            Color(0xFF06B6D4)
        )
        AppTheme.AMBER_GLOW -> Quad(
            Color(0xFF201810),
            Color(0xFFF59E0B),
            Color(0xFFFED7AA),
            Color(0xFFF59E0B)
        )
        AppTheme.EMERALD_MATRIX -> Quad(
            Color(0xFF091D16),
            Color(0xFF10B981),
            Color(0xFFA7F3D0),
            Color(0xFF10B981)
        )
        AppTheme.PURPLE_NEBULA -> Quad(
            Color(0xFF181028),
            Color(0xFFA855F7),
            Color(0xFFE9D5FF),
            Color(0xFFA855F7)
        )
        AppTheme.CRIMSON_PULSE -> Quad(
            Color(0xFF220D12),
            Color(0xFFEF4444),
            Color(0xFFFECACA),
            Color(0xFFEF4444)
        )
        AppTheme.SYSTEM -> Quad(
            Color(0xFF1C1B1F),
            Color(0xFF49454F),
            Color(0xFFE6E1E5),
            Color(0xFF6366F1)
        )
    }

    val rawIconColor = if (settings.useCustomIconColor && settings.customIconColorHex.isNotBlank()) {
        try {
            Color(android.graphics.Color.parseColor(settings.customIconColorHex))
        } catch (_: Exception) {
            defaultIconColor
        }
    } else {
        defaultIconColor
    }

    val iconAlpha = if (settings.transparentBackgroundOnly && !shouldDim) 1f else alpha
    val iconColor = rawIconColor.copy(alpha = iconAlpha)

    val effectiveBgAlpha = if (settings.transparentBackgroundOnly) 0f else alpha
    val effectiveBorderAlpha = if (settings.transparentBackgroundOnly) (alpha * 0.25f) else alpha

    val (bgColor, borderColor, strokeWidthPx) = when (settings.backgroundStyle) {
        OverlayBackgroundStyle.FROSTED_GLASS -> Triple(
            baseBg.copy(alpha = effectiveBgAlpha),
            baseBorder.copy(alpha = effectiveBorderAlpha),
            2.dp.toPx()
        )
        OverlayBackgroundStyle.SOLID_CONTRAST -> Triple(
            if (settings.transparentBackgroundOnly) Color.Transparent else baseBg.copy(alpha = 1f),
            baseBorder.copy(alpha = effectiveBorderAlpha),
            2.dp.toPx()
        )
        OverlayBackgroundStyle.NEON_BORDER -> Triple(
            Color(0xFF080B10).copy(alpha = (effectiveBgAlpha * 0.95f).coerceIn(0f, 1f)),
            accentColor.copy(alpha = effectiveBorderAlpha),
            (2.2f + (settings.glowIntensityPercent / 100f) * 2f).dp.toPx()
        )
        OverlayBackgroundStyle.GRADIENT_SURFACE -> Triple(
            baseBg.copy(alpha = effectiveBgAlpha),
            baseBorder.copy(alpha = effectiveBorderAlpha),
            2.dp.toPx()
        )
    }

    val isCollapsedPill = isCollapsed && (settings.autoHideStyle == com.example.data.AutoHideStyle.COLLAPSE_ONLY || settings.autoHideStyle == com.example.data.AutoHideStyle.FADE_AND_COLLAPSE)
    if (isCollapsedPill) {
        val cornerRadius = min(w, h) / 2f
        // Draw pill background & border
        drawRoundRect(
            color = bgColor,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius)
        )
        drawRoundRect(
            color = borderColor,
            cornerRadius = CornerRadius(cornerRadius, cornerRadius),
            style = Stroke(width = strokeWidthPx)
        )

        val cx = w / 2f
        val cy = h / 2f
        val dotRadius = 2.4.dp.toPx()
        val spacing = 7.5.dp.toPx()

        if (isVert) {
            drawCircle(color = iconColor, radius = dotRadius * 0.8f, center = Offset(cx, cy - spacing))
            drawCircle(color = iconColor, radius = dotRadius * 1.2f, center = Offset(cx, cy))
            drawCircle(color = iconColor, radius = dotRadius * 0.8f, center = Offset(cx, cy + spacing))
        } else {
            drawCircle(color = iconColor, radius = dotRadius * 0.8f, center = Offset(cx - spacing, cy))
            drawCircle(color = iconColor, radius = dotRadius * 1.2f, center = Offset(cx, cy))
            drawCircle(color = iconColor, radius = dotRadius * 0.8f, center = Offset(cx + spacing, cy))
        }
        return
    }

    val pillCornerRadius = min(w, h) / 2f
    val customRadius = settings.buttonCornerRadiusDp.dp.toPx().coerceIn(4.dp.toPx(), pillCornerRadius)

    // Background & Border based on shape
    if (settings.overlayShape != OverlayShape.SEPARATE_CIRCLES) {
        when (settings.overlayShape) {
            OverlayShape.PILL_CAPSULE -> {
                drawRoundRect(color = bgColor, cornerRadius = CornerRadius(pillCornerRadius, pillCornerRadius))
                drawRoundRect(color = borderColor, cornerRadius = CornerRadius(pillCornerRadius, pillCornerRadius), style = Stroke(width = strokeWidthPx))
            }
            OverlayShape.SQUIRCLE -> {
                val sq = min(w, h) * 0.32f
                drawRoundRect(color = bgColor, cornerRadius = CornerRadius(sq, sq))
                drawRoundRect(color = borderColor, cornerRadius = CornerRadius(sq, sq), style = Stroke(width = strokeWidthPx))
            }
            OverlayShape.ROUNDED_RECT -> {
                drawRoundRect(color = bgColor, cornerRadius = CornerRadius(customRadius, customRadius))
                drawRoundRect(color = borderColor, cornerRadius = CornerRadius(customRadius, customRadius), style = Stroke(width = strokeWidthPx))
            }
            OverlayShape.CHAMFER_TACTICAL -> {
                val chamfer = min(w, h) * 0.22f
                val path = Path().apply {
                    moveTo(chamfer, 0f)
                    lineTo(w - chamfer, 0f)
                    lineTo(w, chamfer)
                    lineTo(w, h - chamfer)
                    lineTo(w - chamfer, h)
                    lineTo(chamfer, h)
                    lineTo(0f, h - chamfer)
                    lineTo(0f, chamfer)
                    close()
                }
                drawPath(path = path, color = bgColor)
                drawPath(path = path, color = borderColor, style = Stroke(width = strokeWidthPx))
            }
            else -> {
                drawRoundRect(color = bgColor, cornerRadius = CornerRadius(pillCornerRadius, pillCornerRadius))
                drawRoundRect(color = borderColor, cornerRadius = CornerRadius(pillCornerRadius, pillCornerRadius), style = Stroke(width = strokeWidthPx))
            }
        }

        // Dividers
        if (count > 1) {
            if (isVert) {
                val btnHeight = h / count
                for (i in 1 until count) {
                    val y = i * btnHeight
                    drawLine(
                        color = borderColor.copy(alpha = 0.5f),
                        start = Offset(w * 0.18f, y),
                        end = Offset(w * 0.82f, y),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            } else {
                val btnWidth = w / count
                for (i in 1 until count) {
                    val x = i * btnWidth
                    drawLine(
                        color = borderColor.copy(alpha = 0.5f),
                        start = Offset(x, h * 0.18f),
                        end = Offset(x, h * 0.82f),
                        strokeWidth = 1.5.dp.toPx()
                    )
                }
            }
        }
    } else {
        // Draw individual circles
        activeButtons.forEachIndexed { i, _ ->
            val (tileX, tileY, tileW, tileH) = if (isVert) {
                val btnH = h / count
                Quad(1.dp.toPx(), i * btnH + 1.dp.toPx(), w - 2.dp.toPx(), btnH - 2.dp.toPx())
            } else {
                val btnW = w / count
                Quad(i * btnW + 1.dp.toPx(), 1.dp.toPx(), btnW - 2.dp.toPx(), h - 2.dp.toPx())
            }
            val r = min(tileW, tileH) / 2f
            drawRoundRect(
                color = bgColor,
                topLeft = Offset(tileX, tileY),
                size = Size(tileW, tileH),
                cornerRadius = CornerRadius(r, r)
            )
            drawRoundRect(
                color = borderColor,
                topLeft = Offset(tileX, tileY),
                size = Size(tileW, tileH),
                cornerRadius = CornerRadius(r, r),
                style = Stroke(width = strokeWidthPx)
            )
        }
    }

    // Draw buttons
    activeButtons.forEachIndexed { i, btn ->
        val btnCenter = if (isVert) {
            val btnHeight = h / count
            Offset(w / 2f, i * btnHeight + btnHeight / 2f)
        } else {
            val btnWidth = w / count
            Offset(i * btnWidth + btnWidth / 2f, h / 2f)
        }

        val btnMinDim = if (isVert) min(w, h / count) else min(w / count, h)

        when (btn) {
            ButtonKind.VOL_UP -> {
                val len = btnMinDim * 0.22f
                val stroke = 2.5.dp.toPx()
                drawLine(
                    color = iconColor,
                    start = Offset(btnCenter.x - len, btnCenter.y),
                    end = Offset(btnCenter.x + len, btnCenter.y),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = iconColor,
                    start = Offset(btnCenter.x, btnCenter.y - len),
                    end = Offset(btnCenter.x, btnCenter.y + len),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            ButtonKind.VOL_DOWN -> {
                val len = btnMinDim * 0.22f
                val stroke = 2.5.dp.toPx()
                drawLine(
                    color = iconColor,
                    start = Offset(btnCenter.x - len, btnCenter.y),
                    end = Offset(btnCenter.x + len, btnCenter.y),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            ButtonKind.POWER -> {
                val radius = btnMinDim * 0.25f
                val stroke = 2.5.dp.toPx()

                // Holding ring progress or double-tap ring
                if (holdProgress > 0f) {
                    drawArc(
                        color = Color(0xFFEF4444),
                        startAngle = -90f,
                        sweepAngle = holdProgress * 360f,
                        useCenter = false,
                        topLeft = Offset(btnCenter.x - (radius + 4.dp.toPx()), btnCenter.y - (radius + 4.dp.toPx())),
                        size = Size((radius + 4.dp.toPx()) * 2f, (radius + 4.dp.toPx()) * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                } else if (isDoubleTapPending) {
                    drawArc(
                        color = Color(0xFFEF4444),
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(btnCenter.x - (radius + 3.5.dp.toPx()), btnCenter.y - (radius + 3.5.dp.toPx())),
                        size = Size((radius + 3.5.dp.toPx()) * 2f, (radius + 3.5.dp.toPx()) * 2f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Power symbol
                drawArc(
                    color = iconColor,
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = Offset(btnCenter.x - radius, btnCenter.y - radius),
                    size = Size(radius * 2f, radius * 2f),
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
                drawLine(
                    color = iconColor,
                    start = Offset(btnCenter.x, btnCenter.y - radius * 1.15f),
                    end = Offset(btnCenter.x, btnCenter.y - radius * 0.1f),
                    strokeWidth = stroke,
                    cap = StrokeCap.Round
                )
            }
            ButtonKind.MUTE -> {
                val size = btnMinDim * 0.22f
                val path = Path().apply {
                    moveTo(btnCenter.x - size * 0.6f, btnCenter.y - size * 0.4f)
                    lineTo(btnCenter.x - size * 0.2f, btnCenter.y - size * 0.4f)
                    lineTo(btnCenter.x + size * 0.4f, btnCenter.y - size * 0.8f)
                    lineTo(btnCenter.x + size * 0.4f, btnCenter.y + size * 0.8f)
                    lineTo(btnCenter.x - size * 0.2f, btnCenter.y + size * 0.4f)
                    lineTo(btnCenter.x - size * 0.6f, btnCenter.y + size * 0.4f)
                    close()
                }
                drawPath(path = path, color = iconColor)
                drawLine(
                    color = iconColor,
                    start = Offset(btnCenter.x - size * 0.8f, btnCenter.y - size * 0.8f),
                    end = Offset(btnCenter.x + size * 0.8f, btnCenter.y + size * 0.8f),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
            ButtonKind.LOCK -> {
                val size = btnMinDim * 0.22f
                val stroke = 2.2.dp.toPx()
                // Lock body
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(btnCenter.x - size * 0.7f, btnCenter.y - size * 0.2f),
                    size = Size(size * 1.4f, size * 1.1f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
                // Shackle
                drawArc(
                    color = iconColor,
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(btnCenter.x - size * 0.45f, btnCenter.y - size * 0.95f),
                    size = Size(size * 0.9f, size * 0.85f),
                    style = Stroke(width = stroke)
                )
                drawCircle(color = iconColor, radius = 2.dp.toPx(), center = Offset(btnCenter.x, btnCenter.y + size * 0.25f))
            }
            ButtonKind.SCREENSHOT -> {
                val size = btnMinDim * 0.22f
                val stroke = 2.2.dp.toPx()
                val len = size * 0.4f
                // Frame corners
                drawLine(iconColor, Offset(btnCenter.x - size, btnCenter.y - size), Offset(btnCenter.x - size + len, btnCenter.y - size), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x - size, btnCenter.y - size), Offset(btnCenter.x - size, btnCenter.y - size + len), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x + size, btnCenter.y - size), Offset(btnCenter.x + size - len, btnCenter.y - size), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x + size, btnCenter.y - size), Offset(btnCenter.x + size, btnCenter.y - size + len), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x - size, btnCenter.y + size), Offset(btnCenter.x - size + len, btnCenter.y + size), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x - size, btnCenter.y + size), Offset(btnCenter.x - size, btnCenter.y + size - len), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x + size, btnCenter.y + size), Offset(btnCenter.x + size - len, btnCenter.y + size), stroke, StrokeCap.Round)
                drawLine(iconColor, Offset(btnCenter.x + size, btnCenter.y + size), Offset(btnCenter.x + size, btnCenter.y + size - len), stroke, StrokeCap.Round)
                drawCircle(iconColor, 2.5.dp.toPx(), btnCenter)
            }
            ButtonKind.APP_LAUNCHER -> {
                val size = btnMinDim * 0.21f
                val tileSize = size * 0.76f
                val gap = size * 0.28f
                val r = 2.4.dp.toPx()
                // 4 rounded tiles
                drawRoundRect(iconColor, Offset(btnCenter.x - tileSize - gap / 2f, btnCenter.y - tileSize - gap / 2f), Size(tileSize, tileSize), CornerRadius(r, r))
                drawRoundRect(iconColor, Offset(btnCenter.x + gap / 2f, btnCenter.y - tileSize - gap / 2f), Size(tileSize, tileSize), CornerRadius(r, r))
                drawRoundRect(iconColor, Offset(btnCenter.x - tileSize - gap / 2f, btnCenter.y + gap / 2f), Size(tileSize, tileSize), CornerRadius(r, r))
                drawRoundRect(iconColor, Offset(btnCenter.x + gap / 2f, btnCenter.y + gap / 2f), Size(tileSize, tileSize), CornerRadius(r, r))
            }
            ButtonKind.BACK -> {
                val size = btnMinDim * 0.2f
                val stroke = 2.4.dp.toPx()
                val path = Path().apply {
                    moveTo(btnCenter.x + size * 0.4f, btnCenter.y - size * 0.7f)
                    lineTo(btnCenter.x - size * 0.4f, btnCenter.y)
                    lineTo(btnCenter.x + size * 0.4f, btnCenter.y + size * 0.7f)
                }
                drawPath(path, iconColor, style = Stroke(width = stroke, cap = StrokeCap.Round))
            }
            ButtonKind.HOME -> {
                val radius = btnMinDim * 0.2f
                val stroke = 2.4.dp.toPx()
                drawCircle(iconColor, radius, btnCenter, style = Stroke(width = stroke))
            }
            ButtonKind.RECENTS -> {
                val size = btnMinDim * 0.19f
                val stroke = 2.4.dp.toPx()
                drawRoundRect(
                    color = iconColor,
                    topLeft = Offset(btnCenter.x - size, btnCenter.y - size),
                    size = Size(size * 2f, size * 2f),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                    style = Stroke(width = stroke)
                )
            }
        }
    }
}

data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)
