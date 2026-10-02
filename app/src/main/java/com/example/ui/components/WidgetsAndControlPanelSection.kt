package com.example.ui.components

import android.app.PendingIntent
import android.app.StatusBarManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon as AndroidIcon
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.HelpOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Smartphone
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainActivity
import com.example.R
import com.example.data.AppSettings
import com.example.receiver.QuickOpenWidgetProvider
import com.example.receiver.VirtualButtonsWidgetProvider
import com.example.service.OpenAppTileService
import com.example.service.VirtualButtonsAccessibilityService
import com.example.service.VirtualButtonsTileService
import com.example.ui.PowerMenuActivity
import com.example.util.AudioManagerHelper
import com.example.util.HapticHelper
import kotlinx.coroutines.delay

@Composable
fun WidgetsAndControlPanelSection(
    settings: AppSettings,
    onOpenPowerMenu: () -> Unit
) {
    val context = LocalContext.current
    val haptic = remember { HapticHelper(context) }
    val audioHelper = remember { AudioManagerHelper(context) }
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Home Screen Widgets, 1: Control Panel (Quick Settings)

    // Interactive feedback states
    var lastActionFeedback by remember { mutableStateOf<String?>(null) }
    var showManualWidgetGuide by remember { mutableStateOf(false) }

    LaunchedEffect(lastActionFeedback) {
        if (lastActionFeedback != null) {
            delay(2200L)
            lastActionFeedback = null
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Section Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 2.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Widgets,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Widgets & Control Panel Options",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        }

        // Action confirmation banner if triggered
        AnimatedVisibility(
            visible = lastActionFeedback != null,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFF064E3B),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF10B981)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = lastActionFeedback ?: "",
                        color = Color(0xFFF0FDF4),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {

                // Introduction banner
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF0284C7).copy(alpha = 0.25f),
                                    Color(0xFF6366F1).copy(alpha = 0.20f)
                                )
                            ),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .background(Color(0xFF0284C7), RoundedCornerShape(10.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.TouchApp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "1-Click Launch Options",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color(0xFFF0F9FF)
                        )
                        Text(
                            text = "Open Virtual Buttons or control hardware instantly from your Home Screen widgets and Android Control Panel shade.",
                            fontSize = 11.sp,
                            color = Color(0xFFBAE6FD)
                        )
                    }
                }

                // Sub-tabs: Widgets vs Control Panel
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Widgets, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Home Widgets", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        },
                        modifier = Modifier.testTag("tab_home_widgets")
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Control Panel", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        },
                        modifier = Modifier.testTag("tab_control_panel")
                    )
                }

                // TAB 0: Home Screen Widgets
                if (selectedTab == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

                        // Widget Option 1: 1x1 Quick Launch Widget
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "1. 1-Click Launch Widget",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "Compact 1x1 home screen widget for instantaneous 1-tap app launch",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "1x1 Tile",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // Interactive Widget Preview Box
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // 1-Click Widget Button Preview (interactive!)
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color(0xFF1E293B),
                                        border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF38BDF8)),
                                        modifier = Modifier
                                            .size(80.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .clickable {
                                                haptic.performLongPressFeedback(true)
                                                lastActionFeedback = "Widget 1-Click Launch triggered! 🚀"
                                                Toast.makeText(context, "1-Click Widget: App Launched", Toast.LENGTH_SHORT).show()
                                            }
                                            .testTag("preview_widget_quick_open")
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .background(Color(0xFF0284C7).copy(alpha = 0.25f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Tune,
                                                    contentDescription = null,
                                                    tint = Color(0xFF38BDF8),
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Virtual\nButtons",
                                                color = Color(0xFF38BDF8),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                lineHeight = 11.sp,
                                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                            )
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            requestPinWidget(context, QuickOpenWidgetProvider::class.java) {
                                                lastActionFeedback = "Widget Pin Request Sent to Home Screen"
                                            }
                                        },
                                        modifier = Modifier.weight(1.3f).testTag("btn_pin_quick_widget"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add to Home Screen", fontSize = 12.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            haptic.performClick(true, 20)
                                            lastActionFeedback = "1-Click Launch Test Confirmed! ✨"
                                            Toast.makeText(context, "Opening Virtual Buttons...", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).testTag("btn_test_quick_widget"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test Launch", fontSize = 12.sp)
                                    }
                                }
                            }
                        }

                        // Widget Option 2: Full Virtual Buttons Bar Widget
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "2. Virtual Buttons Bar Widget",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                        Text(
                                            text = "4x1 control bar with 1-click 'Open App' alongside Vol +, Vol −, Lock & Power",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "4x1 Bar",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }

                                // Interactive Bar Widget Preview
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF1E293B),
                                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(6.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // 1-Click Open App button on the bar
                                        Surface(
                                            modifier = Modifier
                                                .weight(1.2f)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performLongPressFeedback(true)
                                                    lastActionFeedback = "Widget Bar: 1-Click Open App! 🚀"
                                                    Toast.makeText(context, "Opening App from Widget...", Toast.LENGTH_SHORT).show()
                                                }
                                                .testTag("preview_widget_bar_open"),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF0369A1).copy(alpha = 0.35f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF38BDF8))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Default.Tune, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(18.dp))
                                                Text("Open App", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                                            }
                                        }

                                        // Vol Up
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performClick(true, 20)
                                                    audioHelper.increaseVolume(settings.streamType)
                                                    lastActionFeedback = "Volume Increased (+)"
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF334155).copy(alpha = 0.6f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null, tint = Color(0xFFF1F5F9), modifier = Modifier.size(18.dp))
                                                Text("Vol +", fontSize = 9.sp, color = Color(0xFFF1F5F9))
                                            }
                                        }

                                        // Vol Down
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performClick(true, 20)
                                                    audioHelper.decreaseVolume(settings.streamType)
                                                    lastActionFeedback = "Volume Decreased (−)"
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF334155).copy(alpha = 0.6f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.VolumeDown, contentDescription = null, tint = Color(0xFFF1F5F9), modifier = Modifier.size(18.dp))
                                                Text("Vol −", fontSize = 9.sp, color = Color(0xFFF1F5F9))
                                            }
                                        }

                                        // Lock
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performLongPressFeedback(true)
                                                    VirtualButtonsAccessibilityService.performActionWithFallback(
                                                        context,
                                                        "lock screen",
                                                        { VirtualButtonsAccessibilityService.lockScreen() },
                                                        null
                                                    )
                                                    lastActionFeedback = "Lock Screen Triggered 🔒"
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF334155).copy(alpha = 0.6f)
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color(0xFFF1F5F9), modifier = Modifier.size(18.dp))
                                                Text("Lock", fontSize = 9.sp, color = Color(0xFFF1F5F9))
                                            }
                                        }

                                        // Power
                                        Surface(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(54.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .clickable {
                                                    haptic.performLongPressFeedback(true)
                                                    onOpenPowerMenu()
                                                },
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFF7F1D1D).copy(alpha = 0.35f),
                                            border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.6f))
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(4.dp),
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.Center
                                            ) {
                                                Icon(Icons.Default.PowerSettingsNew, contentDescription = null, tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                                Text("Power", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFFEF4444))
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            requestPinWidget(context, VirtualButtonsWidgetProvider::class.java) {
                                                lastActionFeedback = "Bar Widget Pin Request Sent to Home Screen"
                                            }
                                        },
                                        modifier = Modifier.weight(1f).testTag("btn_pin_bar_widget"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pin Bar Widget", fontSize = 12.sp)
                                    }

                                    FilledTonalButton(
                                        onClick = { showManualWidgetGuide = !showManualWidgetGuide },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Manual Steps", fontSize = 12.sp)
                                    }
                                }

                                // Manual instructions expansion
                                AnimatedVisibility(visible = showManualWidgetGuide) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text("How to Add on Any Launcher:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.primary)
                                            Text("1. Touch and hold any empty area on your Home Screen", fontSize = 11.sp)
                                            Text("2. Tap 'Widgets' from the pop-up menu", fontSize = 11.sp)
                                            Text("3. Scroll to 'Virtual Buttons' and pick either 1-Click or Bar Widget", fontSize = 11.sp)
                                            Text("4. Drag it to your desired screen position!", fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // TAB 1: Control Panel (Quick Settings Tiles)
                if (selectedTab == 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {

                        // Tile 1: 1-Click Open App Quick Settings Tile
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = "Control Panel 1-Click Tile",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Surface(
                                                shape = RoundedCornerShape(6.dp),
                                                color = Color(0xFF0284C7).copy(alpha = 0.2f)
                                            ) {
                                                Text(
                                                    text = "Fastest Access",
                                                    color = Color(0xFF38BDF8),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = "Swipe down anywhere on your phone to open the app with 1 single click",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }

                                // Interactive Quick Settings Tile Simulation
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF0F172A), RoundedCornerShape(12.dp))
                                        .border(1.dp, Color(0xFF1E293B), RoundedCornerShape(12.dp))
                                        .padding(14.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    // Simulated Android Quick Settings Tile
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color(0xFF0284C7),
                                        modifier = Modifier
                                            .fillMaxWidth(0.85f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable {
                                                haptic.performLongPressFeedback(true)
                                                lastActionFeedback = "Control Panel 1-Click Tile Triggered! ⚡"
                                                Toast.makeText(context, "Control Panel: Launching Virtual Buttons", Toast.LENGTH_SHORT).show()
                                            }
                                            .testTag("preview_control_panel_tile")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(36.dp)
                                                    .background(Color.White.copy(alpha = 0.25f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Tune,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(20.dp)
                                                )
                                            }
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column {
                                                Text(
                                                    text = "Open Virtual Buttons",
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "1-Click Launch • Tap to Open",
                                                    color = Color.White.copy(alpha = 0.85f),
                                                    fontSize = 11.sp
                                                )
                                            }
                                        }
                                    }
                                }

                                // Action Buttons
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            addTileToControlPanel(context) { msg ->
                                                lastActionFeedback = msg
                                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                                            }
                                        },
                                        modifier = Modifier.weight(1.3f).testTag("btn_add_tile_control_panel"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Add to Control Panel", fontSize = 12.sp)
                                    }

                                    OutlinedButton(
                                        onClick = {
                                            haptic.performLongPressFeedback(true)
                                            lastActionFeedback = "1-Click Launch Simulation Confirmed! 🚀"
                                            Toast.makeText(context, "Virtual Buttons already open!", Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.weight(1f).testTag("btn_test_tile_action"),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Test 1-Click", fontSize = 12.sp)
                                    }
                                }

                                // Visual Steps Guide for Control Panel
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(
                                            text = "How to Access from Control Panel:",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text("1. Swipe down twice from the top of your screen to open Quick Settings", fontSize = 11.sp)
                                        Text("2. Tap the Pencil (Edit) icon in the bottom or top corner", fontSize = 11.sp)
                                        Text("3. Drag 'Open Virtual Buttons' into your active tile grid", fontSize = 11.sp)
                                        Text("4. Done! Tap it anytime from any app or lock screen for 1-click launch", fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        // Tile 2: Floating Overlay Toggle Tile
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            if (settings.isEnabled) Color(0xFF10B981).copy(alpha = 0.2f) else Color(0xFF64748B).copy(alpha = 0.2f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Smartphone,
                                        contentDescription = null,
                                        tint = if (settings.isEnabled) Color(0xFF10B981) else Color(0xFF64748B),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Overlay Toggle Tile",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "Tile named 'Virtual Buttons' to toggle floating buttons on/off with 1 click.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (settings.isEnabled) Color(0xFF064E3B) else Color(0xFF334155)
                                ) {
                                    Text(
                                        text = if (settings.isEnabled) "ACTIVE" else "READY",
                                        color = if (settings.isEnabled) Color(0xFF34D399) else Color(0xFF94A3B8),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Tile 3: Persistent Notification Control Center
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(Color(0xFF6366F1).copy(alpha = 0.2f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Notifications,
                                        contentDescription = null,
                                        tint = Color(0xFF818CF8),
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Notification Center Bar",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        text = "Swipe down once to see the persistent 'Open App' & volume bar in notifications.",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF10B981),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun requestPinWidget(
    context: Context,
    providerClass: Class<*>,
    onSuccess: () -> Unit
) {
    val appWidgetManager = AppWidgetManager.getInstance(context)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && appWidgetManager.isRequestPinAppWidgetSupported) {
        val provider = ComponentName(context, providerClass)
        appWidgetManager.requestPinAppWidget(provider, null, null)
        onSuccess()
    } else {
        Toast.makeText(
            context,
            "Long-press your Home Screen, choose 'Widgets', and select 'Virtual Buttons'",
            Toast.LENGTH_LONG
        ).show()
    }
}

private fun addTileToControlPanel(
    context: Context,
    onResult: (String) -> Unit
) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        val statusBarManager = context.getSystemService(StatusBarManager::class.java)
        if (statusBarManager != null) {
            val componentName = ComponentName(context, OpenAppTileService::class.java)
            val icon = AndroidIcon.createWithResource(context, R.drawable.ic_widget_app)
            statusBarManager.requestAddTileService(
                componentName,
                context.getString(R.string.tile_open_app_label),
                icon,
                context.mainExecutor
            ) { result ->
                when (result) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> {
                        onResult("Tile successfully added to Control Panel! 🎉")
                    }
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> {
                        onResult("Tile is already in your Control Panel! ✨")
                    }
                    else -> {
                        onResult("Swipe down Control Panel -> Tap Pencil -> Drag 'Open Virtual Buttons' tile")
                    }
                }
            }
            return
        }
    }

    // Fallback for older Android versions
    onResult("Swipe down Control Panel twice -> Tap Edit (Pencil) -> Drag 'Open Virtual Buttons' tile")
}
