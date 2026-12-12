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
                Text("MemoG  •  v0.3.0  •  Wireless ADB pairing", color = Muted, fontSize = 11.sp)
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
    var pairingPortText by remember { mutableStateOf("") }
    var connectPortText by remember { mutableStateOf("") }
    var pairingCode by remember { mutableStateOf("") }
    var connecting by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Не сопряжено") }
    var details by remember { mutableStateOf("Включи «Беспроводную отладку» и открой «Сопряжение с помощью кода» на этом телефоне.") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ANDROID WIRELESS DEBUGGING", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Сопряжение по коду", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Введи данные из окна «Сопряжение устройства с помощью кода». Телефон и MemoG должны быть в одной Wi-Fi-сети.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            OutlinedTextField(
                value = host,
                onValueChange = { host = it.trim() },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("IP-адрес телефона") },
                singleLine = true
            )
            OutlinedTextField(
                value = pairingPortText,
                onValueChange = { pairingPortText = it.filter(Char::isDigit).take(5) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Порт сопряжения из окна с кодом") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = pairingCode,
                onValueChange = { pairingCode = it.filter(Char::isDigit).take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Шестизначный код") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            OutlinedTextField(
                value = connectPortText,
                onValueChange = { connectPortText = it.filter(Char::isDigit).take(5) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Порт беспроводной отладки") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Button(
                onClick = {
                    val pairingPort = pairingPortText.toIntOrNull()
                    val connectPort = connectPortText.toIntOrNull()
                    if (host.isBlank() || pairingPort == null || pairingPort !in 1..65535 || connectPort == null || connectPort !in 1..65535 || pairingCode.length != 6) {
                        status = "Проверь данные"
                        details = "Нужны IP, оба порта и ровно 6 цифр кода. Порты показаны в настройках беспроводной отладки."
                    } else {
                        connecting = true
                        status = "Сопряжение…"
                        details = "MemoG выполняет TLS-сопряжение. Не закрывай это окно."
                        val targetHost = host
                        val targetPairingPort = pairingPort!!
                        val targetConnectPort = connectPort!!
                        val targetCode = pairingCode
                        scope.launch {
                            try {
                                val model = withContext(Dispatchers.IO) {
                                    val keyProvider = FileKeyProvider(File(context.filesDir, "adbkey"))
                                    val pairResult = AdbClient.pairTls(
                                        host = targetHost,
                                        port = targetPairingPort,
                                        pairingCode = targetCode,
                                        keyProvider = keyProvider
                                    )
                                    if (!pairResult.isSuccess) error("Сопряжение отклонено. Проверь код и порт сопряжения.")
                                    AdbClient.connectTls(
                                        host = targetHost,
                                        port = targetConnectPort,
                                        keyProvider = keyProvider,
                                        handshakeTimeoutMs = 15000
                                    ).use { client ->
                                        val result = client.shell("getprop ro.product.model")
                                        if (!result.isSuccess) error(result.stderrText.ifBlank { "ADB shell command failed" })
                                        result.stdoutText.trim().ifBlank { "Android device" }
                                    }
                                }
                                status = "Сопряжение и подключение успешны"
                                details = "Устройство ответило: $model. Ключ MemoG сохранён на устройстве."
                            } catch (error: Exception) {
                                status = "Не удалось подключиться"
                                details = error.message?.take(240) ?: "Проверь IP, порты, код и состояние беспроводной отладки."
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
                Text(if (connecting) "СОПРЯЖЕНИЕ…" else "СОПРЯЧЬ И ПОДКЛЮЧИТЬСЯ")
            }
            Text(status, color = if (status == "Сопряжение и подключение успешны") Mint else Warning, fontWeight = FontWeight.SemiBold)
            Text(details, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ГДЕ ВЗЯТЬ ДАННЫЕ", color = Warning, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Настройки → Для разработчиков → Беспроводная отладка → «Сопряжение устройства с помощью кода». IP, порт сопряжения и шестизначный код находятся в этом окне.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Text("Порт подключения — отдельный: вернись на главный экран «Беспроводная отладка» и возьми порт из строки IP-адрес и порт. Он не совпадает с портом сопряжения.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Text("Сейчас MemoG выполняет TLS-сопряжение и проверяет ADB-команду. Это ещё не полноценный фоновый Binder-сервис.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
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
