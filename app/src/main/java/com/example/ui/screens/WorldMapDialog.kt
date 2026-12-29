package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.theme.*
import com.example.world.GameplayCatalog
import com.example.world.WorldCatalog

@Composable
fun PanelScaffold(
    title: String,
    subtitle: String? = null,
    onClose: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xB8050A0E))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 620.dp)
                .fillMaxHeight(0.90f),
            shape = RoundedCornerShape(22.dp),
            color = ObsidianSurface,
            border = BorderStroke(1.5.dp, ObsidianBorder),
        ) {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
                        if (subtitle != null) {
                            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_panel_button"),
                    ) {
                        Icon(Icons.Filled.Close, contentDescription = "Close", tint = TextPrimary)
                    }
                }
                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = ObsidianBorder)
                content()
            }
        }
    }
}

@Composable
fun WorldMapDialog(
    hud: HudSnapshot,
    save: WorldSaveData,
    onSetGps: (Float, Float, String) -> Unit,
    onFastTravel: (FastTravelPoint) -> Unit,
    onClearGps: () -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(
        title = "World Map & GPS",
        subtitle = "Tap anywhere on the map to set GPS • Choose a landmark to Fast Travel",
        onClose = onClose,
    ) {
        // Legend row
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MapLegendDot(EmeraldPrimary, "You")
            MapLegendDot(AmberGold, "Mission")
            MapLegendDot(RiverCyan, "GPS")
            MapLegendDot(Color(0xFFA855F7), "Business")
            Spacer(Modifier.weight(1f))
            if (hud.gpsX != null) {
                TextButton(onClick = onClearGps, modifier = Modifier.height(48.dp)) {
                    Text("Clear GPS", style = MaterialTheme.typography.labelSmall, color = CoralHealth)
                }
            }
        }

        // Interactive Canvas World Map
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .testTag("interactive_world_map"),
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0C1814),
            border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val wx = (offset.x / size.width - 0.5f) * 330f
                            val wz = (offset.y / size.height - 0.5f) * 304f
                            val dist = WorldCatalog.districtAt(wx, wz).title
                            onSetGps(wx, wz, dist)
                        }
                    },
            ) {
                fun toMap(wx: Float, wz: Float): Offset = Offset(
                    (wx / 330f + 0.5f) * size.width,
                    (wz / 304f + 0.5f) * size.height,
                )

                // Landmasses: City West & Village East
                val rx1 = toMap(WorldCatalog.RIVER_MIN_X, 0f).x
                val rx2 = toMap(WorldCatalog.RIVER_MAX_X, 0f).x
                drawRect(Color(0xFF1E3A28), Offset.Zero, Size(rx1, size.height))
                drawRect(Color(0xFF285532), Offset(rx2, 0f), Size(size.width - rx2, size.height))
                // River
                drawRect(Color(0xFF0E7490), Offset(rx1, 0f), Size(rx2 - rx1, size.height))

                // Rice fields
                for (rf in WorldCatalog.riceFields) {
                    val tl = toMap(rf.xMin, rf.zMin)
                    val br = toMap(rf.xMax, rf.zMax)
                    drawRect(Color(0xFF4D9A2F).copy(alpha = 0.7f), tl, Size(br.x - tl.x, br.y - tl.y))
                }
                // Football & Cricket fields
                val fp = WorldCatalog.footballPitch
                drawRect(Color(0xFF16A34A), toMap(fp.xMin, fp.zMin), Size(toMap(fp.xMax, 0f).x - toMap(fp.xMin, 0f).x, toMap(0f, fp.zMax).y - toMap(0f, fp.zMin).y))
                val cr = WorldCatalog.cricketField
                drawRect(Color(0xFF65A30D), toMap(cr.xMin, cr.zMin), Size(toMap(cr.xMax, 0f).x - toMap(cr.xMin, 0f).x, toMap(0f, cr.zMax).y - toMap(0f, cr.zMin).y))
                // Airport runway
                val rw = WorldCatalog.airportRunway
                drawRect(Color(0xFF475569), toMap(rw.xMin, rw.zMin), Size(toMap(rw.xMax, 0f).x - toMap(rw.xMin, 0f).x, toMap(0f, rw.zMax).y - toMap(0f, rw.zMin).y))

                // Roads & Bridges
                for (rz in listOf(-88f, -40f, 0f, 40f, 88f)) {
                    drawLine(Color(0xFF334155), toMap(-150f, rz), toMap(22f, rz), strokeWidth = 5f)
                }
                for (rx in listOf(-100f, -52f, -8f)) {
                    drawLine(Color(0xFF334155), toMap(rx, -110f), toMap(rx, 108f), strokeWidth = 5f)
                }
                for (bz in listOf(-40f, 40f)) {
                    drawLine(Color(0xFFE2E8F0), toMap(WorldCatalog.RIVER_MIN_X - 2f, bz), toMap(WorldCatalog.RIVER_MAX_X + 2f, bz), strokeWidth = 8f)
                }
                for (rz in listOf(-40f, 0f, 40f)) {
                    drawLine(Color(0xFFA4805A), toMap(54f, rz), toMap(152f, rz), strokeWidth = 4f)
                }
                drawLine(Color(0xFFA4805A), toMap(76f, -80f), toMap(76f, 80f), strokeWidth = 4f)
                drawLine(Color(0xFFA4805A), toMap(122f, -88f), toMap(122f, 68f), strokeWidth = 4f)

                // Buildings
                for (b in WorldCatalog.buildings) {
                    val p = toMap(b.x, b.z)
                    val bw = (b.width / 330f * size.width).coerceAtLeast(4f)
                    val bh = (b.depth / 304f * size.height).coerceAtLeast(4f)
                    val col = when {
                        b.type == BuildingType.MOSQUE -> Color(0xFFECFDF5)
                        b.type == BuildingType.HOSPITAL -> Color(0xFFEF4444)
                        b.type == BuildingType.GARAGE -> Color(0xFFF97316)
                        else -> Color(0xFF94A3B8)
                    }
                    drawRect(col, Offset(p.x - bw * 0.5f, p.y - bh * 0.5f), Size(bw, bh))
                }

                // Business markers
                for (biz in GameplayCatalog.businesses) {
                    val p = toMap(biz.x, biz.z)
                    val owned = save.businesses[biz.id]?.owned == true
                    drawCircle(if (owned) EmeraldPrimary else Color(0xFFA855F7), radius = 6f, center = p)
                }

                // Route line from player to GPS or mission
                val pPos = toMap(hud.playerX, hud.playerZ)
                val targetX = hud.gpsX ?: hud.activeMissionX
                val targetZ = hud.gpsZ ?: hud.activeMissionZ
                if (targetX != null && targetZ != null) {
                    val tPos = toMap(targetX, targetZ)
                    drawLine(
                        color = if (hud.gpsX != null) RiverCyan else AmberGold,
                        start = pPos,
                        end = tPos,
                        strokeWidth = 3f,
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)),
                    )
                    drawCircle(if (hud.gpsX != null) RiverCyan else AmberGold, radius = 9f, center = tPos)
                }

                // Player marker
                drawCircle(Color.White, radius = 9f, center = pPos)
                drawCircle(EmeraldPrimary, radius = 6.5f, center = pPos)
            }
        }

        Spacer(Modifier.height(10.dp))
        Text("Fast Travel Landmarks", style = MaterialTheme.typography.labelLarge, color = AmberLight)
        Spacer(Modifier.height(6.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(WorldCatalog.fastTravelPoints) { pt ->
                Surface(
                    onClick = { onFastTravel(pt) },
                    modifier = Modifier.height(52.dp).testTag("ft_${pt.id}"),
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = if (pt.x > 40f) Icons.Filled.Agriculture else Icons.Filled.LocationCity,
                            contentDescription = null,
                            tint = if (pt.x > 40f) EmeraldPrimary else RiverCyanLight,
                            modifier = Modifier.size(16.dp),
                        )
                        Column {
                            Text(pt.name, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                            Text(pt.district.title, style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp), color = TextMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MapLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(modifier = Modifier.size(8.dp).background(color, RoundedCornerShape(50)))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
    }
}
