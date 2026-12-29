package com.example

import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import com.example.engine.WorldGlViewport
import com.example.ui.AppScreen
import com.example.ui.GameViewModel
import com.example.ui.OverlayPanel
import com.example.ui.screens.*
import com.example.ui.theme.SohanWorldTheme

class MainActivity : ComponentActivity() {
    private val vm: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            SohanWorldTheme {
                val screen by vm.screen.collectAsState()
                val overlay by vm.overlay.collectAsState()
                val hud by vm.hud.collectAsState()
                val save by vm.saveSnapshot.collectAsState()
                val hasSave by vm.hasSave.collectAsState()
                val npcInfo by vm.npcDialog.collectAsState()
                val sportState by vm.sportState.collectAsState()

                BackHandler(enabled = overlay != OverlayPanel.NONE || screen == AppScreen.PLAYING) {
                    if (overlay != OverlayPanel.NONE) vm.closeOverlay()
                    else vm.openOverlay(OverlayPanel.PAUSE)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    when (screen) {
                        AppScreen.MAIN_MENU -> {
                            MainMenuScreen(
                                hasSave = hasSave,
                                level = save.level,
                                cash = save.cash,
                                completedMissions = save.completedMissions.size,
                                onNewGame = { vm.startNewGame() },
                                onContinue = { vm.continueGame() },
                                onOpenCharacter = { vm.openOverlay(OverlayPanel.CHARACTER) },
                                onOpenGarage = { vm.openOverlay(OverlayPanel.GARAGE) },
                                onOpenWorldMap = { vm.openOverlay(OverlayPanel.WORLD_MAP) },
                                onOpenSettings = { vm.openOverlay(OverlayPanel.SETTINGS) },
                            )
                        }
                        AppScreen.PLAYING -> {
                            // Full-screen hardware-accelerated 3D OpenGL ES world!
                            WorldGlViewport(
                                engine = vm.engine,
                                onHudTick = { snap -> vm.onHudTick(snap) },
                                modifier = Modifier.fillMaxSize(),
                            )
                            HudOverlay(
                                hud = hud,
                                engine = vm.engine,
                                onOpenPanel = { vm.openOverlay(it) },
                                onInteract = { vm.triggerInteract() },
                                onToggleVehicle = { vm.engine.toggleVehicle(); vm.refreshState() },
                                onToggleCamera = { vm.engine.toggleCameraMode(); vm.refreshState() },
                                onJump = { vm.engine.jumpQueued = true },
                                onHorn = { vm.engine.soundHorn() },
                                onToggleLights = { vm.engine.toggleHeadlights(); vm.refreshState() },
                                onSaveQuick = { vm.saveProgress(silent = false) },
                            )
                        }
                    }

                    // Active Overlay Modals
                    when (overlay) {
                        OverlayPanel.NONE -> Unit
                        OverlayPanel.PAUSE -> PauseDialog(
                            onResume = { vm.closeOverlay() },
                            onOpen = { vm.openOverlay(it) },
                            onSave = { vm.saveProgress(silent = false) },
                            onMainMenu = { vm.returnToMainMenu() },
                        )
                        OverlayPanel.WORLD_MAP -> WorldMapDialog(
                            hud = hud,
                            save = save,
                            onSetGps = { x, z, lbl -> vm.engine.setGps(x, z, lbl); vm.refreshState() },
                            onFastTravel = { pt ->
                                vm.engine.fastTravel(pt)
                                vm.closeOverlay()
                            },
                            onClearGps = { vm.engine.clearGps(); vm.refreshState() },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.CHARACTER -> CharacterDialog(
                            custom = save.customization,
                            onUpdate = { fn -> vm.updateCustomization(fn) },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.GARAGE -> GarageDialog(
                            vehicles = synchronized(vm.engine.lock) { vm.engine.vehicles.toList() },
                            cash = save.cash,
                            onBuy = { id -> vm.engine.buyVehicle(id); vm.refreshState() },
                            onSpawn = { id ->
                                vm.engine.spawnVehicleNearPlayer(id)
                                if (screen == AppScreen.MAIN_MENU) vm.continueGame() else vm.closeOverlay()
                            },
                            onRefuel = { id -> vm.engine.refuelVehicle(id); vm.refreshState() },
                            onPaint = { id, col -> vm.engine.repaintVehicle(id, col); vm.refreshState() },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.BUSINESS -> BusinessDialog(
                            save = save,
                            onBuy = { id -> vm.engine.buyBusiness(id); vm.refreshState() },
                            onCollect = { id -> vm.engine.collectBusinessProfit(id); vm.refreshState() },
                            onHire = { id -> vm.engine.hireEmployee(id); vm.refreshState() },
                            onRestock = { id -> vm.engine.restockBusiness(id); vm.refreshState() },
                            onUpgrade = { id -> vm.engine.upgradeBusiness(id); vm.refreshState() },
                            onLocate = { x, z, lbl -> vm.engine.setGps(x, z, lbl); vm.closeOverlay() },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.JOBS -> JobsDialog(
                            activeJob = hud.activeJob,
                            onStartJob = { job -> vm.engine.startJob(job); vm.closeOverlay() },
                            onQuitJob = { vm.engine.quitJob(); vm.refreshState() },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.MISSIONS -> MissionsDialog(
                            save = save,
                            onSelectMission = { id -> vm.engine.selectMission(id); vm.closeOverlay() },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.SHOP_BANK -> ShopBankDialog(
                            save = save,
                            onBuyItem = { id -> vm.engine.buyShopItem(id); vm.refreshState() },
                            onUseItem = { id -> vm.engine.useInventoryItem(id); vm.refreshState() },
                            onDeposit = { amt -> vm.engine.depositBank(amt); vm.refreshState() },
                            onWithdraw = { amt -> vm.engine.withdrawBank(amt); vm.refreshState() },
                            onPayFine = { vm.engine.payTrafficFine(); vm.refreshState() },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.SETTINGS -> SettingsDialog(
                            save = save,
                            onUpdateSettings = { fn -> vm.updateSettings(fn) },
                            onSetWeather = { vm.setWeather(it) },
                            onSetSeason = { vm.setSeason(it) },
                            onSetTime = { vm.setTimeOfDay(it) },
                            onSaveNow = { vm.saveProgress(silent = false) },
                            onClose = { vm.closeOverlay() },
                        )
                        OverlayPanel.NPC_DIALOG -> npcInfo?.let { info ->
                            NpcDialogCard(info = info, onClose = { vm.closeOverlay() })
                        }
                        OverlayPanel.SPORTS -> sportState?.let { sp ->
                            SportsMinigameDialog(
                                state = sp,
                                onAction = { vm.attemptSportAction() },
                                onClose = { vm.closeOverlay() },
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        return if (vm.onKeyDown(keyCode)) true else super.onKeyDown(keyCode, event)
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        return if (vm.onKeyUp(keyCode)) true else super.onKeyUp(keyCode, event)
    }

    override fun onPause() {
        vm.saveProgress(silent = true)
        vm.soundEngine.isPlaying = false
        super.onPause()
    }
}
