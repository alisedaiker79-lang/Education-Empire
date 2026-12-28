package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.GlobalSettings
import com.example.domain.model.GraphicQuality
import com.example.domain.model.WeatherType
import com.example.ui.theme.*

@Composable
fun SettingsPanel(
    settings: GlobalSettings,
    currentWeather: WeatherType,
    onQualityChange: (GraphicQuality) -> Unit,
    onShadowsChange: (Boolean) -> Unit,
    onMaxCharsChange: (Int) -> Unit,
    onDayNightChange: (Boolean, Float) -> Unit,
    onWeatherChange: (WeatherType) -> Unit,
    onNotificationToggle: (String, Boolean) -> Unit,
    onManualSave: () -> Unit,
    onBackToMenu: () -> Unit,
    onResetProgressConfirmed: () -> Unit
) {
    var resetStep by remember { mutableIntStateOf(0) } // 0=none, 1=first warning, 2=second confirmation
    var pendingNotifyKey by remember { mutableStateOf<String?>(null) }

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val key = pendingNotifyKey
        pendingNotifyKey = null
        if (key != null) onNotificationToggle(key, granted)
    }

    var showNotifExplanation by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Text("Gráficos y rendimiento Android", style = MaterialTheme.typography.titleMedium, color = ImperialGoldLight)
            Spacer(modifier = Modifier.height(6.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(GraphicQuality.entries) { q ->
                    FilterChip(
                        selected = q == settings.graphicQuality,
                        onClick = { onQualityChange(q) },
                        label = { Text(q.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ImperialGold,
                            selectedLabelColor = EmpireNavy950,
                            containerColor = EmpireNavy800,
                            labelColor = Color.White
                        ),
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }
        }

        item {
            Surface(shape = RoundedCornerShape(16.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Sombras dinámicas 3D", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text("Desactivar mejora FPS en móviles modestos", color = EmpireSlate400, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(checked = settings.shadowsEnabled, onCheckedChange = onShadowsChange)
                    }
                    HorizontalDivider(color = HudBorderSubtle)
                    Text(
                        "Personajes 3D visibles simultáneos: ${settings.maxVisibleCharacters}",
                        color = Color.White,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Slider(
                        value = settings.maxVisibleCharacters.toFloat(),
                        onValueChange = { onMaxCharsChange(it.toInt()) },
                        valueRange = 8f..72f,
                        colors = SliderDefaults.colors(thumbColor = ImperialGold, activeTrackColor = ImperialGold)
                    )
                }
            }
        }

        item {
            Text("Ciclo día/noche y meteorología", style = MaterialTheme.typography.titleMedium, color = ImperialGoldLight)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Iluminación sincronizada 1:1", color = Color.White, style = MaterialTheme.typography.titleSmall)
                            Text("Desactiva para previsualizar amanecer, día o noche", color = EmpireSlate400, style = MaterialTheme.typography.bodySmall)
                        }
                        Switch(
                            checked = settings.followSystemTime,
                            onCheckedChange = { onDayNightChange(it, settings.manualHourOverride) }
                        )
                    }
                    if (!settings.followSystemTime) {
                        Text(
                            "Hora visual: ${String.format("%02d:%02d", settings.manualHourOverride.toInt(), ((settings.manualHourOverride % 1f) * 60).toInt())}",
                            color = ImperialGoldLight,
                            style = MaterialTheme.typography.labelLarge
                        )
                        Slider(
                            value = settings.manualHourOverride,
                            onValueChange = { onDayNightChange(false, it) },
                            valueRange = 0f..23.9f
                        )
                    }
                    HorizontalDivider(color = HudBorderSubtle)
                    Text("Clima activo en el campus 3D", color = Color.White, style = MaterialTheme.typography.titleSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(WeatherType.entries) { w ->
                            FilterChip(
                                selected = w == currentWeather,
                                onClick = { onWeatherChange(w) },
                                label = { Text(w.label) },
                                modifier = Modifier.heightIn(min = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Text("Notificaciones locales", style = MaterialTheme.typography.titleMedium, color = ImperialGoldLight)
            Spacer(modifier = Modifier.height(6.dp))
            Surface(shape = RoundedCornerShape(16.dp), color = EmpireNavy800, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    NotifToggleRow("Eventos y ceremonias", settings.notifyEvents) { enable ->
                        if (enable) showNotifExplanation = "events" else onNotificationToggle("events", false)
                    }
                    NotifToggleRow("Exámenes y evaluaciones", settings.notifyExams) { enable ->
                        if (enable) showNotifExplanation = "exams" else onNotificationToggle("exams", false)
                    }
                    NotifToggleRow("Alertas económicas", settings.notifyEconomy) { enable ->
                        if (enable) showNotifExplanation = "economy" else onNotificationToggle("economy", false)
                    }
                    NotifToggleRow("Incidencias y mantenimiento", settings.notifyIncidents) { enable ->
                        if (enable) showNotifExplanation = "incidents" else onNotificationToggle("incidents", false)
                    }
                }
            }
        }

        item {
            Button(
                onClick = onManualSave,
                colors = ButtonDefaults.buttonColors(containerColor = CampusEmerald, contentColor = EmpireNavy950),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("manual_save_button")
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Guardar partida ahora", fontWeight = FontWeight.Bold)
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onBackToMenu,
                border = BorderStroke(1.dp, EmpireSlate400),
                modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp)
            ) {
                Icon(Icons.Default.Home, contentDescription = null, tint = Color.White)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Volver al menú principal", color = Color.White)
            }
        }

        item {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = AlertCoral.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, AlertCoral),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Zona de peligro", style = MaterialTheme.typography.titleSmall, color = AlertCoral)
                    Text(
                        "Elimina por completo esta partida (alumnos, profesores, edificios, economía, terrenos, investigaciones e historiales). Las configuraciones globales y otras partidas se conservan.",
                        style = MaterialTheme.typography.bodySmall,
                        color = EmpireSlate200
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = { resetStep = 1 },
                        colors = ButtonDefaults.buttonColors(containerColor = AlertCoral, contentColor = Color.White),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 50.dp).testTag("reset_progress_button")
                    ) {
                        Icon(Icons.Default.DeleteForever, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("RESTABLECER PROGRESO", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    // Notification rationale dialog before requesting POST_NOTIFICATIONS
    showNotifExplanation?.let { key ->
        AlertDialog(
            onDismissRequest = { showNotifExplanation = null },
            containerColor = EmpireNavy900,
            title = { Text("Activar avisos locales", color = Color.White) },
            text = {
                Text(
                    "Education Empire utiliza notificaciones locales para avisarte de exámenes, eventos y alertas económicas mientras la app está cerrada. No requiere conexión a Internet.",
                    color = EmpireSlate200
                )
            },
            confirmButton = {
                Button(onClick = {
                    showNotifExplanation = null
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        pendingNotifyKey = key
                        notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    } else {
                        onNotificationToggle(key, true)
                    }
                }) { Text("Permitir") }
            },
            dismissButton = {
                TextButton(onClick = { showNotifExplanation = null }) { Text("Ahora no") }
            }
        )
    }

    // First reset confirmation dialog
    if (resetStep == 1) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            containerColor = EmpireNavy900,
            title = { Text("¿Restablecer toda la partida?", color = AlertCoral) },
            text = {
                Text(
                    "Se borrarán permanentemente todos los estudiantes, profesores, edificios, terrenos, investigaciones, eventos y balance económico de esta partida.",
                    color = EmpireSlate200
                )
            },
            confirmButton = {
                Button(
                    onClick = { resetStep = 2 },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral)
                ) { Text("Continuar") }
            },
            dismissButton = {
                TextButton(onClick = { resetStep = 0 }) { Text("Cancelar", color = Color.White) }
            }
        )
    }

    // Second explicit reset confirmation dialog
    if (resetStep == 2) {
        AlertDialog(
            onDismissRequest = { resetStep = 0 },
            containerColor = EmpireNavy900,
            title = { Text("Confirmación final", color = AlertCoral) },
            text = {
                Text(
                    "Esta acción es irreversible y regresará inmediatamente a la pantalla de Nueva Partida.",
                    color = Color.White
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        resetStep = 0
                        onResetProgressConfirmed()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AlertCoral),
                    modifier = Modifier.testTag("confirm_reset_final_button")
                ) { Text("SÍ, BORRAR TODO") }
            },
            dismissButton = {
                TextButton(onClick = { resetStep = 0 }) { Text("Cancelar", color = Color.White) }
            }
        )
    }
}

@Composable
private fun NotifToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
