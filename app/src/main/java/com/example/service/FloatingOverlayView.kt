package com.example.service

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.widget.Toast
import com.example.data.AppSettings
import com.example.data.AppTheme
import com.example.data.AutoHideStyle
import com.example.data.ButtonAnimationStyle
import com.example.data.OverlayBackgroundStyle
import com.example.data.OverlayOrientation
import com.example.data.OverlayShape
import com.example.data.PowerLongPressAction
import com.example.data.PowerTapAction
import com.example.data.PowerTriggerRequirement
import com.example.ui.PowerMenuActivity
import com.example.util.AudioManagerHelper
import com.example.util.HapticHelper
import kotlin.math.abs
import kotlin.math.min

@SuppressLint("ClickableViewAccessibility")
class FloatingOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var onPositionChanged: ((Int, Int) -> Unit)? = null
    var onDragEnded: ((Int, Int) -> Unit)? = null
    var onCollapseChanged: ((Boolean) -> Unit)? = null

    var isCollapsed = false
        private set

    private var settings: AppSettings = AppSettings()
    private val audioManager = AudioManagerHelper(context)
    private val haptic = HapticHelper(context)

    private val touchSlop = ViewConfiguration.get(context).scaledTouchSlop
    private val handler = Handler(Looper.getMainLooper())

    private val autoHideRunnable = Runnable {
        collapseToIndicator()
    }

    // Double-tap tracking for power button
    private var lastPowerTapTime = 0L
    private var isDoubleTapPending = false
    private val doubleTapResetRunnable = Runnable {
        isDoubleTapPending = false
        invalidate()
    }

    // Multi-tap gesture tracking to open app (e.g. 4 taps / four tab)
    private var tapCount = 0
    private var lastTapTime = 0L
    private val multiTapWindowMs = 500L
    private val multiTapResetRunnable = Runnable {
        tapCount = 0
    }

    // Collapsed handle gestures
    private var isHoldingCollapsedHandle = false
    private val longPressCollapsedRunnable = Runnable {
        if (isCollapsed && settings.longPressCollapsedOpensApp) {
            isHoldingCollapsedHandle = true
            haptic.performLongPressFeedback(settings.vibrationEnabled)
            openApp()
        }
    }
    private var lastCollapsedTapTime = 0L

    fun getActiveButtonCount(): Int = activeButtons.size.coerceAtLeast(1)

    fun resetAutoHideTimer() {
        handler.removeCallbacks(autoHideRunnable)
        if (settings.autoHideEnabled && !isDragging && !isPowerHolding && volumeRepeatButton == null) {
            handler.postDelayed(autoHideRunnable, settings.autoHideSeconds * 1000L)
        }
    }

    fun collapseToIndicator() {
        if (isCollapsed) return
        if (isDragging || isPowerHolding || volumeRepeatButton != null) return
        isCollapsed = true
        onCollapseChanged?.invoke(true)
        invalidate()
    }

    fun expandFromIndicator() {
        if (!isCollapsed) return
        isCollapsed = false
        onCollapseChanged?.invoke(false)
        haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
        invalidate()
        resetAutoHideTimer()
    }

    // Button types
    enum class ButtonType {
        VOL_UP, VOL_DOWN, POWER, MUTE, LOCK, SCREENSHOT, APP_LAUNCHER, BACK, HOME, RECENTS
    }

    private val activeButtons = mutableListOf<ButtonType>()
    private val buttonRects = mutableMapOf<ButtonType, RectF>()
    private var pressedButton: ButtonType? = null

    // Power button long press tracking
    private var isPowerHolding = false
    private var powerHoldProgress = 0f
    private var powerHoldStartTime = 0L

    // Volume button repeat tracking
    private var volumeRepeatButton: ButtonType? = null
    private var isVolumeRepeating = false

    private val volumeRepeatRunnable = object : Runnable {
        override fun run() {
            val btn = volumeRepeatButton ?: return
            isVolumeRepeating = true
            when (btn) {
                ButtonType.VOL_UP -> {
                    audioManager.increaseVolume(settings.streamType)
                    haptic.performClick(settings.vibrationEnabled, (settings.vibrationStrengthMs / 2).coerceAtLeast(10))
                }
                ButtonType.VOL_DOWN -> {
                    audioManager.decreaseVolume(settings.streamType)
                    haptic.performClick(settings.vibrationEnabled, (settings.vibrationStrengthMs / 2).coerceAtLeast(10))
                }
                else -> return
            }
            handler.postDelayed(this, 140)
        }
    }

    private val powerProgressRunnable = object : Runnable {
        override fun run() {
            if (!isPowerHolding) return
            val elapsed = System.currentTimeMillis() - powerHoldStartTime
            val target = settings.longPressDurationMs
            powerHoldProgress = (elapsed.toFloat() / target).coerceIn(0f, 1f)
            invalidate()

            if (elapsed >= target) {
                // Trigger Long-Press Power Action
                isPowerHolding = false
                powerHoldProgress = 0f
                haptic.performLongPressFeedback(settings.vibrationEnabled)
                handlePowerLongPress()
                pressedButton = null
                invalidate()
            } else {
                handler.postDelayed(this, 16)
            }
        }
    }

    // Touch & Drag state
    private var initialX = 0
    private var initialY = 0
    private var initialTouchX = 0f
    private var initialTouchY = 0f
    private var isDragging = false

    // WindowManager LayoutParams references
    var getLayoutPosition: (() -> Pair<Int, Int>)? = null

    // Paints
    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    private val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val fillIconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val pressedHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val flashHighlightPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val depthShadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val powerRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    fun updateSettings(newSettings: AppSettings) {
        this.settings = newSettings
        recalculateButtons()
        if (!settings.autoHideEnabled && isCollapsed) {
            isCollapsed = false
            onCollapseChanged?.invoke(false)
        }
        resetAutoHideTimer()
        requestLayout()
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        resetAutoHideTimer()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(autoHideRunnable)
        handler.removeCallbacks(volumeRepeatRunnable)
        handler.removeCallbacks(powerProgressRunnable)
        handler.removeCallbacks(doubleTapResetRunnable)
        handler.removeCallbacks(multiTapResetRunnable)
        handler.removeCallbacks(longPressCollapsedRunnable)
    }

    private fun recalculateButtons() {
        activeButtons.clear()
        if (settings.showVolumeUp) activeButtons.add(ButtonType.VOL_UP)
        if (settings.showVolumeDown) activeButtons.add(ButtonType.VOL_DOWN)
        if (settings.showPowerButton) activeButtons.add(ButtonType.POWER)
        if (settings.showMuteButton) activeButtons.add(ButtonType.MUTE)
        if (settings.showDirectLockButton) activeButtons.add(ButtonType.LOCK)
        if (settings.showScreenshotButton) activeButtons.add(ButtonType.SCREENSHOT)
        if (settings.showAppLauncherButton) activeButtons.add(ButtonType.APP_LAUNCHER)
        if (settings.showBackButton) activeButtons.add(ButtonType.BACK)
        if (settings.showHomeButton) activeButtons.add(ButtonType.HOME)
        if (settings.showRecentsButton) activeButtons.add(ButtonType.RECENTS)

        // Ensure at least one button is shown
        if (activeButtons.isEmpty()) {
            activeButtons.add(ButtonType.VOL_UP)
            activeButtons.add(ButtonType.VOL_DOWN)
            activeButtons.add(ButtonType.POWER)
        }
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val density = resources.displayMetrics.density
        val count = activeButtons.size.coerceAtLeast(1)

        val totalWidth: Int
        val totalHeight: Int

        val isCollapsedPill = isCollapsed && (settings.autoHideStyle == AutoHideStyle.COLLAPSE_ONLY || settings.autoHideStyle == AutoHideStyle.FADE_AND_COLLAPSE)

        if (isCollapsedPill) {
            if (settings.orientation == OverlayOrientation.VERTICAL) {
                totalWidth = (24 * density).toInt()
                totalHeight = (52 * density).toInt()
            } else {
                totalWidth = (52 * density).toInt()
                totalHeight = (24 * density).toInt()
            }
        } else {
            val scaleFactor = (settings.overlayScalePercent / 100f).coerceIn(0.5f, 1.8f)
            val effectiveSizeDp = settings.buttonSizeDp * scaleFactor
            val btnSizePx = (effectiveSizeDp * density).toInt()
            if (settings.orientation == OverlayOrientation.VERTICAL) {
                totalWidth = btnSizePx
                totalHeight = btnSizePx * count
            } else {
                totalWidth = btnSizePx * count
                totalHeight = btnSizePx
            }
        }

        setMeasuredDimension(totalWidth, totalHeight)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        buttonRects.clear()
        if (activeButtons.isEmpty() || isCollapsed) return

        val count = activeButtons.size
        val isVert = settings.orientation == OverlayOrientation.VERTICAL
        val density = resources.displayMetrics.density

        if (settings.overlayShape == OverlayShape.SEPARATE_CIRCLES) {
            val gap = 5f * density
            if (isVert) {
                val totalGaps = gap * (count - 1)
                val availableH = (h - totalGaps).coerceAtLeast(1f)
                val btnHeight = availableH / count
                var curY = 0f
                activeButtons.forEach { btn ->
                    buttonRects[btn] = RectF(0f, curY, w.toFloat(), curY + btnHeight)
                    curY += btnHeight + gap
                }
            } else {
                val totalGaps = gap * (count - 1)
                val availableW = (w - totalGaps).coerceAtLeast(1f)
                val btnWidth = availableW / count
                var curX = 0f
                activeButtons.forEach { btn ->
                    buttonRects[btn] = RectF(curX, 0f, curX + btnWidth, h.toFloat())
                    curX += btnWidth + gap
                }
            }
        } else {
            if (isVert) {
                val btnHeight = h.toFloat() / count
                activeButtons.forEachIndexed { i, btn ->
                    buttonRects[btn] = RectF(0f, i * btnHeight, w.toFloat(), (i + 1) * btnHeight)
                }
            } else {
                val btnWidth = w.toFloat() / count
                activeButtons.forEachIndexed { i, btn ->
                    buttonRects[btn] = RectF(i * btnWidth, 0f, (i + 1) * btnWidth, h.toFloat())
                }
            }
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val density = resources.displayMetrics.density

        // Apply theme colors and background styles (adjusting for auto-hide fading if applicable)
        applyThemeColors(w, h)

        val isCollapsedPill = isCollapsed && (settings.autoHideStyle == AutoHideStyle.COLLAPSE_ONLY || settings.autoHideStyle == AutoHideStyle.FADE_AND_COLLAPSE)
        if (isCollapsedPill) {
            drawIndicatorPill(canvas, w, h, density)
            return
        }

        val outerRect = RectF(0f, 0f, w, h)
        val pillCornerRadius = min(w, h) / 2f
        val customRadius = (settings.buttonCornerRadiusDp * density).coerceIn(4f * density, pillCornerRadius)

        // 1. Draw outer container (if not separate circles)
        if (settings.overlayShape != OverlayShape.SEPARATE_CIRCLES) {
            when (settings.overlayShape) {
                OverlayShape.PILL_CAPSULE -> {
                    canvas.drawRoundRect(outerRect, pillCornerRadius, pillCornerRadius, bgPaint)
                    canvas.drawRoundRect(outerRect, pillCornerRadius, pillCornerRadius, borderPaint)
                }
                OverlayShape.SQUIRCLE -> {
                    val squircleRadius = min(w, h) * 0.32f
                    canvas.drawRoundRect(outerRect, squircleRadius, squircleRadius, bgPaint)
                    canvas.drawRoundRect(outerRect, squircleRadius, squircleRadius, borderPaint)
                }
                OverlayShape.ROUNDED_RECT -> {
                    canvas.drawRoundRect(outerRect, customRadius, customRadius, bgPaint)
                    canvas.drawRoundRect(outerRect, customRadius, customRadius, borderPaint)
                }
                OverlayShape.CHAMFER_TACTICAL -> {
                    val chamfer = min(w, h) * 0.22f
                    val path = Path().apply {
                        moveTo(outerRect.left + chamfer, outerRect.top)
                        lineTo(outerRect.right - chamfer, outerRect.top)
                        lineTo(outerRect.right, outerRect.top + chamfer)
                        lineTo(outerRect.right, outerRect.bottom - chamfer)
                        lineTo(outerRect.right - chamfer, outerRect.bottom)
                        lineTo(outerRect.left + chamfer, outerRect.bottom)
                        lineTo(outerRect.left, outerRect.bottom - chamfer)
                        lineTo(outerRect.left, outerRect.top + chamfer)
                        close()
                    }
                    canvas.drawPath(path, bgPaint)
                    canvas.drawPath(path, borderPaint)
                }
                else -> {
                    canvas.drawRoundRect(outerRect, pillCornerRadius, pillCornerRadius, bgPaint)
                    canvas.drawRoundRect(outerRect, pillCornerRadius, pillCornerRadius, borderPaint)
                }
            }

            // Draw Dividers between buttons
            if (activeButtons.size > 1) {
                if (settings.orientation == OverlayOrientation.VERTICAL) {
                    val btnHeight = h / activeButtons.size
                    for (i in 1 until activeButtons.size) {
                        val y = i * btnHeight
                        canvas.drawLine(w * 0.18f, y, w * 0.82f, y, dividerPaint)
                    }
                } else {
                    val btnWidth = w / activeButtons.size
                    for (i in 1 until activeButtons.size) {
                        val x = i * btnWidth
                        canvas.drawLine(x, h * 0.18f, x, h * 0.82f, dividerPaint)
                    }
                }
            }
        }

        // 2. Draw each button
        activeButtons.forEach { btn ->
            val rect = buttonRects[btn] ?: return@forEach
            val isPressed = (pressedButton == btn)

            // If separate circles, draw individual button background tile
            if (settings.overlayShape == OverlayShape.SEPARATE_CIRCLES) {
                val circlePad = 1f * density
                val btnTileRect = RectF(rect.left + circlePad, rect.top + circlePad, rect.right - circlePad, rect.bottom - circlePad)
                val r = min(btnTileRect.width(), btnTileRect.height()) / 2f
                canvas.drawRoundRect(btnTileRect, r, r, bgPaint)
                canvas.drawRoundRect(btnTileRect, r, r, borderPaint)
            }

            val shouldSave = isPressed && (settings.buttonAnimationStyle == ButtonAnimationStyle.SCALE_BOUNCE || settings.buttonAnimationStyle == ButtonAnimationStyle.SUBTLE_DEPTH)
            if (shouldSave) {
                canvas.save()
                if (settings.buttonAnimationStyle == ButtonAnimationStyle.SCALE_BOUNCE) {
                    canvas.scale(0.87f, 0.87f, rect.centerX(), rect.centerY())
                } else if (settings.buttonAnimationStyle == ButtonAnimationStyle.SUBTLE_DEPTH) {
                    canvas.translate(0f, 2f * density)
                }
            }

            // Draw interactive press feedback animation
            if (isPressed) {
                val pad = 4f * density
                val pressRect = RectF(rect.left + pad, rect.top + pad, rect.right - pad, rect.bottom - pad)
                val btnCorner = min(rect.width(), rect.height()) / 2f

                when (settings.buttonAnimationStyle) {
                    ButtonAnimationStyle.RIPPLE_EXPAND -> {
                        val rippleRadius = min(rect.width(), rect.height()) * 0.42f
                        canvas.drawCircle(rect.centerX(), rect.centerY(), rippleRadius, ripplePaint)
                    }
                    ButtonAnimationStyle.FLASH_HIGHLIGHT -> {
                        canvas.drawRoundRect(pressRect, btnCorner * 0.7f, btnCorner * 0.7f, flashHighlightPaint)
                    }
                    ButtonAnimationStyle.SUBTLE_DEPTH -> {
                        canvas.drawRoundRect(pressRect, btnCorner * 0.7f, btnCorner * 0.7f, depthShadowPaint)
                    }
                    ButtonAnimationStyle.SCALE_BOUNCE, ButtonAnimationStyle.NONE -> {
                        canvas.drawRoundRect(pressRect, btnCorner * 0.7f, btnCorner * 0.7f, pressedHighlightPaint)
                    }
                }
            }

            when (btn) {
                ButtonType.VOL_UP -> drawVolumeUp(canvas, rect, density)
                ButtonType.VOL_DOWN -> drawVolumeDown(canvas, rect, density)
                ButtonType.POWER -> drawPowerButton(canvas, rect, density)
                ButtonType.MUTE -> drawMuteButton(canvas, rect, density)
                ButtonType.LOCK -> drawLockButton(canvas, rect, density)
                ButtonType.SCREENSHOT -> drawScreenshotButton(canvas, rect, density)
                ButtonType.APP_LAUNCHER -> drawAppLauncherButton(canvas, rect, density)
                ButtonType.BACK -> drawBackButton(canvas, rect, density)
                ButtonType.HOME -> drawHomeButton(canvas, rect, density)
                ButtonType.RECENTS -> drawRecentsButton(canvas, rect, density)
            }

            if (shouldSave) {
                canvas.restore()
            }
        }
    }

    private fun drawIndicatorPill(canvas: Canvas, w: Float, h: Float, density: Float) {
        val cornerRadius = min(w, h) / 2f
        val outerRect = RectF(0f, 0f, w, h)

        // Draw outer pill background & border
        canvas.drawRoundRect(outerRect, cornerRadius, cornerRadius, bgPaint)
        canvas.drawRoundRect(outerRect, cornerRadius, cornerRadius, borderPaint)

        val cx = w / 2f
        val cy = h / 2f

        // Draw tactile 3-dot grip line
        val dotRadius = 2.4f * density
        val spacing = 7.5f * density

        fillIconPaint.color = iconPaint.color

        if (settings.orientation == OverlayOrientation.VERTICAL) {
            canvas.drawCircle(cx, cy - spacing, dotRadius * 0.8f, fillIconPaint)
            canvas.drawCircle(cx, cy, dotRadius * 1.2f, fillIconPaint)
            canvas.drawCircle(cx, cy + spacing, dotRadius * 0.8f, fillIconPaint)
        } else {
            canvas.drawCircle(cx - spacing, cy, dotRadius * 0.8f, fillIconPaint)
            canvas.drawCircle(cx, cy, dotRadius * 1.2f, fillIconPaint)
            canvas.drawCircle(cx + spacing, cy, dotRadius * 0.8f, fillIconPaint)
        }
    }

    private fun applyThemeColors(w: Float = 0f, h: Float = 0f) {
        val shouldDim = isCollapsed && (settings.autoHideStyle == AutoHideStyle.FADE_ONLY || settings.autoHideStyle == AutoHideStyle.FADE_AND_COLLAPSE)
        val rawPercent = if (shouldDim) settings.idleTransparencyPercent else settings.transparencyPercent
        val alphaFraction = (rawPercent / 100f).coerceIn(0.05f, 1f)
        val alphaInt = (alphaFraction * 255).toInt()
        val density = resources.displayMetrics.density

        val (baseBg, baseBorder, dividerColor, defaultIconColor, accentColor) = when (settings.themeMode) {
            AppTheme.DARK_TITANIUM -> Tuple5(
                Color.rgb(20, 24, 30),
                Color.rgb(60, 70, 85),
                Color.argb((alphaInt * 0.4f).toInt(), 120, 140, 170),
                Color.rgb(240, 243, 246),
                Color.rgb(56, 189, 248)
            )
            AppTheme.LIGHT_CRISP -> Tuple5(
                Color.rgb(245, 247, 250),
                Color.rgb(200, 210, 225),
                Color.argb((alphaInt * 0.4f).toInt(), 160, 175, 195),
                Color.rgb(30, 41, 59),
                Color.rgb(14, 165, 233)
            )
            AppTheme.CYBER_CYAN -> Tuple5(
                Color.rgb(10, 25, 35),
                Color.rgb(6, 182, 212),
                Color.argb((alphaInt * 0.4f).toInt(), 6, 182, 212),
                Color.rgb(103, 232, 249),
                Color.rgb(6, 182, 212)
            )
            AppTheme.AMBER_GLOW -> Tuple5(
                Color.rgb(32, 24, 16),
                Color.rgb(245, 158, 11),
                Color.argb((alphaInt * 0.4f).toInt(), 245, 158, 11),
                Color.rgb(254, 215, 170),
                Color.rgb(245, 158, 11)
            )
            AppTheme.EMERALD_MATRIX -> Tuple5(
                Color.rgb(9, 29, 22),
                Color.rgb(16, 185, 129),
                Color.argb((alphaInt * 0.4f).toInt(), 16, 185, 129),
                Color.rgb(167, 243, 208),
                Color.rgb(16, 185, 129)
            )
            AppTheme.PURPLE_NEBULA -> Tuple5(
                Color.rgb(24, 16, 40),
                Color.rgb(168, 85, 247),
                Color.argb((alphaInt * 0.4f).toInt(), 168, 85, 247),
                Color.rgb(233, 213, 255),
                Color.rgb(168, 85, 247)
            )
            AppTheme.CRIMSON_PULSE -> Tuple5(
                Color.rgb(34, 13, 18),
                Color.rgb(239, 68, 68),
                Color.argb((alphaInt * 0.4f).toInt(), 239, 68, 68),
                Color.rgb(254, 202, 202),
                Color.rgb(239, 68, 68)
            )
            AppTheme.SYSTEM -> Tuple5(
                Color.rgb(28, 27, 31),
                Color.rgb(73, 69, 79),
                Color.argb((alphaInt * 0.4f).toInt(), 100, 95, 105),
                Color.rgb(230, 225, 229),
                Color.rgb(99, 102, 241)
            )
        }

        val bgAlpha = if (settings.transparentBackgroundOnly) 0 else alphaInt
        val borderAlpha = if (settings.transparentBackgroundOnly) (alphaInt * 0.25f).toInt() else alphaInt

        // Apply background styles
        when (settings.backgroundStyle) {
            OverlayBackgroundStyle.FROSTED_GLASS -> {
                bgPaint.shader = null
                bgPaint.color = Color.argb(bgAlpha, Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg))
                borderPaint.color = Color.argb(borderAlpha, Color.red(baseBorder), Color.green(baseBorder), Color.blue(baseBorder))
                borderPaint.strokeWidth = 2f * density
            }
            OverlayBackgroundStyle.SOLID_CONTRAST -> {
                bgPaint.shader = null
                bgPaint.color = if (settings.transparentBackgroundOnly) Color.TRANSPARENT else Color.argb(255, Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg))
                borderPaint.color = Color.argb(borderAlpha, Color.red(baseBorder), Color.green(baseBorder), Color.blue(baseBorder))
                borderPaint.strokeWidth = 2f * density
            }
            OverlayBackgroundStyle.NEON_BORDER -> {
                bgPaint.shader = null
                bgPaint.color = Color.argb((bgAlpha * 0.95f).toInt(), 8, 11, 16)
                borderPaint.color = Color.argb(borderAlpha, Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
                val extraGlowWidth = (settings.glowIntensityPercent / 100f) * 2f
                borderPaint.strokeWidth = (2.2f + extraGlowWidth) * density
            }
            OverlayBackgroundStyle.GRADIENT_SURFACE -> {
                if (w > 0 && h > 0 && !settings.transparentBackgroundOnly) {
                    val isVert = settings.orientation == OverlayOrientation.VERTICAL
                    val c1 = Color.argb(bgAlpha, Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg))
                    val c2 = Color.argb(
                        bgAlpha,
                        (Color.red(baseBg) * 0.5f + Color.red(accentColor) * 0.5f).toInt().coerceAtMost(255),
                        (Color.green(baseBg) * 0.5f + Color.green(accentColor) * 0.5f).toInt().coerceAtMost(255),
                        (Color.blue(baseBg) * 0.5f + Color.blue(accentColor) * 0.5f).toInt().coerceAtMost(255)
                    )
                    bgPaint.shader = LinearGradient(0f, 0f, if (isVert) 0f else w, if (isVert) h else 0f, c1, c2, Shader.TileMode.CLAMP)
                } else {
                    bgPaint.shader = null
                    bgPaint.color = Color.argb(bgAlpha, Color.red(baseBg), Color.green(baseBg), Color.blue(baseBg))
                }
                borderPaint.color = Color.argb(borderAlpha, Color.red(baseBorder), Color.green(baseBorder), Color.blue(baseBorder))
                borderPaint.strokeWidth = 2f * density
            }
        }

        val effectiveIconColor = if (settings.useCustomIconColor && settings.customIconColorHex.isNotBlank()) {
            try {
                Color.parseColor(settings.customIconColorHex)
            } catch (_: Exception) {
                defaultIconColor
            }
        } else {
            defaultIconColor
        }

        val iconAlpha = if (settings.transparentBackgroundOnly && !shouldDim) 255 else alphaInt
        val finalIconColor = Color.argb(
            iconAlpha,
            Color.red(effectiveIconColor),
            Color.green(effectiveIconColor),
            Color.blue(effectiveIconColor)
        )

        dividerPaint.color = if (settings.transparentBackgroundOnly) Color.TRANSPARENT else dividerColor
        iconPaint.color = finalIconColor
        fillIconPaint.color = finalIconColor

        if (settings.iconContrastShadow) {
            iconPaint.setShadowLayer(3f * density, 0f, 1.2f * density, Color.argb(160, 0, 0, 0))
        } else {
            iconPaint.clearShadowLayer()
        }

        pressedHighlightPaint.color = Color.argb((alphaInt * 0.35f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        ripplePaint.color = Color.argb((alphaInt * 0.45f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        flashHighlightPaint.color = Color.argb((alphaInt * 0.70f).toInt(), Color.red(accentColor), Color.green(accentColor), Color.blue(accentColor))
        depthShadowPaint.color = Color.argb((alphaInt * 0.65f).toInt(), 0, 0, 0)
        powerRingPaint.color = Color.rgb(239, 68, 68) // Red accent for power ring
    }

    private fun drawVolumeUp(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val len = min(rect.width(), rect.height()) * 0.22f
        val stroke = 2.8f * density

        iconPaint.strokeWidth = stroke
        // Horizontal line
        canvas.drawLine(cx - len, cy, cx + len, cy, iconPaint)
        // Vertical line
        canvas.drawLine(cx, cy - len, cx, cy + len, iconPaint)
    }

    private fun drawVolumeDown(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val len = min(rect.width(), rect.height()) * 0.22f
        val stroke = 2.8f * density

        iconPaint.strokeWidth = stroke
        // Horizontal line
        canvas.drawLine(cx - len, cy, cx + len, cy, iconPaint)
    }

    private fun drawPowerButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val radius = min(rect.width(), rect.height()) * 0.25f
        val stroke = 2.5f * density

        // Draw animated holding ring if user is long-pressing
        if (isPowerHolding && powerHoldProgress > 0f) {
            powerRingPaint.strokeWidth = 3.5f * density
            val ringPad = radius + (4f * density)
            val ringRect = RectF(cx - ringPad, cy - ringPad, cx + ringPad, cy + ringPad)
            canvas.drawArc(ringRect, -90f, powerHoldProgress * 360f, false, powerRingPaint)
        } else if (isDoubleTapPending) {
            // Draw double-tap confirmation hint ring
            powerRingPaint.strokeWidth = 2.5f * density
            val ringPad = radius + (3.5f * density)
            val ringRect = RectF(cx - ringPad, cy - ringPad, cx + ringPad, cy + ringPad)
            canvas.drawArc(ringRect, 0f, 360f, false, powerRingPaint)
        }

        // Draw Power Symbol (IEC 5009 Standby/Power circle with top notch)
        iconPaint.strokeWidth = stroke
        val arcRect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(arcRect, 135f, 270f, false, iconPaint)
        canvas.drawLine(cx, cy - radius * 1.15f, cx, cy - radius * 0.1f, iconPaint)
    }

    private fun drawLockButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(rect.width(), rect.height()) * 0.22f
        val stroke = 2.2f * density
        iconPaint.strokeWidth = stroke

        // Lock body (rectangle)
        val bodyRect = RectF(cx - size * 0.7f, cy - size * 0.2f, cx + size * 0.7f, cy + size * 0.9f)
        canvas.drawRoundRect(bodyRect, 3f * density, 3f * density, iconPaint)

        // Lock shackle (arc at top)
        val shackleRect = RectF(cx - size * 0.45f, cy - size * 0.95f, cx + size * 0.45f, cy - size * 0.1f)
        canvas.drawArc(shackleRect, 180f, 180f, false, iconPaint)

        // Keyhole dot
        fillIconPaint.color = iconPaint.color
        canvas.drawCircle(cx, cy + size * 0.25f, 2f * density, fillIconPaint)
    }

    private fun drawScreenshotButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(rect.width(), rect.height()) * 0.22f
        val stroke = 2.2f * density
        iconPaint.strokeWidth = stroke

        // Screenshot frame corners
        val len = size * 0.4f
        // Top-Left corner
        canvas.drawLine(cx - size, cy - size, cx - size + len, cy - size, iconPaint)
        canvas.drawLine(cx - size, cy - size, cx - size, cy - size + len, iconPaint)
        // Top-Right corner
        canvas.drawLine(cx + size, cy - size, cx + size - len, cy - size, iconPaint)
        canvas.drawLine(cx + size, cy - size, cx + size, cy - size + len, iconPaint)
        // Bottom-Left corner
        canvas.drawLine(cx - size, cy + size, cx - size + len, cy + size, iconPaint)
        canvas.drawLine(cx - size, cy + size, cx - size, cy + size - len, iconPaint)
        // Bottom-Right corner
        canvas.drawLine(cx + size, cy + size, cx + size - len, cy + size, iconPaint)
        canvas.drawLine(cx + size, cy + size, cx + size, cy + size - len, iconPaint)

        // Center dot/circle
        fillIconPaint.color = iconPaint.color
        canvas.drawCircle(cx, cy, 2.5f * density, fillIconPaint)
    }

    private fun drawBackButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(rect.width(), rect.height()) * 0.2f
        val stroke = 2.4f * density
        iconPaint.strokeWidth = stroke

        // Left-pointing chevron
        val path = Path().apply {
            moveTo(cx + size * 0.4f, cy - size * 0.7f)
            lineTo(cx - size * 0.4f, cy)
            lineTo(cx + size * 0.4f, cy + size * 0.7f)
        }
        canvas.drawPath(path, iconPaint)
    }

    private fun drawHomeButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val radius = min(rect.width(), rect.height()) * 0.2f
        val stroke = 2.4f * density
        iconPaint.strokeWidth = stroke

        // Circle Home icon
        canvas.drawCircle(cx, cy, radius, iconPaint)
    }

    private fun drawRecentsButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(rect.width(), rect.height()) * 0.19f
        val stroke = 2.4f * density
        iconPaint.strokeWidth = stroke

        // Rounded square Recents icon
        val squareRect = RectF(cx - size, cy - size, cx + size, cy + size)
        canvas.drawRoundRect(squareRect, 3f * density, 3f * density, iconPaint)
    }

    private fun drawAppLauncherButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(rect.width(), rect.height()) * 0.21f
        val tileSize = size * 0.76f
        val gap = size * 0.28f
        val r = 2.4f * density

        // Draw 4 rounded app tiles in 2x2 grid representing app launcher
        fillIconPaint.color = iconPaint.color
        // Top-left
        canvas.drawRoundRect(RectF(cx - tileSize - gap / 2f, cy - tileSize - gap / 2f, cx - gap / 2f, cy - gap / 2f), r, r, fillIconPaint)
        // Top-right
        canvas.drawRoundRect(RectF(cx + gap / 2f, cy - tileSize - gap / 2f, cx + tileSize + gap / 2f, cy - gap / 2f), r, r, fillIconPaint)
        // Bottom-left
        canvas.drawRoundRect(RectF(cx - tileSize - gap / 2f, cy + gap / 2f, cx - gap / 2f, cy + tileSize + gap / 2f), r, r, fillIconPaint)
        // Bottom-right
        canvas.drawRoundRect(RectF(cx + gap / 2f, cy + gap / 2f, cx + tileSize + gap / 2f, cy + tileSize + gap / 2f), r, r, fillIconPaint)
    }

    private fun drawMuteButton(canvas: Canvas, rect: RectF, density: Float) {
        val cx = rect.centerX()
        val cy = rect.centerY()
        val size = min(rect.width(), rect.height()) * 0.22f
        val stroke = 2.2f * density

        iconPaint.strokeWidth = stroke
        // Draw simple speaker cone + mute slash
        val path = Path().apply {
            moveTo(cx - size * 0.6f, cy - size * 0.4f)
            lineTo(cx - size * 0.2f, cy - size * 0.4f)
            lineTo(cx + size * 0.4f, cy - size * 0.8f)
            lineTo(cx + size * 0.4f, cy + size * 0.8f)
            lineTo(cx - size * 0.2f, cy + size * 0.4f)
            lineTo(cx - size * 0.6f, cy + size * 0.4f)
            close()
        }
        canvas.drawPath(path, iconPaint)
        // Slash
        canvas.drawLine(cx - size * 0.8f, cy - size * 0.8f, cx + size * 0.8f, cy + size * 0.8f, iconPaint)
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                resetAutoHideTimer()

                if (isCollapsed) {
                    isHoldingCollapsedHandle = false
                    if (settings.longPressCollapsedOpensApp) {
                        handler.postDelayed(longPressCollapsedRunnable, 500L)
                    }
                    val pos = getLayoutPosition?.invoke() ?: Pair(0, 0)
                    initialX = pos.first
                    initialY = pos.second
                    initialTouchX = event.rawX
                    initialTouchY = event.rawY
                    isDragging = false
                    return true
                }

                val pos = getLayoutPosition?.invoke() ?: Pair(0, 0)
                initialX = pos.first
                initialY = pos.second
                initialTouchX = event.rawX
                initialTouchY = event.rawY
                isDragging = false

                val hitBtn = getButtonAt(event.x, event.y)
                pressedButton = hitBtn

                if (hitBtn == ButtonType.POWER) {
                    if (settings.powerTriggerRequirement == PowerTriggerRequirement.LONG_PRESS_ONLY ||
                        settings.powerTriggerRequirement == PowerTriggerRequirement.SINGLE_TAP
                    ) {
                        isPowerHolding = true
                        powerHoldProgress = 0f
                        powerHoldStartTime = System.currentTimeMillis()
                        handler.post(powerProgressRunnable)
                    }
                } else if (hitBtn == ButtonType.VOL_UP || hitBtn == ButtonType.VOL_DOWN) {
                    volumeRepeatButton = hitBtn
                    isVolumeRepeating = false
                    handler.postDelayed(volumeRepeatRunnable, 380)
                }

                invalidate()
                return true
            }

            MotionEvent.ACTION_MOVE -> {
                resetAutoHideTimer()

                val dx = event.rawX - initialTouchX
                val dy = event.rawY - initialTouchY

                if (!isDragging && (abs(dx) > touchSlop || abs(dy) > touchSlop)) {
                    isDragging = true
                    handler.removeCallbacks(longPressCollapsedRunnable)
                    // Cancel power hold if dragged
                    if (isPowerHolding) {
                        isPowerHolding = false
                        powerHoldProgress = 0f
                        handler.removeCallbacks(powerProgressRunnable)
                    }
                    // Cancel volume repeat if dragged
                    if (volumeRepeatButton != null) {
                        volumeRepeatButton = null
                        isVolumeRepeating = false
                        handler.removeCallbacks(volumeRepeatRunnable)
                    }
                    pressedButton = null
                    invalidate()
                }

                if (isDragging) {
                    val newX = initialX + dx.toInt()
                    val newY = initialY + dy.toInt()
                    onPositionChanged?.invoke(newX, newY)
                }
                return true
            }

            MotionEvent.ACTION_UP -> {
                resetAutoHideTimer()
                handler.removeCallbacks(longPressCollapsedRunnable)

                if (isHoldingCollapsedHandle) {
                    isHoldingCollapsedHandle = false
                    isDragging = false
                    return true
                }

                if (isCollapsed) {
                    if (isDragging) {
                        val dx = (event.rawX - initialTouchX).toInt()
                        val dy = (event.rawY - initialTouchY).toInt()
                        onDragEnded?.invoke(initialX + dx, initialY + dy)
                        isDragging = false
                        return true
                    }

                    // Check multi-tap shortcut to open app on collapsed handle
                    val now = System.currentTimeMillis()
                    val timeSinceLast = now - lastTapTime
                    if (timeSinceLast <= multiTapWindowMs) {
                        tapCount++
                    } else {
                        tapCount = 1
                    }
                    lastTapTime = now
                    handler.removeCallbacks(multiTapResetRunnable)
                    handler.postDelayed(multiTapResetRunnable, multiTapWindowMs)

                    if (settings.openAppGestureEnabled && tapCount >= settings.openAppTapCount) {
                        tapCount = 0
                        handler.removeCallbacks(multiTapResetRunnable)
                        haptic.performLongPressFeedback(settings.vibrationEnabled)
                        openApp()
                        return true
                    }

                    if (settings.doubleTapCollapsedOpensApp) {
                        if (now - lastCollapsedTapTime <= 450L) {
                            lastCollapsedTapTime = 0L
                            haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                            openApp()
                            return true
                        } else {
                            lastCollapsedTapTime = now
                        }
                    }

                    expandFromIndicator()
                    isDragging = false
                    return true
                }

                val wasHoldingPower = isPowerHolding
                if (isPowerHolding) {
                    isPowerHolding = false
                    powerHoldProgress = 0f
                    handler.removeCallbacks(powerProgressRunnable)
                }

                val wasRepeating = isVolumeRepeating
                if (volumeRepeatButton != null) {
                    volumeRepeatButton = null
                    isVolumeRepeating = false
                    handler.removeCallbacks(volumeRepeatRunnable)
                }

                if (isDragging) {
                    val dx = (event.rawX - initialTouchX).toInt()
                    val dy = (event.rawY - initialTouchY).toInt()
                    onDragEnded?.invoke(initialX + dx, initialY + dy)
                } else {
                    // Check multi-tap shortcut to open app (e.g. 4 taps / four tab)
                    val now = System.currentTimeMillis()
                    val timeSinceLast = now - lastTapTime
                    if (timeSinceLast <= multiTapWindowMs) {
                        tapCount++
                    } else {
                        tapCount = 1
                    }
                    lastTapTime = now
                    handler.removeCallbacks(multiTapResetRunnable)
                    handler.postDelayed(multiTapResetRunnable, multiTapWindowMs)

                    if (settings.openAppGestureEnabled && tapCount >= settings.openAppTapCount) {
                        tapCount = 0
                        handler.removeCallbacks(multiTapResetRunnable)
                        haptic.performLongPressFeedback(settings.vibrationEnabled)
                        openApp()
                    } else {
                        // Normal tap on button
                        val hitBtn = getButtonAt(event.x, event.y)
                        if (hitBtn != null && hitBtn == pressedButton) {
                            if (!wasRepeating) {
                                if (hitBtn == ButtonType.POWER) {
                                    handlePowerButtonTrigger(wasHoldingPower)
                                } else {
                                    handleButtonClick(hitBtn)
                                }
                            }
                        }
                    }
                }

                pressedButton = null
                isDragging = false
                invalidate()
                return true
            }

            MotionEvent.ACTION_CANCEL -> {
                resetAutoHideTimer()
                handler.removeCallbacks(longPressCollapsedRunnable)
                isHoldingCollapsedHandle = false

                if (isPowerHolding) {
                    isPowerHolding = false
                    powerHoldProgress = 0f
                    handler.removeCallbacks(powerProgressRunnable)
                }
                if (volumeRepeatButton != null) {
                    volumeRepeatButton = null
                    isVolumeRepeating = false
                    handler.removeCallbacks(volumeRepeatRunnable)
                }
                pressedButton = null
                isDragging = false
                invalidate()
                return true
            }
        }
        return super.onTouchEvent(event)
    }

    private fun getButtonAt(x: Float, y: Float): ButtonType? {
        return buttonRects.entries.firstOrNull { it.value.contains(x, y) }?.key
    }

    private fun handleButtonClick(btn: ButtonType) {
        haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)

        when (btn) {
            ButtonType.VOL_UP -> {
                audioManager.increaseVolume(settings.streamType)
            }
            ButtonType.VOL_DOWN -> {
                audioManager.decreaseVolume(settings.streamType)
            }
            ButtonType.POWER -> {
                handlePowerButtonTrigger(false)
            }
            ButtonType.MUTE -> {
                audioManager.toggleMute(settings.streamType)
            }
            ButtonType.LOCK -> {
                performLockScreen()
            }
            ButtonType.SCREENSHOT -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "take screenshot",
                    { VirtualButtonsAccessibilityService.takeScreenshot() }
                )
            }
            ButtonType.APP_LAUNCHER -> {
                openApp()
            }
            ButtonType.BACK -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "navigate back",
                    { VirtualButtonsAccessibilityService.goBack() }
                )
            }
            ButtonType.HOME -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "go home",
                    { VirtualButtonsAccessibilityService.goHome() }
                )
            }
            ButtonType.RECENTS -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "show recent apps",
                    { VirtualButtonsAccessibilityService.showRecents() }
                )
            }
        }
    }

    private fun handlePowerButtonTrigger(wasHolding: Boolean) {
        when (settings.powerTriggerRequirement) {
            PowerTriggerRequirement.LONG_PRESS_ONLY -> {
                // If user tapped or released before full hold duration, do NOT trigger power/lock
                haptic.performClick(settings.vibrationEnabled, 15)
                Toast.makeText(
                    context,
                    "Hold power button (${settings.longPressDurationMs}ms) to activate",
                    Toast.LENGTH_SHORT
                ).show()
                invalidate()
            }
            PowerTriggerRequirement.DOUBLE_TAP -> {
                val now = System.currentTimeMillis()
                if (isDoubleTapPending && (now - lastPowerTapTime <= settings.doubleTapTimeoutMs)) {
                    // Confirmed second tap
                    isDoubleTapPending = false
                    handler.removeCallbacks(doubleTapResetRunnable)
                    lastPowerTapTime = 0L
                    haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                    handlePowerTap()
                    invalidate()
                } else {
                    // First tap - request confirmation
                    isDoubleTapPending = true
                    lastPowerTapTime = now
                    handler.removeCallbacks(doubleTapResetRunnable)
                    handler.postDelayed(doubleTapResetRunnable, settings.doubleTapTimeoutMs)
                    haptic.performClick(settings.vibrationEnabled, (settings.vibrationStrengthMs / 2).coerceAtLeast(10))
                    Toast.makeText(
                        context,
                        "Double-tap power button to confirm",
                        Toast.LENGTH_SHORT
                    ).show()
                    invalidate()
                }
            }
            PowerTriggerRequirement.SINGLE_TAP -> {
                haptic.performClick(settings.vibrationEnabled, settings.vibrationStrengthMs)
                handlePowerTap()
            }
        }
    }

    private fun handlePowerTap() {
        when (settings.powerTapAction) {
            PowerTapAction.LOCK_SCREEN -> {
                performLockScreen()
            }
            PowerTapAction.POWER_MENU -> {
                triggerPowerMenu()
            }
            PowerTapAction.SYSTEM_POWER_DIALOG -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "open System Power Menu",
                    { VirtualButtonsAccessibilityService.showPowerDialog() },
                    { triggerPowerMenu(); true }
                )
            }
            PowerTapAction.SCREENSHOT -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "take screenshot",
                    { VirtualButtonsAccessibilityService.takeScreenshot() }
                )
            }
            PowerTapAction.OPEN_APP -> {
                openApp()
            }
            PowerTapAction.QUICK_SETTINGS -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "open Quick Settings",
                    { VirtualButtonsAccessibilityService.showQuickSettings() }
                )
            }
        }
    }

    private fun handlePowerLongPress() {
        when (settings.powerLongPressAction) {
            PowerLongPressAction.POWER_MENU -> {
                triggerPowerMenu()
            }
            PowerLongPressAction.SYSTEM_POWER_DIALOG -> {
                VirtualButtonsAccessibilityService.performActionWithFallback(
                    context,
                    "open System Power Menu",
                    { VirtualButtonsAccessibilityService.showPowerDialog() },
                    { triggerPowerMenu(); true }
                )
            }
            PowerLongPressAction.OPEN_APP -> {
                openApp()
            }
            PowerLongPressAction.LOCK_SCREEN -> {
                performLockScreen()
            }
        }
    }

    fun openApp() {
        try {
            val intent = Intent(context, com.example.MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            context.startActivity(intent)
            Toast.makeText(context, "Opening Virtual Buttons...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "Could not open app: ${e.message}", Toast.LENGTH_SHORT).show()
        }
    }

    private fun performLockScreen() {
        val locked = VirtualButtonsAccessibilityService.lockScreen()
        if (!locked) {
            val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            val comp = ComponentName(context, VirtualButtonsDeviceAdminReceiver::class.java)
            if (dpm != null && dpm.isAdminActive(comp)) {
                dpm.lockNow()
            } else {
                Toast.makeText(
                    context,
                    "Accessibility Service is required to lock screen. Open Virtual Buttons to enable.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    private fun triggerPowerMenu() {
        val intent = Intent(context, PowerMenuActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_EXCLUDE_FROM_RECENTS
        }
        context.startActivity(intent)
    }

    private data class Tuple5<A, B, C, D, E>(val a: A, val b: B, val c: C, val d: D, val e: E)
}

