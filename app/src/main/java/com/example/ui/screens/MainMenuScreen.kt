package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.*

@Composable
fun MainMenuScreen(
    hasSave: Boolean,
    level: Int,
    cash: Int,
    completedMissions: Int,
    onNewGame: () -> Unit,
    onContinue: () -> Unit,
    onOpenCharacter: () -> Unit,
    onOpenGarage: () -> Unit,
    onOpenWorldMap: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    val pulse by rememberInfiniteTransition(label = "glow").animateFloat(
        initialValue = 0.72f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "alpha",
    )

    Box(modifier = Modifier.fillMaxSize().background(ObsidianBg)) {
        // Golden hour city + bridge + Bangladesh village hero art
        Image(
            painter = painterResource(id = R.drawable.img_menu_hero),
            contentDescription = stringResource(R.string.desc_hero_art),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )

        // Cinematic dark gradient vignette for crisp text readability
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0xB8090F14),
                            Color(0x45090F14),
                            Color(0xCC090F14),
                            Color(0xF5090F14),
                        ),
                    ),
                ),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top bar with player badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    color = HudGlass,
                    shape = RoundedCornerShape(50),
                    border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(EmeraldPrimary.copy(alpha = pulse), RoundedCornerShape(50)),
                        )
                        Text(
                            text = "LIVE 3D OPEN WORLD",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldPrimary,
                        )
                    }
                }

                if (hasSave) {
                    Surface(
                        color = HudGlass,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, AmberGold.copy(alpha = 0.45f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text("LVL $level", style = MaterialTheme.typography.labelSmall, color = AmberLight)
                            Text("$$cash", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            Text("$completedMissions/54", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Game title & menu actions (constrained width for tablets/landscape)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 520.dp)
                    .align(Alignment.CenterHorizontally),
                horizontalAlignment = Alignment.Start,
            ) {
                Text(
                    text = stringResource(R.string.game_title_top),
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 54.sp,
                        letterSpacing = 5.sp,
                        color = TextPrimary,
                    ),
                )
                Text(
                    text = stringResource(R.string.game_title_bottom),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontSize = 24.sp,
                        letterSpacing = 3.5.sp,
                        color = AmberGold,
                    ),
                    modifier = Modifier.offset(y = (-6).dp),
                )
                Text(
                    text = stringResource(R.string.menu_subtitle),
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 22.dp),
                )

                // Primary Play Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    if (hasSave) {
                        Button(
                            onClick = onContinue,
                            modifier = Modifier
                                .weight(1f)
                                .height(56.dp)
                                .testTag("continue_game_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.btn_continue).uppercase(),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        OutlinedButton(
                            onClick = onNewGame,
                            modifier = Modifier
                                .weight(0.85f)
                                .height(56.dp)
                                .testTag("new_game_button"),
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.5.dp, TextPrimary.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = HudGlass, contentColor = TextPrimary),
                        ) {
                            Text(
                                text = stringResource(R.string.btn_new_game).uppercase(),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    } else {
                        Button(
                            onClick = onNewGame,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp)
                                .testTag("new_game_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.btn_new_game).uppercase(),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Secondary Menu Grid: Character, Garage, World Map, Settings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MenuTileButton(Icons.Filled.Person, stringResource(R.string.btn_character), "menu_character_button", Modifier.weight(1f), onOpenCharacter)
                    MenuTileButton(Icons.Filled.DirectionsCar, stringResource(R.string.btn_garage), "menu_garage_button", Modifier.weight(1f), onOpenGarage)
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MenuTileButton(Icons.Filled.Map, stringResource(R.string.btn_world_map), "menu_map_button", Modifier.weight(1f), onOpenWorldMap)
                    MenuTileButton(Icons.Filled.Settings, stringResource(R.string.btn_settings), "menu_settings_button", Modifier.weight(1f), onOpenSettings)
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Offline 3D Engine • 32 Smart NPCs • 9 Jobs • 6 Businesses • 54 Missions • Local Save",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                )
            }
        }
    }
}

@Composable
private fun MenuTileButton(
    icon: ImageVector,
    label: String,
    tag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .height(56.dp)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = HudGlass,
        border = BorderStroke(1.dp, ObsidianBorder),
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, tint = AmberGold, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = TextPrimary,
                maxLines = 1,
            )
        }
    }
}
