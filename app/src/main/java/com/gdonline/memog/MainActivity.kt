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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.weight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rhythmcache.adb.AdbClient
import io.github.rhythmcache.adb.FileKeyProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Forest = Color(0xFF123B2B)
private val ForestLight = Color(0xFF1D6044)
private val Mint = Color(0xFF8FE0B2)
private val Background = Color(0xFF081610)
private val Panel = Color(0xFF10251B)
private val Muted = Color(0xFFA8B9AE)
private val Warning = Color(0xFFFFC078)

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
                modifier = Modifier.fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 26.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("MemoG", fontSize = 32.sp, fontWeight = FontWeight.Bold, color = Mint)
                    Text("ANDROID SYSTEM SERVICE", fontSize = 11.sp, color = Muted, letterSpacing = 2.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Service", "ADB", "Permissions", "Modules", "Logs").forEach { tab ->
                        Button(
                            onClick = { selectedTab = tab },
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 7.dp, vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (selectedTab == tab) ForestLight else Panel,
                                contentColor = if (selectedTab == tab) Mint else Muted
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(tab.take(4), fontSize = 10.sp)
                        }
                    }
                }
                when (selectedTab) {
                    "Service" -> ServiceScreen()
                    "ADB" -> AdbScreen()
                    "Permissions" -> InfoScreen("Permissions", "Здесь появится список разрешений, которые MemoG запросит у пользователя.")
                    "Modules" -> InfoScreen("Modules", "Здесь будут отображаться подключаемые модули MemoG.")
                    else -> InfoScreen("Logs", "Здесь появятся результаты подключений и события сервиса.")
                }
                Text("MemoG  •  v0.2.0  •  ADB over Wi-Fi prototype", color = Muted, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun ServiceScreen() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("SERVICE STATUS", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            Text("Not started", color = Warning, fontSize = 22.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "Интерфейс готов. Следующий этап — отдельный процесс MemoG с Binder API. Сейчас добавлена проверка ADB-подключения по сети.",
                color = Muted, fontSize = 13.sp, lineHeight = 19.sp
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("QUICK OVERVIEW", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            OverviewRow("ADB transport", "Wi-Fi / TCP")
            OverviewRow("Default port", "5555")
            OverviewRow("Service", "Not running")
        }
    }
}

@Composable
private fun AdbScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf("") }
    var portText by remember { mutableStateOf("5555") }
    var connecting by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Не подключено") }
    var details by remember { mutableStateOf("Укажи IP-адрес устройства и порт ADB TCP.") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ADB OVER WI-FI", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.4.sp)
            Text("Подключение по IP и порту", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            OutlinedTextField(
                value = host,
                onValueChange = { host = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("IP-адрес, например 192.168.1.20") },
                singleLine = true
            )
            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it.filter(Char::isDigit).take(5) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Порт ADB") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Button(
                onClick = {
                    val port = portText.toIntOrNull()
                    if (host.isBlank() || port == null || port !in 1..65535) {
                        status = "Проверь адрес и порт"
                        details = "Нужен корректный IP-адрес и порт от 1 до 65535."
                    } else {
                        connecting = true
                        status = "Подключение…"
                        details = "MemoG проверяет ADB и запрашивает модель устройства."
                        scope.launch {
                            try {
                                val model = withContext(Dispatchers.IO) {
                                    val keyProvider = FileKeyProvider(File(context.filesDir, "adbkey"))
                                    AdbClient.connectTcp(
                                        host = host,
                                        port = port,
                                        keyProvider = keyProvider,
                                        handshakeTimeoutMs = 12000
                                    ).use { client ->
                                        val result = client.shell("getprop ro.product.model")
                                        if (!result.isSuccess) error(result.stderrText.ifBlank { "ADB shell command failed" })
                                        result.stdoutText.trim().ifBlank { "Android device" }
                                    }
                                }
                                status = "ADB доступен"
                                details = "Устройство ответило: $model. Проверка соединения завершена."
                            } catch (error: Exception) {
                                status = "Не удалось подключиться"
                                details = error.message?.take(220) ?: "Проверь IP, порт и разрешение отладки на устройстве."
                            } finally {
                                connecting = false
                            }
                        }
                    }
                },
                enabled = !connecting,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ForestLight, contentColor = Mint),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(if (connecting) "ПОДКЛЮЧЕНИЕ…" else "ПРОВЕРИТЬ ADB")
            }
            Text(status, color = if (status == "ADB доступен") Mint else Warning, fontWeight = FontWeight.SemiBold)
            Text(details, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ВАЖНО", color = Warning, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.3.sp)
            Text(
                "Этот режим работает, только если ADB уже слушает сеть на указанном порту и устройство разрешило ключ MemoG. Часто используется порт 5555, но он не включён автоматически на каждом телефоне.",
                color = Muted, fontSize = 13.sp, lineHeight = 19.sp
            )
            Text(
                "Используй ADB только в своей доверенной локальной сети. Классический TCP ADB не шифрует трафик. Эта версия проверяет соединение, но ещё не запускает полноценный MemoG-сервис.",
                color = Muted, fontSize = 12.sp, lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun OverviewRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = Muted, fontSize = 14.sp)
        Text(value, color = Color(0xFFEAF4ED), fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun InfoScreen(title: String, description: String) {
    Column(
        modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(title, fontSize = 21.sp, fontWeight = FontWeight.SemiBold)
        Text(description, color = Muted, fontSize = 14.sp, lineHeight = 20.sp)
    }
}
