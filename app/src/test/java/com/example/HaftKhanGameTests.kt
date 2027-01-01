package com.example

import com.example.game.engine.AiState
import com.example.game.engine.EnemyKind
import com.example.game.engine.GameSimulation
import com.example.game.engine.PropKind
import com.example.game.model.AppLanguage
import com.example.game.model.ArmorTier
import com.example.game.model.ArrowType
import com.example.game.model.CameraMode
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsPreset
import com.example.game.model.GraphicsProfiler
import com.example.game.model.HudButtonOffset
import com.example.game.model.HudLayoutConfig
import com.example.game.model.Localization
import com.example.game.model.PickupKind
import com.example.game.model.PlayerProgress
import com.example.game.model.SaveData
import com.example.game.model.SaveSerializer
import com.example.game.model.StageId
import com.example.game.model.TrialId
import com.example.game.model.WeaponType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class HaftKhanGameTests {

    @Test
    fun combatComboAndStaminaWork() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_1_LION, PlayerProgress())
        val initialStamina = sim.stamina

        sim.triggerLightAttack()
        assertEquals(1, sim.comboStep)
        assertTrue(sim.stamina < initialStamina)

        repeat(20) { sim.step(0.03f) }
        sim.triggerLightAttack()
        assertEquals(2, sim.comboStep)

        sim.switchWeapon()
        assertEquals(WeaponType.SHAMSHIR, sim.equippedWeapon)
        sim.switchWeapon()
        assertEquals(WeaponType.BOW, sim.equippedWeapon)

        sim.cycleArrowType()
        assertEquals(ArrowType.FIRE, sim.selectedArrow)
        val arrowsBefore = sim.arrowsRemaining
        sim.fireBow()
        assertEquals(arrowsBefore - 1, sim.arrowsRemaining)
    }

    @Test
    fun rakhshMountAndCameraToggleWork() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_1_LION, PlayerProgress())
        assertFalse(sim.rakhsh.mounted)
        // Far from Rakhsh at spawn -> mount prompt hidden and toggle does not mount
        assertFalse(sim.buildHudSnapshot(60).canMountRakhsh)
        sim.toggleMountRakhsh()
        assertFalse(sim.rakhsh.mounted)

        // Move close to Rakhsh -> mount prompt appears and toggle mounts
        sim.playerPos.set(sim.rakhsh.pos.x - 1.5f, sim.rakhsh.pos.y, sim.rakhsh.pos.z)
        assertTrue(sim.buildHudSnapshot(60).canMountRakhsh)
        sim.toggleMountRakhsh()
        assertTrue(sim.rakhsh.mounted)
        // Mounted -> button remains visible so player can dismount
        assertTrue(sim.buildHudSnapshot(60).canMountRakhsh)

        assertEquals(CameraMode.THIRD_PERSON, sim.cameraMode)
        sim.toggleCameraMode()
        assertEquals(CameraMode.FIRST_PERSON, sim.cameraMode)
    }

    @Test
    fun joystickRightAndLeftMatchCameraOrientation() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_2_DESERT, PlayerProgress())
        sim.cameraYawDeg = 0f

        // Pushing joystick RIGHT (+1) should move toward camera-right (-X in OpenGL when looking +Z)
        val startX = sim.playerPos.x
        sim.inputMoveX = 1f
        sim.inputMoveY = 0f
        repeat(5) { sim.step(0.02f) }
        assertTrue(sim.playerPos.x < startX)

        // Pushing joystick LEFT (-1) should move toward camera-left (+X in OpenGL when looking +Z)
        val afterRightX = sim.playerPos.x
        sim.inputMoveX = -1f
        repeat(10) { sim.step(0.02f) }
        assertTrue(sim.playerPos.x > afterRightX)
    }

    @Test
    fun khan2DesertSpringCompletesTrial() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_2_DESERT, PlayerProgress())
        assertTrue(sim.ramGuide.active)
        val spring = sim.props.first { it.kind == PropKind.OASIS_SPRING }

        sim.playerPos.set(spring.pos.x, spring.pos.y, spring.pos.z)
        sim.step(0.02f)
        assertTrue(sim.trialCompleted)
        assertEquals(100f, sim.thirst, 0.01f)
    }

    @Test
    fun flyingDragonCanBeHitWithJumpAttackAndBow() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_3_DRAGON, PlayerProgress())
        val dragon = sim.enemies.first { it.kind == EnemyKind.DRAGON }
        // Put Dragon into airborne flying phase (35%-72% HP)
        dragon.hp = dragon.maxHp * 0.55f
        repeat(20) { sim.step(0.03f) }
        assertTrue(dragon.isAirborne)

        // 1. Jump + melee attack directly underneath hits flying Dragon
        val hpBeforeMelee = dragon.hp
        sim.playerPos.set(dragon.pos.x, sim.terrainHeight(dragon.pos.x, dragon.pos.z), dragon.pos.z - 2.0f)
        sim.triggerJump()
        sim.step(0.02f)
        sim.triggerLightAttack()
        repeat(15) { sim.step(0.03f) }
        assertTrue(dragon.hp < hpBeforeMelee)

        // 2. Bow shot from distance auto-elevates and hits flying Dragon
        val hpBeforeBow = dragon.hp
        sim.equippedWeapon = WeaponType.BOW
        sim.playerPos.set(dragon.pos.x, sim.terrainHeight(dragon.pos.x, dragon.pos.z), dragon.pos.z - 12f)
        sim.triggerLightAttack()
        repeat(30) { sim.step(0.02f) }
        assertTrue(dragon.hp < hpBeforeBow)
    }

    @Test
    fun groundWeaponPickupsAppearAndEquipInAllStages() {
        val sim = GameSimulation()
        for (trial in TrialId.entries) {
            sim.startTrial(trial, PlayerProgress())
            val kinds = sim.pickups.map { it.kind }.toSet()
            assertTrue(PickupKind.SHAMSHIR in kinds)
            assertTrue(PickupKind.GORZ in kinds)
            assertTrue(PickupKind.BOW in kinds)
        }

        sim.startTrial(TrialId.KHAN_1_LION, PlayerProgress())
        // At spawn (-12), player is far from Shamshir (-6) -> no pickup button
        assertEquals(null, sim.buildHudSnapshot(60).nearbyPickup)

        // Walk onto Shamshir -> prompt appears and collecting equips Shamshir
        val shamshir = sim.pickups.first { it.kind == PickupKind.SHAMSHIR }
        sim.playerPos.set(shamshir.pos.x, shamshir.pos.y, shamshir.pos.z)
        assertEquals(PickupKind.SHAMSHIR, sim.buildHudSnapshot(60).nearbyPickup)
        sim.collectNearbyPickup()
        assertEquals(WeaponType.SHAMSHIR, sim.equippedWeapon)
        assertEquals(null, sim.buildHudSnapshot(60).nearbyPickup)
    }

    @Test
    fun extendedLevelsContainNewObjectsAndHealthElixirHeals() {
        val sim = GameSimulation()
        val newKinds = setOf(
            PropKind.OBELISK,
            PropKind.RUINED_WALL,
            PropKind.WAR_TENT,
            PropKind.TREASURE_CHEST,
            PropKind.BRAZIER_STAND,
            PropKind.STATUE_LION,
            PropKind.SHIELD_RACK
        )
        for (trial in TrialId.entries) {
            sim.startTrial(trial, PlayerProgress())
            assertTrue("Arena should be extended for $trial", sim.environment.arenaRadius >= 70f)
            val propKinds = sim.props.map { it.kind }.toSet()
            assertTrue("Expected new Persian world objects in $trial", propKinds.intersect(newKinds).size >= 4)
            assertTrue("Expected Health Elixir pickup in $trial", sim.pickups.any { it.kind == PickupKind.HEALTH_ELIXIR })
        }

        sim.startTrial(TrialId.KHAN_2_DESERT, PlayerProgress())
        sim.playerHp = sim.playerMaxHp * 0.4f
        sim.stamina = 15f
        sim.thirst = 30f
        val elixir = sim.pickups.first { it.kind == PickupKind.HEALTH_ELIXIR }
        sim.playerPos.set(elixir.pos.x, elixir.pos.y, elixir.pos.z)
        assertEquals(PickupKind.HEALTH_ELIXIR, sim.buildHudSnapshot(60).nearbyPickup)
        sim.collectNearbyPickup()
        assertTrue(sim.playerHp > sim.playerMaxHp * 0.8f)
        assertEquals(sim.maxStamina, sim.stamina, 0.01f)
        assertTrue(sim.thirst >= 74f)
    }

    @Test
    fun khan4IllusionCrystalsRevealJadu() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_4_SORCERESS, PlayerProgress())
        val jadu = sim.enemies.first { it.kind == EnemyKind.JADU_SORCERESS }
        assertFalse(jadu.revealed)

        val crystals = sim.props.filter { it.kind == PropKind.ILLUSION_CRYSTAL }
        assertEquals(3, crystals.size)

        for (c in crystals) {
            sim.playerPos.set(c.pos.x, c.pos.y, c.pos.z)
            sim.triggerLightAttack()
            repeat(15) { sim.step(0.02f) }
        }
        assertTrue(jadu.revealed)
    }

    @Test
    fun khan5OladCapturesAtLowHealth() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_5_OLAD, PlayerProgress())
        val olad = sim.enemies.first { it.kind == EnemyKind.OLAD_CHAMPION }
        olad.hp = olad.maxHp * 0.14f
        sim.step(0.02f)
        assertEquals(AiState.DEFEATED, olad.state)
        assertTrue(sim.trialCompleted)
    }

    @Test
    fun khan7DivSepidPhasesSummonMinions() {
        val sim = GameSimulation()
        sim.startTrial(TrialId.KHAN_7_DIV_SEPID, PlayerProgress())
        val div = sim.enemies.first { it.kind == EnemyKind.DIV_E_SEPID }
        assertEquals(1, div.phase)

        div.hp = div.maxHp * 0.60f
        sim.step(0.02f)
        assertEquals(2, div.phase)
        assertTrue(sim.enemies.any { it.kind == EnemyKind.DEMON_MINION })

        div.hp = div.maxHp * 0.30f
        sim.step(0.02f)
        assertEquals(3, div.phase)
    }

    @Test
    fun saveSerializerRoundTripPreservesProgressAndLayout() {
        val input = SaveData(
            progress = PlayerProgress(
                highestUnlockedTrial = 5,
                completedTrials = setOf(1, 2, 3, 4),
                highestUnlockedStage = 31,
                completedStages = (1..30).toSet(),
                xp = 830,
                skillPoints = 2,
                strengthLevel = 3,
                archeryLevel = 2,
                enduranceLevel = 1,
                babrArmorUnlocked = true,
                whiteDivHelmUnlocked = false,
                equippedArmor = ArmorTier.BABR_E_BAYAN
            ),
            settings = GameSettings(
                graphicsPreset = GraphicsPreset.HIGH,
                motionBlurEnabled = false,
                musicVolume = 0.55f,
                sfxVolume = 0.90f,
                voiceNarrationEnabled = false,
                subtitlesEnabled = true,
                cameraSensitivity = 1.4f,
                language = AppLanguage.FA,
                hudLayout = HudLayoutConfig(
                    attackOffset = HudButtonOffset(18f, -24f),
                    buttonScale = 1.15f
                )
            )
        )
        val json = SaveSerializer.toJson(input)
        val output = SaveSerializer.fromJson(json)
        assertEquals(input.progress, output.progress)
        assertEquals(input.settings.language, output.settings.language)
        assertEquals(input.settings.graphicsPreset, output.settings.graphicsPreset)
        assertEquals(18f, output.settings.hudLayout.attackOffset.dx, 0.01f)
        assertEquals(1.15f, output.settings.hudLayout.buttonScale, 0.01f)
    }

    @Test
    fun graphicsProfilerAutoDetectsTiersAndLocalizationCoversAllTrials() {
        assertEquals(GraphicsPreset.LOW, GraphicsProfiler.classifyHardware(2.5f, 4))
        assertEquals(GraphicsPreset.MEDIUM, GraphicsProfiler.classifyHardware(4.0f, 4))
        assertEquals(GraphicsPreset.HIGH, GraphicsProfiler.classifyHardware(6.0f, 8))
        assertEquals(GraphicsPreset.ULTRA, GraphicsProfiler.classifyHardware(8.0f, 8))

        for (trial in TrialId.entries) {
            assertNotNull(Localization.trialText(trial, AppLanguage.EN).title)
            assertNotNull(Localization.trialText(trial, AppLanguage.FA).title)
        }
        assertEquals(Localization.enKeys(), Localization.faKeys())
        assertTrue(Localization.format("fps_fmt", AppLanguage.FA, 60).contains("۶۰"))
        assertEquals("فوق‌العاده", Localization.presetLabel(GraphicsPreset.ULTRA, AppLanguage.FA))
        assertTrue(AppLanguage.FA.isRtl)
        assertFalse(AppLanguage.EN.isRtl)
    }

    @Test
    fun seasonsHaveSevenDistinctPlayableLevelsEach() {
        val all = StageId.allStages()
        assertEquals(49, all.size)
        assertEquals(1, all.first().globalIndex)
        assertEquals(49, all.last().globalIndex)

        val s1l1 = StageId(TrialId.KHAN_1_LION, 1)
        val s1l7 = StageId(TrialId.KHAN_1_LION, 7)
        assertEquals(StageId(TrialId.KHAN_1_LION, 2), s1l1.next())
        assertEquals(StageId(TrialId.KHAN_2_DESERT, 1), s1l7.next())
        assertEquals(null, StageId(TrialId.KHAN_7_DIV_SEPID, 7).next())

        val sim = GameSimulation()
        for (season in TrialId.entries) {
            for (level in 1..TrialId.LEVELS_PER_SEASON) {
                val stage = StageId(season, level)
                assertTrue(Localization.stageTitle(stage, AppLanguage.EN).isNotBlank())
                assertTrue(Localization.stageTitle(stage, AppLanguage.FA).isNotBlank())
                assertTrue(Localization.stageObjective(stage, AppLanguage.EN).isNotBlank())

                sim.startTrial(season, PlayerProgress(), level = level)
                val hud = sim.buildHudSnapshot(60)
                assertEquals(level, hud.level)
                assertEquals(7, hud.levelCount)

                if (season == TrialId.KHAN_2_DESERT) {
                    assertTrue("Desert level $level should have an oasis spring", sim.props.any { it.kind == PropKind.OASIS_SPRING })
                } else {
                    assertTrue("Season $season level $level should spawn enemies", sim.enemies.isNotEmpty())
                }
            }
        }

        // Verify mid-level wave scaling (L1 has fewer enemies than L6, and L3+ has an elite boss)
        sim.startTrial(TrialId.KHAN_1_LION, PlayerProgress(), level = 1)
        val l1Count = sim.enemies.size
        sim.startTrial(TrialId.KHAN_1_LION, PlayerProgress(), level = 6)
        val l6Count = sim.enemies.size
        assertTrue(l6Count > l1Count)
        assertTrue(sim.enemies.any { it.isBoss })
        assertTrue(sim.buildHudSnapshot(60).objectiveProgress.startsWith("0/"))
    }
}
