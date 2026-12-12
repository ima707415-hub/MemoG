package com.gdonline.memog

import android.os.Bundle
import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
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
import kotlinx.coroutines.withTimeout
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine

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
    var pairingCode by remember { mutableStateOf("") }
    var connecting by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("Не сопряжено") }
    var details by remember { mutableStateOf("Введи шестизначный код из системного окна сопряжения. MemoG найдёт адрес и порты автоматически.") }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("MEMOG PAIRING", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Подключение по коду", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Введи только шесть цифр. Адрес устройства и оба порта MemoG обнаружит автоматически в локальной Wi-Fi-сети.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            OutlinedTextField(
                value = pairingCode,
                onValueChange = { pairingCode = it.filter(Char::isDigit).take(6) },
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Шестизначный код") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
            Button(
                onClick = {
                    if (pairingCode.length != 6) {
                        status = "Нужны 6 цифр"
                        details = "Введи полный код из системного окна сопряжения."
                    } else {
                        connecting = true
                        status = "Поиск устройства…"
                        details = "MemoG ищет службу сопряжения в локальной сети."
                        val targetCode = pairingCode
                        scope.launch {
                            try {
                                val model = withContext(Dispatchers.IO) {
                                    val keyProvider = FileKeyProvider(File(context.filesDir, "adbkey"))
                                    val pairing = discoverAdbService(context, "_adb-tls-pairing._tcp.")
                                    val pairResult = AdbClient.pairTls(
                                        host = pairing.first,
                                        port = pairing.second,
                                        pairingCode = targetCode,
                                        keyProvider = keyProvider
                                    )
                                    if (!pairResult.isSuccess) error("Сопряжение отклонено. Проверь шестизначный код.")
                                    val connection = discoverAdbService(context, "_adb-tls-connect._tcp.")
                                    AdbClient.connectTls(
                                        host = connection.first,
                                        port = connection.second,
                                        keyProvider = keyProvider,
                                        handshakeTimeoutMs = 15000
                                    ).use { client ->
                                        val result = client.shell("getprop ro.product.model")
                                        if (!result.isSuccess) error(result.stderrText.ifBlank { "ADB shell command failed" })
                                        result.stdoutText.trim().ifBlank { "Android device" }
                                    }
                                }
                                status = "Подключение успешно"
                                details = "Устройство ответило: $model. Ключ MemoG сохранён."
                            } catch (error: Exception) {
                                status = "Не удалось подключиться"
                                details = error.message?.take(240) ?: "Не найдено устройство или сопряжение не удалось. Убедись, что окно с кодом открыто и оба устройства в одной сети."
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
                Text(if (connecting) "ПОДКЛЮЧЕНИЕ…" else "СОПРЯЧЬ")
            }
            Text(status, color = if (status == "Подключение успешно") Mint else Warning, fontWeight = FontWeight.SemiBold)
            Text(details, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ВАЖНО", color = Warning, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Для сопряжения Android должен показывать системное окно с шестизначным кодом. MemoG автоматически ищет опубликованные службы сопряжения и подключения; вручную вводить IP-адрес или порты не нужно.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Text("Сейчас приложение проверяет ADB-команду. Полноценный фоновый Binder-сервис MemoG ещё не реализован.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

private suspend fun discoverAdbService(context: Context, serviceType: String): Pair<String, Int> =
    withTimeout(20_000) {
        suspendCancellableCoroutine { continuation ->
            val nsd = context.getSystemService(Context.NSD_SERVICE) as NsdManager
            lateinit var discoveryListener: NsdManager.DiscoveryListener
            var resolving = false

            discoveryListener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) = Unit

                override fun onServiceFound(service: NsdServiceInfo) {
                    if (resolving || service.serviceType != serviceType) return
                    resolving = true
                    nsd.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(info: NsdServiceInfo, errorCode: Int) {
                            resolving = false
                        }

                        override fun onServiceResolved(info: NsdServiceInfo) {
                            val address = info.host?.hostAddress
                            if (!address.isNullOrBlank() && info.port in 1..65535 && continuation.isActive) {
                                continuation.resume(address to info.port)
                            } else if (continuation.isActive) {
                                continuation.resumeWithException(IllegalStateException("Служба найдена, но адрес недоступен."))
                            }
                            runCatching { nsd.stopServiceDiscovery(discoveryListener) }
                        }
                    })
                }

                override fun onServiceLost(service: NsdServiceInfo) = Unit

                override fun onDiscoveryStopped(serviceType: String) = Unit

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    runCatching { nsd.stopServiceDiscovery(this) }
                    if (continuation.isActive) continuation.resumeWithException(
                        IllegalStateException("Не удалось запустить поиск устройств (код $errorCode).")
                    )
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
            }

            continuation.invokeOnCancellation {
                runCatching { nsd.stopServiceDiscovery(discoveryListener) }
            }
            nsd.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discoveryListener)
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
