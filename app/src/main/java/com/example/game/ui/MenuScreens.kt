package com.example.game.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.model.AppLanguage
import com.example.game.model.ArmorTier
import com.example.game.model.GameScreen
import com.example.game.model.GraphicsPreset
import com.example.game.model.HudButtonOffset
import com.example.game.model.Localization
import com.example.game.model.SkillBranch
import com.example.game.model.StageId
import com.example.game.model.TrialId
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BurnishedGold
import com.example.ui.theme.CrimsonPomegranate
import com.example.ui.theme.LapisBlue
import com.example.ui.theme.LapisDeep
import com.example.ui.theme.ObsidianNight
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.StoneSurface
import com.example.ui.theme.StoneSurfaceElevated
import com.example.ui.theme.TurquoiseGem
import kotlin.math.roundToInt

@Composable
fun MainMenuScreen(
    state: AppUiState,
    onPlay: () -> Unit,
    onTrialSelect: () -> Unit,
    onSkillArmory: () -> Unit,
    onSettings: () -> Unit,
    onToggleLanguage: () -> Unit
) {
    val lang = state.settings.language
    Box(modifier = Modifier.fillMaxSize().background(ObsidianNight)) {
        Image(
            painter = painterResource(id = R.drawable.img_hero_rostam_1797272827298),
            contentDescription = Localization.gameTitle(lang),
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            ObsidianNight.copy(alpha = 0.72f),
                            ObsidianNight.copy(alpha = 0.45f),
                            ObsidianNight.copy(alpha = 0.94f)
                        )
                    )
                )
        )

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            val isWide = maxWidth > 620.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 580.dp)
                    .align(Alignment.Center),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        OutlinedButton(
                            onClick = onToggleLanguage,
                            modifier = Modifier.height(48.dp).testTag("language_toggle_button"),
                            border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.75f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = LapisDeep.copy(alpha = 0.82f),
                                contentColor = BrightGold
                            ),
                            shape = RoundedCornerShape(24.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp)
                        ) {
                            Icon(Icons.Default.Language, contentDescription = Localization.text("language", lang), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (lang == AppLanguage.EN) "فارسی" else "English",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    PersianOrnamentHeader(
                        title = Localization.gameTitle(lang),
                        subtitle = Localization.gameSubtitle(lang)
                    )
                    Spacer(Modifier.height(10.dp))
                    val totalCleared = StageId.allStages().count { state.progress.isStageCompleted(it) }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatBadge("${Localization.text("xp_label", lang)}: ${Localization.localizeDigits("${state.progress.xp}", lang)}")
                        StatBadge("${Localization.text("skill_points", lang)}: ${Localization.localizeDigits("${state.progress.skillPoints}", lang)}")
                        StatBadge(Localization.format("stages_progress_fmt", lang, totalCleared))
                    }
                }

                Column(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 420.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val hasProgress = state.progress.highestUnlockedStage > 1 || state.progress.completedStages.isNotEmpty() || state.progress.completedTrials.isNotEmpty()
                    val resumeStage = StageId.fromGlobalIndex(state.progress.highestUnlockedStage)
                    val playLabel = if (hasProgress) {
                        Localization.format("continue_stage_fmt", lang, resumeStage.season.index, resumeStage.safeLevel)
                    } else {
                        Localization.text("play_campaign", lang)
                    }
                    Button(
                        onClick = onPlay,
                        modifier = Modifier.fillMaxWidth().height(56.dp).testTag("play_campaign_button"),
                        colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(playLabel, style = MaterialTheme.typography.titleLarge)
                    }

                    val rowButtons: @Composable () -> Unit = {
                        PersianMenuButton(
                            label = Localization.text("trial_select", lang),
                            icon = Icons.Default.Star,
                            tag = "trial_select_button",
                            onClick = onTrialSelect,
                            modifier = Modifier.weight(1f)
                        )
                        PersianMenuButton(
                            label = Localization.text("skill_armory", lang),
                            icon = Icons.Default.Shield,
                            tag = "skill_armory_button",
                            onClick = onSkillArmory,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            rowButtons()
                        }
                    } else {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            rowButtons()
                        }
                    }

                    OutlinedButton(
                        onClick = onSettings,
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("settings_button"),
                        border = BorderStroke(1.5.dp, BurnishedGold.copy(alpha = 0.7f)),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = LapisDeep.copy(alpha = 0.78f),
                            contentColor = ParchmentCream
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Settings, contentDescription = null, tint = BurnishedGold)
                        Spacer(Modifier.width(8.dp))
                        Text(Localization.text("settings", lang), style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun PersianMenuButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(52.dp).testTag(tag),
        colors = ButtonDefaults.buttonColors(containerColor = LapisBlue.copy(alpha = 0.92f), contentColor = ParchmentCream),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.65f)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = BrightGold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
fun TrialSelectScreen(
    state: AppUiState,
    onSelectStage: (StageId) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = state.settings.language
    var selectedSeason by remember {
        mutableStateOf(StageId.fromGlobalIndex(state.progress.highestUnlockedStage).season)
    }
    val seasonUnlocked = state.progress.isSeasonUnlocked(selectedSeason)
    val seasonCleared = state.progress.seasonCompletedCount(selectedSeason)
    val seasonInfo = Localization.trialText(selectedSeason, lang)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(LapisDeep, ObsidianNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        TopScreenBar(title = Localization.text("seasons_title", lang), onBack = onBack, backDesc = Localization.text("back", lang))
        Spacer(Modifier.height(10.dp))

        // Horizontal Season selector (7 Khans = 7 Seasons)
        LazyRow(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(horizontal = 4.dp)
        ) {
            items(TrialId.entries) { season ->
                val unlocked = state.progress.isSeasonUnlocked(season)
                val cleared = state.progress.seasonCompletedCount(season)
                val allDone = cleared >= TrialId.LEVELS_PER_SEASON
                val isSelected = season == selectedSeason
                Card(
                    modifier = Modifier
                        .width(122.dp)
                        .testTag("trial_card_${season.index}")
                        .clickable { selectedSeason = season },
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isSelected -> LapisBlue
                            unlocked -> StoneSurfaceElevated
                            else -> StoneSurface.copy(alpha = 0.55f)
                        }
                    ),
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = when {
                            isSelected -> BrightGold
                            allDone -> TurquoiseGem
                            unlocked -> BurnishedGold.copy(alpha = 0.55f)
                            else -> Color.Gray.copy(alpha = 0.3f)
                        }
                    )
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                Localization.format("season_fmt", lang, season.index),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) BrightGold else if (unlocked) ParchmentCream else Color.Gray
                            )
                            if (allDone) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = TurquoiseGem, modifier = Modifier.size(16.dp))
                            } else if (!unlocked) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(14.dp))
                            }
                        }
                        Text(
                            Localization.localizeDigits("$cleared/${TrialId.LEVELS_PER_SEASON}", lang),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (allDone) TurquoiseGem else BrightGold.copy(alpha = 0.9f)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // Selected Season summary banner
        Card(
            modifier = Modifier.fillMaxWidth().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
            colors = CardDefaults.cardColors(containerColor = LapisDeep.copy(alpha = 0.9f)),
            border = BorderStroke(1.dp, if (seasonCleared >= TrialId.LEVELS_PER_SEASON) TurquoiseGem else BurnishedGold.copy(alpha = 0.65f))
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(seasonInfo.title, style = MaterialTheme.typography.titleLarge, color = BrightGold)
                    Text(
                        if (seasonUnlocked) seasonInfo.subtitle else Localization.text("season_locked_hint", lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (seasonUnlocked) TurquoiseGem else Color.Gray
                    )
                }
                StatBadge(Localization.format("season_progress_fmt", lang, seasonCleared))
            }
        }

        Spacer(Modifier.height(10.dp))

        // 7 playable levels inside the selected Season
        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 760.dp).align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items((1..TrialId.LEVELS_PER_SEASON).toList()) { level ->
                val stage = StageId(selectedSeason, level)
                val unlocked = state.progress.isStageUnlocked(stage)
                val completed = state.progress.isStageCompleted(stage)
                val isBoss = stage.isBossLevel
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("level_card_${selectedSeason.index}_$level")
                        .clickable(enabled = unlocked) { onSelectStage(stage) },
                    colors = CardDefaults.cardColors(
                        containerColor = when {
                            isBoss && unlocked -> Color(0xFF341820)
                            unlocked -> StoneSurfaceElevated
                            else -> StoneSurface.copy(alpha = 0.52f)
                        }
                    ),
                    border = BorderStroke(
                        width = if (isBoss) 1.5.dp else 1.dp,
                        color = when {
                            completed -> TurquoiseGem
                            isBoss && unlocked -> CrimsonPomegranate
                            unlocked -> BurnishedGold.copy(alpha = 0.65f)
                            else -> Color.Gray.copy(alpha = 0.25f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        completed -> TurquoiseGem.copy(alpha = 0.2f)
                                        isBoss && unlocked -> CrimsonPomegranate.copy(alpha = 0.3f)
                                        unlocked -> LapisBlue
                                        else -> Color.DarkGray.copy(alpha = 0.45f)
                                    }
                                )
                                .border(
                                    1.5.dp,
                                    when {
                                        completed -> TurquoiseGem
                                        isBoss -> BrightGold
                                        unlocked -> BurnishedGold
                                        else -> Color.Gray
                                    },
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                Localization.format("level_badge_fmt", lang, level),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (unlocked) BrightGold else Color.Gray
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                Localization.stageTitle(stage, lang),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (unlocked) (if (isBoss) BrightGold else ParchmentCream) else Color.Gray
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                Localization.stageObjective(stage, lang),
                                style = MaterialTheme.typography.bodySmall,
                                color = if (unlocked) ParchmentCream.copy(alpha = 0.8f) else Color.Gray.copy(alpha = 0.7f)
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                Localization.format("xp_reward_fmt", lang, stage.xpReward),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (unlocked) TurquoiseGem else Color.Gray
                            )
                        }

                        if (completed) {
                            Icon(Icons.Default.CheckCircle, contentDescription = Localization.text("completed", lang), tint = TurquoiseGem, modifier = Modifier.size(28.dp))
                        } else if (!unlocked) {
                            Icon(Icons.Default.Lock, contentDescription = Localization.text("locked", lang), tint = Color.Gray, modifier = Modifier.size(24.dp))
                        } else {
                            Icon(Icons.Default.PlayArrow, contentDescription = Localization.text("begin_battle", lang), tint = if (isBoss) BrightGold else BurnishedGold, modifier = Modifier.size(30.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SkillArmoryScreen(
    state: AppUiState,
    onUpgradeSkill: (SkillBranch) -> Unit,
    onEquipArmor: (ArmorTier) -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = state.settings.language
    val p = state.progress

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(LapisDeep, ObsidianNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        TopScreenBar(title = Localization.text("skill_armory", lang), onBack = onBack, backDesc = Localization.text("back", lang))
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatBadge("${Localization.text("skill_points", lang)}: ${Localization.localizeDigits("${p.skillPoints}", lang)}")
                    StatBadge("${Localization.text("xp_label", lang)}: ${Localization.localizeDigits("${p.xp}", lang)}")
                }
            }
            item {
                Text(Localization.text("skills_header", lang), style = MaterialTheme.typography.headlineMedium, color = BrightGold)
            }
            item {
                SkillUpgradeCard(
                    title = Localization.text("branch_strength", lang),
                    desc = Localization.text("branch_strength_desc", lang),
                    levelLabel = Localization.format("level_fmt", lang, Localization.text("branch_strength", lang), p.strengthLevel),
                    canUpgrade = p.skillPoints > 0 && p.strengthLevel < 5,
                    upgradeLabel = Localization.text("upgrade", lang),
                    onUpgrade = { onUpgradeSkill(SkillBranch.STRENGTH) }
                )
            }
            item {
                SkillUpgradeCard(
                    title = Localization.text("branch_archery", lang),
                    desc = Localization.text("branch_archery_desc", lang),
                    levelLabel = Localization.format("level_fmt", lang, Localization.text("branch_archery", lang), p.archeryLevel),
                    canUpgrade = p.skillPoints > 0 && p.archeryLevel < 5,
                    upgradeLabel = Localization.text("upgrade", lang),
                    onUpgrade = { onUpgradeSkill(SkillBranch.ARCHERY) }
                )
            }
            item {
                SkillUpgradeCard(
                    title = Localization.text("branch_endurance", lang),
                    desc = Localization.text("branch_endurance_desc", lang),
                    levelLabel = Localization.format("level_fmt", lang, Localization.text("branch_endurance", lang), p.enduranceLevel),
                    canUpgrade = p.skillPoints > 0 && p.enduranceLevel < 5,
                    upgradeLabel = Localization.text("upgrade", lang),
                    onUpgrade = { onUpgradeSkill(SkillBranch.ENDURANCE) }
                )
            }
            item {
                Spacer(Modifier.height(6.dp))
                Text(Localization.text("armory_header", lang), style = MaterialTheme.typography.headlineMedium, color = BrightGold)
            }
            items(ArmorTier.entries) { armor ->
                val unlocked = when (armor) {
                    ArmorTier.CHAINMAIL -> true
                    ArmorTier.BABR_E_BAYAN -> p.babrArmorUnlocked
                    ArmorTier.DIV_E_SEPID_HELM -> p.whiteDivHelmUnlocked
                }
                val title = when (armor) {
                    ArmorTier.CHAINMAIL -> Localization.text("armor_chainmail", lang)
                    ArmorTier.BABR_E_BAYAN -> Localization.text("armor_babr", lang)
                    ArmorTier.DIV_E_SEPID_HELM -> Localization.text("armor_div", lang)
                }
                val isEquipped = p.equippedArmor == armor
                Card(
                    colors = CardDefaults.cardColors(containerColor = StoneSurfaceElevated),
                    border = BorderStroke(1.dp, if (isEquipped) TurquoiseGem else BurnishedGold.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(title, style = MaterialTheme.typography.titleMedium, color = ParchmentCream)
                            Text(
                                if (unlocked) Localization.format("armor_bonus_fmt", lang, (armor.defenseBonus * 100).roundToInt())
                                else Localization.format("locked_trial", lang, armor.requiredTrial),
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (unlocked) TurquoiseGem else Color.Gray
                            )
                        }
                        Button(
                            onClick = { onEquipArmor(armor) },
                            enabled = unlocked && !isEquipped,
                            colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)
                        ) {
                            Text(if (isEquipped) Localization.text("equipped", lang) else Localization.text("equip", lang))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkillUpgradeCard(
    title: String,
    desc: String,
    levelLabel: String,
    canUpgrade: Boolean,
    upgradeLabel: String,
    onUpgrade: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = StoneSurfaceElevated),
        border = BorderStroke(1.dp, BurnishedGold.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(levelLabel, style = MaterialTheme.typography.titleMedium, color = BrightGold)
                Text(desc, style = MaterialTheme.typography.bodyMedium, color = ParchmentCream.copy(alpha = 0.8f))
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = onUpgrade,
                enabled = canUpgrade,
                colors = ButtonDefaults.buttonColors(containerColor = TurquoiseGem, contentColor = ObsidianNight)
            ) {
                Text(upgradeLabel)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: AppUiState,
    onUpdateSettings: ((com.example.game.model.GameSettings) -> com.example.game.model.GameSettings) -> Unit,
    onOpenHudCustomizer: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val s = state.settings
    val lang = s.language

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(LapisDeep, ObsidianNight)))
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        TopScreenBar(title = Localization.text("settings", lang), onBack = onBack, backDesc = Localization.text("back", lang))
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.fillMaxSize().widthIn(max = 680.dp).align(Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            item {
                Text(
                    Localization.format(
                        "quality_summary_fmt",
                        lang,
                        Localization.text("graphics_quality", lang),
                        Localization.presetLabel(state.qualityProfile.resolvedTier, lang),
                        state.qualityProfile.targetFps
                    ),
                    style = MaterialTheme.typography.titleMedium,
                    color = BrightGold
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    GraphicsPreset.entries.forEach { preset ->
                        FilterChip(
                            selected = s.graphicsPreset == preset,
                            onClick = { onUpdateSettings { it.copy(graphicsPreset = preset) } },
                            label = { Text(Localization.presetLabel(preset, lang), style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BurnishedGold,
                                selectedLabelColor = ObsidianNight
                            )
                        )
                    }
                }
            }

            item {
                SettingToggleRow(
                    label = Localization.text("motion_blur", lang),
                    checked = s.motionBlurEnabled,
                    onChecked = { v -> onUpdateSettings { it.copy(motionBlurEnabled = v) } }
                )
                SettingToggleRow(
                    label = Localization.text("voice_narration", lang),
                    checked = s.voiceNarrationEnabled,
                    onChecked = { v -> onUpdateSettings { it.copy(voiceNarrationEnabled = v) } }
                )
                SettingToggleRow(
                    label = Localization.text("subtitles", lang),
                    checked = s.subtitlesEnabled,
                    onChecked = { v -> onUpdateSettings { it.copy(subtitlesEnabled = v) } }
                )
            }

            item {
                SettingSliderRow(
                    label = Localization.text("music_vol", lang),
                    value = s.musicVolume,
                    range = 0f..1f,
                    onChange = { v -> onUpdateSettings { it.copy(musicVolume = v) } }
                )
                SettingSliderRow(
                    label = Localization.text("sfx_vol", lang),
                    value = s.sfxVolume,
                    range = 0f..1f,
                    onChange = { v -> onUpdateSettings { it.copy(sfxVolume = v) } }
                )
                SettingSliderRow(
                    label = Localization.text("cam_sens", lang),
                    value = s.cameraSensitivity,
                    range = 0.4f..2.0f,
                    onChange = { v -> onUpdateSettings { it.copy(cameraSensitivity = v) } }
                )
            }

            item {
                Text(Localization.text("language", lang), style = MaterialTheme.typography.titleMedium, color = BrightGold)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AppLanguage.entries.forEach { option ->
                        FilterChip(
                            selected = s.language == option,
                            onClick = { onUpdateSettings { it.copy(language = option) } },
                            label = { Text(if (option == AppLanguage.EN) "English (LTR)" else "فارسی (RTL)") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TurquoiseGem,
                                selectedLabelColor = ObsidianNight
                            )
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = onOpenHudCustomizer,
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("customize_hud_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = LapisBlue, contentColor = ParchmentCream),
                    border = BorderStroke(1.dp, BurnishedGold)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = BrightGold)
                    Spacer(Modifier.width(8.dp))
                    Text(Localization.text("customize_hud", lang))
                }
            }
        }
    }
}

@Composable
fun HudCustomizerScreen(
    state: AppUiState,
    onUpdateHud: ((com.example.game.model.HudLayoutConfig) -> com.example.game.model.HudLayoutConfig) -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)
    val lang = state.settings.language
    val layout = state.settings.hudLayout

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LapisDeep)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
    ) {
        Column(modifier = Modifier.align(Alignment.TopCenter), horizontalAlignment = Alignment.CenterHorizontally) {
            TopScreenBar(title = Localization.text("customize_hud", lang), onBack = onBack, backDesc = Localization.text("back", lang))
            Text(Localization.text("hud_drag_hint", lang), style = MaterialTheme.typography.bodyMedium, color = ParchmentCream)
            Spacer(Modifier.height(8.dp))
            SettingSliderRow(
                label = "${Localization.text("btn_scale", lang)}: ${Localization.localizeDigits("${(layout.buttonScale * 100).roundToInt()}%", lang)}",
                value = layout.buttonScale,
                range = 0.75f..1.35f,
                onChange = { v -> onUpdateHud { it.copy(buttonScale = v) } }
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = onReset) { Text(Localization.text("reset_hud", lang)) }
                Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = BurnishedGold, contentColor = ObsidianNight)) {
                    Text(Localization.text("save_layout", lang))
                }
            }
        }

        // Draggable button proxies in physical LTR layout matching gameplay HUD
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Box(modifier = Modifier.fillMaxSize()) {
                DraggableHudProxy(
                    label = Localization.text("joy_short", lang),
                    offset = layout.joystickOffset,
                    modifier = Modifier.align(Alignment.BottomStart).padding(24.dp),
                    onDrag = { dx, dy -> onUpdateHud { it.copy(joystickOffset = HudButtonOffset(it.joystickOffset.dx + dx, it.joystickOffset.dy + dy)) } }
                )
                DraggableHudProxy(
                    label = Localization.text("attack", lang),
                    offset = layout.attackOffset,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 20.dp, bottom = 20.dp),
                    onDrag = { dx, dy -> onUpdateHud { it.copy(attackOffset = HudButtonOffset(it.attackOffset.dx + dx, it.attackOffset.dy + dy)) } }
                )
                DraggableHudProxy(
                    label = Localization.text("jump", lang),
                    offset = layout.jumpOffset,
                    modifier = Modifier.align(Alignment.BottomEnd).padding(end = 104.dp, bottom = 24.dp),
                    onDrag = { dx, dy -> onUpdateHud { it.copy(jumpOffset = HudButtonOffset(it.jumpOffset.dx + dx, it.jumpOffset.dy + dy)) } }
                )
            }
        }
    }
}

@Composable
private fun DraggableHudProxy(
    label: String,
    offset: HudButtonOffset,
    modifier: Modifier = Modifier,
    onDrag: (Float, Float) -> Unit
) {
    Box(
        modifier = modifier
            .offset { IntOffset(offset.dx.roundToInt(), offset.dy.roundToInt()) }
            .size(64.dp)
            .clip(CircleShape)
            .background(LapisBlue.copy(alpha = 0.85f))
            .border(2.dp, BurnishedGold, CircleShape)
            .pointerInput(Unit) {
                detectDragGestures { change, dragAmount ->
                    change.consume()
                    onDrag(dragAmount.x, dragAmount.y)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = BrightGold, textAlign = TextAlign.Center)
    }
}

@Composable
private fun TopScreenBar(title: String, onBack: () -> Unit, backDesc: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = backDesc, tint = BrightGold)
        }
        Spacer(Modifier.width(8.dp))
        Text(title, style = MaterialTheme.typography.headlineLarge, color = BrightGold)
    }
}

@Composable
private fun PersianOrnamentHeader(title: String, subtitle: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LapisDeep.copy(alpha = 0.72f))
            .drawBehind {
                drawLine(BurnishedGold, Offset(16f, 10f), Offset(size.width - 16f, 10f), strokeWidth = 2f)
                drawLine(BurnishedGold, Offset(16f, size.height - 10f), Offset(size.width - 16f, size.height - 10f), strokeWidth = 2f)
            }
            .padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.displayLarge, color = BrightGold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream, textAlign = TextAlign.Center)
    }
}

@Composable
private fun StatBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(LapisBlue.copy(alpha = 0.85f))
            .border(1.dp, BurnishedGold.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = BrightGold)
    }
}

@Composable
private fun SettingToggleRow(label: String, checked: Boolean, onChecked: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
        Switch(checked = checked, onCheckedChange = onChecked)
    }
}

@Composable
private fun SettingSliderRow(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ParchmentCream)
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(thumbColor = BurnishedGold, activeTrackColor = TurquoiseGem)
        )
    }
}
