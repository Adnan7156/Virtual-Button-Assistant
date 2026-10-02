package com.example.ui

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.service.VirtualButtonsAccessibilityService
import com.example.service.VirtualButtonsDeviceAdminReceiver
import com.example.util.AudioManagerHelper
import com.example.util.PermissionHelper
import java.io.DataOutputStream

class PowerMenuActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val isAccessibilityActive by VirtualButtonsAccessibilityService.isServiceActive.collectAsState()
            var explanationDialogItem by remember { mutableStateOf<PowerActionItem?>(null) }

            PowerMenuContent(
                isAccessibilityActive = isAccessibilityActive,
                onDismiss = { finish() },
                onActionSelected = { item ->
                    handleAction(item, isAccessibilityActive) {
                        explanationDialogItem = item
                    }
                }
            )

            explanationDialogItem?.let { item ->
                ActionExplanationDialog(
                    item = item,
                    onDismiss = { explanationDialogItem = null },
                    onProceedNative = {
                        explanationDialogItem = null
                        if (VirtualButtonsAccessibilityService.showPowerDialog()) {
                            finish()
                        } else {
                            startActivity(PermissionHelper.getAccessibilitySettingsIntent())
                            finish()
                        }
                    },
                    onAttemptRoot = { command ->
                        explanationDialogItem = null
                        val success = executeRootCommand(command)
                        if (!success) {
                            Toast.makeText(
                                this,
                                "Root access not available. Triggering System Power Menu instead.",
                                Toast.LENGTH_SHORT
                            ).show()
                            VirtualButtonsAccessibilityService.showPowerDialog()
                        }
                        finish()
                    }
                )
            }
        }
    }

    private fun handleAction(
        item: PowerActionItem,
        isAccessibilityActive: Boolean,
        onShowExplanation: () -> Unit
    ) {
        when (item.type) {
            ActionType.LOCK_SCREEN -> {
                val locked = VirtualButtonsAccessibilityService.lockScreen()
                if (!locked) {
                    val dpm = getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
                    val comp = ComponentName(this, VirtualButtonsDeviceAdminReceiver::class.java)
                    if (dpm != null && dpm.isAdminActive(comp)) {
                        dpm.lockNow()
                        finish()
                    } else {
                        Toast.makeText(
                            this,
                            "Please enable Accessibility Service or Device Admin to lock the screen",
                            Toast.LENGTH_LONG
                        ).show()
                        startActivity(PermissionHelper.getAccessibilitySettingsIntent())
                        finish()
                    }
                } else {
                    finish()
                }
            }

            ActionType.SYSTEM_POWER_DIALOG -> {
                if (isAccessibilityActive) {
                    VirtualButtonsAccessibilityService.showPowerDialog()
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Enable Accessibility Service to open the System Power Menu",
                        Toast.LENGTH_LONG
                    ).show()
                    startActivity(PermissionHelper.getAccessibilitySettingsIntent())
                    finish()
                }
            }

            ActionType.RESTART, ActionType.POWER_OFF -> {
                onShowExplanation()
            }

            ActionType.EMERGENCY -> {
                try {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:112"))
                    startActivity(intent)
                    finish()
                } catch (_: Exception) {
                    Toast.makeText(this, "Could not open dialer", Toast.LENGTH_SHORT).show()
                }
            }

            ActionType.SCREENSHOT -> {
                if (isAccessibilityActive) {
                    VirtualButtonsAccessibilityService.takeScreenshot()
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Enable Accessibility Service to capture screenshots",
                        Toast.LENGTH_LONG
                    ).show()
                    startActivity(PermissionHelper.getAccessibilitySettingsIntent())
                    finish()
                }
            }

            ActionType.QUICK_SETTINGS -> {
                if (isAccessibilityActive) {
                    VirtualButtonsAccessibilityService.showQuickSettings()
                    finish()
                } else {
                    Toast.makeText(
                        this,
                        "Enable Accessibility Service to open Quick Settings",
                        Toast.LENGTH_SHORT
                    ).show()
                    startActivity(PermissionHelper.getAccessibilitySettingsIntent())
                    finish()
                }
            }

            ActionType.SOUND_MODE -> {
                val audioManager = AudioManagerHelper(this)
                val newMode = audioManager.cycleRingerMode()
                val modeStr = when (newMode) {
                    android.media.AudioManager.RINGER_MODE_NORMAL -> "Normal Sound"
                    android.media.AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
                    else -> "Silent"
                }
                Toast.makeText(this, "Sound Mode: $modeStr", Toast.LENGTH_SHORT).show()
                finish()
            }

            ActionType.OPEN_APP -> {
                val intent = Intent(this, com.example.MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                }
                startActivity(intent)
                finish()
            }
        }
    }

    private fun executeRootCommand(cmd: String): Boolean {
        return try {
            val process = Runtime.getRuntime().exec("su")
            val os = DataOutputStream(process.outputStream)
            os.writeBytes("$cmd\n")
            os.writeBytes("exit\n")
            os.flush()
            val exitCode = process.waitFor()
            exitCode == 0
        } catch (_: Exception) {
            false
        }
    }
}

enum class ActionType {
    LOCK_SCREEN,
    SYSTEM_POWER_DIALOG,
    RESTART,
    POWER_OFF,
    EMERGENCY,
    SCREENSHOT,
    QUICK_SETTINGS,
    SOUND_MODE,
    OPEN_APP
}

data class PowerActionItem(
    val type: ActionType,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color
)

@Composable
fun PowerMenuContent(
    isAccessibilityActive: Boolean,
    onDismiss: () -> Unit,
    onActionSelected: (PowerActionItem) -> Unit
) {
    val items = listOf(
        PowerActionItem(
            ActionType.LOCK_SCREEN,
            "Lock Screen",
            "Instantly lock device",
            Icons.Default.Lock,
            Color(0xFF38BDF8)
        ),
        PowerActionItem(
            ActionType.SYSTEM_POWER_DIALOG,
            "Power Dialog",
            "Native reboot/shutdown",
            Icons.Default.PowerSettingsNew,
            Color(0xFFEF4444)
        ),
        PowerActionItem(
            ActionType.RESTART,
            "Restart",
            "Reboot system options",
            Icons.Default.RestartAlt,
            Color(0xFFF59E0B)
        ),
        PowerActionItem(
            ActionType.POWER_OFF,
            "Power Off",
            "Safe shutdown options",
            Icons.Default.PowerOff,
            Color(0xFFDC2626)
        ),
        PowerActionItem(
            ActionType.EMERGENCY,
            "Emergency",
            "Dial SOS assistance",
            Icons.Default.LocalHospital,
            Color(0xFFEC4899)
        ),
        PowerActionItem(
            ActionType.SCREENSHOT,
            "Screenshot",
            "Capture current screen",
            Icons.Default.CameraAlt,
            Color(0xFF10B981)
        ),
        PowerActionItem(
            ActionType.QUICK_SETTINGS,
            "Quick Settings",
            "Expand panel",
            Icons.Default.Settings,
            Color(0xFF8B5CF6)
        ),
        PowerActionItem(
            ActionType.SOUND_MODE,
            "Sound Profile",
            "Cycle ring/vibe/mute",
            Icons.AutoMirrored.Filled.VolumeUp,
            Color(0xFF06B6D4)
        ),
        PowerActionItem(
            ActionType.OPEN_APP,
            "Open App",
            "Virtual Buttons dashboard",
            Icons.Default.Tune,
            Color(0xFF38BDF8)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC0B0F17))
            .clickable(onClick = onDismiss),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clickable(enabled = false) {}, // prevent dismissing when tapping inside
            shape = RoundedCornerShape(28.dp),
            color = Color(0xFF1E2430),
            tonalElevation = 8.dp,
            shadowElevation = 16.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Virtual Power Controls",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFF1F5F9)
                        )
                        Text(
                            text = "Hardware button replacement actions",
                            fontSize = 12.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0xFF334155), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFFF1F5F9),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Accessibility Status Pill
                if (!isAccessibilityActive) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF451A03),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = Color(0xFFFBBF24),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Accessibility Service is inactive. Enable for full hardware actions.",
                                fontSize = 11.sp,
                                color = Color(0xFFFDE68A),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                }

                // Grid of actions
                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(items) { item ->
                        PowerActionCard(
                            item = item,
                            onClick = { onActionSelected(item) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Security Note
                Text(
                    text = "🔒 Standard Android security restricts 3rd-party apps from arbitrary power-offs without native system confirmation.",
                    fontSize = 10.sp,
                    color = Color(0xFF64748B),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 8.dp)
                )
            }
        }
    }
}

@Composable
fun PowerActionCard(
    item: PowerActionItem,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0F172A),
        border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF334155))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(item.accentColor.copy(alpha = 0.15f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = item.title,
                    tint = item.accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFFF8FAFC)
                )
                Text(
                    text = item.subtitle,
                    fontSize = 10.sp,
                    color = Color(0xFF94A3B8),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun ActionExplanationDialog(
    item: PowerActionItem,
    onDismiss: () -> Unit,
    onProceedNative: () -> Unit,
    onAttemptRoot: (String) -> Unit
) {
    val isRestart = (item.type == ActionType.RESTART)
    val actionName = if (isRestart) "Restart" else "Power Off"
    val rootCommand = if (isRestart) "reboot" else "reboot -p"

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = item.icon,
                    contentDescription = null,
                    tint = item.accentColor,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "$actionName Action",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Android OS Security Architecture:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Standard third-party Android apps are strictly forbidden from directly shutting down or rebooting hardware without system privileges (signature or root) to prevent malicious device hijack.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Legitimate Solutions:",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "1. Native System Power Menu: Uses the official Accessibility Service to pop open your device's built-in Restart/Power Off dialog with 1 tap.\n2. Root Access: If your device is rooted, a direct shell command can be executed.",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onProceedNative,
                colors = ButtonDefaults.buttonColors(containerColor = item.accentColor)
            ) {
                Text("Open System Power Menu", color = Color.White)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { onAttemptRoot(rootCommand) }) {
                    Text("Try Root")
                }
                Spacer(modifier = Modifier.width(4.dp))
                TextButton(onClick = onDismiss) {
                    Text("Cancel")
                }
            }
        }
    )
}
