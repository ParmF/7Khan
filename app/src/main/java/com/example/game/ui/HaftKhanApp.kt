package com.example.game.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.game.engine.HaftKhanGLSurfaceView
import com.example.game.engine.HaftKhanRenderer
import com.example.game.model.GameScreen

@Composable
fun HaftKhanApp(viewModel: GameViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val layoutDir = if (state.settings.language.isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        when (state.screen) {
            GameScreen.MAIN_MENU -> MainMenuScreen(
                state = state,
                onPlay = viewModel::startCampaignOrContinue,
                onTrialSelect = { viewModel.navigateTo(GameScreen.TRIAL_SELECT) },
                onSkillArmory = { viewModel.navigateTo(GameScreen.SKILL_ARMORY) },
                onSettings = { viewModel.navigateTo(GameScreen.SETTINGS) }
            )
            GameScreen.TRIAL_SELECT -> TrialSelectScreen(
                state = state,
                onSelectTrial = viewModel::beginTrialIntro,
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )
            GameScreen.SKILL_ARMORY -> SkillArmoryScreen(
                state = state,
                onUpgradeSkill = viewModel::upgradeSkill,
                onEquipArmor = viewModel::equipArmor,
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )
            GameScreen.SETTINGS -> SettingsScreen(
                state = state,
                onUpdateSettings = viewModel::updateSettings,
                onOpenHudCustomizer = { viewModel.navigateTo(GameScreen.HUD_CUSTOMIZER) },
                onBack = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )
            GameScreen.HUD_CUSTOMIZER -> HudCustomizerScreen(
                state = state,
                onUpdateHud = viewModel::updateHudLayout,
                onReset = viewModel::resetHudLayout,
                onBack = { viewModel.navigateTo(GameScreen.SETTINGS) }
            )
            GameScreen.CINEMATIC_INTRO -> CinematicVerseOverlay(
                trial = state.activeTrial,
                isIntro = true,
                state = state,
                onContinue = viewModel::enterGameplayFromIntro
            )
            GameScreen.CINEMATIC_OUTRO -> CinematicVerseOverlay(
                trial = state.activeTrial,
                isIntro = false,
                state = state,
                onContinue = viewModel::proceedAfterOutro
            )
            GameScreen.PLAYING, GameScreen.PAUSED -> {
                GameplayViewport(viewModel = viewModel, state = state)
            }
            GameScreen.GAME_OVER -> EndOutcomeScreen(
                isVictory = false,
                state = state,
                onPrimary = viewModel::restartActiveTrial,
                onMainMenu = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )
            GameScreen.VICTORY_CREDITS -> EndOutcomeScreen(
                isVictory = true,
                state = state,
                onPrimary = { viewModel.navigateTo(GameScreen.MAIN_MENU) },
                onMainMenu = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )
        }
    }
}

@Composable
private fun GameplayViewport(
    viewModel: GameViewModel,
    state: AppUiState
) {
    val context = LocalContext.current
    val renderer = remember {
        HaftKhanRenderer(
            context = context,
            sim = viewModel.simulation,
            onHudUpdate = viewModel::onHudSnapshot,
            onTrialEnded = viewModel::onTrialEnded
        )
    }

    renderer.paused = (state.screen == GameScreen.PAUSED)
    renderer.qualityProfile = state.qualityProfile
    renderer.equippedArmor = state.progress.equippedArmor
    renderer.motionBlurEnabled = state.settings.motionBlurEnabled

    val glView = remember {
        HaftKhanGLSurfaceView(
            context = context,
            renderer = renderer,
            onCameraSwipe = viewModel::rotateCamera
        )
    }

    DisposableEffect(glView) {
        glView.onResume()
        onDispose { glView.onPause() }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            factory = { glView },
            modifier = Modifier.fillMaxSize()
        )

        if (state.screen == GameScreen.PLAYING) {
            InGameHudOverlay(
                state = state,
                onMoveJoystick = viewModel::setMoveJoystick,
                onAttack = viewModel.simulation::triggerLightAttack,
                onHeavyAttack = viewModel.simulation::triggerHeavyAttack,
                onDodge = viewModel.simulation::triggerDodge,
                onBlockChange = { viewModel.simulation.isBlocking = it },
                onJump = viewModel.simulation::triggerJump,
                onBowAimChange = { viewModel.simulation.isAimingBow = it },
                onCycleArrow = viewModel.simulation::cycleArrowType,
                onMountRakhsh = viewModel.simulation::toggleMountRakhsh,
                onSwitchWeapon = viewModel.simulation::switchWeapon,
                onToggleCamera = viewModel.simulation::toggleCameraMode,
                onPause = viewModel::pauseGame
            )
        } else if (state.screen == GameScreen.PAUSED) {
            PauseMenuOverlay(
                state = state,
                onResume = viewModel::resumeGame,
                onRestart = viewModel::restartActiveTrial,
                onMainMenu = { viewModel.navigateTo(GameScreen.MAIN_MENU) }
            )
        }
    }
}
