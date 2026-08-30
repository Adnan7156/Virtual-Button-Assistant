package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.*
import com.example.ui.components.LiveOverlayPreview

// Preset data model for quick appearance profiles
data class AppearancePreset(
    val id: String,
    val title: String,
    val description: String,
    val previewColor: Color,
    val apply: (AppSettings) -> AppSettings
)

val APPEARANCE_PRESETS = listOf(
    AppearancePreset(
        id = "stealth_ghost",
        title = "Stealth Ghost",
        description = "35% low opacity, frosted acrylic, ice white icons",
        previewColor = Color(0x60FFFFFF),
        apply = { s ->
            s.copy(
                transparencyPercent = 35,
                idleTransparencyPercent = 15,
                transparentBackgroundOnly = false,
                backgroundStyle = OverlayBackgroundStyle.FROSTED_GLASS,
                useCustomIconColor = true,
                customIconColorHex = "#FFFFFF",
                overlayShape = OverlayShape.PILL_CAPSULE,
                overlayScalePercent = 90,
                buttonSizeDp = 48
            )
        }
    ),
    AppearancePreset(
        id = "cyber_neon",
        title = "Cyber Neon",
        description = "Vivid neon border glow, cyber cyan icons, chamfer cut",
        previewColor = Color(0xFF00F0FF),
        apply = { s ->
            s.copy(
                transparencyPercent = 95,
                backgroundStyle = OverlayBackgroundStyle.NEON_BORDER,
                glowIntensityPercent = 85,
                useCustomIconColor = true,
                customIconColorHex = "#00F0FF",
                overlayShape = OverlayShape.CHAMFER_TACTICAL,
                buttonAnimationStyle = ButtonAnimationStyle.FLASH_HIGHLIGHT,
                overlayScalePercent = 105,
                themeMode = AppTheme.CYBER_CYAN
            )
        }
    ),
    AppearancePreset(
        id = "pure_minimalist",
        title = "Pure Minimalist",
        description = "Invisible background, crisp floating icons only",
        previewColor = Color(0xFF38BDF8),
        apply = { s ->
            s.copy(
                transparencyPercent = 100,
                transparentBackgroundOnly = true,
                useCustomIconColor = true,
                customIconColorHex = "#38BDF8",
                iconContrastShadow = true,
                overlayShape = OverlayShape.SEPARATE_CIRCLES,
                buttonAnimationStyle = ButtonAnimationStyle.SCALE_BOUNCE,
                overlayScalePercent = 85
            )
        }
    ),
    AppearancePreset(
        id = "amber_tactile",
        title = "Amber Tactile",
        description = "Rich amber tones, warm glow, soft rounded corners",
        previewColor = Color(0xFFF59E0B),
        apply = { s ->
            s.copy(
                transparencyPercent = 92,
                backgroundStyle = OverlayBackgroundStyle.FROSTED_GLASS,
                useCustomIconColor = true,
                customIconColorHex = "#F59E0B",
                overlayShape = OverlayShape.ROUNDED_RECT,
                buttonCornerRadiusDp = 16,
                buttonAnimationStyle = ButtonAnimationStyle.SUBTLE_DEPTH,
                themeMode = AppTheme.AMBER_GLOW,
                overlayScalePercent = 100
            )
        }
    ),
    AppearancePreset(
        id = "purple_nebula",
        title = "Purple Nebula",
        description = "Dual-tone cosmic gradient with neon violet icons",
        previewColor = Color(0xFFA855F7),
        apply = { s ->
            s.copy(
                transparencyPercent = 90,
                backgroundStyle = OverlayBackgroundStyle.GRADIENT_SURFACE,
                useCustomIconColor = true,
                customIconColorHex = "#E9D5FF",
                overlayShape = OverlayShape.SQUIRCLE,
                buttonAnimationStyle = ButtonAnimationStyle.RIPPLE_EXPAND,
                themeMode = AppTheme.PURPLE_NEBULA,
                overlayScalePercent = 110
            )
        }
    ),
    AppearancePreset(
        id = "high_contrast_light",
        title = "High Contrast Day",
        description = "Opaque crisp canvas with dark charcoal icons",
        previewColor = Color(0xFF1E293B),
        apply = { s ->
            s.copy(
                transparencyPercent = 100,
                transparentBackgroundOnly = false,
                backgroundStyle = OverlayBackgroundStyle.SOLID_CONTRAST,
                useCustomIconColor = true,
                customIconColorHex = "#1E293B",
                themeMode = AppTheme.LIGHT_CRISP,
                overlayScalePercent = 115,
                overlayShape = OverlayShape.PILL_CAPSULE
            )
        }
    )
)

val PRESET_ICON_COLORS = listOf(
    Triple("Ice White", "#FFFFFF", Color(0xFFFFFFFF)),
    Triple("Cyber Cyan", "#00F0FF", Color(0xFF00F0FF)),
    Triple("Electric Lime", "#10B981", Color(0xFF10B981)),
    Triple("Amber Gold", "#F59E0B", Color(0xFFF59E0B)),
    Triple("Flame Red", "#EF4444", Color(0xFFEF4444)),
    Triple("Neon Purple", "#A855F7", Color(0xFFA855F7)),
    Triple("Sunset Orange", "#FB923C", Color(0xFFFB923C)),
    Triple("Sky Blue", "#38BDF8", Color(0xFF38BDF8)),
    Triple("Soft Rose", "#F43F5E", Color(0xFFF43F5E)),
    Triple("Electric Yellow", "#FACC15", Color(0xFFFACC15)),
    Triple("Titanium Silver", "#CBD5E1", Color(0xFFCBD5E1)),
    Triple("Deep Charcoal", "#1E293B", Color(0xFF1E293B))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceConfigScreen(
    settings: AppSettings,
    onUpdateSettings: ((AppSettings) -> AppSettings) -> Unit,
    onNavigateBack: () -> Unit,
    onOpenPowerMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hexInputText by remember(settings.customIconColorHex) {
        mutableStateOf(settings.customIconColorHex)
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Overlay Styling & Scale",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                        Text(
                            text = "Transparency, Icon Colors & Dimensions",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateBack,
                        modifier = Modifier.testTag("btn_back_from_appearance")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back to Controls"
                        )
                    }
                },
                actions = {
                    TextButton(
                        onClick = {
                            onUpdateSettings { current ->
                                current.copy(
                                    transparencyPercent = 92,
                                    idleTransparencyPercent = 25,
                                    transparentBackgroundOnly = false,
                                    useCustomIconColor = false,
                                    customIconColorHex = "#FFFFFF",
                                    iconContrastShadow = true,
                                    overlayScalePercent = 100,
                                    buttonSizeDp = 50,
                                    overlayShape = OverlayShape.PILL_CAPSULE,
                                    backgroundStyle = OverlayBackgroundStyle.FROSTED_GLASS,
                                    buttonCornerRadiusDp = 18,
                                    glowIntensityPercent = 50,
                                    buttonAnimationStyle = ButtonAnimationStyle.SCALE_BOUNCE
                                )
                            }
                            Toast.makeText(context, "Appearance reset to defaults", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("btn_reset_appearance")
                    ) {
                        Icon(Icons.Default.RestartAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset", fontSize = 13.sp)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 48.dp)
        ) {
            // 1. Sticky Interactive Live Preview Card
            item {
                Text(
                    text = "Live Interactive Preview",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                )
                LiveOverlayPreview(
                    settings = settings,
                    onPowerTriggered = onOpenPowerMenu
                )
            }

            // 2. Quick Style Presets
            item {
                StylingSectionHeader(
                    title = "Quick Style Presets",
                    subtitle = "One-tap pre-calibrated themes & styles",
                    icon = Icons.Default.AutoAwesome
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp)
                ) {
                    items(APPEARANCE_PRESETS) { preset ->
                        PresetCard(
                            preset = preset,
                            onSelect = {
                                onUpdateSettings { preset.apply(it) }
                                Toast.makeText(context, "Applied ${preset.title}", Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                }
            }

            // 3. Overlay Scale & Dimension Customizer
            item {
                StylingSectionHeader(
                    title = "Overlay Scale & Button Dimensions",
                    subtitle = "Adjust size proportion and edge footprint",
                    icon = Icons.Default.AspectRatio
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Overall Scale Factor Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Overall Overlay Scale",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Proportionally resizes buttons, icons & touch boundaries",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${settings.overlayScalePercent}% (${String.format("%.2fx", settings.overlayScalePercent / 100f)})",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = settings.overlayScalePercent.toFloat(),
                            onValueChange = { scale ->
                                onUpdateSettings { s -> s.copy(overlayScalePercent = scale.toInt()) }
                            },
                            valueRange = 60f..150f,
                            steps = 17,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_overlay_scale")
                        )

                        // Quick Scale Preset Chips
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Micro 65%" to 65,
                                "Compact 80%" to 80,
                                "Standard 100%" to 100,
                                "Large 120%" to 120,
                                "Max 140%" to 140
                            ).forEach { (label, value) ->
                                val isSelected = settings.overlayScalePercent == value
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateSettings { s -> s.copy(overlayScalePercent = value) }
                                    },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Base Button Size (dp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Base Button Size",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Native tile dimension before scaling",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${settings.buttonSizeDp} dp",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Slider(
                            value = settings.buttonSizeDp.toFloat(),
                            onValueChange = { size ->
                                onUpdateSettings { s -> s.copy(buttonSizeDp = size.toInt()) }
                            },
                            valueRange = 36f..72f,
                            steps = 17,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_base_button_size")
                        )

                        val effectiveComputedDp = (settings.buttonSizeDp * (settings.overlayScalePercent / 100f)).toInt()
                        Text(
                            text = "⚡ Effective rendered footprint: ${effectiveComputedDp} × ${effectiveComputedDp} dp per button tile",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }

            // 4. Transparency & Opacity Configuration
            item {
                StylingSectionHeader(
                    title = "Button Transparency & Opacity",
                    subtitle = "Control active opacity, background glass, and idle fading",
                    icon = Icons.Default.Opacity
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Active Transparency Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Active Button Opacity",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                val qualifier = when {
                                    settings.transparencyPercent <= 30 -> "Ghost / Ultra Faint"
                                    settings.transparencyPercent <= 60 -> "Subtle Translucent"
                                    settings.transparencyPercent <= 85 -> "Balanced Acrylic"
                                    else -> "Solid / High Contrast"
                                }
                                Text(
                                    text = "$qualifier ($settings.transparencyPercent%)",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${settings.transparencyPercent}%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = settings.transparencyPercent.toFloat(),
                            onValueChange = { alpha ->
                                onUpdateSettings { s -> s.copy(transparencyPercent = alpha.toInt()) }
                            },
                            valueRange = 10f..100f,
                            steps = 17,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_active_transparency")
                        )

                        // Quick Opacity Presets
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                "Faint 25%" to 25,
                                "Medium 50%" to 50,
                                "Glass 75%" to 75,
                                "Opaque 100%" to 100
                            ).forEach { (label, value) ->
                                val isSelected = settings.transparencyPercent == value
                                FilterChip(
                                    selected = isSelected,
                                    onClick = {
                                        onUpdateSettings { s -> s.copy(transparencyPercent = value) }
                                    },
                                    label = { Text(label, fontSize = 11.sp) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Idle / Faded Opacity Slider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "Idle Faded Opacity",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Subtle dimming when auto-hide timeout triggers",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = "${settings.idleTransparencyPercent}%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))
                        Slider(
                            value = settings.idleTransparencyPercent.toFloat(),
                            onValueChange = { alpha ->
                                onUpdateSettings { s -> s.copy(idleTransparencyPercent = alpha.toInt()) }
                            },
                            valueRange = 5f..60f,
                            steps = 10,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("slider_idle_transparency")
                        )

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Transparent Background Only Mode Switch
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { s ->
                                        s.copy(transparentBackgroundOnly = !s.transparentBackgroundOnly)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Invisible Background (Floating Icons Only)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Hides container backdrop box entirely while keeping icons razor sharp",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.transparentBackgroundOnly,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { s -> s.copy(transparentBackgroundOnly = checked) }
                                },
                                modifier = Modifier.testTag("switch_transparent_bg_only")
                            )
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Background Texture Styles
                        Text(
                            text = "Background Surface Texture",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.sp
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OverlayBackgroundStyle.values().forEach { bgStyle ->
                                val isSelected = (settings.backgroundStyle == bgStyle)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onUpdateSettings { s -> s.copy(backgroundStyle = bgStyle) }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { onUpdateSettings { s -> s.copy(backgroundStyle = bgStyle) } }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = bgStyle.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = bgStyle.subtitle,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Glow Intensity Slider (Visible when Neon Border is selected)
                        if (settings.backgroundStyle == OverlayBackgroundStyle.NEON_BORDER) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Neon Glow Rim Width & Intensity",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${settings.glowIntensityPercent}%",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.glowIntensityPercent.toFloat(),
                                onValueChange = { glow ->
                                    onUpdateSettings { s -> s.copy(glowIntensityPercent = glow.toInt()) }
                                },
                                valueRange = 10f..100f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("slider_glow_intensity")
                            )
                        }
                    }
                }
            }

            // 5. Icon Color Customization
            item {
                StylingSectionHeader(
                    title = "Icon Colors & Tinting",
                    subtitle = "Customize icon color palettes or enter exact Hex codes",
                    icon = Icons.Default.Palette
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        // Color Mode Toggle (Theme Match vs Custom Tint)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { s ->
                                        s.copy(useCustomIconColor = !s.useCustomIconColor)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Use Custom Icon Tint",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = if (settings.useCustomIconColor) "Custom palette override enabled" else "Inheriting from current system/app theme",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.useCustomIconColor,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { s -> s.copy(useCustomIconColor = checked) }
                                },
                                modifier = Modifier.testTag("switch_use_custom_icon_color")
                            )
                        }

                        AnimatedVisibility(
                            visible = settings.useCustomIconColor,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(modifier = Modifier.padding(top = 14.dp)) {
                                Text(
                                    text = "Select Icon Color Swatch",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                // Grid of Color Swatches
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    PRESET_ICON_COLORS.chunked(4).forEach { rowColors ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowColors.forEach { (name, hex, color) ->
                                                val isSelected = settings.customIconColorHex.equals(hex, ignoreCase = true)
                                                Surface(
                                                    modifier = Modifier
                                                        .weight(1f)
                                                        .height(56.dp)
                                                        .clickable {
                                                            hexInputText = hex
                                                            onUpdateSettings { s ->
                                                                s.copy(
                                                                    useCustomIconColor = true,
                                                                    customIconColorHex = hex
                                                                )
                                                            }
                                                        },
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        width = if (isSelected) 2.5.dp else 1.dp,
                                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                                    )
                                                ) {
                                                    Column(
                                                        modifier = Modifier.fillMaxSize(),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                        verticalArrangement = Arrangement.Center
                                                    ) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(20.dp)
                                                                .background(color, CircleShape)
                                                                .border(1.dp, Color(0x40000000), CircleShape)
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = name,
                                                            fontSize = 10.sp,
                                                            maxLines = 1,
                                                            textAlign = TextAlign.Center,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(16.dp))

                                // Custom Hex Code Input Field
                                OutlinedTextField(
                                    value = hexInputText,
                                    onValueChange = { input ->
                                        val formatted = if (input.startsWith("#")) input else "#$input"
                                        hexInputText = formatted.take(7)
                                        if (isValidHexColor(formatted)) {
                                            onUpdateSettings { s ->
                                                s.copy(
                                                    useCustomIconColor = true,
                                                    customIconColorHex = formatted
                                                )
                                            }
                                        }
                                    },
                                    label = { Text("Custom Color Hex (#RRGGBB)") },
                                    leadingIcon = {
                                        val parsedColor = try {
                                            Color(android.graphics.Color.parseColor(hexInputText))
                                        } catch (_: Exception) {
                                            MaterialTheme.colorScheme.primary
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(22.dp)
                                                .background(parsedColor, CircleShape)
                                                .border(1.5.dp, MaterialTheme.colorScheme.outline, CircleShape)
                                        )
                                    },
                                    trailingIcon = {
                                        if (isValidHexColor(hexInputText)) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = "Valid Color",
                                                tint = Color(0xFF10B981)
                                            )
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("input_custom_hex_color")
                                )
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 14.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        // Icon Drop Shadow / Contrast Enhancer
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { s ->
                                        s.copy(iconContrastShadow = !s.iconContrastShadow)
                                    }
                                }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Icon Drop Shadow (Contrast Booster)",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Renders crisp dark shadow underneath icons for high readability over light apps",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.iconContrastShadow,
                                onCheckedChange = { checked ->
                                    onUpdateSettings { s -> s.copy(iconContrastShadow = checked) }
                                },
                                modifier = Modifier.testTag("switch_icon_contrast_shadow")
                            )
                        }
                    }
                }
            }

            // 6. Geometry & Shape Contours
            item {
                StylingSectionHeader(
                    title = "Geometry & Shape Contours",
                    subtitle = "Button silhouette and corner radius curvature",
                    icon = Icons.Default.CropPortrait
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OverlayShape.values().forEach { shape ->
                                val isSelected = (settings.overlayShape == shape)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onUpdateSettings { s -> s.copy(overlayShape = shape) }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { onUpdateSettings { s -> s.copy(overlayShape = shape) } }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = shape.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = shape.subtitle,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Corner Radius Slider (for Rounded Rect)
                        if (settings.overlayShape == OverlayShape.ROUNDED_RECT) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Corner Curvature Radius",
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${settings.buttonCornerRadiusDp} dp",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.buttonCornerRadiusDp.toFloat(),
                                onValueChange = { r ->
                                    onUpdateSettings { s -> s.copy(buttonCornerRadiusDp = r.toInt()) }
                                },
                                valueRange = 4f..30f,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("slider_corner_radius")
                            )
                        }
                    }
                }
            }

            // 7. Touch Animation & Tactile Dynamics
            item {
                StylingSectionHeader(
                    title = "Press Feedback & Motion",
                    subtitle = "Visual touch kinetics and interactive animations",
                    icon = Icons.Default.TouchApp
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            ButtonAnimationStyle.values().forEach { anim ->
                                val isSelected = (settings.buttonAnimationStyle == anim)
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            onUpdateSettings { s -> s.copy(buttonAnimationStyle = anim) }
                                        },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = androidx.compose.foundation.BorderStroke(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
                                    )
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { onUpdateSettings { s -> s.copy(buttonAnimationStyle = anim) } }
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column {
                                            Text(
                                                text = anim.displayName,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                            Text(
                                                text = anim.subtitle,
                                                fontSize = 12.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 8. Docking & Orientation Controls
            item {
                StylingSectionHeader(
                    title = "Docking & Orientation",
                    subtitle = "Edge snapping and vertical vs horizontal layout",
                    icon = Icons.Default.ScreenRotation
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Overlay Orientation",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OverlayOrientation.values().forEach { orient ->
                                    val isSelected = settings.orientation == orient
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { onUpdateSettings { s -> s.copy(orientation = orient) } },
                                        label = { Text(orient.displayName, fontSize = 12.sp) }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(
                            modifier = Modifier.padding(vertical = 12.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onUpdateSettings { s -> s.copy(snapToEdges = !s.snapToEdges) }
                                },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Snap to Screen Edges",
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "Smoothly docks the floating widget to the left or right screen border",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.snapToEdges,
                                onCheckedChange = { onUpdateSettings { s -> s.copy(snapToEdges = it) } }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetCard(
    preset: AppearancePreset,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .width(180.dp)
            .clickable { onSelect() },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(preset.previewColor, CircleShape)
                        .border(1.dp, Color(0x33000000), CircleShape)
                )
                Icon(
                    imageVector = Icons.Default.NorthEast,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = preset.title,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = preset.description,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun StylingSectionHeader(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Row(
        modifier = Modifier.padding(top = 6.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.15f), RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun isValidHexColor(hex: String): Boolean {
    return try {
        if (!hex.startsWith("#") || (hex.length != 7 && hex.length != 9)) return false
        android.graphics.Color.parseColor(hex)
        true
    } catch (_: Exception) {
        false
    }
}
