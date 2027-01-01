package com.example.game.ui

import android.app.Application
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import androidx.lifecycle.AndroidViewModel
import com.example.game.audio.PersianAudioEngine
import com.example.game.engine.GameSimulation
import com.example.game.model.AppLanguage
import com.example.game.model.ArmorTier
import com.example.game.model.GameScreen
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsPreset
import com.example.game.model.GraphicsProfiler
import com.example.game.model.HudButtonOffset
import com.example.game.model.HudLayoutConfig
import com.example.game.model.HudSnapshot
import com.example.game.model.Localization
import com.example.game.model.PlayerProgress
import com.example.game.model.QualityProfile
import com.example.game.model.SaveData
import com.example.game.model.SaveRepository
import com.example.game.model.SkillBranch
import com.example.game.model.StageId
import com.example.game.model.TrialId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import kotlin.math.abs

data class AppUiState(
    val screen: GameScreen = GameScreen.MAIN_MENU,
    val activeTrial: TrialId = TrialId.KHAN_1_LION,
    val activeLevel: Int = 1,
    val progress: PlayerProgress = PlayerProgress(),
    val settings: GameSettings = GameSettings(),
    val detectedTier: GraphicsPreset = GraphicsPreset.HIGH,
    val qualityProfile: QualityProfile = GraphicsProfiler.resolveProfile(GraphicsPreset.AUTO, GraphicsPreset.HIGH),
    val hud: HudSnapshot = HudSnapshot()
) {
    val activeStage: StageId get() = StageId(activeTrial, activeLevel)
}

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val saveRepo = SaveRepository(application)
    val audioEngine = PersianAudioEngine(application)
    val simulation = GameSimulation()

    private val detectedTier = GraphicsProfiler.detectDeviceTier(application)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<AppUiState> = _uiState.asStateFlow()

    init {
        simulation.onSfx = { sfx -> audioEngine.playSfx(sfx) }
        audioEngine.musicVolume = _uiState.value.settings.musicVolume
        audioEngine.sfxVolume = _uiState.value.settings.sfxVolume
        audioEngine.narrationEnabled = _uiState.value.settings.voiceNarrationEnabled
        audioEngine.startMusicLoop()
    }

    private fun loadInitialState(): AppUiState {
        val sysLang = if (Locale.getDefault().language.equals("fa", ignoreCase = true)) {
            AppLanguage.FA
        } else {
            AppLanguage.EN
        }
        val loaded = saveRepo.load(defaultLanguage = sysLang)
        val profile = GraphicsProfiler.resolveProfile(loaded.settings.graphicsPreset, detectedTier)
        val startStage = StageId.fromGlobalIndex(loaded.progress.highestUnlockedStage)
        return AppUiState(
            progress = loaded.progress,
            settings = loaded.settings,
            detectedTier = detectedTier,
            qualityProfile = profile,
            activeTrial = startStage.season,
            activeLevel = startStage.safeLevel
        )
    }

    private fun persist() {
        val st = _uiState.value
        saveRepo.save(SaveData(st.progress, st.settings))
    }

    fun navigateTo(screen: GameScreen) {
        if (screen != GameScreen.CINEMATIC_INTRO && screen != GameScreen.CINEMATIC_OUTRO) {
            audioEngine.stopNarration()
        }
        _uiState.update { it.copy(screen = screen) }
    }

    fun startCampaignOrContinue() {
        val stage = StageId.fromGlobalIndex(_uiState.value.progress.highestUnlockedStage)
        beginStageIntro(stage)
    }

    fun beginTrialIntro(trial: TrialId) {
        beginStageIntro(StageId(trial, 1))
    }

    fun beginStageIntro(stage: StageId) {
        val safeLevel = stage.safeLevel
        simulation.startTrial(stage.season, _uiState.value.progress, level = safeLevel)
        _uiState.update {
            it.copy(
                activeTrial = stage.season,
                activeLevel = safeLevel,
                screen = GameScreen.CINEMATIC_INTRO,
                hud = simulation.buildHudSnapshot(60)
            )
        }
        val lang = _uiState.value.settings.language
        val title = Localization.stageTitle(stage, lang)
        val verse = if (stage.safeLevel == 1 || stage.isBossLevel) {
            "$title. ${Localization.trialText(stage.season, lang).introVerse}"
        } else {
            "$title. ${Localization.stageObjective(stage, lang)}"
        }
        audioEngine.speakNarration(verse, lang)
    }

    fun enterGameplayFromIntro() {
        audioEngine.stopNarration()
        _uiState.update { it.copy(screen = GameScreen.PLAYING) }
    }

    fun pauseGame() {
        if (_uiState.value.screen == GameScreen.PLAYING) {
            _uiState.update { it.copy(screen = GameScreen.PAUSED) }
        }
    }

    fun resumeGame() {
        if (_uiState.value.screen == GameScreen.PAUSED) {
            _uiState.update { it.copy(screen = GameScreen.PLAYING) }
        }
    }

    fun restartActiveTrial() {
        beginStageIntro(_uiState.value.activeStage)
    }

    fun onHudSnapshot(snapshot: HudSnapshot) {
        audioEngine.combatIntensity = snapshot.combatIntensity
        _uiState.update { it.copy(hud = snapshot) }
    }

    fun onTrialEnded(completed: Boolean) {
        if (!completed) {
            _uiState.update { it.copy(screen = GameScreen.GAME_OVER) }
            return
        }

        val stage = _uiState.value.activeStage
        val trial = stage.season
        _uiState.update { st ->
            val prev = st.progress
            val firstClearStage = stage.globalIndex !in prev.completedStages
            val xpGain = if (firstClearStage) stage.xpReward else stage.xpReward / 3
            val newXp = prev.xp + xpGain
            val bonusPoints = if (firstClearStage && (stage.safeLevel == 3 || stage.isBossLevel)) 1 else 0
            val nextUnlockedStage = (stage.globalIndex + 1).coerceAtMost(TrialId.TOTAL_STAGES)
                .coerceAtLeast(prev.highestUnlockedStage)
            val newCompletedStages = prev.completedStages + stage.globalIndex
            val completedTrialNow = stage.isBossLevel
            val newCompletedTrials = if (completedTrialNow) prev.completedTrials + trial.index else prev.completedTrials
            val nextUnlockedTrial = StageId.fromGlobalIndex(nextUnlockedStage).season.index
                .coerceAtLeast(prev.highestUnlockedTrial)
            val babrUnlocked = prev.babrArmorUnlocked || (completedTrialNow && trial.index >= 3)
            val divHelmUnlocked = prev.whiteDivHelmUnlocked || (completedTrialNow && trial.index >= 7)
            val nextArmor = when {
                divHelmUnlocked && completedTrialNow && trial.index == 7 -> ArmorTier.DIV_E_SEPID_HELM
                babrUnlocked && prev.equippedArmor == ArmorTier.CHAINMAIL -> ArmorTier.BABR_E_BAYAN
                else -> prev.equippedArmor
            }

            st.copy(
                screen = GameScreen.CINEMATIC_OUTRO,
                progress = prev.copy(
                    highestUnlockedTrial = nextUnlockedTrial,
                    completedTrials = newCompletedTrials,
                    highestUnlockedStage = nextUnlockedStage,
                    completedStages = newCompletedStages,
                    xp = newXp,
                    skillPoints = prev.skillPoints + bonusPoints,
                    babrArmorUnlocked = babrUnlocked,
                    whiteDivHelmUnlocked = divHelmUnlocked,
                    equippedArmor = nextArmor
                )
            )
        }
        persist()
        val lang = _uiState.value.settings.language
        val outro = if (stage.isBossLevel) {
            Localization.trialText(trial, lang).outroVerse
        } else {
            "${Localization.stageTitle(stage, lang)} — ${Localization.text("toast_stage_clear", lang)}"
        }
        audioEngine.speakNarration(outro, lang)
    }

    fun proceedAfterOutro() {
        audioEngine.stopNarration()
        val nextStage = _uiState.value.activeStage.next()
        if (nextStage == null) {
            _uiState.update { it.copy(screen = GameScreen.VICTORY_CREDITS) }
        } else {
            beginStageIntro(nextStage)
        }
    }

    fun upgradeSkill(branch: SkillBranch) {
        _uiState.update { st ->
            val p = st.progress
            if (p.skillPoints <= 0) return@update st
            val updated = when (branch) {
                SkillBranch.STRENGTH -> if (p.strengthLevel < 5) p.copy(strengthLevel = p.strengthLevel + 1, skillPoints = p.skillPoints - 1) else p
                SkillBranch.ARCHERY -> if (p.archeryLevel < 5) p.copy(archeryLevel = p.archeryLevel + 1, skillPoints = p.skillPoints - 1) else p
                SkillBranch.ENDURANCE -> if (p.enduranceLevel < 5) p.copy(enduranceLevel = p.enduranceLevel + 1, skillPoints = p.skillPoints - 1) else p
            }
            st.copy(progress = updated)
        }
        persist()
    }

    fun equipArmor(armor: ArmorTier) {
        _uiState.update { st ->
            val p = st.progress
            val unlocked = when (armor) {
                ArmorTier.CHAINMAIL -> true
                ArmorTier.BABR_E_BAYAN -> p.babrArmorUnlocked
                ArmorTier.DIV_E_SEPID_HELM -> p.whiteDivHelmUnlocked
            }
            if (!unlocked) return@update st
            st.copy(progress = p.copy(equippedArmor = armor))
        }
        persist()
    }

    fun updateSettings(transform: (GameSettings) -> GameSettings) {
        _uiState.update { st ->
            val next = transform(st.settings)
            val profile = GraphicsProfiler.resolveProfile(next.graphicsPreset, st.detectedTier)
            audioEngine.musicVolume = next.musicVolume
            audioEngine.sfxVolume = next.sfxVolume
            audioEngine.narrationEnabled = next.voiceNarrationEnabled
            st.copy(settings = next, qualityProfile = profile)
        }
        persist()
    }

    fun updateHudLayout(transform: (HudLayoutConfig) -> HudLayoutConfig) {
        updateSettings { it.copy(hudLayout = transform(it.hudLayout)) }
    }

    fun resetHudLayout() {
        updateSettings { it.copy(hudLayout = HudLayoutConfig()) }
    }

    fun setLanguage(language: AppLanguage) {
        audioEngine.stopNarration()
        updateSettings { it.copy(language = language) }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.settings.language == AppLanguage.EN) AppLanguage.FA else AppLanguage.EN
        setLanguage(next)
    }

    // Touch & Camera controls
    fun setMoveJoystick(x: Float, y: Float) {
        simulation.inputMoveX = x.coerceIn(-1f, 1f)
        simulation.inputMoveY = y.coerceIn(-1f, 1f)
    }

    fun rotateCamera(dx: Float, dy: Float) {
        val sens = _uiState.value.settings.cameraSensitivity * 0.22f
        simulation.cameraYawDeg = (simulation.cameraYawDeg + dx * sens) % 360f
        simulation.cameraPitchDeg = (simulation.cameraPitchDeg + dy * sens).coerceIn(-28f, 52f)
    }

    // Gamepad support (Bluetooth / USB controller)
    fun handleGenericMotion(event: MotionEvent): Boolean {
        if ((event.source and InputDevice.SOURCE_JOYSTICK) != InputDevice.SOURCE_JOYSTICK) return false
        if (_uiState.value.screen != GameScreen.PLAYING) return false

        val lx = event.getAxisValue(MotionEvent.AXIS_X)
        val ly = -event.getAxisValue(MotionEvent.AXIS_Y)
        val rx = event.getAxisValue(MotionEvent.AXIS_Z)
        val ry = event.getAxisValue(MotionEvent.AXIS_RZ)

        setMoveJoystick(if (abs(lx) > 0.14f) lx else 0f, if (abs(ly) > 0.14f) ly else 0f)
        if (abs(rx) > 0.15f || abs(ry) > 0.15f) {
            rotateCamera(rx * 14f, ry * 10f)
        }
        val lt = event.getAxisValue(MotionEvent.AXIS_LTRIGGER)
        val rt = event.getAxisValue(MotionEvent.AXIS_RTRIGGER)
        if (lt > 0.45f) simulation.isBlocking = true else if (lt < 0.2f) simulation.isBlocking = false
        if (rt > 0.65f) simulation.triggerHeavyAttack()
        return true
    }

    fun handleKeyDown(keyCode: Int): Boolean {
        if (_uiState.value.screen != GameScreen.PLAYING) return false
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_X -> { simulation.triggerLightAttack(); true }
            KeyEvent.KEYCODE_BUTTON_Y -> { simulation.triggerHeavyAttack(); true }
            KeyEvent.KEYCODE_BUTTON_B -> { simulation.triggerDodge(); true }
            KeyEvent.KEYCODE_BUTTON_A -> { simulation.triggerJump(); true }
            KeyEvent.KEYCODE_BUTTON_L1 -> { simulation.toggleMountRakhsh(); true }
            KeyEvent.KEYCODE_BUTTON_R1 -> { simulation.switchWeapon(); true }
            KeyEvent.KEYCODE_BUTTON_SELECT -> { simulation.toggleCameraMode(); true }
            KeyEvent.KEYCODE_BUTTON_START -> { pauseGame(); true }
            else -> false
        }
    }

    override fun onCleared() {
        super.onCleared()
        audioEngine.release()
    }
}
