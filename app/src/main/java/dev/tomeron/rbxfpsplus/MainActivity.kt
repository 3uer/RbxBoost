package dev.tomeron.rbxfpsplus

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.tomeron.rbxfpsplus.core.ConfigStatus
import dev.tomeron.rbxfpsplus.core.FpsConfig
import dev.tomeron.rbxfpsplus.core.RobloxConfigManager
import dev.tomeron.rbxfpsplus.core.RootShell
import kotlinx.coroutines.launch

private val Navy = Color(0xFF090E18)
private val Panel = Color(0xFF141D2B)
private val Blue = Color(0xFF55A7FF)
private val Muted = Color(0xFF9AA9BD)
private val Green = Color(0xFF63D6A2)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { RbxBoostApp() }
    }
}

@androidx.compose.runtime.Composable
private fun RbxBoostApp() {
    val manager = remember { RobloxConfigManager() }
    val scope = rememberCoroutineScope()
    var fps by remember { mutableIntStateOf(120) }
    var rootReady by remember { mutableStateOf<Boolean?>(null) }
    var status by remember { mutableStateOf<ConfigStatus?>(null) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("Проверяем доступ…") }
    var error by remember { mutableStateOf(false) }

    fun refresh() {
        scope.launch {
            busy = true
            rootReady = RootShell.isRootAvailable()
            if (rootReady == true) status = manager.inspect()
            message = when {
                rootReady != true -> "Root не предоставлен. Разреши запрос Superuser и повтори проверку."
                status?.appInstalled == false -> "Roblox не найден на устройстве."
                status?.configuredFps != null -> "Найдена настройка ${status?.configuredFps} FPS."
                else -> "Root доступен. Конфигурация готова к настройке."
            }
            error = rootReady != true || status?.appInstalled == false
            busy = false
        }
    }

    LaunchedEffect(Unit) { refresh() }

    MaterialTheme(colorScheme = darkColorScheme(
        background = Navy, surface = Panel, primary = Blue, onBackground = Color.White,
        onSurface = Color.White, secondary = Green
    )) {
        Surface(modifier = Modifier.fillMaxSize(), color = Navy) {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 22.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("RbxBoost", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Bold)
                        Text("ROBLOX FRAME RATE CONTROL", color = Muted, fontSize = 10.sp, letterSpacing = 1.6.sp)
                    }
                    Text("ALPHA", color = Blue, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(Blue.copy(alpha = .13f), RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 7.dp))
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("СОСТОЯНИЕ УСТРОЙСТВА", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                            Text(if (rootReady == true) "ROOT READY" else if (rootReady == false) "NO ROOT" else "CHECKING",
                                color = if (rootReady == true) Green else if (rootReady == false) Color(0xFFFF9A8C) else Muted,
                                fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(if (rootReady == true) "Root-доступ подтверждён" else "Проверка Root-доступа", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(message, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                        if (status != null) {
                            Text("Roblox: ${if (status!!.appInstalled) "установлен" else "не найден"}  •  Конфиг: ${status!!.configuredFps?.let { "$it FPS" } ?: "не настроен"}", color = Muted, fontSize = 12.sp)
                        }
                        OutlinedButton(onClick = { refresh() }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                            Text("Повторить диагностику")
                        }
                    }
                }

                Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(22.dp)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text("ЦЕЛЕВАЯ ЧАСТОТА", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text("$fps", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.width(8.dp))
                            Text("FPS", color = Blue, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 9.dp))
                        }
                        val rows = FpsConfig.supportedValues.chunked(3)
                        rows.forEach { values ->
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                values.forEach { value ->
                                    val selected = fps == value
                                    Button(
                                        onClick = { fps = value },
                                        modifier = Modifier.weight(1f),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (selected) Blue else Color(0xFF202C3D),
                                            contentColor = if (selected) Navy else Color.White
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text(value.toString(), fontWeight = FontWeight.Bold) }
                                }
                                repeat(3 - values.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                        Button(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    error = false
                                    if (!RootShell.isRootAvailable()) {
                                        message = "Root недоступен. Настройки не изменены."
                                        error = true
                                    } else {
                                        val result = manager.apply(fps)
                                        if (result.success) {
                                            message = "Настройка записана и проверена чтением файла. Перезапусти Roblox. Это не гарантирует фактические $fps FPS."
                                            status = manager.inspect()
                                        } else {
                                            message = result.stderr.ifBlank { result.stdout }.ifBlank { "Не удалось применить настройку." }
                                            error = true
                                        }
                                    }
                                    busy = false
                                }
                            }, enabled = !busy && rootReady == true && status?.appInstalled == true,
                            modifier = Modifier.fillMaxWidth().height(52.dp), shape = RoundedCornerShape(15.dp)
                        ) {
                            if (busy) CircularProgressIndicator(modifier = Modifier.height(19.dp), color = Navy, strokeWidth = 2.dp)
                            else Text("Применить $fps FPS", fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    busy = true
                                    val result = manager.restore()
                                    message = if (result.success) "Исходная конфигурация восстановлена." else result.stderr.ifBlank { result.stdout }
                                    error = !result.success
                                    status = manager.inspect()
                                    busy = false
                                }
                            }, enabled = !busy && rootReady == true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(15.dp)
                        ) { Text("Восстановить оригинальные настройки") }
                    }
                }

                Spacer(Modifier.weight(1f))
                Text("Только конфигурация клиента • Без инъекций и изменения памяти игры", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
                Text("FPS зависит от Roblox, игры, температуры и дисплея. Разблокировка не гарантирует заданную частоту.", color = Muted, fontSize = 10.sp, lineHeight = 15.sp)
            }
        }
    }
}
