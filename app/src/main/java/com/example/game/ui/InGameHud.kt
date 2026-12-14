package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.ArrowType
import com.example.game.model.CameraMode
import com.example.game.model.GameScreen
import com.example.game.model.Localization
import com.example.game.model.TrialId
import com.example.game.model.WeaponType
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonEmber
import com.example.ui.theme.CrimsonPomegranate
import com.example.ui.theme.LapisBlue
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StoneSurface
import com.example.ui.theme.TurquoiseGem
import kotlin.math.hypot
import kotlin.math.roundToInt

@Composable
fun InGameHudOverlay(
    state: AppUiState,
    onMoveJoystick: (Float, Float) -> Unit,
    onAttack: () -> Unit,
    onHeavyAttack: () -> Unit,
    onDodge: () -> Unit,
    onBlockChange: (Boolean) -> Unit,
    onJump: () -> Unit,
    onBowAimChange: (Boolean) -> Unit,
    onCycleArrow: () -> Unit,
    onMountRakhsh: () -> Unit,
    onSwitchWeapon: () -> Unit,
    onToggleCamera: () -> Unit,
    onPause: () -> Unit
) {
    val hud = state.hud
    val lang = state.settings.language
    val layout = state.settings.hudLayout
    val scale = layout.buttonScale

    BackHandler(onBack = onPause)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(12.dp)
    ) {
        // Subtle motion blur vignette when moving fast or dodging
        if (state.settings.motionBlurEnabled && hud.isMounted) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    color = Color.Transparent,
                    radius = size.minDimension * 0.6f
                )
            }
        }

        // Top-left status bars: HP, Stamina, Rakhsh, Thirst
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .widthIn(max = 220.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(ObsidianNight.copy(alpha = 0.68f))
                .border(1.dp, BurnishedGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            HudBar(
                label = "${Localization.text("hp", lang)} ${hud.playerHp.toInt()}/${hud.playerMaxHp.toInt()}",
                fraction = hud.playerHp / hud.playerMaxHp.coerceAtLeast(1f),
                color = CrimsonEmber
            )
            HudBar(
                label = Localization.text("stamina", lang),
                fraction = hud.stamina / hud.maxStamina.coerceAtLeast(1f),
                color = TurquoiseGem
            )
            if (hud.trial.allowsRakhsh) {
                HudBar(
                    label = Localization.text("rakhsh", lang),
                    fraction = hud.rakhshHp / hud.rakhshMaxHp.coerceAtLeast(1f),
                    color = BurnishedGold
                )
            }
            if (hud.trial == TrialId.KHAN_2_DESERT) {
                HudBar(
                    label = "${Localization.text("thirst", lang)} ${hud.thirst.toInt()}%",
                    fraction = hud.thirst / 100f,
                    color = Color(0xFF38BDF8)
                )
            }
        }

        // Top-center objective & Boss health bar
        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val trialText = Localization.trialText(hud.trial, lang)
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(LapisDeep.copy(alpha = 0.78f))
                    .border(1.dp, BurnishedGold.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 12.dp, vertical = 5.dp)
            ) {
                val objLine = buildString {
                    append(trialText.objective)
                    if (hud.objectiveProgress.isNotEmpty()) append(" (${hud.objectiveProgress})")
                    append(" • ${hud.objectiveDistanceMeters}m")
                }
                Text(objLine, style = MaterialTheme.typography.labelSmall, color = BrightGold, textAlign = TextAlign.Center)
            }

            if (hud.bossNameKey != null && hud.bossHp > 0f) {
                Spacer(Modifier.height(6.dp))
                Column(
                    modifier = Modifier
                        .widthIn(max = 280.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianNight.copy(alpha = 0.78f))
                        .border(1.dp, CrimsonPomegranate, RoundedCornerShape(10.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    val phaseTag = if (hud.trial == TrialId.KHAN_7_DIV_SEPID) " (P${hud.bossPhase})" else ""
                    Text("${Localization.text(hud.bossNameKey, lang)}$phaseTag", style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
                    Spacer(Modifier.height(3.dp))
                    LinearProgressIndicator(
                        progress = { (hud.bossHp / hud.bossMaxHp.coerceAtLeast(1f)).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp)),
                        color = CrimsonEmber,
                        trackColor = Color.DarkGray
                    )
                }
            }

            AnimatedVisibility(visible = hud.toastMessageKey != null) {
                hud.toastMessageKey?.let { key ->
                    Spacer(Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(TurquoiseGem.copy(alpha = 0.9f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Text(Localization.text(key, lang), style = MaterialTheme.typography.labelLarge, color = ObsidianNight)
                    }
                }
            }
        }

        // Top-right: FPS, Camera 3P/1P Toggle, Pause
        Row(
            modifier = Modifier.align(Alignment.TopEnd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "${hud.fps} FPS",
                style = MaterialTheme.typography.labelSmall,
                color = BrightGold,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ObsidianNight.copy(alpha = 0.6f))
                    .padding(horizontal = 6.dp, vertical = 4.dp)
            )
            Button(
                onClick = onToggleCamera,
                modifier = Modifier.height(48.dp).testTag("camera_toggle_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LapisBlue.copy(alpha = 0.85f), contentColor = BrightGold),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp)
            ) {
                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (hud.cameraMode == CameraMode.THIRD_PERSON) Localization.text("cam_3p", lang) else Localization.text("cam_1p", lang))
            }
            IconButton(
                onClick = onPause,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ObsidianNight.copy(alpha = 0.7f))
                    .border(1.dp, BurnishedGold, CircleShape)
                    .testTag("pause_button")
            ) {
                Icon(Icons.Default.Pause, contentDescription = Localization.text("paused", lang), tint = BrightGold)
            }
        }

        // Bow crosshair in center when aiming or in 1P
        if (hud.isAimingBow || hud.cameraMode == CameraMode.FIRST_PERSON) {
            Canvas(modifier = Modifier.size(28.dp).align(Alignment.Center)) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(color = BrightGold.copy(alpha = 0.85f), radius = 3f, center = c)
                drawLine(BrightGold, Offset(c.x - 12f, c.y), Offset(c.x - 5f, c.y), strokeWidth = 2f)
                drawLine(BrightGold, Offset(c.x + 5f, c.y), Offset(c.x + 12f, c.y), strokeWidth = 2f)
                drawLine(BrightGold, Offset(c.x, c.y - 12f), Offset(c.x, c.y - 5f), strokeWidth = 2f)
                drawLine(BrightGold, Offset(c.x, c.y + 5f), Offset(c.x, c.y + 12f), strokeWidth = 2f)
            }
        }

        // Bottom-left Virtual Joystick
        VirtualJoystick(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 10.dp, bottom = 10.dp)
                .offset { IntOffset(layout.joystickOffset.dx.roundToInt(), layout.joystickOffset.dy.roundToInt()) },
            sizeDp = (118 * scale).dp,
            onMove = onMoveJoystick
        )

        // Bottom-center Weapon & Rakhsh quick strip
        Row(
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val weaponLabel = when (hud.equippedWeapon) {
                WeaponType.GORZ -> Localization.text("weapon_gorz", lang)
                WeaponType.SHAMSHIR -> Localization.text("weapon_sword", lang)
                WeaponType.BOW -> "${Localization.text("weapon_bow", lang)} (${hud.arrowsRemaining})"
            }
            Button(
                onClick = onSwitchWeapon,
                modifier = Modifier.height(48.dp).testTag("weapon_switch_button"),
                colors = ButtonDefaults.buttonColors(containerColor = LapisBlue.copy(alpha = 0.88f), contentColor = BrightGold),
                border = BorderStroke(1.dp, BurnishedGold)
            ) {
                Text(weaponLabel, style = MaterialTheme.typography.labelLarge)
            }

            if (hud.equippedWeapon == WeaponType.BOW) {
                val arrowLabel = when (hud.selectedArrow) {
                    ArrowType.IRON -> Localization.text("arrow_iron", lang)
                    ArrowType.FIRE -> Localization.text("arrow_fire", lang)
                    ArrowType.PIERCING -> Localization.text("arrow_piercing", lang)
                }
                OutlinedButton(
                    onClick = onCycleArrow,
                    modifier = Modifier.height(48.dp).testTag("arrow_type_button"),
                    border = BorderStroke(1.dp, TurquoiseGem)
                ) {
                    Text(arrowLabel, color = TurquoiseGem, style = MaterialTheme.typography.labelSmall)
                }
            }

            if (hud.canMountRakhsh) {
                Button(
                    onClick = onMountRakhsh,
                    modifier = Modifier.height(48.dp).testTag("mount_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hud.isMounted) TurquoiseGem else BurnishedGold,
                        contentColor = ObsidianNight
                    )
                ) {
                    Text(
                        if (hud.isMounted) Localization.text("dismount", lang) else Localization.text("mount", lang),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        // Bottom-right Action Cluster
        Box(modifier = Modifier.align(Alignment.BottomEnd)) {
            val btnSize = (58 * scale).dp
            // Primary Attack
            ActionCircleButton(
                label = if (hud.equippedWeapon == WeaponType.BOW) Localization.text("fire", lang) else Localization.text("attack", lang),
                color = CrimsonPomegranate,
                sizeDp = (66 * scale).dp,
                tag = "attack_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 10.dp, bottom = 10.dp)
                    .offset { IntOffset(layout.attackOffset.dx.roundToInt(), layout.attackOffset.dy.roundToInt()) },
                onClick = onAttack
            )
            // Heavy Attack
            ActionCircleButton(
                label = Localization.text("heavy", lang),
                color = BurnishedGold.copy(alpha = 0.85f),
                textColor = ObsidianNight,
                sizeDp = btnSize,
                tag = "heavy_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 86.dp, bottom = 12.dp)
                    .offset { IntOffset(layout.heavyOffset.dx.roundToInt(), layout.heavyOffset.dy.roundToInt()) },
                onClick = onHeavyAttack
            )
            // Dodge
            ActionCircleButton(
                label = Localization.text("dodge", lang),
                color = LapisBlue,
                sizeDp = btnSize,
                tag = "dodge_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 86.dp)
                    .offset { IntOffset(layout.dodgeOffset.dx.roundToInt(), layout.dodgeOffset.dy.roundToInt()) },
                onClick = onDodge
            )
            // Jump
            ActionCircleButton(
                label = Localization.text("jump", lang),
                color = StoneSurface,
                sizeDp = (50 * scale).dp,
                tag = "jump_button",
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 86.dp, bottom = 84.dp)
                    .offset { IntOffset(layout.jumpOffset.dx.roundToInt(), layout.jumpOffset.dy.roundToInt()) },
                onClick = onJump
            )
            // Block or Bow Aim hold button
            val holdLabel = if (hud.equippedWeapon == WeaponType.BOW) Localization.text("aim", lang) else Localization.text("block", lang)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 152.dp, bottom = 26.dp)
                    .size((52 * scale).dp)
                    .clip(CircleShape)
                    .background(if (hud.isBlocking || hud.isAimingBow) TurquoiseGem else LapisDeep.copy(alpha = 0.88f))
                    .border(1.5.dp, TurquoiseGem, CircleShape)
                    .testTag("bow_aim_button")
                    .pointerInput(hud.equippedWeapon) {
                        detectTapGestures(
                            onPress = {
                                if (hud.equippedWeapon == WeaponType.BOW) onBowAimChange(true) else onBlockChange(true)
                                tryAwaitRelease()
                                onBowAimChange(false)
                                onBlockChange(false)
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(holdLabel, style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
            }
        }
    }
}

@Composable
private fun HudBar(label: String, fraction: Float, color: Color) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = ParchmentCream)
        Spacer(Modifier.height(2.dp))
        LinearProgressIndicator(
            progress = { fraction.coerceIn(0f, 1f) },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = Color.DarkGray.copy(alpha = 0.6f)
        )
    }
}

@Composable
private fun VirtualJoystick(
    modifier: Modifier = Modifier,
    sizeDp: Dp,
    onMove: (Float, Float) -> Unit
) {
    var knobOffset by remember { mutableStateOf(Offset.Zero) }
    Box(
        modifier = modifier
            .size(sizeDp)
            .clip(CircleShape)
            .background(ObsidianNight.copy(alpha = 0.45f))
            .border(2.dp, BurnishedGold.copy(alpha = 0.65f), CircleShape)
            .pointerInput(Unit) {
                val maxR = size.width * 0.36f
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
                        val nx = knobOffset.x + dragAmount.x
                        val ny = knobOffset.y + dragAmount.y
                        val dist = hypot(nx, ny).coerceAtLeast(1f)
                        val clamped = if (dist > maxR) Offset(nx / dist * maxR, ny / dist * maxR) else Offset(nx, ny)
                        knobOffset = clamped
                        onMove(clamped.x / maxR, -clamped.y / maxR)
                    }
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(knobOffset.x.roundToInt(), knobOffset.y.roundToInt()) }
                .size(sizeDp * 0.40f)
                .clip(CircleShape)
                .background(BurnishedGold.copy(alpha = 0.85f))
                .border(1.5.dp, ParchmentCream, CircleShape)
        )
    }
}

@Composable
private fun ActionCircleButton(
    label: String,
    color: Color,
    sizeDp: Dp,
    tag: String,
    modifier: Modifier = Modifier,
    textColor: Color = ParchmentCream,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.size(sizeDp).testTag(tag),
        shape = CircleShape,
        colors = ButtonDefaults.buttonColors(containerColor = color.copy(alpha = 0.90f), contentColor = textColor),
        border = BorderStroke(1.5.dp, BurnishedGold),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, maxLines = 1)
    }
}

@Composable
fun CinematicVerseOverlay(
    trial: TrialId,
    isIntro: Boolean,
    state: AppUiState,
    onContinue: () -> Unit
) {
    val lang = state.settings.language
    val info = Localization.trialText(trial, lang)
    BackHandler(onBack = onContinue)

    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        if (trial == TrialId.KHAN_7_DIV_SEPID) {
            Image(
                painter = painterResource(id = R.drawable.img_div_sepid_cave_1797272828777),
                contentDescription = info.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.42f
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.img_hero_rostam_1797272827298),
                contentDescription = info.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
                alpha = 0.32f
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(24.dp)
                .widthIn(max = 580.dp)
                .align(Alignment.Center),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(info.title, style = MaterialTheme.typography.displayLarge, color = BrightGold, textAlign = TextAlign.Center)
            Spacer(Modifier.height(6.dp))
            Text(info.subtitle, style = MaterialTheme.typography.titleLarge, color = TurquoiseGem)
            Spacer(Modifier.height(20.dp))

            if (state.settings.subtitlesEnabled) {
                Card(
                    colors = CardDefaults.cardColors(containerColor = LapisDeep.copy(alpha = 0.86f)),
                    border = BorderStroke(1.5.dp, BurnishedGold)
                ) {
                    Text(
                        text = if (isIntro) info.introVerse else info.outroVerse,
                        style = MaterialTheme.typography.bodyLarge,
                        color = ParchmentCream,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(20.dp)
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onContinue,
                modifier = Modifier.height(54.dp).widthIn(min = 200.dp).testTag("cinematic_continue_button"),
                colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
            ) {
                Text(
                    text = if (isIntro) Localization.text("begin_battle", lang) else Localization.text("next_trial", lang),
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
fun PauseMenuOverlay(
    state: AppUiState,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    onMainMenu: () -> Unit
) {
    val lang = state.settings.language
    BackHandler(onBack = onResume)

    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianNight.copy(alpha = 0.80f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.padding(24.dp).widthIn(max = 360.dp),
            colors = CardDefaults.cardColors(containerColor = LapisDeep),
            border = BorderStroke(2.dp, BurnishedGold)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(Localization.text("paused", lang), style = MaterialTheme.typography.headlineLarge, color = BrightGold)
                Button(
                    onClick = onResume,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
                ) { Text(Localization.text("resume", lang)) }
                OutlinedButton(
                    onClick = onRestart,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(Localization.text("restart_trial", lang), color = ParchmentCream) }
                OutlinedButton(
                    onClick = onMainMenu,
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(Localization.text("main_menu", lang), color = CrimsonEmber) }
            }
        }
    }
}

@Composable
fun EndOutcomeScreen(
    isVictory: Boolean,
    state: AppUiState,
    onPrimary: () -> Unit,
    onMainMenu: () -> Unit
) {
    val lang = state.settings.language
    Box(
        modifier = Modifier.fillMaxSize().background(ObsidianNight.copy(alpha = 0.92f)),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.padding(24.dp).widthIn(max = 440.dp),
            colors = CardDefaults.cardColors(containerColor = LapisDeep),
            border = BorderStroke(2.dp, if (isVictory) TurquoiseGem else CrimsonEmber)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = Localization.text(if (isVictory) "victory_title" else "defeat_title", lang),
                    style = MaterialTheme.typography.headlineLarge,
                    color = if (isVictory) BrightGold else CrimsonEmber,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = Localization.text(if (isVictory) "victory_desc" else "defeat_desc", lang),
                    style = MaterialTheme.typography.bodyLarge,
                    color = ParchmentCream,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onPrimary,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
                ) {
                    Text(Localization.text(if (isVictory) "main_menu" else "retry", lang))
                }
                if (!isVictory) {
                    OutlinedButton(onClick = onMainMenu, modifier = Modifier.fillMaxWidth().height(48.dp)) {
                        Text(Localization.text("main_menu", lang), color = ParchmentCream)
                    }
                }
            }
        }
    }
}
