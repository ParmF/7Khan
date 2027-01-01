package com.example.game.model

enum class WeaponType {
    GORZ,
    SHAMSHIR,
    BOW
}

enum class ArrowType {
    IRON,
    FIRE,
    PIERCING
}

enum class PickupKind {
    SHAMSHIR,
    GORZ,
    BOW,
    FIRE_ARROWS,
    PIERCE_ARROWS,
    HEALTH_ELIXIR
}

enum class CameraMode {
    THIRD_PERSON,
    FIRST_PERSON
}

enum class GraphicsPreset {
    AUTO,
    LOW,
    MEDIUM,
    HIGH,
    ULTRA
}

enum class AppLanguage(val isRtl: Boolean, val code: String) {
    EN(isRtl = false, code = "en"),
    FA(isRtl = true, code = "fa")
}

enum class SkillBranch {
    STRENGTH,
    ARCHERY,
    ENDURANCE
}

enum class ArmorTier(val defenseBonus: Float, val requiredTrial: Int) {
    CHAINMAIL(defenseBonus = 0.0f, requiredTrial = 1),
    BABR_E_BAYAN(defenseBonus = 0.28f, requiredTrial = 3),
    DIV_E_SEPID_HELM(defenseBonus = 0.42f, requiredTrial = 7)
}

enum class TrialId(val index: Int, val allowsRakhsh: Boolean, val xpReward: Int) {
    KHAN_1_LION(1, allowsRakhsh = true, xpReward = 150),
    KHAN_2_DESERT(2, allowsRakhsh = true, xpReward = 180),
    KHAN_3_DRAGON(3, allowsRakhsh = true, xpReward = 240),
    KHAN_4_SORCERESS(4, allowsRakhsh = true, xpReward = 260),
    KHAN_5_OLAD(5, allowsRakhsh = true, xpReward = 300),
    KHAN_6_ARZHANG(6, allowsRakhsh = false, xpReward = 360),
    KHAN_7_DIV_SEPID(7, allowsRakhsh = false, xpReward = 500);

    companion object {
        const val LEVELS_PER_SEASON = 7
        const val TOTAL_STAGES = 7 * LEVELS_PER_SEASON

        fun fromIndex(index: Int): TrialId = entries.firstOrNull { it.index == index } ?: KHAN_1_LION
    }
}

data class StageId(
    val season: TrialId,
    val level: Int
) {
    val safeLevel: Int get() = level.coerceIn(1, TrialId.LEVELS_PER_SEASON)
    val globalIndex: Int get() = (season.index - 1) * TrialId.LEVELS_PER_SEASON + safeLevel
    val isBossLevel: Boolean get() = safeLevel == TrialId.LEVELS_PER_SEASON
    val xpReward: Int
        get() = if (isBossLevel) {
            season.xpReward
        } else {
            ((season.xpReward * 0.42f) + safeLevel * 18f).toInt()
        }

    fun next(): StageId? = if (globalIndex >= TrialId.TOTAL_STAGES) null else fromGlobalIndex(globalIndex + 1)

    companion object {
        fun fromGlobalIndex(index: Int): StageId {
            val clamped = index.coerceIn(1, TrialId.TOTAL_STAGES)
            val seasonIdx = (clamped - 1) / TrialId.LEVELS_PER_SEASON + 1
            val lvl = (clamped - 1) % TrialId.LEVELS_PER_SEASON + 1
            return StageId(TrialId.fromIndex(seasonIdx), lvl)
        }

        fun allStages(): List<StageId> = (1..TrialId.TOTAL_STAGES).map { fromGlobalIndex(it) }
    }
}

enum class GameScreen {
    MAIN_MENU,
    TRIAL_SELECT,
    SKILL_ARMORY,
    SETTINGS,
    HUD_CUSTOMIZER,
    CINEMATIC_INTRO,
    PLAYING,
    PAUSED,
    CINEMATIC_OUTRO,
    GAME_OVER,
    VICTORY_CREDITS
}

data class HudButtonOffset(
    val dx: Float = 0f,
    val dy: Float = 0f
)

data class HudLayoutConfig(
    val joystickOffset: HudButtonOffset = HudButtonOffset(),
    val attackOffset: HudButtonOffset = HudButtonOffset(),
    val heavyOffset: HudButtonOffset = HudButtonOffset(),
    val dodgeOffset: HudButtonOffset = HudButtonOffset(),
    val jumpOffset: HudButtonOffset = HudButtonOffset(),
    val bowOffset: HudButtonOffset = HudButtonOffset(),
    val mountOffset: HudButtonOffset = HudButtonOffset(),
    val weaponOffset: HudButtonOffset = HudButtonOffset(),
    val buttonScale: Float = 1.0f
)

data class GameSettings(
    val graphicsPreset: GraphicsPreset = GraphicsPreset.AUTO,
    val motionBlurEnabled: Boolean = true,
    val musicVolume: Float = 0.7f,
    val sfxVolume: Float = 0.85f,
    val voiceNarrationEnabled: Boolean = true,
    val subtitlesEnabled: Boolean = true,
    val cameraSensitivity: Float = 1.0f,
    val language: AppLanguage = AppLanguage.EN,
    val hudLayout: HudLayoutConfig = HudLayoutConfig()
)

data class PlayerProgress(
    val highestUnlockedTrial: Int = 1,
    val completedTrials: Set<Int> = emptySet(),
    val highestUnlockedStage: Int = (highestUnlockedTrial - 1) * TrialId.LEVELS_PER_SEASON + 1,
    val completedStages: Set<Int> = emptySet(),
    val xp: Int = 0,
    val skillPoints: Int = 1,
    val strengthLevel: Int = 0,
    val archeryLevel: Int = 0,
    val enduranceLevel: Int = 0,
    val babrArmorUnlocked: Boolean = false,
    val whiteDivHelmUnlocked: Boolean = false,
    val equippedArmor: ArmorTier = ArmorTier.CHAINMAIL
) {
    fun maxHealth(): Float = 140f + enduranceLevel * 25f
    fun maxStamina(): Float = 100f + enduranceLevel * 18f
    fun meleeMultiplier(): Float = 1.0f + strengthLevel * 0.18f
    fun archeryMultiplier(): Float = 1.0f + archeryLevel * 0.20f
    fun damageReduction(): Float = equippedArmor.defenseBonus + enduranceLevel * 0.03f

    fun isSeasonUnlocked(season: TrialId): Boolean {
        val firstStage = StageId(season, 1).globalIndex
        return firstStage <= highestUnlockedStage || season.index <= highestUnlockedTrial
    }

    fun isStageUnlocked(stage: StageId): Boolean {
        return stage.globalIndex <= highestUnlockedStage
    }

    fun isStageCompleted(stage: StageId): Boolean {
        return stage.globalIndex in completedStages || stage.season.index in completedTrials
    }

    fun seasonCompletedCount(season: TrialId): Int {
        return (1..TrialId.LEVELS_PER_SEASON).count { lvl ->
            isStageCompleted(StageId(season, lvl))
        }
    }
}

data class QualityProfile(
    val resolvedTier: GraphicsPreset,
    val targetFps: Int,
    val renderScale: Float,
    val particleMultiplier: Float,
    val shadowDetail: Int,
    val fogEnabled: Boolean,
    val rimLightingEnabled: Boolean
)

data class HudSnapshot(
    val trial: TrialId = TrialId.KHAN_1_LION,
    val level: Int = 1,
    val levelCount: Int = TrialId.LEVELS_PER_SEASON,
    val playerHp: Float = 140f,
    val playerMaxHp: Float = 140f,
    val stamina: Float = 100f,
    val maxStamina: Float = 100f,
    val rakhshHp: Float = 180f,
    val rakhshMaxHp: Float = 180f,
    val isMounted: Boolean = false,
    val canMountRakhsh: Boolean = false,
    val thirst: Float = 100f,
    val heat: Float = 0f,
    val equippedWeapon: WeaponType = WeaponType.GORZ,
    val selectedArrow: ArrowType = ArrowType.IRON,
    val arrowsRemaining: Int = 24,
    val isAimingBow: Boolean = false,
    val isBlocking: Boolean = false,
    val cameraMode: CameraMode = CameraMode.THIRD_PERSON,
    val bossNameKey: String? = null,
    val bossHp: Float = 0f,
    val bossMaxHp: Float = 0f,
    val bossStagger: Float = 0f,
    val bossPhase: Int = 1,
    val objectiveKey: String = "obj_khan1",
    val objectiveProgress: String = "",
    val compassBearingDeg: Float = 0f,
    val objectiveDistanceMeters: Int = 0,
    val comboCount: Int = 0,
    val combatIntensity: Float = 0f,
    val fps: Int = 60,
    val toastMessageKey: String? = null,
    val nearbyPickup: PickupKind? = null
)
