package com.gdonline.memog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Forest = Color(0xFF123B2B)
private val ForestLight = Color(0xFF1D6044)
private val Mint = Color(0xFF8FE0B2)
private val Background = Color(0xFF081610)
private val Panel = Color(0xFF10251B)
private val Muted = Color(0xFFA8B9AE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MemoGApp() }
    }
}

@Composable
private fun MemoGApp() {
    var selectedTab by remember { mutableStateOf("Service") }
    MaterialTheme(colorScheme = darkColorScheme(
        primary = Mint,
        secondary = ForestLight,
        background = Background,
        surface = Panel,
        onPrimary = Background,
        onBackground = Color(0xFFEAF4ED),
        onSurface = Color(0xFFEAF4ED)
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 28.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("MemoG", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Mint)
                    Text("ANDROID SYSTEM SERVICE", fontSize = 11.sp, color = Muted, letterSpacing = 2.sp)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Service", "Permissions", "Modules", "Logs").forEach { tab ->
                        Button(
                            onClick = { selectedTab = tab },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedTab == tab) ForestLight else Panel,
                                contentColor = if (selectedTab == tab) Mint else Muted
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tab.take(4), fontSize = 11.sp)
                        }
                    }
                }

                when (selectedTab) {
                    "Service" -> ServiceScreen()
                    "Permissions" -> InfoScreen("Permissions", "Permission controls will appear here.")
                    "Modules" -> InfoScreen("Modules", "MemoG modules will appear here.")
                    else -> InfoScreen("Logs", "Service events and diagnostics will appear here.")
                }
                Spacer(modifier = Modifier.weight(1f))
                Text("MemoG  •  v0.1.0  •  Prototype", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ServiceScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Panel, RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("SERVICE STATUS", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
                Spacer(Modifier.weight(1f))
                Text("NOT RUNNING", color = Color(0xFFFFC078), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Text("Service is not connected", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "The dashboard UI is ready. The Android service will be added in a later development step.",
                color = Muted,
                fontSize = 13.sp,
                lineHeight = 19.sp
            )
            Button(
                onClick = { },
                enabled = false,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = Forest,
                    disabledContentColor = Muted
                ),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("START SERVICE  •  COMING SOON")
            }
        }

        Column(
            modifier = Modifier.fillMaxWidth()
                .background(Panel, RoundedCornerShape(22.dp))
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("QUICK OVERVIEW", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            OverviewRow("Connection", "Not connected")
            OverviewRow("Active modules", "0")
            OverviewRow("Android API", "26+")
        }
    }
}

@Composable
private fun OverviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, color = Color(0xFFEAF4ED), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun InfoScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxWidth()
            .background(Panel, RoundedCornerShape(22.dp))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Text(description, color = Muted, fontSize = 14.sp)
    }
}
