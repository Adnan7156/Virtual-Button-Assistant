package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeUp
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.delay
import com.example.data.AppTheme
import com.example.data.AudioStreamType
import com.example.data.ButtonAnimationStyle
import com.example.data.OverlayBackgroundStyle
import com.example.data.OverlayOrientation
import com.example.data.OverlayShape
import com.example.data.PowerTriggerRequirement
import com.example.ui.PowerMenuActivity
import com.example.ui.components.HardwareInfoDialog
import com.example.ui.components.LiveOverlayPreview
import com.example.ui.components.PermissionStatusCard
import com.example.ui.components.WidgetsAndControlPanelSection
import com.example.ui.screens.AppearanceConfigScreen
import com.example.ui.theme.MyApplicationTheme
import com.example.util.PermissionHelper

class MainActivity : ComponentActivity() {

    private lateinit var mainViewModel: MainViewModel

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        mainViewModel = androidx.lifecycle.ViewModelProvider(this)[MainViewModel::class.java]

        setContent {
            MyApplicationTheme {
                val viewModel = mainViewModel
                val settings by viewModel.settings.collectAsState()
                val hasOverlay by viewModel.hasOverlayPermission.collectAsState()
                val isAccessibilityActive by viewModel.isAccessibilityActive.collectAsState()
                val isDeviceAdminActive by viewModel.isDeviceAdminActive.collectAsState()
                val volumeLevel by viewModel.volumeLevel.collectAsState()

                var showInfoDialog by remember { mutableStateOf(false) }
                var showAppearanceScreen by remember { mutableStateOf(false) }

                // Auto-refresh permissions on every lifecycle resume (returning from Settings)
                val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                DisposableEffect(lifecycleOwner) {
                    val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                        if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                            viewModel.refreshPermissionsWithRetry {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Display permission granted! Virtual buttons are ready.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose {
                        lifecycleOwner.lifecycle.removeObserver(observer)
                    }
                }

                // Dedicated overlay permission launcher with immediate retry-polling on return
                val overlayPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.refreshPermissionsWithRetry {
                        Toast.makeText(
                            this@MainActivity,
                            "Display permission granted! Virtual buttons are ready.",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                val accessibilityPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.refreshPermissionsWithRetry()
                }

                val deviceAdminPermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.StartActivityForResult()
                ) {
                    viewModel.refreshPermissionsWithRetry()
                }

                fun launchOverlaySettings() {
                    try {
                        val intent = PermissionHelper.getOverlaySettingsIntent(this@MainActivity)
                        overlayPermissionLauncher.launch(intent)
                    } catch (_: Exception) {
                        try {
                            overlayPermissionLauncher.launch(Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION))
                        } catch (_: Exception) {
                            overlayPermissionLauncher.launch(Intent(android.provider.Settings.ACTION_SETTINGS))
                        }
                    }
                }

                // Notification permission launcher for Android 13+
                val notificationLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission()
                ) { isGranted ->
                    if (!isGranted) {
                        Toast.makeText(
                            this,
                            "Notification permission is needed to keep the floating buttons service active",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }

                LaunchedEffect(Unit) {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        if (ContextCompat.checkSelfPermission(
                                this@MainActivity,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                if (showAppearanceScreen) {
                    AppearanceConfigScreen(
                        settings = settings,
                        onUpdateSettings = { viewModel.updateSettings(it) },
                        onNavigateBack = { showAppearanceScreen = false },
                        onOpenPowerMenu = {
                            startActivity(Intent(this@MainActivity, PowerMenuActivity::class.java))
                        }
                    )
                } else {
                    Scaffold(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                    topBar = {
                        TopAppBar(
                            title = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .background(Color(0xFF38BDF8), RoundedCornerShape(8.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Tune,
                                            contentDescription = null,
                                            tint = Color(0xFF0F172A),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Virtual Buttons",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp
                                        )
                                        Text(
                                            text = "Volume & Power Overlay Utility",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            },
                            actions = {
                                IconButton(
                                    onClick = { showInfoDialog = true },
                                    modifier = Modifier.testTag("btn_info_dialog")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Info,
                                        contentDescription = "Architecture & Permissions Guide",
                                        tint = MaterialTheme.colorScheme.primary
                                    )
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
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(top = 12.dp, bottom = 32.dp)
                    ) {
                        // 1. Master Service Switch Card
                        item {
                            MasterSwitchCard(
                                isEnabled = settings.isEnabled,
                                isHidden = settings.isTemporarilyHidden,
                                hasOverlayPermission = hasOverlay,
                                onToggleEnabled = { enabled ->
                                    if (enabled && !hasOverlay) {
                                        viewModel.setPendingEnableOnOverlayGranted(true)
                                        Toast.makeText(
                                            this@MainActivity,
                                            "Please allow 'Display over other apps', then return here",
                                            Toast.LENGTH_LONG
                                        ).show()
                                        launchOverlaySettings()
                                    } else {
                                        viewModel.toggleMasterSwitch(enabled)
                                    }
                                },
                                onToggleHide = {
                                    viewModel.toggleTemporaryHide()
                                }
                            )
                        }

                        // 2. Interactive Live Preview
                        item {
                            LiveOverlayPreview(
                                settings = settings,
                                onPowerTriggered = {
                                    startActivity(Intent(this@MainActivity, PowerMenuActivity::class.java))
                                }
                            )
                        }

                        // 2.5. Dedicated Appearance Configuration Screen Banner
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showAppearanceScreen = true }
                                    .testTag("card_open_appearance_screen"),
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Palette,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Styling, Scale & Icon Colors",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 15.sp,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer
                                            )
                                        }
                                        Text(
                                            text = "Opacity (${settings.transparencyPercent}%), Scale (${settings.overlayScalePercent}%), ${if (settings.useCustomIconColor) "Custom Tint" else "Theme Icons"}",
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { showAppearanceScreen = true },
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                    ) {
                                        Text("Customize", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }

                        // 3. Permission Checklist
                        item {
                            PermissionsSection(
                                hasOverlay = hasOverlay,
                                isAccessibilityActive = isAccessibilityActive,
                                isDeviceAdminActive = isDeviceAdminActive,
                                onOpenOverlaySettings = {
                                    viewModel.setPendingEnableOnOverlayGranted(true)
                                    Toast.makeText(
                                        this@MainActivity,
                                        "Please allow 'Display over other apps', then return here",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    launchOverlaySettings()
                                },
                                onOpenAccessibilitySettings = {
                                    try {
                                        accessibilityPermissionLauncher.launch(PermissionHelper.getAccessibilitySettingsIntent())
                                    } catch (_: Exception) {
                                        startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                    }
                                },
                                onOpenDeviceAdminSettings = {
                                    try {
                                        deviceAdminPermissionLauncher.launch(PermissionHelper.getDeviceAdminIntent(this@MainActivity))
                                    } catch (_: Exception) {
                                        startActivity(PermissionHelper.getDeviceAdminIntent(this@MainActivity))
                                    }
                                }
                            )
                        }

                        // 4. Hardware Button Selection
                        item {
                            SectionHeader(title = "Button Layout & Controls", icon = Icons.Default.Widgets)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    SettingToggleRow(
                                        title = "Volume Up (+)",
                                        subtitle = "Increases device audio stream",
                                        checked = settings.showVolumeUp,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showVolumeUp = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Volume Down (−)",
                                        subtitle = "Decreases device audio stream",
                                        checked = settings.showVolumeDown,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showVolumeDown = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Power Button (⏻)",
                                        subtitle = "Customizable tap & long-press power actions",
                                        checked = settings.showPowerButton,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showPowerButton = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Direct Lock Button (🔒)",
                                        subtitle = "1-tap instant screen lock button on floating widget",
                                        checked = settings.showDirectLockButton,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showDirectLockButton = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Screenshot Button (📸)",
                                        subtitle = "1-tap screenshot capture via Accessibility Service",
                                        checked = settings.showScreenshotButton,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showScreenshotButton = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Mute Toggle (🔕)",
                                        subtitle = "Quick audio mute/unmute button",
                                        checked = settings.showMuteButton,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showMuteButton = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Open App Button (🎛️)",
                                        subtitle = "1-tap launcher tile in floating widget to open this settings dashboard",
                                        checked = settings.showAppLauncherButton,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(showAppLauncherButton = it) } }
                                    )
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.outlineVariant)
                                    SettingToggleRow(
                                        title = "Virtual Navigation Keys (◀ ⭕ ▢)",
                                        subtitle = "Adds Back, Home, and Recents navigation keys",
                                        checked = settings.showBackButton && settings.showHomeButton && settings.showRecentsButton,
                                        onCheckedChange = { checked ->
                                            viewModel.updateSettings { s ->
                                                s.copy(
                                                    showBackButton = checked,
                                                    showHomeButton = checked,
                                                    showRecentsButton = checked
                                                )
                                            }
                                        }
                                    )
                                }
                            }
                        }

                        // 4.1. App Launch Shortcuts & Gestures
                        item {
                            AppLaunchShortcutsSection(
                                settings = settings,
                                onUpdateSettings = { viewModel.updateSettings(it) }
                            )
                        }

                        // 4.2. Widgets & Control Panel (1-Click Access)
                        item {
                            WidgetsAndControlPanelSection(
                                settings = settings,
                                onOpenPowerMenu = {
                                    startActivity(Intent(this@MainActivity, PowerMenuActivity::class.java))
                                }
                            )
                        }

                        // 4.5. Power Key Action Behavior
                        item {
                            SectionHeader(title = "Power Key Behavior", icon = Icons.Default.PowerSettingsNew)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Column {
                                        Text(text = "Single-Tap Power Action", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Action executed when the virtual Power button is tapped once",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        com.example.data.PowerTapAction.entries.forEach { action ->
                                            val selected = (settings.powerTapAction == action)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                border = androidx.compose.foundation.BorderStroke(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        viewModel.updateSettings { s -> s.copy(powerTapAction = action) }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = selected,
                                                        onClick = { viewModel.updateSettings { s -> s.copy(powerTapAction = action) } }
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text(text = action.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                        Text(text = action.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    Column {
                                        Text(text = "Long-Press Power Action", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Action triggered when pressing and holding the Power button",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        com.example.data.PowerLongPressAction.entries.forEach { action ->
                                            val selected = (settings.powerLongPressAction == action)
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                border = androidx.compose.foundation.BorderStroke(
                                                    1.dp,
                                                    if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 3.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                                    .clickable {
                                                        viewModel.updateSettings { s -> s.copy(powerLongPressAction = action) }
                                                    }
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RadioButton(
                                                        selected = selected,
                                                        onClick = { viewModel.updateSettings { s -> s.copy(powerLongPressAction = action) } }
                                                    )
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Column {
                                                        Text(text = action.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                        Text(text = action.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 5. Button Customization, Animation & Shapes
                        item {
                            SectionHeader(title = "Button Customization & Appearance", icon = Icons.Default.Palette)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
                                    // 1. Button Shape
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text = "Button & Overlay Shape", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Geometry contour for the floating buttons and container",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OverlayShape.entries.forEach { shape ->
                                                val selected = (settings.overlayShape == shape)
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            viewModel.updateSettings { s -> s.copy(overlayShape = shape) }
                                                        }
                                                        .testTag("shape_${shape.name.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        RadioButton(
                                                            selected = selected,
                                                            onClick = { viewModel.updateSettings { s -> s.copy(overlayShape = shape) } }
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column {
                                                            Text(text = shape.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Text(text = shape.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Custom Corner Radius Slider if Rounded Rect
                                        if (settings.overlayShape == OverlayShape.ROUNDED_RECT) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(text = "Corner Curvature Radius", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    Text(text = "${settings.buttonCornerRadiusDp} dp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                }
                                                Slider(
                                                    value = settings.buttonCornerRadiusDp.toFloat(),
                                                    onValueChange = { viewModel.updateSettings { s -> s.copy(buttonCornerRadiusDp = it.toInt()) } },
                                                    valueRange = 4f..30f,
                                                    modifier = Modifier.testTag("slider_corner_radius")
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    // 2. Press Animation Style
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text = "Press Animation & Feedback", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Dynamic visual feedback effect triggered when touching buttons",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            ButtonAnimationStyle.entries.forEach { anim ->
                                                val selected = (settings.buttonAnimationStyle == anim)
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            viewModel.updateSettings { s -> s.copy(buttonAnimationStyle = anim) }
                                                        }
                                                        .testTag("anim_${anim.name.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        RadioButton(
                                                            selected = selected,
                                                            onClick = { viewModel.updateSettings { s -> s.copy(buttonAnimationStyle = anim) } }
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column {
                                                            Text(text = anim.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Text(text = anim.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    // 3. Background Style & Glow
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text = "Background Surface Style", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Surface texture, contrast, and outline styling",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OverlayBackgroundStyle.entries.forEach { bgStyle ->
                                                val selected = (settings.backgroundStyle == bgStyle)
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(12.dp))
                                                        .clickable {
                                                            viewModel.updateSettings { s -> s.copy(backgroundStyle = bgStyle) }
                                                        }
                                                        .testTag("bg_style_${bgStyle.name.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        RadioButton(
                                                            selected = selected,
                                                            onClick = { viewModel.updateSettings { s -> s.copy(backgroundStyle = bgStyle) } }
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column {
                                                            Text(text = bgStyle.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Text(text = bgStyle.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        if (settings.backgroundStyle == OverlayBackgroundStyle.NEON_BORDER) {
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(text = "Neon Glow Intensity", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                                    Text(text = "${settings.glowIntensityPercent}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                }
                                                Slider(
                                                    value = settings.glowIntensityPercent.toFloat(),
                                                    onValueChange = { viewModel.updateSettings { s -> s.copy(glowIntensityPercent = it.toInt()) } },
                                                    valueRange = 10f..100f,
                                                    modifier = Modifier.testTag("slider_glow_intensity")
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    // 4. Color & Visual Theme Palette
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(text = "Color Palette & Theme", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Cohesive color schemes tailored for dark, light, or accent themes",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            AppTheme.entries.toList().chunked(2).forEach { rowThemes ->
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    rowThemes.forEach { theme ->
                                                        val selected = (settings.themeMode == theme)
                                                        Surface(
                                                            shape = RoundedCornerShape(10.dp),
                                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                            border = androidx.compose.foundation.BorderStroke(
                                                                1.dp,
                                                                if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clip(RoundedCornerShape(10.dp))
                                                                .clickable {
                                                                    viewModel.updateSettings { s -> s.copy(themeMode = theme) }
                                                                }
                                                                .testTag("theme_${theme.name.lowercase()}")
                                                        ) {
                                                            Text(
                                                                text = theme.displayName,
                                                                fontSize = 12.sp,
                                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    // 5. Size, Scale & Opacity Controls
                                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                        // Scale Slider
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Overall Overlay Scale", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text(text = "${settings.overlayScalePercent}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Slider(
                                                value = settings.overlayScalePercent.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(overlayScalePercent = it.toInt()) } },
                                                valueRange = 60f..160f,
                                                steps = 19,
                                                modifier = Modifier.testTag("slider_overlay_scale")
                                            )
                                        }

                                        // Button Size Slider
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Button Size", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text(text = "${settings.buttonSizeDp} dp", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Slider(
                                                value = settings.buttonSizeDp.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(buttonSizeDp = it.toInt()) } },
                                                valueRange = 38f..66f,
                                                steps = 6,
                                                modifier = Modifier.testTag("slider_button_size")
                                            )
                                        }

                                        // Transparency Slider
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Widget Active Opacity", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text(text = "${settings.transparencyPercent}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Slider(
                                                value = settings.transparencyPercent.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(transparencyPercent = it.toInt()) } },
                                                valueRange = 10f..100f,
                                                modifier = Modifier.testTag("slider_transparency")
                                            )
                                        }

                                        // Idle Transparency Slider
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Idle Faded Opacity", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text(text = "${settings.idleTransparencyPercent}%", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Slider(
                                                value = settings.idleTransparencyPercent.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(idleTransparencyPercent = it.toInt()) } },
                                                valueRange = 5f..80f,
                                                modifier = Modifier.testTag("slider_idle_transparency")
                                            )
                                        }

                                        // Transparent Background Only
                                        SettingToggleRow(
                                            title = "Transparent Background Only",
                                            subtitle = "Keeps icons solid while making button pill bodies fully see-through",
                                            checked = settings.transparentBackgroundOnly,
                                            onCheckedChange = { viewModel.updateSettings { s -> s.copy(transparentBackgroundOnly = it) } }
                                        )

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Custom Icon Color Mode
                                        SettingToggleRow(
                                            title = "Custom Icon Colors",
                                            subtitle = "Override default theme icon colors with custom tint",
                                            checked = settings.useCustomIconColor,
                                            onCheckedChange = { viewModel.updateSettings { s -> s.copy(useCustomIconColor = it) } }
                                        )

                                        if (settings.useCustomIconColor) {
                                            SettingToggleRow(
                                                title = "Icon Drop Shadow / Contrast",
                                                subtitle = "Adds a subtle backdrop shadow behind icons for contrast over bright apps",
                                                checked = settings.iconContrastShadow,
                                                onCheckedChange = { viewModel.updateSettings { s -> s.copy(iconContrastShadow = it) } }
                                            )
                                        }

                                        // Orientation Segmented
                                        Column {
                                            Text(text = "Orientation", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                OverlayOrientation.entries.forEach { orient ->
                                                    val selected = (settings.orientation == orient)
                                                    FilterChip(
                                                        selected = selected,
                                                        onClick = { viewModel.updateSettings { s -> s.copy(orientation = orient) } },
                                                        label = { Text(orient.displayName) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        // Snap to Edges
                                        SettingToggleRow(
                                            title = "Snap to Screen Edges",
                                            subtitle = "Docks floating buttons to left or right margin when released",
                                            checked = settings.snapToEdges,
                                            onCheckedChange = { viewModel.updateSettings { s -> s.copy(snapToEdges = it) } }
                                        )

                                        // Studio Launch Button
                                        Button(
                                            onClick = { showAppearanceScreen = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("btn_open_full_appearance_config"),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                                        ) {
                                            Icon(Icons.Default.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text("Open Full Styling & Preview Studio", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }

                        // 5.5. Auto-Hide & Inactivity
                        item {
                            SectionHeader(title = "Auto-Hide & Screen Obstruction", icon = Icons.Default.VisibilityOff)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    // Auto-Hide Toggle
                                    SettingToggleRow(
                                        title = "Auto-Hide When Inactive",
                                        subtitle = "Minimizes or fades floating buttons when not touched for a set period",
                                        checked = settings.autoHideEnabled,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(autoHideEnabled = it) } }
                                    )

                                    if (settings.autoHideEnabled) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Inactivity Delay Duration Slider
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column {
                                                    Text(text = "Auto-Hide Delay", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                    Text(
                                                        text = "Inactivity period before virtual buttons fade out",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer
                                                ) {
                                                    Text(
                                                        text = "${settings.autoHideSeconds} seconds",
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Slider(
                                                value = settings.autoHideSeconds.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(autoHideSeconds = it.toInt()) } },
                                                valueRange = 1f..30f,
                                                steps = 28,
                                                modifier = Modifier.testTag("slider_auto_hide_seconds")
                                            )
                                            // Quick preset chips
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                listOf(1, 2, 3, 5, 10, 15, 30).forEach { sec ->
                                                    val isSelected = settings.autoHideSeconds == sec
                                                    FilterChip(
                                                        selected = isSelected,
                                                        onClick = { viewModel.updateSettings { s -> s.copy(autoHideSeconds = sec) } },
                                                        label = { Text("${sec}s", fontSize = 11.sp) },
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                }
                                            }
                                        }

                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                        // Auto-Hide Style Selection
                                        Column {
                                            Text(text = "Auto-Hide Transition Style", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                            Text(
                                                text = "How the buttons reduce visual clutter while remaining accessible",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Spacer(modifier = Modifier.height(8.dp))
                                            com.example.data.AutoHideStyle.entries.forEach { style ->
                                                val selected = (settings.autoHideStyle == style)
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 3.dp)
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            viewModel.updateSettings { s -> s.copy(autoHideStyle = style) }
                                                        }
                                                ) {
                                                    Row(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        RadioButton(
                                                            selected = selected,
                                                            onClick = { viewModel.updateSettings { s -> s.copy(autoHideStyle = style) } }
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Column {
                                                            Text(text = style.displayName, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                                            Text(text = style.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                        }
                                                    }
                                                }
                                            }
                                        }

                                        // Inactive Transparency Slider
                                        if (settings.autoHideStyle == com.example.data.AutoHideStyle.FADE_ONLY || settings.autoHideStyle == com.example.data.AutoHideStyle.FADE_AND_COLLAPSE) {
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                            Column {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column {
                                                        Text(text = "Inactive Faded Opacity", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                        Text(
                                                            text = "Dimmed opacity level while buttons are idle",
                                                            fontSize = 11.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.surfaceVariant
                                                    ) {
                                                        Text(
                                                            text = "${settings.idleTransparencyPercent}%",
                                                            color = MaterialTheme.colorScheme.primary,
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
                                                        viewModel.updateSettings { s ->
                                                            s.copy(
                                                                idleTransparencyPercent = alpha.toInt(),
                                                                autoHideAlphaPercent = alpha.toInt()
                                                            )
                                                        }
                                                    },
                                                    valueRange = 5f..60f,
                                                    steps = 10,
                                                    modifier = Modifier.testTag("slider_auto_hide_alpha")
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // 6. Interaction & Power Protection Safeguards
                        item {
                            SectionHeader(title = "Power Button Safeguards & Interaction", icon = Icons.Default.Shield)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                    // Trigger Requirement Mode Selector
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = "Virtual Power Trigger Requirement",
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Safeguard mechanism to prevent accidental phone locks, shutdowns, or restart triggers",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                            listOf(
                                                PowerTriggerRequirement.LONG_PRESS_ONLY to "Long-Press Only (Hold required to trigger)",
                                                PowerTriggerRequirement.DOUBLE_TAP to "Double-Tap Required (Tap twice within window)",
                                                PowerTriggerRequirement.SINGLE_TAP to "Single Tap (Immediate on release)"
                                            ).forEach { (req, label) ->
                                                val selected = (settings.powerTriggerRequirement == req)
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                                    border = androidx.compose.foundation.BorderStroke(
                                                        1.dp,
                                                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                                                    ),
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            viewModel.updateSettings { s -> s.copy(powerTriggerRequirement = req) }
                                                        }
                                                        .testTag("power_req_${req.name.lowercase()}")
                                                ) {
                                                    Row(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        RadioButton(
                                                            selected = selected,
                                                            onClick = { viewModel.updateSettings { s -> s.copy(powerTriggerRequirement = req) } },
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.width(10.dp))
                                                        Column {
                                                            Text(
                                                                text = req.displayName,
                                                                fontWeight = FontWeight.Bold,
                                                                fontSize = 13.sp,
                                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                                            )
                                                            Text(
                                                                text = label,
                                                                fontSize = 11.sp,
                                                                color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    // Long-Press Delay Slider
                                    if (settings.powerTriggerRequirement != PowerTriggerRequirement.DOUBLE_TAP) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Power Long-Press Delay", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text(text = "${settings.longPressDurationMs} ms", color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Text(
                                                text = "How long to press and hold before triggering power action",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Slider(
                                                value = settings.longPressDurationMs.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(longPressDurationMs = it.toLong()) } },
                                                valueRange = 300f..2500f,
                                                steps = 21,
                                                modifier = Modifier.testTag("slider_long_press")
                                            )
                                        }
                                    }

                                    // Double-Tap Timeout Slider
                                    if (settings.powerTriggerRequirement == PowerTriggerRequirement.DOUBLE_TAP) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Double-Tap Timeout Window", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                                Text(text = "${settings.doubleTapTimeoutMs} ms", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Text(
                                                text = "Maximum delay allowed between the two consecutive power taps",
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            Slider(
                                                value = settings.doubleTapTimeoutMs.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(doubleTapTimeoutMs = it.toLong()) } },
                                                valueRange = 200f..1000f,
                                                steps = 15,
                                                modifier = Modifier.testTag("slider_double_tap_timeout")
                                            )
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    // Vibration feedback
                                    SettingToggleRow(
                                        title = "Vibration & Haptic Feedback",
                                        subtitle = "Subtle tactile pulse on button tap, double-tap confirmation, and power hold",
                                        checked = settings.vibrationEnabled,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(vibrationEnabled = it) } }
                                    )

                                    if (settings.vibrationEnabled) {
                                        Column {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(text = "Haptic Strength", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                                Text(text = "${settings.vibrationStrengthMs} ms", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp)
                                            }
                                            Slider(
                                                value = settings.vibrationStrengthMs.toFloat(),
                                                onValueChange = { viewModel.updateSettings { s -> s.copy(vibrationStrengthMs = it.toInt()) } },
                                                valueRange = 10f..80f
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // 7. Audio Stream & System
                        item {
                            SectionHeader(title = "Audio Stream & Startup", icon = Icons.AutoMirrored.Filled.VolumeUp)
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Column {
                                        Text(text = "Primary Volume Stream", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                        Text(
                                            text = "Stream controlled when tapping volume buttons (Current: ${volumeLevel.first}/${volumeLevel.second})",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            listOf(AudioStreamType.MEDIA, AudioStreamType.RING, AudioStreamType.NOTIFICATION).forEach { stream ->
                                                val selected = (settings.streamType == stream)
                                                FilterChip(
                                                    selected = selected,
                                                    onClick = { viewModel.updateSettings { s -> s.copy(streamType = stream) } },
                                                    label = { Text(stream.displayName, fontSize = 11.sp) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                                    SettingToggleRow(
                                        title = "Auto-Start on Boot",
                                        subtitle = "Automatically restore virtual buttons when device restarts",
                                        checked = settings.autoStartOnBoot,
                                        onCheckedChange = { viewModel.updateSettings { s -> s.copy(autoStartOnBoot = it) } }
                                    )
                                }
                            }
                        }

                        // 8. Test Power Dialog Button
                        item {
                            Button(
                                onClick = {
                                    startActivity(Intent(this@MainActivity, PowerMenuActivity::class.java))
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("btn_test_power_menu"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444))
                            ) {
                                Icon(imageVector = Icons.Default.PowerSettingsNew, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Test Virtual Power Menu", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            }
                        }
                    }
                }
            }

                if (showInfoDialog) {
                    HardwareInfoDialog(onDismiss = { showInfoDialog = false })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        if (::mainViewModel.isInitialized) {
            mainViewModel.refreshPermissionsWithRetry()
        }
    }
}

@Composable
fun AppLaunchShortcutsSection(
    settings: com.example.data.AppSettings,
    onUpdateSettings: ((com.example.data.AppSettings) -> com.example.data.AppSettings) -> Unit
) {
    var testTapCount by remember { mutableIntStateOf(0) }
    var testSuccess by remember { mutableStateOf(false) }
    var lastTestTapTime by remember { mutableLongStateOf(0L) }
    val context = LocalContext.current
    val haptic = remember { com.example.util.HapticHelper(context) }

    LaunchedEffect(testSuccess) {
        if (testSuccess) {
            delay(2200L)
            testSuccess = false
            testTapCount = 0
        }
    }

    SectionHeader(title = "App Launch Shortcuts & Gestures", icon = Icons.Default.TouchApp)
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            // Header Hint Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Bolt,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Instant App Access",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Open Virtual Buttons anytime using rapid gestures on the floating buttons, without opening your app drawer.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                    )
                }
            }

            // 1. Multi-Tap Shortcut (Default: 4 Taps)
            SettingToggleRow(
                title = "Multi-Tap Overlay to Open App",
                subtitle = "Rapidly tap anywhere on the floating buttons or indicator pill to open Virtual Buttons",
                checked = settings.openAppGestureEnabled,
                onCheckedChange = { onUpdateSettings { s -> s.copy(openAppGestureEnabled = it) } }
            )

            if (settings.openAppGestureEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp)
                ) {
                    Text(
                        text = "Required Rapid Taps",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Consecutive taps within 0.5s window to trigger app launch",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(3, 4, 5).forEach { count ->
                            val isSelected = settings.openAppTapCount == count
                            FilterChip(
                                selected = isSelected,
                                onClick = { onUpdateSettings { s -> s.copy(openAppTapCount = count) } },
                                label = {
                                    Text(
                                        text = if (count == 4) "4 Taps (Default)" else "$count Taps",
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp
                                    )
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 2. Hold Minimized Edge Handle
            SettingToggleRow(
                title = "Hold Minimized Handle to Open App",
                subtitle = "Long-press (0.5s) the auto-hidden edge pill to open the app directly instead of expanding",
                checked = settings.longPressCollapsedOpensApp,
                onCheckedChange = { onUpdateSettings { s -> s.copy(longPressCollapsedOpensApp = it) } }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 3. Double-Tap Minimized Edge Handle
            SettingToggleRow(
                title = "Double-Tap Minimized Handle",
                subtitle = "Quickly double-tap the auto-hidden edge pill to launch the app immediately",
                checked = settings.doubleTapCollapsedOpensApp,
                onCheckedChange = { onUpdateSettings { s -> s.copy(doubleTapCollapsedOpensApp = it) } }
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 4. Quick Settings Notification Tile info
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(12.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Widgets,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Quick Settings System Tile",
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Swipe down from the top of your screen to use the 'Virtual Buttons' tile anytime.",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            // 5. Interactive Gesture Simulator / Tester Pad
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(if (testSuccess) Color(0xFF064E3B) else Color(0xFF0F172A))
                    .border(
                        1.dp,
                        if (testSuccess) Color(0xFF10B981) else Color(0xFF334155),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        val now = System.currentTimeMillis()
                        if (now - lastTestTapTime <= 550L) {
                            testTapCount++
                        } else {
                            testTapCount = 1
                        }
                        lastTestTapTime = now

                        val target = settings.openAppTapCount
                        if (testTapCount >= target) {
                            testSuccess = true
                            haptic.performLongPressFeedback(true)
                        } else {
                            haptic.performClick(true, 20)
                        }
                    }
                    .padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = if (testSuccess) Icons.Default.CheckCircle else Icons.Default.TouchApp,
                        contentDescription = null,
                        tint = if (testSuccess) Color(0xFF10B981) else Color(0xFF38BDF8),
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (testSuccess) "SUCCESS! ${settings.openAppTapCount}-Tap Gesture Confirmed 🎉" else "Test ${settings.openAppTapCount}-Tap Gesture Live",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (testSuccess) Color(0xFFF0FDF4) else Color(0xFFF1F5F9)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (testSuccess) "App launch action triggered! Tap anywhere to try again." else "Tap this box ${settings.openAppTapCount} times rapidly to test your gesture speed",
                    fontSize = 11.sp,
                    color = if (testSuccess) Color(0xFFA7F3D0) else Color(0xFF94A3B8)
                )
                Spacer(modifier = Modifier.height(10.dp))
                // Visual indicators
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val target = settings.openAppTapCount
                    for (i in 1..target) {
                        val active = testTapCount >= i || testSuccess
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(
                                    if (testSuccess) Color(0xFF10B981)
                                    else if (active) Color(0xFF38BDF8)
                                    else Color(0xFF1E293B)
                                )
                                .border(
                                    1.dp,
                                    if (testSuccess) Color(0xFF34D399)
                                    else if (active) Color(0xFF7DD3FC)
                                    else Color(0xFF475569),
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$i",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (active || testSuccess) Color(0xFF0F172A) else Color(0xFF64748B)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MasterSwitchCard(
    isEnabled: Boolean,
    isHidden: Boolean,
    hasOverlayPermission: Boolean,
    onToggleEnabled: (Boolean) -> Unit,
    onToggleHide: () -> Unit
) {
    val statusColor = if (isEnabled && !isHidden) Color(0xFF10B981) else if (isEnabled && isHidden) Color(0xFFF59E0B) else Color(0xFF64748B)

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFF1E2430),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .background(statusColor.copy(alpha = 0.15f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isEnabled) Icons.Default.TouchApp else Icons.Default.PowerSettingsNew,
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = "Floating Controls",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF8FAFC)
                        )
                        Text(
                            text = if (!hasOverlayPermission) "Overlay permission required"
                            else if (isEnabled && isHidden) "Temporarily hidden"
                            else if (isEnabled) "Active & always on screen"
                            else "Service is stopped",
                            fontSize = 12.sp,
                            color = statusColor
                        )
                    }
                }

                Switch(
                    checked = isEnabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("switch_master_overlay")
                )
            }

            if (isEnabled) {
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color(0xFF334155))
                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Quick Visibility",
                        fontSize = 13.sp,
                        color = Color(0xFF94A3B8)
                    )
                    FilledTonalButton(
                        onClick = onToggleHide,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (isHidden) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isHidden) "Show Overlay" else "Hide Temporarily",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionsSection(
    hasOverlay: Boolean,
    isAccessibilityActive: Boolean,
    isDeviceAdminActive: Boolean,
    onOpenOverlaySettings: () -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenDeviceAdminSettings: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title = "System Permissions & Services", icon = Icons.Default.Security)

        PermissionStatusCard(
            title = "Draw Over Other Apps",
            description = "Allows the movable volume rocker & power widget to float over apps and the home screen.",
            isGranted = hasOverlay,
            isRequired = true,
            actionButtonText = "Grant Overlay",
            icon = Icons.Default.Layers,
            onActionClick = onOpenOverlaySettings
        )

        PermissionStatusCard(
            title = "Accessibility Service",
            description = "Provides privileged hardware simulation: Lock Screen key, System Power Dialog, Screenshot, and Navigation keys.",
            isGranted = isAccessibilityActive,
            isRequired = false,
            actionButtonText = "Enable Service",
            icon = Icons.Default.Accessibility,
            onActionClick = onOpenAccessibilitySettings
        )

        if (isAccessibilityActive) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0F231D),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "Accessibility Active: Ready for System Actions", color = Color(0xFF34D399), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                com.example.service.VirtualButtonsAccessibilityService.lockScreen()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF6EE7B7))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Lock Test", fontSize = 11.sp, color = Color(0xFF6EE7B7))
                        }
                        OutlinedButton(
                            onClick = {
                                com.example.service.VirtualButtonsAccessibilityService.showPowerDialog()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.PowerSettingsNew, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF6EE7B7))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Power Test", fontSize = 11.sp, color = Color(0xFF6EE7B7))
                        }
                        OutlinedButton(
                            onClick = {
                                com.example.service.VirtualButtonsAccessibilityService.takeScreenshot()
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp), tint = Color(0xFF6EE7B7))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Screenshot", fontSize = 11.sp, color = Color(0xFF6EE7B7))
                        }
                    }
                }
            }
        }

        if (!isAccessibilityActive) {
            PermissionStatusCard(
                title = "Device Admin (Fallback Lock)",
                description = "Optional fallback to lock the screen without enabling Accessibility Service.",
                isGranted = isDeviceAdminActive,
                isRequired = false,
                actionButtonText = "Enable Admin",
                icon = Icons.Default.Lock,
                onActionClick = onOpenDeviceAdminSettings
            )
        }
    }
}

@Composable
fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SectionHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}
