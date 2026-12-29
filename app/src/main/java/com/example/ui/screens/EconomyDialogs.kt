package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.*
import com.example.ui.theme.*
import com.example.world.GameplayCatalog

@Composable
fun BusinessDialog(
    save: WorldSaveData,
    onBuy: (String) -> Unit,
    onCollect: (String) -> Unit,
    onHire: (String) -> Unit,
    onRestock: (String) -> Unit,
    onUpgrade: (String) -> Unit,
    onLocate: (Float, Float, String) -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(
        title = "Businesses & Property",
        subtitle = "Cash: $${save.cash} • Own shops, restaurants & hotels for passive income",
        onClose = onClose,
    ) {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            items(GameplayCatalog.businesses) { def ->
                val st = save.businesses[def.id] ?: BusinessState(def.id)
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, if (st.owned) EmeraldPrimary.copy(alpha = 0.55f) else ObsidianBorder),
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(def.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${def.kind} • ${def.description}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            TextButton(onClick = { onLocate(def.x, def.z, def.name) }, modifier = Modifier.height(48.dp)) {
                                Icon(Icons.Filled.Place, contentDescription = "GPS", tint = RiverCyan, modifier = Modifier.size(18.dp))
                                Text("GPS", color = RiverCyanLight)
                            }
                        }

                        if (st.owned) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Lvl ${st.level} • Staff ${st.employees}/6", style = MaterialTheme.typography.labelSmall, color = AmberLight)
                                Text("Stock ${st.stock}%", style = MaterialTheme.typography.labelSmall, color = RiverCyanLight)
                                Text("Net +$${st.totalEarned - st.totalExpenses}", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Button(
                                    onClick = { onCollect(def.id) },
                                    enabled = st.storedProfit > 0,
                                    modifier = Modifier.weight(1.2f).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                ) {
                                    Text("Collect $${st.storedProfit}", maxLines = 1)
                                }
                                OutlinedButton(onClick = { onRestock(def.id) }, modifier = Modifier.weight(1f).height(48.dp)) {
                                    Text("Stock $180", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(onClick = { onHire(def.id) }, modifier = Modifier.weight(1f).height(48.dp), enabled = st.employees < 6) {
                                    Text("Hire $450", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(onClick = { onUpgrade(def.id) }, modifier = Modifier.weight(1f).height(48.dp), enabled = st.level < 5) {
                                    Text("Upgrade $${1500 * st.level}", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Income ~$${def.incomePerCycle - def.expensePerCycle}/cycle", style = MaterialTheme.typography.labelSmall, color = EmeraldPrimary)
                                Button(
                                    onClick = { onBuy(def.id) },
                                    modifier = Modifier.height(48.dp).testTag("buy_biz_${def.id}"),
                                    colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                                ) {
                                    Text("Buy $${def.buyPrice}")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JobsDialog(
    activeJob: ActiveJobState?,
    onStartJob: (JobType) -> Unit,
    onQuitJob: () -> Unit,
    onClose: () -> Unit,
) {
    PanelScaffold(
        title = "Career & Jobs",
        subtitle = "9 playable professions with live GPS routes & cash payouts",
        onClose = onClose,
    ) {
        if (activeJob != null) {
            Surface(
                modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = EmeraldContainer,
                border = BorderStroke(1.dp, EmeraldPrimary),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active: ${activeJob.jobType.title}", style = MaterialTheme.typography.titleMedium, color = EmeraldPrimary)
                        Text("Next stop: ${activeJob.targetLabel} (${activeJob.timeLeftSec.toInt()}s)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    }
                    OutlinedButton(onClick = onQuitJob, modifier = Modifier.height(48.dp)) {
                        Text("Quit", color = CoralHealth)
                    }
                }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(JobType.entries) { job ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, ObsidianBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(job.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text(job.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("Starts at ${job.locationName} • ${job.checkpoints} stops", style = MaterialTheme.typography.labelSmall, color = RiverCyanLight)
                        }
                        Button(
                            onClick = { onStartJob(job) },
                            modifier = Modifier.height(48.dp).testTag("job_${job.name}"),
                            colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                        ) {
                            Text("+$${job.basePay}")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MissionsDialog(
    save: WorldSaveData,
    onSelectMission: (Int) -> Unit,
    onClose: () -> Unit,
) {
    var selectedCat by remember { mutableStateOf<MissionCategory?>(null) }
    val filtered = remember(selectedCat) {
        if (selectedCat == null) GameplayCatalog.missions
        else GameplayCatalog.missions.filter { it.category == selectedCat }
    }

    PanelScaffold(
        title = "Missions (${save.completedMissions.size}/${GameplayCatalog.missions.size})",
        subtitle = "Follow the glowing golden beacon in the 3D world to complete objectives",
        onClose = onClose,
    ) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(bottom = 8.dp)) {
            item {
                FilterChip(
                    selected = selectedCat == null,
                    onClick = { selectedCat = null },
                    label = { Text("All") },
                    modifier = Modifier.height(48.dp),
                )
            }
            items(MissionCategory.entries) { cat ->
                FilterChip(
                    selected = selectedCat == cat,
                    onClick = { selectedCat = cat },
                    label = { Text(cat.label) },
                    modifier = Modifier.height(48.dp),
                )
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
            items(filtered) { m ->
                val done = save.completedMissions.contains(m.id)
                val active = save.activeMissionId == m.id
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) AmberContainer else ObsidianSurfaceHigh,
                    border = BorderStroke(1.dp, if (done) EmeraldPrimary else if (active) AmberGold else ObsidianBorder),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = "${if (done) "✓ " else ""}${m.title}",
                                style = MaterialTheme.typography.titleMedium,
                                color = if (done) EmeraldPrimary else TextPrimary,
                            )
                            Text(m.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            Text("${m.category.label} • Reward $${m.rewardCash} • ${m.rewardXp} XP", style = MaterialTheme.typography.labelSmall, color = AmberLight)
                        }
                        if (!done) {
                            Button(
                                onClick = { onSelectMission(m.id) },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (active) EmeraldPrimary else ObsidianBorder,
                                    contentColor = if (active) ObsidianBg else TextPrimary,
                                ),
                            ) {
                                Text(if (active) "Active" else "Track")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShopBankDialog(
    save: WorldSaveData,
    onBuyItem: (String) -> Unit,
    onUseItem: (String) -> Unit,
    onDeposit: (Int) -> Unit,
    onWithdraw: (Int) -> Unit,
    onPayFine: () -> Unit,
    onClose: () -> Unit,
) {
    var tab by remember { mutableIntStateOf(0) } // 0=Shop, 1=Inventory, 2=Bank

    PanelScaffold(
        title = "Shop, Bag & Bank",
        subtitle = "Cash: $${save.cash} • Bank: $${save.bank}",
        onClose = onClose,
    ) {
        TabRow(selectedTabIndex = tab, containerColor = ObsidianSurfaceHigh) {
            Tab(selected = tab == 0, onClick = { tab = 0 }, text = { Text("Store") }, modifier = Modifier.height(48.dp))
            Tab(selected = tab == 1, onClick = { tab = 1 }, text = { Text("Bag") }, modifier = Modifier.height(48.dp))
            Tab(selected = tab == 2, onClick = { tab = 2 }, text = { Text("Bank") }, modifier = Modifier.height(48.dp))
        }
        Spacer(Modifier.height(10.dp))

        when (tab) {
            0 -> LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                items(GameplayCatalog.shopItems) { item ->
                    val owned = save.inventory[item.id] ?: 0
                    Surface(shape = RoundedCornerShape(14.dp), color = ObsidianSurfaceHigh, border = BorderStroke(1.dp, ObsidianBorder)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text("${item.name} ($owned)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            Button(
                                onClick = { onBuyItem(item.id) },
                                modifier = Modifier.height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = AmberGold, contentColor = ObsidianBg),
                            ) {
                                Text("$${item.price}")
                            }
                        }
                    }
                }
            }
            1 -> {
                val ownedItems = GameplayCatalog.shopItems.filter { (save.inventory[it.id] ?: 0) > 0 }
                if (ownedItems.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Your bag is empty — visit the Store tab!", color = TextSecondary)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxSize()) {
                        items(ownedItems) { item ->
                            val count = save.inventory[item.id] ?: 0
                            Surface(shape = RoundedCornerShape(14.dp), color = ObsidianSurfaceHigh, border = BorderStroke(1.dp, EmeraldPrimary.copy(alpha = 0.4f))) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${item.name} x$count", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                        Text(item.description, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                    }
                                    Button(
                                        onClick = { onUseItem(item.id) },
                                        modifier = Modifier.height(48.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary, contentColor = ObsidianBg),
                                    ) {
                                        Text("Use")
                                    }
                                }
                            }
                        }
                    }
                }
            }
            2 -> Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Surface(shape = RoundedCornerShape(16.dp), color = ObsidianSurfaceHigh, border = BorderStroke(1.dp, RiverCyan.copy(alpha = 0.5f))) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("National Bank Account", style = MaterialTheme.typography.titleMedium, color = RiverCyanLight)
                        Text("Balance: $${save.bank}", style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold), color = TextPrimary)
                        Text("Wallet Cash: $${save.cash}", style = MaterialTheme.typography.bodyLarge, color = EmeraldPrimary)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onDeposit(500) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Deposit $500") }
                    Button(onClick = { onDeposit(save.cash) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Deposit All") }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { onWithdraw(500) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Withdraw $500") }
                    OutlinedButton(onClick = { onWithdraw(2000) }, modifier = Modifier.weight(1f).height(48.dp)) { Text("Withdraw $2000") }
                }
                if (save.wantedLevel > 0) {
                    HorizontalDivider(color = ObsidianBorder)
                    Button(
                        onClick = onPayFine,
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CoralHealth, contentColor = TextPrimary),
                    ) {
                        Text("Pay Traffic Fine ($${save.wantedLevel * 120}) to Clear Alert")
                    }
                }
            }
        }
    }
}
