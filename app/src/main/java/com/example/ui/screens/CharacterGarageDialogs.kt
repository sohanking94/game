package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import com.example.world.GameplayCatalog

@Composable
fun CharacterDialog(
    custom: CharacterCustomization,
    onUpdate: ((CharacterCustomization) -> CharacterCustomization) -> Unit,
    onClose: () -> Unit,
) {
    val skinSwatches = listOf(0xFFF3CFA6.toInt(), 0xFFD9A066.toInt(), 0xFFC68642.toInt(), 0xFFA66B38.toInt(), 0xFF7D4B28.toInt())
    val outfitSwatches = listOf(0xFF22C55E.toInt(), 0xFFEF4444.toInt(), 0xFF3B82F6.toInt(), 0xFFF59E0B.toInt(), 0xFF06B6D4.toInt(), 0xFFA855F7.toInt(), 0xFFF8FAFC.toInt(), 0xFF1E293B.toInt())
    val hairSwatches = listOf(0xFF1F1A17.toInt(), 0xFF4A3122.toInt(), 0xFF8C6239.toInt(), 0xFFD1D5DB.toInt())
    val accessories = listOf("None", "Cap", "Glasses", "Cap+Shades", "Scarf")

    PanelScaffold(
        title = "Character Studio",
        subtitle = "Customize appearance — updates your 3D avatar immediately",
        onClose = onClose,
    ) {
        Column(
            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Live Avatar Preview Card
            Surface(
                modifier = Modifier.fillMaxWidth().height(175.dp),
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF0E1B24),
                border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
            ) {
                Row(
                    modifier = Modifier.fillMaxSize().padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    Canvas(modifier = Modifier.size(120.dp, 145.dp)) {
                        val cx = size.width * 0.5f
                        val s = custom.bodyScale
                        val skin = Color(custom.skinColor)
                        val hair = Color(custom.hairColor)
                        val shirt = Color(custom.shirtColor)
                        val pants = Color(custom.pantsColor)
                        val shoe = Color(custom.shoeColor)
                        // Shoes & Legs
                        drawRoundRect(pants, Offset(cx - 18f * s, 95f), Size(14f * s, 32f), CornerRadius(4f))
                        drawRoundRect(pants, Offset(cx + 4f * s, 95f), Size(14f * s, 32f), CornerRadius(4f))
                        drawRoundRect(shoe, Offset(cx - 20f * s, 126f), Size(18f * s, 10f), CornerRadius(4f))
                        drawRoundRect(shoe, Offset(cx + 2f * s, 126f), Size(18f * s, 10f), CornerRadius(4f))
                        // Arms & Torso
                        drawRoundRect(shirt, Offset(cx - 32f * s, 50f), Size(12f * s, 40f), CornerRadius(5f))
                        drawRoundRect(shirt, Offset(cx + 20f * s, 50f), Size(12f * s, 40f), CornerRadius(5f))
                        drawRoundRect(shirt, Offset(cx - 22f * s, 48f), Size(44f * s, 50f), CornerRadius(8f))
                        // Scarf accessory
                        if (custom.accessory == 4) {
                            drawRoundRect(AmberGold, Offset(cx - 16f * s, 48f), Size(32f * s, 10f), CornerRadius(4f))
                        }
                        // Head & Hair
                        drawCircle(skin, radius = 19f, center = Offset(cx, 28f))
                        drawRoundRect(hair, Offset(cx - 20f, 8f), Size(40f, 13f), CornerRadius(7f))
                        if (custom.accessory == 1 || custom.accessory == 3) {
                            drawRoundRect(AmberGold, Offset(cx - 22f, 5f), Size(48f, 12f), CornerRadius(6f))
                        }
                        if (custom.accessory == 2 || custom.accessory == 3) {
                            drawRoundRect(Color(0xFF0F172A), Offset(cx - 14f, 23f), Size(11f, 7f), CornerRadius(2f))
                            drawRoundRect(Color(0xFF0F172A), Offset(cx + 3f, 23f), Size(11f, 7f), CornerRadius(2f))
                        } else {
                            drawCircle(Color(0xFF111827), 2.5f, Offset(cx - 6f, 27f))
                            drawCircle(Color(0xFF111827), 2.5f, Offset(cx + 6f, 27f))
                        }
                    }

                    Column(modifier = Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = custom.name,
                            onValueChange = { txt -> onUpdate { it.copy(name = txt.take(18)) } },
                            label = { Text("Character Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().testTag("character_name_input"),
                        )
                        Text("Body Proportions: ${(custom.bodyScale * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        Slider(
                            value = custom.bodyScale,
                            onValueChange = { v -> onUpdate { it.copy(bodyScale = v) } },
                            valueRange = 0.88f..1.14f,
                            colors = SliderDefaults.colors(thumbColor = EmeraldPrimary, activeTrackColor = EmeraldPrimary),
                        )
                    }
                }
            }

            ColorSwatchSection("Skin Tone", skinSwatches, custom.skinColor) { c -> onUpdate { it.copy(skinColor = c) } }
            ColorSwatchSection("Hair Color", hairSwatches, custom.hairColor) { c -> onUpdate { it.copy(hairColor = c) } }
            ColorSwatchSection("Shirt / Panjabi", outfitSwatches, custom.shirtColor) { c -> onUpdate { it.copy(shirtColor = c) } }
            ColorSwatchSection("Pants / Trousers", outfitSwatches, custom.pantsColor) { c -> onUpdate { it.copy(pantsColor = c) } }
            ColorSwatchSection("Shoes", outfitSwatches, custom.shoeColor) { c -> onUpdate { it.copy(shoeColor = c) } }

            Text("Accessory", style = MaterialTheme.typography.labelLarge, color = AmberLight)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(accessories.indices.toList()) { idx ->
                    FilterChip(
                        selected = custom.accessory == idx,
                        onClick = { onUpdate { it.copy(accessory = idx) } },
                        label = { Text(accessories[idx]) },
                        modifier = Modifier.height(48.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ColorSwatchSection(title: String, swatches: List<Int>, selected: Int, onPick: (Int) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, color = TextSecondary)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(swatches) { col ->
                val isSel = col == selected
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(if (isSel) EmeraldPrimary else Color.Transparent)
                        .clickable { onPick(col) }
                        .padding(4.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(Color(col)),
                    )
                }
            }
        }
    }
}

@Composable
fun GarageDialog(
    vehicles: List<VehicleEntity>,
    cash: Int,
    onBuy: (String) -> Unit,
    onSpawn: (String) -> Unit,
    onRefuel: (String) -> Unit,
    onPaint: (String, Int) -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(
        title = "Garage & Dealership",
        subtitle = "Cash: $$cash • Spawn owned vehicles, refuel, repair & respray paint",
        onClose = onClose,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(vehicles) { v ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, if (v.owned) EmeraldPrimary.copy(alpha = 0.5f) else ObsidianBorder),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(v.color)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = if (v.type == VehicleType.BICYCLE) Icons.Filled.PedalBike else if (v.type == VehicleType.MOTORCYCLE) Icons.Filled.TwoWheeler else if (v.type == VehicleType.BUS) Icons.Filled.DirectionsBus else Icons.Filled.DirectionsCar,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column {
                                    Text(v.type.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(
                                        "Top ${(v.type.maxSpeed * 4.2f).toInt()} km/h • Fuel ${(v.fuel / v.type.maxFuel * 100f).toInt()}% • HP ${v.health.toInt()}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary,
                                    )
                                }
                            }
                            if (v.owned) {
                                Surface(color = EmeraldContainer, shape = RoundedCornerShape(8.dp)) {
                                    Text("OWNED", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            } else {
                                Text("$${v.type.price}", style = MaterialTheme.typography.titleMedium.copy(color = AmberLight, fontWeight = FontWeight.Bold))
                            }
                        }

                        // Color respray row for owned vehicles
                        if (v.owned) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(GameplayCatalog.vehicleColors) { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                            .clickable { onPaint(v.id, c) }
                                            .padding(10.dp)
                                            .clip(CircleShape)
                                            .background(Color(c)),
                                    )
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (v.owned) {
                                Button(
                                    onClick = { onSpawn(v.id) },
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("spawn_${v.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                ) {
                                    Text("Drive Now")
                                }
                                OutlinedButton(
                                    onClick = { onRefuel(v.id) },
                                    modifier = Modifier.height(48.dp),
                                ) {
                                    Text("Service $60")
                                }
                            } else {
                                Button(
                                    onClick = { onBuy(v.id) },
                                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("buy_${v.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                ) {
                                    Text("Purchase — $${v.type.price}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
