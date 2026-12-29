package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.engine.GameWorldEngine
import com.example.model.*
import com.example.ui.OverlayPanel
import com.example.ui.theme.*
import com.example.world.WorldCatalog
import kotlin.math.*

@Composable
fun HudOverlay(
    hud: HudSnapshot,
    engine: GameWorldEngine,
    onOpenPanel: (OverlayPanel) -> Unit,
    onInteract: () -> Unit,
    onToggleVehicle: () -> Unit,
    onToggleCamera: () -> Unit,
    onJump: () -> Unit,
    onHorn: () -> Unit,
    onToggleLights: () -> Unit,
    onSaveQuick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(10.dp),
    ) {
        // === TOP ROW: Mini-Map (left) + Stats/Money/Quick Actions (right) ===
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top,
        ) {
            // Left: Live Mini-Map + District chip
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                MiniMapWidget(
                    hud = hud,
                    onClick = { onOpenPanel(OverlayPanel.WORLD_MAP) },
                )
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (hud.isInInterior) hud.interiorTitle else hud.districtTitle,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 112.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.width(8.dp))

            // Right: Economy, Time/Weather, Wanted Stars, Vitals & Action Icons
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                // Money + Clock + Pause Row
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        color = HudGlass,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.5f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text(
                                text = "$${hud.cash}",
                                style = MaterialTheme.typography.labelLarge.copy(color = EmeraldPrimary, fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = formatClock(hud.timeOfDay),
                                style = MaterialTheme.typography.labelSmall.copy(color = AmberLight),
                            )
                            Icon(
                                imageVector = when (hud.weather) {
                                    WeatherType.RAIN, WeatherType.STORM -> Icons.Filled.Thunderstorm
                                    WeatherType.CLOUDY, WeatherType.FOG -> Icons.Filled.Cloud
                                    WeatherType.CLEAR -> if (hud.timeOfDay in 6f..18f) Icons.Filled.WbSunny else Icons.Filled.NightsStay
                                },
                                contentDescription = hud.weather.label,
                                tint = RiverCyanLight,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    SmallHudIconButton(Icons.Filled.Save, "Save", "hud_save_button", onSaveQuick)
                    SmallHudIconButton(Icons.Filled.Pause, stringResource(R.string.desc_pause), "hud_pause_button") {
                        onOpenPanel(OverlayPanel.PAUSE)
                    }
                }

                // Life Simulation Bars (HP / EN / Hunger / Thirst)
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        VitalMiniBar("HP", hud.health, CoralHealth)
                        VitalMiniBar("EN", hud.energy, EnergyLime)
                        VitalMiniBar("FD", hud.hunger, HungerOrange)
                        VitalMiniBar("WT", hud.thirst, RiverCyan)
                    }
                }

                // Quick App Menu Strip (Jobs, Biz, Shop, Missions, Garage)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    QuickChipButton(Icons.Filled.Flag, "Missions", "hud_missions_btn") { onOpenPanel(OverlayPanel.MISSIONS) }
                    QuickChipButton(Icons.Filled.Work, "Jobs", "hud_jobs_btn") { onOpenPanel(OverlayPanel.JOBS) }
                    QuickChipButton(Icons.Filled.Store, "Biz", "hud_biz_btn") { onOpenPanel(OverlayPanel.BUSINESS) }
                    QuickChipButton(Icons.Filled.ShoppingBag, "Shop", "hud_shop_btn") { onOpenPanel(OverlayPanel.SHOP_BANK) }
                    QuickChipButton(Icons.Filled.DirectionsCar, "Cars", "hud_garage_btn") { onOpenPanel(OverlayPanel.GARAGE) }
                }

                // Wanted stars if active
                if (hud.wantedLevel > 0) {
                    Surface(
                        color = CoralContainer.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, CoralHealth),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            repeat(hud.wantedLevel) {
                                Icon(Icons.Filled.Star, contentDescription = null, tint = AmberLight, modifier = Modifier.size(14.dp))
                            }
                            Text("TRAFFIC ALERT", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                        }
                    }
                }
            }
        }

        // === CENTER TOP: Mission Tracker & Active Job Banner & Toast ===
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 128.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            AnimatedVisibility(visible = hud.toastText.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                Surface(
                    color = Color(0xE60D211A),
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.7f)),
                ) {
                    Text(
                        text = hud.toastText,
                        style = MaterialTheme.typography.labelSmall.copy(color = TextPrimary),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }

            if (hud.activeJob != null) {
                Surface(
                    color = EmeraldContainer.copy(alpha = 0.88f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.7f)),
                    modifier = Modifier.clickable { onOpenPanel(OverlayPanel.JOBS) },
                ) {
                    Text(
                        text = "${hud.activeJob.jobType.title}: ${hud.activeJob.targetLabel} • ${hud.activeJob.timeLeftSec.toInt()}s",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            } else if (hud.activeMissionX != null) {
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                    modifier = Modifier.clickable { onOpenPanel(OverlayPanel.MISSIONS) },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(Icons.Filled.Flag, contentDescription = null, tint = AmberGold, modifier = Modifier.size(13.dp))
                        Text(
                            text = "${hud.activeMissionTitle} (${hud.activeMissionDist}m)",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        // === BOTTOM ROW: Controls (Joystick / Steering on Left, Actions / Pedals on Right) ===
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            // Left control zone
            if (hud.inVehicle) {
                // Vehicle steering buttons + Digital Speedometer
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = HudGlass,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Column {
                                Text(
                                    text = "${hud.vehicleSpeedKmh}",
                                    style = MaterialTheme.typography.headlineMedium.copy(color = AmberLight, fontSize = 24.sp),
                                )
                                Text("KM/H", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                            }
                            Column {
                                Text(hud.vehicleName, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1)
                                LinearProgressIndicator(
                                    progress = { (hud.vehicleFuel / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.width(68.dp).height(5.dp).clip(RoundedCornerShape(3.dp)),
                                    color = if (hud.vehicleFuel > 25f) EmeraldPrimary else CoralHealth,
                                    trackColor = ObsidianSurfaceHigh,
                                )
                            }
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldActionPad(Icons.AutoMirrored.Filled.ArrowBack, "Left", "steer_left_btn", 62.dp) { pressed ->
                            engine.inputSteer = if (pressed) -1f else 0f
                        }
                        HoldActionPad(Icons.AutoMirrored.Filled.ArrowForward, "Right", "steer_right_btn", 62.dp) { pressed ->
                            engine.inputSteer = if (pressed) 1f else 0f
                        }
                    }
                }
            } else {
                // On-foot virtual analog joystick
                VirtualJoystick(
                    onMove = { dx, dy ->
                        engine.inputMoveX = dx
                        engine.inputMoveY = dy
                    },
                )
            }

            // Right control zone: Contextual Interact + Drive/Exit + Jump/Gas/Brake/Cam
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                // Contextual Interact Button
                AnimatedVisibility(visible = hud.interactPrompt != null) {
                    val prompt = hud.interactPrompt
                    if (prompt != null) {
                        Button(
                            onClick = onInteract,
                            modifier = Modifier.height(48.dp).testTag("interact_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                        ) {
                            Icon(Icons.Filled.TouchApp, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${prompt.label}: ${prompt.subLabel}", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                        }
                    }
                }

                // Secondary utility row: Camera 1P/3P, Vehicle Drive/Exit, Horn/Lights
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    CircleActionButton(Icons.Filled.Videocam, hud.cameraMode.label, "cam_toggle_btn", onClick = onToggleCamera)
                    if (hud.inVehicle) {
                        CircleActionButton(Icons.Filled.Campaign, "Horn", "horn_btn", onClick = onHorn)
                        CircleActionButton(
                            Icons.Filled.Highlight,
                            "Light",
                            "lights_btn",
                            accent = if (hud.vehicleHeadlights) AmberGold else TextSecondary,
                            onClick = onToggleLights,
                        )
                        CircleActionButton(Icons.Filled.ExitToApp, "Exit", "exit_veh_btn", accent = CoralHealth, onClick = onToggleVehicle)
                    } else if (hud.canEnterVehicle) {
                        CircleActionButton(Icons.Filled.DirectionsCar, "Drive", "enter_veh_btn", accent = EmeraldPrimary, onClick = onToggleVehicle)
                    }
                }

                // Primary pedal / action row
                if (hud.inVehicle) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldActionPad(Icons.Filled.RemoveCircleOutline, "Brake", "brake_btn", 60.dp, tint = CoralHealth) { pressed ->
                            engine.inputBrake = if (pressed) 1f else 0f
                        }
                        HoldActionPad(Icons.Filled.Speed, "Gas", "gas_btn", 68.dp, tint = EmeraldPrimary) { pressed ->
                            engine.inputThrottle = if (pressed) 1f else 0f
                        }
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        HoldActionPad(Icons.Filled.DirectionsRun, "Run", "sprint_btn", 56.dp, tint = RiverCyan) { pressed ->
                            engine.inputSprint = pressed
                        }
                        Surface(
                            onClick = onJump,
                            modifier = Modifier.size(62.dp).testTag("jump_btn"),
                            shape = CircleShape,
                            color = HudGlass,
                            border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.8f)),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Icon(Icons.Filled.KeyboardArrowUp, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(26.dp))
                                Text("JUMP", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextPrimary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniMapWidget(hud: HudSnapshot, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(104.dp).testTag("mini_map_button"),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xD90E1720),
        border = BorderStroke(1.5.dp, EmeraldPrimary.copy(alpha = 0.55f)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
            val scale = size.width / 155f
            val cx = size.width * 0.5f
            val cy = size.height * 0.5f

            fun toScreen(wx: Float, wz: Float): Offset = Offset(
                cx + (wx - hud.playerX) * scale,
                cy + (wz - hud.playerZ) * scale,
            )

            // Grass split & River
            val rx1 = toScreen(WorldCatalog.RIVER_MIN_X, -200f).x
            val rx2 = toScreen(WorldCatalog.RIVER_MAX_X, -200f).x
            drawRect(Color(0xFF285934), topLeft = Offset.Zero, size = size)
            drawRect(Color(0xFF0E7490), topLeft = Offset(rx1, 0f), size = Size((rx2 - rx1).coerceAtLeast(1f), size.height))

            // Bridges
            for (bz in listOf(-40f, 40f)) {
                val p = toScreen(WorldCatalog.RIVER_MIN_X, bz)
                drawLine(Color(0xFFCBD5E1), p, Offset(rx2, p.y), strokeWidth = 5f)
            }

            // Main city roads
            for (rz in listOf(-88f, -40f, 0f, 40f, 88f)) {
                val y = toScreen(0f, rz).y
                drawLine(Color(0xFF334155), Offset(0f, y), Offset(rx1, y), strokeWidth = 3f)
            }
            for (rx in listOf(-100f, -52f, -8f)) {
                val x = toScreen(rx, 0f).x
                drawLine(Color(0xFF334155), Offset(x, 0f), Offset(x, size.height), strokeWidth = 3f)
            }

            // Buildings
            for (b in WorldCatalog.buildings) {
                val p = toScreen(b.x, b.z)
                val bw = b.width * scale
                val bh = b.depth * scale
                if (p.x + bw > 0 && p.x - bw < size.width && p.y + bh > 0 && p.y - bh < size.height) {
                    drawRect(
                        color = if (b.type == BuildingType.MOSQUE) Color(0xFFECFDF5) else Color(0xFF64748B),
                        topLeft = Offset(p.x - bw * 0.5f, p.y - bh * 0.5f),
                        size = Size(bw.coerceAtLeast(2f), bh.coerceAtLeast(2f)),
                    )
                }
            }

            // NPCs & Vehicles
            for (dot in hud.nearbyNpcs) {
                val p = toScreen(dot.x, dot.z)
                drawCircle(Color(dot.color), radius = 2.2f, center = p)
            }
            for (dot in hud.nearbyVehicles) {
                val p = toScreen(dot.x, dot.z)
                drawCircle(Color(dot.color), radius = 3.2f, center = p)
            }

            // GPS / Mission route line & pin
            val tx = hud.gpsX ?: hud.activeMissionX
            val tz = hud.gpsZ ?: hud.activeMissionZ
            if (tx != null && tz != null) {
                val tp = toScreen(tx, tz)
                val clamped = Offset(tp.x.coerceIn(6f, size.width - 6f), tp.y.coerceIn(6f, size.height - 6f))
                drawLine(AmberGold.copy(alpha = 0.7f), Offset(cx, cy), clamped, strokeWidth = 2.2f)
                drawCircle(AmberGold, radius = 5f, center = clamped)
            }

            // Player directional triangle
            val arrow = Path().apply {
                val a = -hud.playerYaw
                val tipX = cx + sin(a) * 8f
                val tipY = cy - cos(a) * 8f
                val lX = cx + sin(a - 2.4f) * 6f
                val lY = cy - cos(a - 2.4f) * 6f
                val rX = cx + sin(a + 2.4f) * 6f
                val rY = cy - cos(a + 2.4f) * 6f
                moveTo(tipX, tipY); lineTo(lX, lY); lineTo(rX, rY); close()
            }
            drawPath(arrow, color = EmeraldPrimary)
            drawPath(arrow, color = Color.White, style = Stroke(width = 1.2f))
        }
    }
}

@Composable
private fun VitalMiniBar(label: String, value: Float, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(34.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, color = TextSecondary))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(ObsidianSurfaceHigh),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((value / 100f).coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .background(color),
            )
        }
    }
}

@Composable
private fun SmallHudIconButton(icon: ImageVector, desc: String, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(tag),
        shape = RoundedCornerShape(12.dp),
        color = HudGlass,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = desc, tint = TextPrimary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun QuickChipButton(icon: ImageVector, label: String, tag: String, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.height(48.dp).minimumInteractiveComponentSize().testTag(tag),
        shape = RoundedCornerShape(10.dp),
        color = HudGlass,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Icon(icon, contentDescription = label, tint = AmberGold, modifier = Modifier.size(14.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp), color = TextPrimary)
        }
    }
}

@Composable
private fun CircleActionButton(
    icon: ImageVector,
    label: String,
    tag: String,
    accent: Color = TextPrimary,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.size(48.dp).testTag(tag),
        shape = CircleShape,
        color = HudGlass,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.65f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = accent, modifier = Modifier.size(18.dp))
            Text(label, style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextPrimary)
        }
    }
}

@Composable
private fun HoldActionPad(
    icon: ImageVector,
    label: String,
    tag: String,
    sizeDp: androidx.compose.ui.unit.Dp,
    tint: Color = TextPrimary,
    onPressedChange: (Boolean) -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    LaunchedEffect(pressed) { onPressedChange(pressed) }

    Surface(
        onClick = {},
        interactionSource = src,
        modifier = Modifier.size(sizeDp).testTag(tag),
        shape = CircleShape,
        color = if (pressed) tint.copy(alpha = 0.35f) else HudGlass,
        border = BorderStroke(1.5.dp, tint.copy(alpha = if (pressed) 1f else 0.7f)),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp), color = TextPrimary)
        }
    }
}

@Composable
private fun VirtualJoystick(onMove: (Float, Float) -> Unit) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    val maxRadius = 46f

    Box(
        modifier = Modifier
            .size(118.dp)
            .testTag("virtual_joystick")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragEnd = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDragCancel = {
                        knobOffset = Offset.Zero
                        onMove(0f, 0f)
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        val raw = knobOffset + dragAmount
                        val dist = sqrt(raw.x * raw.x + raw.y * raw.y)
                        knobOffset = if (dist > maxRadius) {
                            Offset(raw.x / dist * maxRadius, raw.y / dist * maxRadius)
                        } else raw
                        onMove(knobOffset.x / maxRadius, -knobOffset.y / maxRadius)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(color = Color(0x990D161F), radius = size.minDimension * 0.45f)
            drawCircle(color = EmeraldPrimary.copy(alpha = 0.55f), radius = size.minDimension * 0.45f, style = Stroke(width = 2.5f))
            drawCircle(color = EmeraldPrimary.copy(alpha = 0.85f), radius = 22.dp.toPx(), center = center + knobOffset)
            drawCircle(color = Color.White.copy(alpha = 0.5f), radius = 10.dp.toPx(), center = center + knobOffset)
        }
    }
}

private fun formatClock(hourFloat: Float): String {
    val totalMins = ((hourFloat * 60f).toInt()) % (24 * 60)
    val h = totalMins / 60
    val m = totalMins % 60
    return String.format("%02d:%02d", h, m)
}
