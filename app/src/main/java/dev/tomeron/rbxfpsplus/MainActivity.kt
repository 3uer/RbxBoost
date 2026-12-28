package dev.tomeron.rbxfpsplus

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tomeron.rbxfpsplus.core.FpsConfig
import dev.tomeron.rbxfpsplus.core.GameManagerManager
import dev.tomeron.rbxfpsplus.core.GameManagerStatus
import dev.tomeron.rbxfpsplus.core.RobloxConfigManager
import dev.tomeron.rbxfpsplus.core.RootShell
import kotlinx.coroutines.launch

private val Background = Color(0xFF000000)
private val Panel = Color(0xFF1C1C1E)
private val Tile = Color(0xFF2C2C2E)
private val Accent = Color(0xFF0A84FF)
private val Muted = Color(0xFF8E8E93)
private val Divider = Color(0xFF38383A)
private val Green = Color(0xFF30D158)
private val Red = Color(0xFFFF453A)
private val Orange = Color(0xFFFF9F0A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RbxBoostApp(this@MainActivity) }
    }
}

@androidx.compose.runtime.Composable
private fun RbxBoostApp(context: Context) {
    val manager = remember(context) { RobloxConfigManager(context) }
    val gameManager = remember(context) { GameManagerManager(context) }
    val scope = rememberCoroutineScope()
    var fps by remember { mutableIntStateOf(120) }
    var rootReady by remember { mutableStateOf<Boolean?>(null) }
    var robloxInstalled by remember { mutableStateOf<Boolean?>(null) }
    var gameStatus by remember { mutableStateOf<GameManagerStatus?>(null) }
    var busy by remember { mutableStateOf(false) }
    var statusText by remember { mutableStateOf("Checking…") }
    var statusColor by remember { mutableStateOf(Muted) }

    fun refresh() {
        scope.launch {
            busy = true
            try {
                rootReady = RootShell.isRootAvailable()
                val appStatus = if (rootReady == true) manager.inspect() else null
                robloxInstalled = appStatus?.appInstalled
                gameStatus = if (robloxInstalled == true) gameManager.inspect() else null
                when {
                    rootReady != true -> {
                        statusText = "Root access required"
                        statusColor = Orange
                    }
                    robloxInstalled != true -> {
                        statusText = "Roblox not installed"
                        statusColor = Red
                    }
                    gameStatus?.fpsOverride != null -> {
                        statusText = "${gameStatus?.currentMode ?: "Ready"} · ${gameStatus?.fpsOverride} FPS"
                        statusColor = Green
                    }
                    else -> {
                        statusText = "Ready"
                        statusColor = Green
                    }
                }
            } catch (failure: Exception) {
                statusText = failure.message ?: "Check failed"
                statusColor = Red
            } finally {
                busy = false
            }
        }
    }

    fun applySelectedFps() {
        scope.launch {
            busy = true
            try {
                if (!RootShell.isRootAvailable()) {
                    rootReady = false
                    statusText = "Root access denied"
                    statusColor = Red
                } else {
                    val result = gameManager.apply(fps)
                    gameStatus = gameManager.inspect()
                    statusText = if (result.success) "Applied · $fps FPS" else
                        result.stderr.ifBlank { result.stdout }.ifBlank { "Apply failed" }
                    statusColor = if (result.success) Green else Red
                }
            } catch (failure: Exception) {
                statusText = failure.message ?: "Apply failed"
                statusColor = Red
            } finally {
                busy = false
            }
        }
    }

    fun restoreOriginal() {
        scope.launch {
            busy = true
            try {
                val result = gameManager.restore()
                gameStatus = gameManager.inspect()
                statusText = if (result.success) "Default restored" else
                    result.stderr.ifBlank { result.stdout }.ifBlank { "Restore failed" }
                statusColor = if (result.success) Green else Red
            } catch (failure: Exception) {
                statusText = failure.message ?: "Restore failed"
                statusColor = Red
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Background,
        surface = Panel,
        primary = Accent,
        onBackground = Color.White,
        onSurface = Color.White
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Box(modifier = Modifier.fillMaxSize().padding(horizontal = 24.dp, vertical = 18.dp)) {
                IconButton(
                    onClick = { refresh() },
                    enabled = !busy,
                    modifier = Modifier.align(Alignment.TopEnd).size(42.dp)
                ) {
                    if (busy) CircularProgressIndicator(
                        modifier = Modifier.size(19.dp),
                        strokeWidth = 2.dp,
                        color = Accent
                    ) else Icon(
                        Icons.Outlined.Refresh,
                        contentDescription = "Refresh",
                        tint = Muted
                    )
                }

                Column(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            fps.toString(),
                            color = Color.White,
                            fontSize = 76.sp,
                            lineHeight = 80.sp,
                            fontWeight = FontWeight.Light,
                            letterSpacing = (-4).sp
                        )
                        Text(
                            "FPS",
                            color = Accent,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        FpsConfig.supportedValues.forEach { value ->
                            val selected = fps == value
                            Surface(
                                modifier = Modifier.weight(1f).height(54.dp)
                                    .clip(RoundedCornerShape(15.dp))
                                    .clickable(enabled = !busy) { fps = value },
                                color = if (selected) Accent else Tile,
                                shape = RoundedCornerShape(15.dp),
                                border = if (selected) null else BorderStroke(1.dp, Divider)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        value.toString(),
                                        color = Color.White,
                                        fontSize = 17.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { applySelectedFps() },
                        enabled = !busy && rootReady == true && robloxInstalled == true &&
                            gameStatus?.customModeAvailable == true,
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Accent,
                            disabledContainerColor = Tile
                        )
                    ) {
                        Text("Apply", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = { restoreOriginal() },
                        enabled = !busy && rootReady == true && robloxInstalled == true &&
                            gameStatus?.restoreAvailable == true,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, Divider)
                    ) {
                        Text("Restore", color = Color(0xFFE5E5EA), fontSize = 15.sp)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(modifier = Modifier.size(7.dp), shape = CircleShape, color = statusColor) {}
                        Spacer(Modifier.width(8.dp))
                        Text(statusText, color = Muted, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}
