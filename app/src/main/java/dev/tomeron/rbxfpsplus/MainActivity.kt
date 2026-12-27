package dev.tomeron.rbxfpsplus

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tomeron.rbxfpsplus.core.ConfigStatus
import dev.tomeron.rbxfpsplus.core.FpsConfig
import dev.tomeron.rbxfpsplus.core.RobloxConfigManager
import dev.tomeron.rbxfpsplus.core.RootShell
import kotlinx.coroutines.launch

private val Background = Color(0xFF000000)
private val SurfaceColor = Color(0xFF1C1C1E)
private val Elevated = Color(0xFF2C2C2E)
private val Accent = Color(0xFF0A84FF)
private val Secondary = Color(0xFF8E8E93)
private val DividerColor = Color(0xFF38383A)
private val Success = Color(0xFF30D158)
private val Warning = Color(0xFFFF9F0A)
private val Danger = Color(0xFFFF453A)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RbxBoostApp(this@MainActivity) }
    }
}

@androidx.compose.runtime.Composable
private fun RbxBoostApp(context: Context) {
    val manager = remember(context) { RobloxConfigManager(context) }
    val scope = rememberCoroutineScope()
    var fps by remember { mutableIntStateOf(120) }
    var rootReady by remember { mutableStateOf<Boolean?>(null) }
    var status by remember { mutableStateOf<ConfigStatus?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Checking device…") }
    var messageIsError by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            busy = true
            try {
                rootReady = RootShell.isRootAvailable()
                status = if (rootReady == true) manager.inspect() else null
                messageIsError = rootReady != true || status?.appInstalled == false
                message = when {
                    rootReady != true -> "Grant root access to RbxBoost."
                    status?.appInstalled == false -> "Roblox is not installed."
                    status?.dataDir == null -> status?.detail ?: "Roblox data directory unavailable."
                    status?.configuredFps != null -> "Configured: ${status?.configuredFps} FPS."
                    else -> "Ready. No changes applied."
                }
            } catch (failure: Exception) {
                message = failure.message ?: "Diagnostics failed."
                messageIsError = true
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
                    message = "Root access denied. No files changed."
                    messageIsError = true
                } else {
                    val result = manager.apply(fps)
                    message = if (result.success) {
                        "Configuration saved. Roblox may ignore this setting."
                    } else {
                        result.stderr.ifBlank { result.stdout }.ifBlank { "Could not save configuration." }
                    }
                    messageIsError = !result.success
                    status = manager.inspect()
                }
            } catch (failure: Exception) {
                message = failure.message ?: "Unexpected write error."
                messageIsError = true
            } finally {
                busy = false
            }
        }
    }

    fun restoreOriginal() {
        scope.launch {
            busy = true
            try {
                val result = manager.restore()
                message = when {
                    result.success && result.stdout.contains("RESTORED_BACKUP") -> "Original settings restored."
                    result.success && result.stdout.contains("REMOVED_CREATED_FILE") -> "RbxBoost configuration removed."
                    result.success -> "Done."
                    else -> result.stderr.ifBlank { result.stdout }.ifBlank { "Restore failed." }
                }
                messageIsError = !result.success
                status = manager.inspect()
            } catch (failure: Exception) {
                message = failure.message ?: "Restore failed."
                messageIsError = true
            } finally {
                busy = false
            }
        }
    }

    LaunchedEffect(Unit) { refresh() }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Background,
            surface = SurfaceColor,
            primary = Accent,
            onBackground = Color.White,
            onSurface = Color.White,
            secondary = Success
        )
    ) {
        Surface(modifier = Modifier.fillMaxSize(), color = Background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(22.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "RbxBoost",
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.1).sp,
                            modifier = Modifier.weight(1f)
                        )
                        Text("BETA", color = Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                    Text(
                        "ROBLOX  /  PERFORMANCE",
                        color = Secondary,
                        fontSize = 11.sp,
                        letterSpacing = 1.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("DEVICE")
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, DividerColor)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(17.dp),
                            verticalArrangement = Arrangement.spacedBy(13.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                StatusDot(rootReady == true, rootReady == false)
                                Spacer(Modifier.width(9.dp))
                                Text(
                                    when (rootReady) {
                                        true -> "Root access"
                                        false -> "Root unavailable"
                                        null -> "Checking root…"
                                    },
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (busy) CircularProgressIndicator(
                                    modifier = Modifier.size(17.dp),
                                    strokeWidth = 2.dp,
                                    color = Accent
                                )
                            }
                            HorizontalDivider(color = DividerColor)
                            InfoLine("Roblox", if (status?.appInstalled == true) "Installed" else if (status?.appInstalled == false) "Not found" else "—")
                            InfoLine("Config", status?.configuredFps?.let { "$it FPS" } ?: if (status?.fileExists == true) "File found" else "Not set")
                            InfoLine("Backup", if (status?.backupExists == true) "Available" else "Нет")
                            if (status?.dataDir != null) {
                                Text(
                                    status!!.dataDir!!,
                                    color = Secondary,
                                    fontSize = 10.sp,
                                    lineHeight = 14.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                message,
                                color = if (messageIsError) Warning else Secondary,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                modifier = Modifier.animateContentSize()
                            )
                            OutlinedButton(
                                onClick = { refresh() },
                                enabled = !busy,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(13.dp),
                                border = BorderStroke(1.dp, DividerColor)
                            ) {
                                Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Refresh diagnostics")
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionLabel("FPS")
                    Card(
                        colors = CardDefaults.cardColors(containerColor = SurfaceColor),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, DividerColor)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Target frame rate", color = Secondary, fontSize = 12.sp)
                                    Row(verticalAlignment = Alignment.Bottom) {
                                        Text(
                                            fps.toString(),
                                            color = Color.White,
                                            fontSize = 54.sp,
                                            fontWeight = FontWeight.Light,
                                            letterSpacing = (-2).sp
                                        )
                                        Text(
                                            "FPS",
                                            color = Accent,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(start = 7.dp, bottom = 11.dp)
                                        )
                                    }
                                }
                                Icon(Icons.Outlined.Speed, contentDescription = null, tint = Secondary, modifier = Modifier.size(27.dp))
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                FpsConfig.supportedValues.chunked(3).forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        row.forEach { value ->
                                            val selected = fps == value
                                            Surface(
                                                modifier = Modifier.weight(1f).height(46.dp).clip(RoundedCornerShape(12.dp))
                                                    .clickable(enabled = !busy) { fps = value },
                                                color = if (selected) Accent else Elevated,
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                                    Text(
                                                        value.toString(),
                                                        color = if (selected) Color.White else Color(0xFFE5E5EA),
                                                        fontSize = 15.sp,
                                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = { applySelectedFps() },
                                enabled = !busy && rootReady == true && status?.appInstalled == true && status?.dataDir != null,
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Accent, disabledContainerColor = Elevated)
                            ) {
                                Text("Apply $fps FPS", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                            }

                            OutlinedButton(
                                onClick = { restoreOriginal() },
                                enabled = !busy && rootReady == true && status?.backupExists == true,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, DividerColor)
                            ) {
                                Icon(Icons.Outlined.Restore, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Restore original")
                            }
                        }
                    }
                }

            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun SectionLabel(text: String) {
    Text(text, color = Secondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.2.sp)
}

@androidx.compose.runtime.Composable
private fun StatusDot(ready: Boolean, failed: Boolean) {
    val color = if (ready) Success else if (failed) Danger else Warning
    Surface(modifier = Modifier.size(9.dp), shape = CircleShape, color = color) {}
}

@androidx.compose.runtime.Composable
private fun InfoLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = Secondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Text(value, color = Color(0xFFE5E5EA), fontSize = 12.sp, fontWeight = FontWeight.Medium)
    }
}
