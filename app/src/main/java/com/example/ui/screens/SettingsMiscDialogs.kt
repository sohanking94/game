package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.OverlayPanel
import com.example.ui.theme.*

@Composable
fun SettingsDialog(
    save: WorldSaveData,
    onUpdateSettings: ((GameSettings) -> GameSettings) -> Unit,
    onSetWeather: (WeatherType) -> Unit,
    onSetSeason: (Season) -> Unit,
    onSetTime: (Float) -> Unit,
    onSaveNow: () -> Unit,
    onClose: () -> Unit,
) {
    val s = save.settings
    PanelScaffold(
        title = "Settings & World",
        subtitle = "Graphics, audio volumes, weather, time of day, and controls",
        onClose = onClose,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Graphics Quality", style = MaterialTheme.typography.labelLarge, color = AmberLight)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GraphicsQuality.entries.forEach { q ->
                    FilterChip(
                        selected = s.graphicsQuality == q,
                        onClick = { onUpdateSettings { it.copy(graphicsQuality = q) } },
                        label = { Text(q.label) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Text("Weather Control", style = MaterialTheme.typography.labelLarge, color = RiverCyanLight)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(WeatherType.entries) { w ->
                    FilterChip(
                        selected = save.weather == w,
                        onClick = { onSetWeather(w) },
                        label = { Text(w.label) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            Text("Season", style = MaterialTheme.typography.labelLarge, color = EmeraldPrimary)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(Season.entries) { se ->
                    FilterChip(
                        selected = save.season == se,
                        onClick = { onSetSeason(se) },
                        label = { Text(se.label) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }

            SliderRow("Time of Day (${String.format("%02d:00", save.timeOfDay.toInt())})", save.timeOfDay / 24f) {
                onSetTime(it * 23.9f)
            }

            HorizontalDivider(color = ObsidianBorder)
            Text("Audio Volumes", style = MaterialTheme.typography.labelLarge, color = AmberLight)
            SliderRow("Master Volume", s.masterVolume) { v -> onUpdateSettings { it.copy(masterVolume = v) } }
            SliderRow("Background Music", s.musicVolume) { v -> onUpdateSettings { it.copy(musicVolume = v) } }
            SliderRow("World Ambience & Rain", s.ambienceVolume) { v -> onUpdateSettings { it.copy(ambienceVolume = v) } }
            SliderRow("Sound Effects", s.sfxVolume) { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
            SliderRow("Vehicle Engine", s.engineVolume) { v -> onUpdateSettings { it.copy(engineVolume = v) } }
            SliderRow("Camera Sensitivity", (s.cameraSensitivity - 0.4f) / 1.6f) { v -> onUpdateSettings { it.copy(cameraSensitivity = 0.4f + v * 1.6f) } }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Auto-Save (every 30s)", style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                Switch(
                    checked = s.autoSaveEnabled,
                    onCheckedChange = { checked -> onUpdateSettings { it.copy(autoSaveEnabled = checked) } },
                )
            }

            Button(
                onClick = onSaveNow,
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_save_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
            ) {
                Icon(Icons.Filled.Save, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Save Game Progress Now")
            }

            Surface(shape = RoundedCornerShape(12.dp), color = ObsidianSurfaceHigh, border = BorderStroke(1.dp, ObsidianBorder)) {
                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("Keyboard Controls (PC / Tablet)", style = MaterialTheme.typography.labelLarge, color = AmberLight)
                    Text("WASD / Arrows: Move or Drive • Shift: Run • Space: Jump", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("E: Interact • F: Enter/Exit Vehicle • C: Camera 1P/3P • L: Lights • H: Horn • M: Map", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SliderRow(label: String, value: Float, onChange: (Float) -> Unit) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
            Text("${(value * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onChange,
            colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary),
        )
    }
}

@Composable
fun PauseDialog(
    onResume: () -> Unit,
    onOpen: (OverlayPanel) -> Unit,
    onSave: () -> Unit,
    onMainMenu: () -> Unit,
) {
    PanelScaffold(title = "Game Menu", subtitle = "SOHAN REAL WORLD 3D", onClose = onResume) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onResume,
                modifier = Modifier.fillMaxWidth().height(54.dp).testTag("resume_button"),
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Resume Game", style = MaterialTheme.typography.titleMedium)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PauseNavButton(Icons.Filled.Map, "World Map", Modifier.weight(1f)) { onOpen(OverlayPanel.WORLD_MAP) }
                PauseNavButton(Icons.Filled.Person, "Character", Modifier.weight(1f)) { onOpen(OverlayPanel.CHARACTER) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PauseNavButton(Icons.Filled.DirectionsCar, "Garage", Modifier.weight(1f)) { onOpen(OverlayPanel.GARAGE) }
                PauseNavButton(Icons.Filled.Store, "Businesses", Modifier.weight(1f)) { onOpen(OverlayPanel.BUSINESS) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PauseNavButton(Icons.Filled.Work, "Jobs", Modifier.weight(1f)) { onOpen(OverlayPanel.JOBS) }
                PauseNavButton(Icons.Filled.Flag, "Missions", Modifier.weight(1f)) { onOpen(OverlayPanel.MISSIONS) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PauseNavButton(Icons.Filled.ShoppingBag, "Shop & Bank", Modifier.weight(1f)) { onOpen(OverlayPanel.SHOP_BANK) }
                PauseNavButton(Icons.Filled.Settings, "Settings", Modifier.weight(1f)) { onOpen(OverlayPanel.SETTINGS) }
            }

            HorizontalDivider(color = ObsidianBorder, modifier = Modifier.padding(vertical = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(onClick = onSave, modifier = Modifier.weight(1f).height(50.dp)) {
                    Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Now")
                }
                OutlinedButton(onClick = onMainMenu, modifier = Modifier.weight(1f).height(50.dp)) {
                    Text("Main Menu", color = CoralHealth)
                }
            }
        }
    }
}

@Composable
private fun PauseNavButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(56.dp),
        shape = RoundedCornerShape(14.dp),
        color = ObsidianSurfaceHigh,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Row(modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

@Composable
fun NpcDialogCard(info: NpcDialogInfo, onClose: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0x88000000)).padding(20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 520.dp).windowInsetsPadding(WindowInsets.navigationBars),
            shape = RoundedCornerShape(20.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, AmberGold.copy(alpha = 0.7f)),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, tint = AmberGold)
                    Column {
                        Text(info.name, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        Text(info.roleTitle, style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                    }
                }
                Text("\"${info.message}\"", style = MaterialTheme.typography.bodyLarge, color = TextSecondary)
                Button(
                    onClick = onClose,
                    modifier = Modifier.align(Alignment.End).height(48.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                ) {
                    Text("Goodbye")
                }
            }
        }
    }
}

@Composable
fun SportsMinigameDialog(
    state: SportMinigameState,
    onAction: () -> Unit,
    onClose: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().background(Color(0xB8050A0E)).padding(20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, EmeraldPrimary),
        ) {
            Column(modifier = Modifier.padding(22.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(state.sport.title, style = MaterialTheme.typography.headlineMedium, color = AmberLight)
                Text("Score: ${state.score} • Attempts left: ${state.attemptsLeft}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                // Timing bar with green center target zone
                Box(
                    modifier = Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(13.dp)).background(ObsidianSurfaceHigh),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(0.28f).fillMaxHeight().align(Alignment.Center).background(EmeraldPrimary.copy(alpha = 0.55f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(12.dp)
                            .align(Alignment.CenterStart)
                            .offset(x = (state.meterPos * 290f).dp.coerceAtMost(290.dp))
                            .background(AmberGold, RoundedCornerShape(6.dp)),
                    )
                }

                if (state.resultMessage.isNotEmpty()) {
                    Text(state.resultMessage, style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold), color = EmeraldPrimary)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(onClick = onClose, modifier = Modifier.weight(1f).height(52.dp)) { Text("Close") }
                    Button(
                        onClick = onAction,
                        modifier = Modifier.weight(1.4f).height(52.dp).testTag("sport_action_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                    ) {
                        Text(if (state.finished) "Collect & Exit" else "TAP NOW!")
                    }
                }
            }
        }
    }
}
