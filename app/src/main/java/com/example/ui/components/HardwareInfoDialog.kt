package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun HardwareInfoDialog(onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Android Architecture & APIs",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                InfoSection(
                    title = "1. Volume Up / Down (+ / −)",
                    badge = "Standard API",
                    badgeColor = Color(0xFF10B981),
                    content = "Uses Android's official AudioManager APIs (ADJUST_RAISE and ADJUST_LOWER). Operates seamlessly without special permissions and strictly adheres to system audio volume bounds."
                )

                InfoSection(
                    title = "2. Lock Screen (🔒)",
                    badge = "Accessibility / Device Admin",
                    badgeColor = Color(0xFF38BDF8),
                    content = "Uses the legitimate Accessibility Service API (GLOBAL_ACTION_LOCK_SCREEN on Android 9+) or Device Admin API (lockNow on older Android). It simulates pressing the physical lock key without any dangerous modifications."
                )

                InfoSection(
                    title = "3. Power Off & Restart (⏻ / 🔄)",
                    badge = "System Power Dialog",
                    badgeColor = Color(0xFFF59E0B),
                    content = "To protect users against rogue apps shutting down or rebooting devices silently, Android security restricts direct power-offs to system apps. Virtual Buttons triggers the official native Android Power Dialog (GLOBAL_ACTION_POWER_DIALOG) with one tap."
                )

                InfoSection(
                    title = "4. Draw Over Other Apps",
                    badge = "Overlay Window",
                    badgeColor = Color(0xFF8B5CF6),
                    content = "Uses SYSTEM_ALERT_WINDOW to position the movable virtual widget always on top of your apps. Low RAM footprint with zero polling or battery drain."
                )

                InfoSection(
                    title = "5. Battery & Resource Optimization",
                    badge = "Zero Drain",
                    badgeColor = Color(0xFF10B981),
                    content = "The overlay view listens exclusively to touch events and does not perform background loops, network requests, or heavy computations."
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8))
            ) {
                Text("Got It", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun InfoSection(
    title: String,
    badge: String,
    badgeColor: Color,
    content: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFF1E2430),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFFF1F5F9)
                )
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = badgeColor.copy(alpha = 0.2f)
                ) {
                    Text(
                        text = badge,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = content,
                fontSize = 12.sp,
                color = Color(0xFF94A3B8),
                lineHeight = 16.sp
            )
        }
    }
}
