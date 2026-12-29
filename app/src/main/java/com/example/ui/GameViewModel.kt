package com.example.ui

import android.app.Application
import android.view.KeyEvent
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.data.SaveManager
import com.example.engine.GameWorldEngine
import com.example.model.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.abs

enum class AppScreen {
    MAIN_MENU,
    PLAYING,
}

enum class OverlayPanel {
    NONE,
    PAUSE,
    WORLD_MAP,
    GARAGE,
    CHARACTER,
    BUSINESS,
    JOBS,
    MISSIONS,
    SHOP_BANK,
    SETTINGS,
    NPC_DIALOG,
    SPORTS,
}

class GameViewModel(application: Application) : AndroidViewModel(application) {
    val engine = GameWorldEngine()
    val soundEngine = SoundEngine()
    private val saveManager = SaveManager(application.applicationContext)

    private val _screen = MutableStateFlow(AppScreen.MAIN_MENU)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _overlay = MutableStateFlow(OverlayPanel.NONE)
    val overlay: StateFlow<OverlayPanel> = _overlay.asStateFlow()

    private val _hud = MutableStateFlow(engine.buildSnapshot())
    val hud: StateFlow<HudSnapshot> = _hud.asStateFlow()

    private val _saveSnapshot = MutableStateFlow(engine.exportSaveData())
    val saveSnapshot: StateFlow<WorldSaveData> = _saveSnapshot.asStateFlow()

    private val _hasSave = MutableStateFlow(saveManager.hasSavedGame())
    val hasSave: StateFlow<Boolean> = _hasSave.asStateFlow()

    private val _npcDialog = MutableStateFlow<NpcDialogInfo?>(null)
    val npcDialog: StateFlow<NpcDialogInfo?> = _npcDialog.asStateFlow()

    private val _sportState = MutableStateFlow<SportMinigameState?>(null)
    val sportState: StateFlow<SportMinigameState?> = _sportState.asStateFlow()

    init {
        soundEngine.start()
        // Auto-load settings/save preview if present
        saveManager.load()?.let { saved ->
            engine.loadSaveData(saved)
            _saveSnapshot.value = engine.exportSaveData()
            soundEngine.settings = saved.settings
        }
        // Auto-save loop every 30s during gameplay
        viewModelScope.launch {
            while (true) {
                delay(30_000L)
                if (_screen.value == AppScreen.PLAYING && engine.settings.autoSaveEnabled) {
                    saveProgress(silent = true)
                }
            }
        }
        // Sports timing meter loop
        viewModelScope.launch {
            var dir = 1f
            while (true) {
                delay(30L)
                val sp = _sportState.value
                if (sp != null && !sp.finished) {
                    var nextPos = sp.meterPos + 0.042f * dir
                    if (nextPos >= 1f) { nextPos = 1f; dir = -1f }
                    if (nextPos <= 0f) { nextPos = 0f; dir = 1f }
                    _sportState.value = sp.copy(meterPos = nextPos)
                }
            }
        }
    }

    fun onHudTick(snapshot: HudSnapshot) {
        _hud.value = snapshot
        soundEngine.isPlaying = (_screen.value == AppScreen.PLAYING && _overlay.value == OverlayPanel.NONE)
        soundEngine.weather = snapshot.weather
        soundEngine.inVehicle = snapshot.inVehicle
        soundEngine.vehicleSpeedNorm = (snapshot.vehicleSpeedKmh / 140f).coerceIn(0f, 1f)
        soundEngine.isMovingOnFoot = !snapshot.inVehicle && engine.playerMoveSpeed > 0.5f
        val sfx = engine.pendingSoundEvent
        if (sfx != null) {
            engine.pendingSoundEvent = null
            soundEngine.playSfx(sfx)
        }
    }

    fun startNewGame() {
        engine.resetNewGame()
        engine.paused = false
        _screen.value = AppScreen.PLAYING
        _overlay.value = OverlayPanel.NONE
        refreshState()
        saveProgress(silent = true)
    }

    fun continueGame() {
        saveManager.load()?.let { engine.loadSaveData(it) }
        engine.paused = false
        _screen.value = AppScreen.PLAYING
        _overlay.value = OverlayPanel.NONE
        refreshState()
    }

    fun openOverlay(panel: OverlayPanel) {
        _overlay.value = panel
        engine.paused = panel != OverlayPanel.NONE
        if (panel != OverlayPanel.NONE) {
            engine.inputMoveX = 0f; engine.inputMoveY = 0f
            engine.inputThrottle = 0f; engine.inputBrake = 0f; engine.inputSteer = 0f
            refreshState()
        }
    }

    fun closeOverlay() {
        _overlay.value = OverlayPanel.NONE
        _npcDialog.value = null
        _sportState.value = null
        engine.paused = (_screen.value != AppScreen.PLAYING)
        refreshState()
    }

    fun returnToMainMenu() {
        saveProgress(silent = true)
        engine.paused = true
        _overlay.value = OverlayPanel.NONE
        _screen.value = AppScreen.MAIN_MENU
        soundEngine.isPlaying = false
    }

    fun saveProgress(silent: Boolean = false) {
        val data = engine.exportSaveData()
        val ok = saveManager.save(data)
        _hasSave.value = ok || saveManager.hasSavedGame()
        if (!silent) {
            synchronized(engine.lock) {
                engine.pushToast(if (ok) "Game saved locally!" else "Save failed.")
            }
            refreshState()
        }
    }

    fun triggerInteract() {
        val prompt = engine.currentPrompt ?: return
        when (prompt.actionKind) {
            InteractActionKind.ENTER_BUILDING -> engine.enterBuildingById(prompt.refId)
            InteractActionKind.EXIT_BUILDING -> engine.exitInterior()
            InteractActionKind.TALK_NPC -> {
                val npc = engine.getNpc(prompt.refId) ?: return
                _npcDialog.value = NpcDialogInfo(npc.id, npc.name, npc.role.title, npc.greeting)
                openOverlay(OverlayPanel.NPC_DIALOG)
            }
            InteractActionKind.OPEN_SHOP -> openOverlay(OverlayPanel.SHOP_BANK)
            InteractActionKind.OPEN_BANK, InteractActionKind.USE_ATM -> openOverlay(OverlayPanel.SHOP_BANK)
            InteractActionKind.OPEN_GARAGE -> openOverlay(OverlayPanel.GARAGE)
            InteractActionKind.OPEN_BUSINESS -> openOverlay(OverlayPanel.BUSINESS)
            InteractActionKind.REST_BED -> engine.restAndSleep()
            InteractActionKind.PLAY_SPORT -> {
                val sp = runCatching { SportType.valueOf(prompt.refId) }.getOrNull() ?: return
                _sportState.value = SportMinigameState(sport = sp)
                openOverlay(OverlayPanel.SPORTS)
            }
            InteractActionKind.COMPLETE_MISSION_STEP, InteractActionKind.COMPLETE_JOB_STEP -> Unit
        }
        refreshState()
    }

    fun attemptSportAction() {
        val sp = _sportState.value ?: return
        if (sp.finished) {
            closeOverlay()
            return
        }
        val accuracy = 1f - abs(sp.meterPos - 0.5f) * 2f
        val pts = when {
            accuracy >= 0.78f -> 2
            accuracy >= 0.45f -> 1
            else -> 0
        }
        val newScore = sp.score + pts
        val left = sp.attemptsLeft - 1
        val msg = when (pts) {
            2 -> "Perfect timing! +2"
            1 -> "Solid shot! +1"
            else -> "Missed! Try center zone"
        }
        if (left <= 0) {
            engine.awardSportReward(sp.sport, newScore)
            _sportState.value = sp.copy(score = newScore, attemptsLeft = 0, resultMessage = "Finished! Final Score: $newScore", finished = true)
            refreshState()
        } else {
            _sportState.value = sp.copy(score = newScore, attemptsLeft = left, resultMessage = msg)
        }
    }

    fun updateCustomization(update: (CharacterCustomization) -> CharacterCustomization) {
        synchronized(engine.lock) {
            engine.customization = update(engine.customization)
        }
        refreshState()
    }

    fun updateSettings(update: (GameSettings) -> GameSettings) {
        synchronized(engine.lock) {
            engine.settings = update(engine.settings)
            soundEngine.settings = engine.settings
        }
        refreshState()
    }

    fun setWeather(weather: WeatherType) {
        synchronized(engine.lock) { engine.weather = weather }
        refreshState()
    }

    fun setSeason(season: Season) {
        synchronized(engine.lock) { engine.season = season }
        refreshState()
    }

    fun setTimeOfDay(hour: Float) {
        synchronized(engine.lock) { engine.timeOfDay = hour.coerceIn(0f, 23.9f) }
        refreshState()
    }

    fun refreshState() {
        _saveSnapshot.value = engine.exportSaveData()
        _hud.value = engine.buildSnapshot()
    }

    // Hardware PC / Tablet Keyboard support!
    fun onKeyDown(keyCode: Int): Boolean {
        if (_screen.value != AppScreen.PLAYING) return false
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> { engine.inputMoveY = 1f; engine.inputThrottle = 1f }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> { engine.inputMoveY = -1f; engine.inputBrake = 1f }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> { engine.inputMoveX = -1f; engine.inputSteer = -1f }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> { engine.inputMoveX = 1f; engine.inputSteer = 1f }
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> engine.inputSprint = true
            KeyEvent.KEYCODE_SPACE -> engine.jumpQueued = true
            KeyEvent.KEYCODE_E -> triggerInteract()
            KeyEvent.KEYCODE_F -> { engine.toggleVehicle(); refreshState() }
            KeyEvent.KEYCODE_C -> { engine.toggleCameraMode(); refreshState() }
            KeyEvent.KEYCODE_H -> engine.soundHorn()
            KeyEvent.KEYCODE_L -> { engine.toggleHeadlights(); refreshState() }
            KeyEvent.KEYCODE_M -> openOverlay(OverlayPanel.WORLD_MAP)
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_ESCAPE -> {
                if (_overlay.value != OverlayPanel.NONE) closeOverlay() else openOverlay(OverlayPanel.PAUSE)
            }
            else -> return false
        }
        return true
    }

    fun onKeyUp(keyCode: Int): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_DPAD_UP -> { engine.inputMoveY = 0f; engine.inputThrottle = 0f }
            KeyEvent.KEYCODE_S, KeyEvent.KEYCODE_DPAD_DOWN -> { engine.inputMoveY = 0f; engine.inputBrake = 0f }
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_DPAD_LEFT -> { engine.inputMoveX = 0f; engine.inputSteer = 0f }
            KeyEvent.KEYCODE_D, KeyEvent.KEYCODE_DPAD_RIGHT -> { engine.inputMoveX = 0f; engine.inputSteer = 0f }
            KeyEvent.KEYCODE_SHIFT_LEFT, KeyEvent.KEYCODE_SHIFT_RIGHT -> engine.inputSprint = false
            else -> return false
        }
        return true
    }

    override fun onCleared() {
        soundEngine.stop()
        super.onCleared()
    }
}
