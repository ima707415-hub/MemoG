package com.gdonline.ggos

import android.content.Intent
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap

private val GGGreen = Color(0xFF39F500)
private val GGBlack = Color(0xFF071006)
private val GGPanel = Color(0xFF10230D)

class GGHomeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = GGBlack,
                background = GGGreen,
                surface = GGPanel,
                onPrimary = GGGreen,
                onBackground = GGBlack,
                onSurface = Color.White
            )) {
                GGHomeScreen(
                    loadApps = { launcherApps() },
                    openApp = { packageName -> launchPackage(packageName) }
                )
            }
        }
    }

    private fun launcherApps(): List<LauncherApp> {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        return packageManager.queryIntentActivities(intent, 0)
            .mapNotNull { info ->
                val packageName = info.activityInfo?.packageName ?: return@mapNotNull null
                if (packageName == packageNameForThisApp()) return@mapNotNull null
                val drawable = info.loadIcon(packageManager)
                LauncherApp(
                    packageName = packageName,
                    label = info.loadLabel(packageManager).toString(),
                    icon = drawable.toBitmap(144, 144).asImageBitmap()
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }

    private fun packageNameForThisApp() = packageName

    private fun launchPackage(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
    }
}

private data class LauncherApp(
    val packageName: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.ImageBitmap
)

@Composable
private fun GGHomeScreen(
    loadApps: () -> List<LauncherApp>,
    openApp: (String) -> Unit
) {
    val apps = remember { mutableStateListOf<LauncherApp>() }
    LaunchedEffect(Unit) {
        apps.clear()
        apps.addAll(loadApps())
    }

    Surface(modifier = Modifier.fillMaxSize(), color = GGGreen) {
        Column(
            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column {
                    Text("GG OS", color = GGBlack, fontSize = 34.sp, fontWeight = FontWeight.Black)
                    Text("GREEN EDITION  •  1.0", color = GGBlack, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Text("777", color = GGBlack, fontSize = 20.sp, fontWeight = FontWeight.Black)
            }

            Spacer(modifier = Modifier.size(8.dp))
            Text("ПРИЛОЖЕНИЯ", color = GGBlack, fontSize = 12.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)

            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                items(apps, key = { it.packageName }) { app ->
                    Column(
                        modifier = Modifier.clickable { openApp(app.packageName) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Image(
                            painter = BitmapPainter(app.icon),
                            contentDescription = app.label,
                            modifier = Modifier.size(52.dp).clip(RoundedCornerShape(15.dp))
                        )
                        Text(
                            app.label,
                            color = GGBlack,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(24.dp))
                    .background(GGPanel)
                    .padding(vertical = 14.dp, horizontal = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                listOf("GG", "PHONE", "CAM").forEach { label ->
                    Box(
                        modifier = Modifier.size(48.dp).clip(CircleShape)
                            .background(GGGreen.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(label, color = GGGreen, fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
        }
    }
}
