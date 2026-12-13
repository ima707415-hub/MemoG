package com.gdonline.memog

import android.os.Bundle
import android.content.Context
import android.content.Intent
import android.app.Service
import android.app.NotificationChannel
import android.app.NotificationManager
import android.os.IBinder
import android.os.Build
import android.app.PendingIntent
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.pm.PackageManager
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.rhythmcache.adb.AdbClient
import io.github.rhythmcache.adb.FileKeyProvider
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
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
                    Text("ANDROID SERVICE MANAGER", fontSize = 11.sp, color = Muted, letterSpacing = 2.sp)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("Service", "Pair", "Permissions", "Modules", "Logs").forEach { tab ->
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
                    "Pair" -> AdbScreen()
                    "Permissions" -> InfoScreen("Permissions", "Здесь появится список разрешений, которые MemoG запросит у пользователя.")
                    "Modules" -> InfoScreen("Modules", "Здесь будут отображаться подключаемые модули MemoG.")
                    else -> InfoScreen("Logs", "Здесь появятся результаты подключений и события сервиса.")
                }
                Text("MemoG  •  v0.4.0", color = Muted, fontSize = 11.sp)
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
                "Интерфейс готов. Подключение устройства выполняется по коду сопряжения Android. Binder-сервис MemoG пока не реализован.",
                color = Muted, fontSize = 13.sp, lineHeight = 19.sp
            )
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("QUICK OVERVIEW", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            OverviewRow("Подключение", "Код сопряжения")
            OverviewRow("Default port", "5555")
            OverviewRow("Service", "Not running")
        }
    }
}

@Composable
private fun AdbScreen() {
    val context = LocalContext.current
    var status by remember { mutableStateOf("Ожидание кода") }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            showPairingCodeNotification(context)
            status = "Уведомление готово"
        } else {
            status = "Разреши уведомления MemoG в настройках Android"
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("MEMOG PAIRING", color = Mint, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("Ввод кода через уведомление", fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
            Text("Сначала открой системное окно Android «Сопряжение устройства с помощью кода». Затем нажми кнопку ниже. MemoG покажет уведомление с полем быстрого ответа — введи код прямо в уведомлении, не возвращаясь в MemoG.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                    ) {
                        permissionLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        showPairingCodeNotification(context)
                        status = "Уведомление готово"
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = ForestLight, contentColor = Mint),
                shape = RoundedCornerShape(14.dp)
            ) { Text("ПОКАЗАТЬ УВЕДОМЛЕНИЕ") }
            Text(status, color = Mint, fontWeight = FontWeight.SemiBold)
        }
        Column(
            modifier = Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("КАК ИСПОЛЬЗОВАТЬ", color = Warning, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("1. Открой системное окно сопряжения Android и оставь его открытым.\n2. Вернись в MemoG один раз и нажми «Показать уведомление».\n3. Потяни шторку уведомлений и нажми «Ответить» у MemoG.\n4. Введи шесть цифр. Сопряжение продолжится в фоне.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
            Text("MemoG пока проверяет ADB-подключение. Собственный Binder-сервис ещё не реализован.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
        }
    }
}

private const val PAIRING_CHANNEL_ID = "memog_pairing"
private const val PAIRING_NOTIFICATION_ID = 7401
private const val PAIRING_REPLY_KEY = "memog_pairing_code"
private const val PAIRING_ACTION = "com.gdonline.memog.PAIRING_REPLY"

private fun showPairingCodeNotification(context: Context) {
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        manager.createNotificationChannel(
            NotificationChannel(PAIRING_CHANNEL_ID, "MemoG pairing", NotificationManager.IMPORTANCE_HIGH)
        )
    }
    val replyIntent = Intent(context, PairingReplyReceiver::class.java).setAction(PAIRING_ACTION)
    val pendingIntent = PendingIntent.getBroadcast(
        context, 7401, replyIntent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
    )
    val remoteInput = RemoteInput.Builder(PAIRING_REPLY_KEY)
        .setLabel("Шестизначный код")
        .build()
    val notification = NotificationCompat.Builder(context, PAIRING_CHANNEL_ID)
        .setSmallIcon(android.R.drawable.stat_notify_sync)
        .setContentTitle("MemoG — ввести код сопряжения")
        .setContentText("Нажми «Ответить» и введи шесть цифр из системного окна Android.")
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setAutoCancel(false)
        .addAction(
            NotificationCompat.Action.Builder(
                android.R.drawable.ic_menu_send,
                "Ответить",
                pendingIntent
            ).addRemoteInput(remoteInput).setAllowGeneratedReplies(false).build()
        )
        .build()
    NotificationManagerCompat.from(context).notify(PAIRING_NOTIFICATION_ID, notification)
}

class PairingReplyReceiver : android.content.BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PAIRING_ACTION) return
        val code = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(PAIRING_REPLY_KEY)?.toString()?.filter(Char::isDigit)?.take(6)
        if (code?.length != 6) return
        val serviceIntent = Intent(context, PairingService::class.java).putExtra(PAIRING_REPLY_KEY, code)
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}

class PairingService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val code = intent?.getStringExtra(PAIRING_REPLY_KEY)
        if (code?.length != 6) {
            stopSelf(startId)
            return START_NOT_STICKY
        }
        startForeground(
            PAIRING_NOTIFICATION_ID,
            NotificationCompat.Builder(this, PAIRING_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_notify_sync)
                .setContentTitle("MemoG — выполняется сопряжение")
                .setContentText("Ищем службу сопряжения Android…")
                .setOngoing(true)
                .build()
        )
        serviceScope.launch {
            val resultText = try {
                val keyProvider = FileKeyProvider(File(filesDir, "adbkey"))
                val pairing = discoverAdbService(this@PairingService, "_adb-tls-pairing._tcp.")
                val pairResult = AdbClient.pairTls(
                    host = pairing.first,
                    port = pairing.second,
                    pairingCode = code,
                    keyProvider = keyProvider
                )
                if (!pairResult.isSuccess) error("Сопряжение отклонено. Проверь код и попробуй снова.")
                val connection = discoverAdbService(this@PairingService, "_adb-tls-connect._tcp.")
                AdbClient.connectTls(
                    host = connection.first,
                    port = connection.second,
                    keyProvider = keyProvider,
                    handshakeTimeoutMs = 15000
                ).use { client ->
                    val response = client.shell("getprop ro.product.model")
                    if (!response.isSuccess) error(response.stderrText.ifBlank { "ADB shell command failed" })
                    "Подключено: " + response.stdoutText.trim().ifBlank { "Android device" }
                }
            } catch (error: Exception) {
                "Ошибка: " + (error.message ?: "Не удалось выполнить сопряжение").take(180)
            }
            NotificationManagerCompat.from(this@PairingService).notify(
                PAIRING_NOTIFICATION_ID,
                NotificationCompat.Builder(this@PairingService, PAIRING_CHANNEL_ID)
                    .setSmallIcon(android.R.drawable.stat_notify_sync)
                    .setContentTitle("MemoG — результат сопряжения")
                    .setContentText(resultText)
                    .setAutoCancel(true)
                    .build()
            )
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf(startId)
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        serviceScope.cancel()
        super.onDestroy()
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
