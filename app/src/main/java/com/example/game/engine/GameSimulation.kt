package com.example.game.engine

import com.example.game.model.ArrowType
import com.example.game.model.CameraMode
import com.example.game.model.HudSnapshot
import com.example.game.model.PickupKind
import com.example.game.model.PlayerProgress
import com.example.game.model.TrialId
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

enum class SfxEvent {
    GORZ_SWING,
    SWORD_SLASH,
    BOW_SHOT,
    HIT_IMPACT,
    HEAVY_SLAM,
    DODGE_WOOSH,
    RAKHSH_KICK,
    ENEMY_ROAR,
    FIRE_BREATH,
    CRYSTAL_SHATTER,
    SPRING_HEAL
}

class GameSimulation {
    companion object {
        const val MAX_PROJECTILES = 40
        const val MAX_PARTICLES = 180
    }

    var currentTrial: TrialId = TrialId.KHAN_1_LION
        private set
    var currentLevel: Int = TrialId.LEVELS_PER_SEASON
        private set
    var environment: TrialEnvironment = buildEnvironment(TrialId.KHAN_1_LION, TrialId.LEVELS_PER_SEASON)
        private set

    // Player state
    val playerPos = Vec3(0f, 0f, 0f)
    var playerVelY = 0f
    var playerYawDeg = 0f
    var cameraYawDeg = 0f
    var cameraPitchDeg = 18f
    var cameraMode = CameraMode.THIRD_PERSON
    var playerHp = 140f
    var playerMaxHp = 140f
    var stamina = 100f
    var maxStamina = 100f
    var thirst = 100f
    var heat = 0f

    var equippedWeapon = com.example.game.model.WeaponType.GORZ
    var selectedArrow = ArrowType.IRON
    var arrowsRemaining = 24
    var isAimingBow = false
    var isBlocking = false

    // Combat animation & feel
    var comboStep = 0
    var attackTimer = 0f
    var attackIsHeavy = false
    var attackWindowOpen = false
    private var attackWasAirborne = false
    var dodgeTimer = 0f
    var hitStopTimer = 0f
    var cameraShake = 0f
    var playerHitFlash = 0f
    var playerAnimTime = 0f
    var moveSpeedCurrent = 0f

    // Progression modifiers
    private var meleeMult = 1f
    private var archeryMult = 1f
    private var damageReduction = 0f

    // Allies & Entities
    val rakhsh = RakhshState()
    val ramGuide = RamGuideState()
    val enemies = mutableListOf<EnemyEntity>()
    val props = mutableListOf<PropEntity>()
    val pickups = mutableListOf<WeaponPickup>()
    val projectiles = Array(MAX_PROJECTILES) { ProjectileEntity() }
    val particles = Array(MAX_PARTICLES) { ParticleEntity() }

    // Trial state
    var trialCompleted = false
        private set
    var trialFailed = false
        private set
    var toastKey: String? = null
        private set
    private var toastTimer = 0f
    private var nextEntityId = 1
    private val rng = Random(42)

    // Input state
    var inputMoveX = 0f
    var inputMoveY = 0f

    var onSfx: ((SfxEvent) -> Unit)? = null

    fun terrainHeight(x: Float, z: Float): Float {
        val lvShift = (currentLevel - 1) * 0.55f
        return when (currentTrial) {
            TrialId.KHAN_1_LION -> 0.15f * sin(x * 0.12f + lvShift) * cos(z * 0.12f)
            TrialId.KHAN_2_DESERT -> 0.85f * sin(x * 0.08f + lvShift) + 0.55f * cos(z * 0.1f - lvShift * 0.5f)
            TrialId.KHAN_3_DRAGON -> {
                val edge = (sqrt(x * x + z * z) - 56f).coerceAtLeast(0f)
                0.28f * sin(x * 0.12f + lvShift) + edge * 0.18f
            }
            TrialId.KHAN_4_SORCERESS -> 0.22f * cos(x * 0.12f + lvShift) * sin(z * 0.12f)
            TrialId.KHAN_5_OLAD -> 0.65f * sin(x * 0.08f + lvShift) * cos(z * 0.08f) + 0.35f * cos(z * 0.05f)
            TrialId.KHAN_6_ARZHANG -> 0.38f * sin(x * 0.11f + z * 0.07f + lvShift)
            TrialId.KHAN_7_DIV_SEPID -> {
                val bowl = (sqrt(x * x + z * z) - 60f).coerceAtLeast(0f) * 0.24f
                bowl + 0.20f * sin(x * 0.16f + lvShift) * cos(z * 0.16f)
            }
        }
    }

    fun startTrial(trial: TrialId, progress: PlayerProgress, level: Int = TrialId.LEVELS_PER_SEASON) {
        currentTrial = trial
        currentLevel = level.coerceIn(1, TrialId.LEVELS_PER_SEASON)
        environment = buildEnvironment(trial, currentLevel)
        meleeMult = progress.meleeMultiplier()
        archeryMult = progress.archeryMultiplier()
        damageReduction = progress.damageReduction()

        playerMaxHp = progress.maxHealth()
        playerHp = playerMaxHp
        maxStamina = progress.maxStamina()
        stamina = maxStamina
        thirst = 100f
        heat = if (trial == TrialId.KHAN_2_DESERT) 35f else 0f

        playerPos.set(0f, terrainHeight(0f, -38f), -38f)
        playerVelY = 0f
        playerYawDeg = 0f
        cameraYawDeg = 0f
        cameraPitchDeg = 16f
        arrowsRemaining = 24 + progress.archeryLevel * 4
        isAimingBow = false
        isBlocking = false
        attackTimer = 0f
        dodgeTimer = 0f
        hitStopTimer = 0f
        cameraShake = 0f
        comboStep = 0
        trialCompleted = false
        trialFailed = false
        toastKey = null
        toastTimer = 0f

        rakhsh.mounted = false
        rakhsh.hp = 180f + progress.enduranceLevel * 20f
        rakhsh.maxHp = rakhsh.hp
        rakhsh.pos.set(4.4f, terrainHeight(4.4f, -36f), -36f)
        rakhsh.yawDeg = 0f
        rakhsh.kickCooldown = 0f

        ramGuide.active = (trial == TrialId.KHAN_2_DESERT)
        ramGuide.pos.set(0f, terrainHeight(0f, -26f), -26f)
        ramGuide.yawDeg = 0f

        enemies.clear()
        props.clear()
        pickups.clear()
        projectiles.forEach { it.active = false }
        particles.forEach { it.active = false }

        populateTrial(trial, currentLevel)
    }

    private fun populateTrial(trial: TrialId, level: Int) {
        fun addProp(kind: PropKind, x: Float, z: Float, scale: Float = 1f, yaw: Float = 0f) {
            props.add(PropEntity(kind = kind, pos = Vec3(x, terrainHeight(x, z), z), scale = scale, yawDeg = yaw))
        }

        // Place Shamshir, Gorz, Bow, Arrow quivers & Health Elixirs on the ground along every stage
        val groundPickups = listOf(
            PickupKind.SHAMSHIR to (-3.4f to -30.5f),
            PickupKind.GORZ to (3.4f to -30.5f),
            PickupKind.BOW to (0f to -27.5f),
            PickupKind.FIRE_ARROWS to (-5.4f to -16.0f),
            PickupKind.PIERCE_ARROWS to (5.4f to -16.0f),
            PickupKind.HEALTH_ELIXIR to (0f to -8.0f),
            PickupKind.HEALTH_ELIXIR to (-8.5f to 16.0f),
            PickupKind.FIRE_ARROWS to (8.5f to 16.0f),
            PickupKind.HEALTH_ELIXIR to (0f to 26.0f)
        )
        for ((kind, xz) in groundPickups) {
            val px = xz.first
            val pz = xz.second
            pickups.add(WeaponPickup(id = nextEntityId++, kind = kind, pos = Vec3(px, terrainHeight(px, pz), pz)))
        }

        // Southern starting camp outpost (tents, shield racks, treasure chests, braziers, banners)
        addProp(PropKind.PERSIAN_GATE, 0f, -44f, 1.25f, 0f)
        addProp(PropKind.WAR_TENT, -10.5f, -36f, 1.0f, 32f)
        addProp(PropKind.WAR_TENT, 10.5f, -36f, 1.0f, -32f)
        addProp(PropKind.SHIELD_RACK, -6.4f, -33.5f, 1.0f, 20f)
        addProp(PropKind.SHIELD_RACK, 6.4f, -33.5f, 1.0f, -20f)
        addProp(PropKind.TREASURE_CHEST, -9.2f, -31.8f, 1.0f, 40f)
        addProp(PropKind.TREASURE_CHEST, 9.2f, -31.8f, 1.0f, -40f)
        addProp(PropKind.BRAZIER_STAND, -4.6f, -32.5f, 1.0f, 0f)
        addProp(PropKind.BRAZIER_STAND, 4.6f, -32.5f, 1.0f, 0f)
        addProp(PropKind.BANNER, -6.2f, -36.5f, 1.0f, 12f)
        addProp(PropKind.BANNER, 6.2f, -36.5f, 1.0f, -12f)
        addProp(PropKind.AMPHORA, -7.8f, -33.0f, 0.95f)
        addProp(PropKind.AMPHORA, 7.8f, -33.0f, 0.95f)

        // Grand colonnaded processional avenue leading north toward the trial sanctum
        val avenueZs = listOf(-24f, -12f, 0f, 12f, 24f)
        for ((idx, az) in avenueZs.withIndex()) {
            val sideX = if (idx % 2 == 0) 9.5f else 11.2f
            if (idx == 2) {
                addProp(PropKind.STATUE_LION, -8.5f, az, 1.1f, 90f)
                addProp(PropKind.STATUE_LION, 8.5f, az, 1.1f, -90f)
                addProp(PropKind.PERSIAN_GATE, 0f, az, 1.2f, 0f)
                addProp(PropKind.BRAZIER_STAND, -4.8f, az - 1.5f, 1.05f, 0f)
                addProp(PropKind.BRAZIER_STAND, 4.8f, az - 1.5f, 1.05f, 0f)
            } else {
                addProp(PropKind.PERSEPOLIS_COLUMN, -sideX, az, 1.08f, 0f)
                addProp(PropKind.PERSEPOLIS_COLUMN, sideX, az, 1.08f, 0f)
                addProp(PropKind.BANNER, -sideX + 2.1f, az, 1.0f, 15f)
                addProp(PropKind.BANNER, sideX - 2.1f, az, 1.0f, -15f)
            }
            if (idx == 1 || idx == 3) {
                addProp(PropKind.RUINED_WALL, -sideX - 5.2f, az, 1.05f, 75f)
                addProp(PropKind.RUINED_WALL, sideX + 5.2f, az, 1.05f, -75f)
                addProp(PropKind.OBELISK, -sideX - 8.5f, az + 4f, 1.0f, 0f)
                addProp(PropKind.OBELISK, sideX + 8.5f, az + 4f, 1.0f, 0f)
            }
        }

        // Mid-way royal fire altars flanking the sanctum approach
        addProp(PropKind.FIRE_ALTAR, -5.8f, -18f, 1.05f, 15f)
        addProp(PropKind.FIRE_ALTAR, 5.8f, -18f, 1.05f, -15f)
        addProp(PropKind.FIRE_ALTAR, -6.5f, 18f, 1.1f, 20f)
        addProp(PropKind.FIRE_ALTAR, 6.5f, 18f, 1.1f, -20f)

        // Outer monumental perimeter ring (gates, obelisks, columns, walls, boulders)
        for (i in 0 until 16) {
            val angle = (i / 16f) * 6.28318f
            val dist = 54f + (i % 2) * 8f
            val px = cos(angle) * dist
            val pz = sin(angle) * dist
            val kind = when {
                i % 4 == 0 -> PropKind.PERSIAN_GATE
                i % 4 == 2 -> PropKind.OBELISK
                trial == TrialId.KHAN_7_DIV_SEPID -> if (i % 2 == 1) PropKind.STALAGMITE else PropKind.RUINED_WALL
                else -> if (i % 2 == 1) PropKind.RUINED_WALL else PropKind.BOULDER
            }
            addProp(kind, px, pz, 1.15f + (i % 3) * 0.2f, i * 22.5f)
        }

        // Level-seeded extra landmarks so every level inside a season feels distinct
        if (level < TrialId.LEVELS_PER_SEASON) {
            val side = if (level % 2 == 0) 1f else -1f
            addProp(PropKind.OBELISK, side * (16f + level * 0.8f), -10f + level * 3.5f, 1.0f + level * 0.05f, level * 25f)
            addProp(PropKind.RUINED_WALL, -side * 15f, -4f + level * 4.5f, 1.1f, side * 42f)
            addProp(PropKind.BRAZIER_STAND, side * 6.5f, 4f + level * 2.5f, 1.05f)
            addProp(PropKind.TREASURE_CHEST, -side * 8.5f, 10f + level * 2f, 1.0f, side * 30f)
            addProp(PropKind.SHIELD_RACK, side * 12f, -20f + level * 2f, 1.0f, -side * 25f)
            if (level >= 4) {
                addProp(PropKind.STATUE_LION, -7f, 20f + level * 1.5f, 1.12f, 25f)
                addProp(PropKind.STATUE_LION, 7f, 20f + level * 1.5f, 1.12f, -25f)
            }
        }

        // Non-boss levels (1..6) for combat seasons use progressive vanguard waves + elite champions
        if (level < TrialId.LEVELS_PER_SEASON && trial != TrialId.KHAN_2_DESERT) {
            populateSeasonDecor(trial, ::addProp)
            populateSkirmishWave(trial, level)
            return
        }

        when (trial) {
            TrialId.KHAN_1_LION -> {
                populateSeasonDecor(trial, ::addProp)
                enemies.add(
                    EnemyEntity(
                        id = nextEntityId++, kind = EnemyKind.LION, nameKey = "boss_lion",
                        isBoss = true, pos = Vec3(0f, terrainHeight(0f, 32f), 32f),
                        hp = 420f, maxHp = 420f, scale = 1.32f, speed = 5.6f, attackRange = 2.6f, attackDamage = 18f
                    )
                )
            }
            TrialId.KHAN_2_DESERT -> {
                for (i in 0 until 26) {
                    val px = -46f + (((i * 11.7f) + level * 7f) % 92f)
                    val pz = -36f + (((i * 17.3f) + level * 5f) % 86f)
                    if (kotlin.math.abs(px) > 7f) {
                        addProp(PropKind.BOULDER, px, pz, 1.25f + (i % 3) * 0.4f, i * 37f + level * 15f)
                    }
                }
                addProp(PropKind.RUINED_WALL, -7f, 6f, 1.15f, 15f)
                addProp(PropKind.RUINED_WALL, 7f, 6f, 1.15f, -15f)
                addProp(PropKind.DEAD_TREE, -16f, -10f, 1.2f, 20f)
                addProp(PropKind.DEAD_TREE, 16f, 22f, 1.15f, -35f)
                addProp(PropKind.TREASURE_CHEST, 0f, 10f, 1.0f, 0f)
                addProp(PropKind.OBELISK, -18f, 26f, 1.15f, 0f)
                addProp(PropKind.OBELISK, 18f, 26f, 1.15f, 0f)

                val sx = if (level == TrialId.LEVELS_PER_SEASON) 4f else ((level - 4) * 5.5f)
                val sz = if (level == TrialId.LEVELS_PER_SEASON) 52f else (34f + level * 2.8f)
                addProp(PropKind.OASIS_SPRING, sx, sz, 3.2f)
                addProp(PropKind.PERSIAN_GATE, sx, sz + 7f, 1.25f, 0f)
                addProp(PropKind.STATUE_LION, sx - 5.5f, sz - 2f, 1.1f, 35f)
                addProp(PropKind.STATUE_LION, sx + 5.5f, sz - 2f, 1.1f, -35f)
                addProp(PropKind.AMPHORA, sx - 2.6f, sz - 1.5f, 1.05f)
                addProp(PropKind.AMPHORA, sx + 2.6f, sz - 1.5f, 1.05f)
                addProp(PropKind.PALM_TREE, sx - 4.4f, sz + 2.5f, 1.1f)
                addProp(PropKind.PALM_TREE, sx + 4.4f, sz + 2.5f, 1.1f)
                addProp(PropKind.PALM_TREE, sx - 8.0f, sz + 0.5f, 0.95f)
                addProp(PropKind.PALM_TREE, sx + 8.0f, sz + 0.5f, 0.95f)

                // Mid/late desert levels add raider patrols near the oasis approach
                if (level in 3..6) {
                    val raiders = level - 1
                    for (r in 0 until raiders) {
                        val rx = (if (r % 2 == 0) -1f else 1f) * (5f + (r / 2) * 4.5f)
                        val rz = -4f + r * 6.5f
                        enemies.add(
                            EnemyEntity(
                                id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_olad",
                                isBoss = false, pos = Vec3(rx, terrainHeight(rx, rz), rz),
                                hp = 80f + level * 14f, maxHp = 80f + level * 14f,
                                scale = 0.95f, speed = 4.2f, attackRange = 2.2f, attackDamage = 10f + level * 1.6f
                            )
                        )
                    }
                }
            }
            TrialId.KHAN_3_DRAGON -> {
                populateSeasonDecor(trial, ::addProp)
                val guards = listOf(-8f to -2f, 8f to -2f)
                for ((gx, gz) in guards) {
                    enemies.add(
                        EnemyEntity(
                            id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_dragon",
                            isBoss = false, pos = Vec3(gx, terrainHeight(gx, gz), gz),
                            hp = 120f, maxHp = 120f, scale = 0.98f, speed = 4.2f, attackRange = 2.3f, attackDamage = 14f
                        )
                    )
                }
                enemies.add(
                    EnemyEntity(
                        id = nextEntityId++, kind = EnemyKind.DRAGON, nameKey = "boss_dragon",
                        isBoss = true, pos = Vec3(0f, terrainHeight(0f, 34f), 34f),
                        hp = 620f, maxHp = 620f, scale = 1.42f, speed = 4.7f, attackRange = 4.6f, attackDamage = 24f
                    )
                )
            }
            TrialId.KHAN_4_SORCERESS -> {
                populateSeasonDecor(trial, ::addProp)
                // Keep exactly 3 Illusion Crystals spread across the wider oasis garden
                addProp(PropKind.ILLUSION_CRYSTAL, -18f, 8f, 1.15f)
                addProp(PropKind.ILLUSION_CRYSTAL, 18f, 8f, 1.15f)
                addProp(PropKind.ILLUSION_CRYSTAL, 0f, 38f, 1.15f)

                val phantoms = listOf(-10f to -4f, 10f to -4f)
                for ((px, pz) in phantoms) {
                    enemies.add(
                        EnemyEntity(
                            id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_jadu",
                            isBoss = false, pos = Vec3(px, terrainHeight(px, pz), pz),
                            hp = 115f, maxHp = 115f, scale = 0.95f, speed = 4.3f, attackRange = 2.2f, attackDamage = 13f
                        )
                    )
                }
                enemies.add(
                    EnemyEntity(
                        id = nextEntityId++, kind = EnemyKind.JADU_SORCERESS, nameKey = "boss_jadu",
                        isBoss = true, pos = Vec3(0f, terrainHeight(0f, 28f), 28f),
                        hp = 560f, maxHp = 560f, scale = 1.2f, speed = 4.5f, attackRange = 3.2f, attackDamage = 22f,
                        revealed = false
                    )
                )
            }
            TrialId.KHAN_5_OLAD -> {
                populateSeasonDecor(trial, ::addProp)
                val escorts = listOf(-9f to -8f, 9f to -8f, 0f to 10f)
                for ((ex, ez) in escorts) {
                    enemies.add(
                        EnemyEntity(
                            id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_olad",
                            isBoss = false, pos = Vec3(ex, terrainHeight(ex, ez), ez),
                            hp = 125f, maxHp = 125f, scale = 1.0f, speed = 4.4f, attackRange = 2.3f, attackDamage = 15f
                        )
                    )
                }
                enemies.add(
                    EnemyEntity(
                        id = nextEntityId++, kind = EnemyKind.OLAD_CHAMPION, nameKey = "boss_olad",
                        isBoss = true, pos = Vec3(0f, terrainHeight(0f, 34f), 34f),
                        hp = 580f, maxHp = 580f, scale = 1.16f, speed = 5.1f, attackRange = 2.9f, attackDamage = 22f
                    )
                )
            }
            TrialId.KHAN_6_ARZHANG -> {
                populateSeasonDecor(trial, ::addProp)
                val scoutOffsets = listOf(
                    -8f to -14f, 8f to -14f,
                    -10f to 6f, 10f to 6f,
                    -6f to 24f, 6f to 24f
                )
                for ((sx, sz) in scoutOffsets) {
                    enemies.add(
                        EnemyEntity(
                            id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_arzhang",
                            isBoss = false, pos = Vec3(sx, terrainHeight(sx, sz), sz),
                            hp = 120f, maxHp = 120f, scale = 0.96f, speed = 4.2f, attackRange = 2.2f, attackDamage = 14f
                        )
                    )
                }
                enemies.add(
                    EnemyEntity(
                        id = nextEntityId++, kind = EnemyKind.ARZHANG_DIV, nameKey = "boss_arzhang",
                        isBoss = true, pos = Vec3(0f, terrainHeight(0f, 38f), 38f),
                        hp = 720f, maxHp = 720f, scale = 1.44f, speed = 4.4f, attackRange = 3.3f, attackDamage = 26f
                    )
                )
            }
            TrialId.KHAN_7_DIV_SEPID -> {
                populateSeasonDecor(trial, ::addProp)
                val outerSentries = listOf(-8f to -4f, 8f to -4f)
                for ((sx, sz) in outerSentries) {
                    enemies.add(
                        EnemyEntity(
                            id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_div_sepid",
                            isBoss = false, pos = Vec3(sx, terrainHeight(sx, sz), sz),
                            hp = 130f, maxHp = 130f, scale = 1.0f, speed = 4.4f, attackRange = 2.3f, attackDamage = 15f
                        )
                    )
                }
                enemies.add(
                    EnemyEntity(
                        id = nextEntityId++, kind = EnemyKind.DIV_E_SEPID, nameKey = "boss_div_sepid",
                        isBoss = true, pos = Vec3(0f, terrainHeight(0f, 40f), 40f),
                        hp = 960f, maxHp = 960f, scale = 1.72f, speed = 4.6f, attackRange = 3.8f, attackDamage = 30f
                    )
                )
            }
        }
    }

    private fun populateSeasonDecor(
        trial: TrialId,
        addProp: (PropKind, Float, Float, Float, Float) -> Unit
    ) {
        when (trial) {
            TrialId.KHAN_1_LION -> {
                addProp(PropKind.CAMPFIRE, -2.8f, -35f, 1f, 0f)
                addProp(PropKind.WAR_TENT, -14f, -8f, 1.0f, 60f)
                addProp(PropKind.TREASURE_CHEST, 12.5f, -8f, 1.05f, -30f)
                addProp(PropKind.SHIELD_RACK, 13.5f, 6f, 1.0f, -65f)
                for (i in 0 until 54) {
                    val a = i * 0.72f
                    val r = 12f + (i % 9) * 5.1f
                    val rx = cos(a) * r
                    val rz = sin(a) * r
                    if (kotlin.math.abs(rx) > 5.5f || rz > -20f) {
                        addProp(PropKind.REED_CLUSTER, rx, rz, 1.1f + (i % 3) * 0.18f, 0f)
                    }
                }
                for (i in 0 until 10) {
                    val a = i * 0.62f + 0.2f
                    addProp(PropKind.DEAD_TREE, cos(a) * 28f, sin(a) * 28f, 1.05f + (i % 2) * 0.25f, i * 36f)
                }
            }
            TrialId.KHAN_2_DESERT -> {}
            TrialId.KHAN_3_DRAGON -> {
                for (i in 0 until 18) {
                    val a = i * 0.36f + 0.2f
                    val r = 26f + (i % 3) * 9f
                    addProp(PropKind.STALAGMITE, cos(a) * r, sin(a) * r, 1.2f + (i % 2) * 0.35f, i * 40f)
                }
                for (i in 0 until 8) {
                    val s = if (i % 2 == 0) -1f else 1f
                    addProp(PropKind.DEAD_TREE, s * (16f + i * 2f), -18f + i * 8f, 1.2f, i * 45f)
                }
                addProp(PropKind.STATUE_LION, -12f, 24f, 1.2f, 90f)
                addProp(PropKind.STATUE_LION, 12f, 24f, 1.2f, -90f)
                addProp(PropKind.BRAZIER_STAND, -9f, 30f, 1.25f, 0f)
                addProp(PropKind.BRAZIER_STAND, 9f, 30f, 1.25f, 0f)
                addProp(PropKind.TREASURE_CHEST, -14f, 4f, 1.0f, 45f)
            }
            TrialId.KHAN_4_SORCERESS -> {
                addProp(PropKind.OASIS_SPRING, 0f, 18f, 3.0f, 0f)
                addProp(PropKind.AMPHORA, -3.2f, 16.5f, 1.05f, 0f)
                addProp(PropKind.AMPHORA, 3.2f, 16.5f, 1.05f, 0f)
                addProp(PropKind.WAR_TENT, -14f, 20f, 1.1f, 75f)
                addProp(PropKind.WAR_TENT, 14f, 20f, 1.1f, -75f)
                addProp(PropKind.TREASURE_CHEST, -11f, 25f, 1.0f, 25f)
                addProp(PropKind.TREASURE_CHEST, 11f, 25f, 1.0f, -25f)
                for (i in 0 until 12) {
                    val a = (i / 12f) * 6.28318f
                    addProp(PropKind.PALM_TREE, cos(a) * 18f, 18f + sin(a) * 16f, 0.95f + (i % 3) * 0.15f, 0f)
                }
            }
            TrialId.KHAN_5_OLAD -> {
                for (i in 0 until 18) {
                    val a = i * 0.36f
                    val r = 24f + (i % 2) * 12f
                    addProp(PropKind.PALM_TREE, cos(a) * r, sin(a) * r, 0.95f + (i % 3) * 0.14f, 0f)
                }
                addProp(PropKind.WAR_TENT, -16f, 22f, 1.05f, 80f)
                addProp(PropKind.WAR_TENT, 16f, 22f, 1.05f, -80f)
                addProp(PropKind.SHIELD_RACK, -10f, 28f, 1.05f, 25f)
                addProp(PropKind.SHIELD_RACK, 10f, 28f, 1.05f, -25f)
                addProp(PropKind.PERSIAN_GATE, 0f, 44f, 1.3f, 0f)
                addProp(PropKind.STATUE_LION, -7f, 42f, 1.15f, 0f)
                addProp(PropKind.STATUE_LION, 7f, 42f, 1.15f, 0f)
            }
            TrialId.KHAN_6_ARZHANG -> {
                addProp(PropKind.CAMPFIRE, -7f, -4f, 1f, 0f)
                addProp(PropKind.CAMPFIRE, 7f, -4f, 1f, 0f)
                addProp(PropKind.CAMPFIRE, -7f, 22f, 1f, 0f)
                addProp(PropKind.CAMPFIRE, 7f, 22f, 1f, 0f)
                addProp(PropKind.WAR_TENT, -16f, -2f, 1.1f, 90f)
                addProp(PropKind.WAR_TENT, 16f, -2f, 1.1f, -90f)
                addProp(PropKind.SHIELD_RACK, -11f, 12f, 1.05f, 45f)
                addProp(PropKind.SHIELD_RACK, 11f, 12f, 1.05f, -45f)
                addProp(PropKind.TREASURE_CHEST, 0f, 16f, 1.05f, 0f)
                addProp(PropKind.PERSIAN_GATE, 0f, 46f, 1.35f, 0f)
                for (i in 0 until 14) {
                    val a = i * 0.45f + 0.15f
                    addProp(PropKind.DEAD_TREE, cos(a) * 32f, sin(a) * 32f, 1.2f, i * 28f)
                }
            }
            TrialId.KHAN_7_DIV_SEPID -> {
                addProp(PropKind.FIRE_ALTAR, -12f, 8f, 1.25f, 25f)
                addProp(PropKind.FIRE_ALTAR, 12f, 8f, 1.25f, -25f)
                addProp(PropKind.BRAZIER_STAND, -10f, 30f, 1.25f, 0f)
                addProp(PropKind.BRAZIER_STAND, 10f, 30f, 1.25f, 0f)
                addProp(PropKind.STATUE_LION, -11f, 38f, 1.3f, 60f)
                addProp(PropKind.STATUE_LION, 11f, 38f, 1.3f, -60f)
                addProp(PropKind.TREASURE_CHEST, -15f, 2f, 1.05f, 55f)
                addProp(PropKind.TREASURE_CHEST, 15f, 2f, 1.05f, -55f)
                addProp(PropKind.ILLUSION_CRYSTAL, -18f, 22f, 1.4f, 0f)
                addProp(PropKind.ILLUSION_CRYSTAL, 18f, 22f, 1.4f, 0f)
                for (i in 0 until 16) {
                    val a = i * 0.40f + 0.15f
                    val r = 34f + (i % 2) * 10f
                    addProp(PropKind.STALAGMITE, cos(a) * r, sin(a) * r, 1.45f, i * 45f)
                }
            }
        }
    }

    private fun populateSkirmishWave(trial: TrialId, level: Int) {
        val seasonIdx = trial.index
        val hpMult = 0.72f + (level - 1) * 0.12f + (seasonIdx - 1) * 0.10f
        val dmgMult = 0.75f + (level - 1) * 0.08f + (seasonIdx - 1) * 0.07f
        val nameKey = when (trial) {
            TrialId.KHAN_1_LION -> "boss_lion"
            TrialId.KHAN_2_DESERT -> "boss_olad"
            TrialId.KHAN_3_DRAGON -> "boss_dragon"
            TrialId.KHAN_4_SORCERESS -> "boss_jadu"
            TrialId.KHAN_5_OLAD -> "boss_olad"
            TrialId.KHAN_6_ARZHANG -> "boss_arzhang"
            TrialId.KHAN_7_DIV_SEPID -> "boss_div_sepid"
        }

        val regularCount = (1 + level).coerceIn(2, 6)
        for (i in 0 until regularCount) {
            val side = if (i % 2 == 0) -1f else 1f
            val row = i / 2
            val ex = side * (4.5f + (row % 2) * 4.5f)
            val ez = -10f + row * 12.5f + (if (level % 2 == 0) 2.5f else 0f)
            val kind = if (trial == TrialId.KHAN_1_LION && i == regularCount - 1 && level <= 2) {
                EnemyKind.LION
            } else {
                EnemyKind.DEMON_MINION
            }
            val hp = (if (kind == EnemyKind.LION) 140f else 95f) * hpMult
            enemies.add(
                EnemyEntity(
                    id = nextEntityId++,
                    kind = kind,
                    nameKey = nameKey,
                    isBoss = false,
                    pos = Vec3(ex, terrainHeight(ex, ez), ez),
                    hp = hp,
                    maxHp = hp,
                    scale = if (kind == EnemyKind.LION) 0.96f else (0.90f + level * 0.02f),
                    speed = 4.1f + level * 0.14f,
                    attackRange = if (kind == EnemyKind.LION) 2.4f else 2.25f,
                    attackDamage = 11f * dmgMult
                )
            )
        }

        // Levels 3..6 culminate with a towering elite champion guarding the northern sanctum
        if (level >= 3) {
            val eliteKind = when (trial) {
                TrialId.KHAN_1_LION -> EnemyKind.LION
                TrialId.KHAN_5_OLAD -> EnemyKind.OLAD_CHAMPION
                TrialId.KHAN_6_ARZHANG -> EnemyKind.ARZHANG_DIV
                TrialId.KHAN_7_DIV_SEPID -> EnemyKind.ARZHANG_DIV
                else -> EnemyKind.DEMON_MINION
            }
            val eliteHp = 230f * hpMult * (if (level >= 5) 1.25f else 1.0f)
            val eliteZ = 24f + level * 2f
            enemies.add(
                EnemyEntity(
                    id = nextEntityId++,
                    kind = eliteKind,
                    nameKey = nameKey,
                    isBoss = true,
                    pos = Vec3(0f, terrainHeight(0f, eliteZ), eliteZ),
                    hp = eliteHp,
                    maxHp = eliteHp,
                    scale = 1.20f + (level - 3) * 0.05f,
                    speed = 4.4f + level * 0.12f,
                    attackRange = 2.85f,
                    attackDamage = 16.5f * dmgMult
                )
            )
        }
    }

    fun step(dtRaw: Float) {
        if (trialCompleted || trialFailed) return
        val dt = dtRaw.coerceIn(0.001f, 0.05f)

        if (toastTimer > 0f) {
            toastTimer -= dt
            if (toastTimer <= 0f) toastKey = null
        }

        if (cameraShake > 0f) cameraShake = (cameraShake - dt * 2.8f).coerceAtLeast(0f)
        if (playerHitFlash > 0f) playerHitFlash = (playerHitFlash - dt * 4f).coerceAtLeast(0f)

        if (hitStopTimer > 0f) {
            hitStopTimer -= dt
            return
        }

        updatePlayer(dt)
        updateRakhsh(dt)
        updateRamAndDesert(dt)
        updateEnemies(dt)
        updateProjectiles(dt)
        updateParticles(dt)
        checkAmbientParticles(dt)
        checkTrialWinLoss()
    }

    private fun updatePlayer(dt: Float) {
        if (dodgeTimer > 0f) dodgeTimer -= dt
        if (attackTimer > 0f) {
            attackTimer -= dt
            if (attackWindowOpen && attackTimer < 0.16f) {
                attackWindowOpen = false
                resolveMeleeHit()
            }
        }

        // Stamina regeneration when not blocking/attacking
        if (!isBlocking && attackTimer <= 0f && dodgeTimer <= 0f) {
            val regenRate = if (currentTrial == TrialId.KHAN_2_DESERT && thirst < 35f) 10f else 22f
            stamina = (stamina + regenRate * dt).coerceAtMost(maxStamina)
        } else if (isBlocking) {
            stamina = (stamina - 4f * dt).coerceAtLeast(0f)
            if (stamina <= 0f) isBlocking = false
        }

        val len = sqrt(inputMoveX * inputMoveX + inputMoveY * inputMoveY)
        if (len > 0.05f) {
            val nx = inputMoveX / len
            val ny = inputMoveY / len
            val yawRad = cameraYawDeg * Math3D.DEG_TO_RAD
            val forwardX = sin(yawRad)
            val forwardZ = cos(yawRad)
            val rightX = -cos(yawRad)
            val rightZ = sin(yawRad)

            val worldMoveX = forwardX * ny + rightX * nx
            val worldMoveZ = forwardZ * ny + rightZ * nx

            val baseSpeed = when {
                dodgeTimer > 0f -> 12.5f
                rakhsh.mounted -> 10.6f
                isAimingBow -> 3.0f
                isBlocking -> 2.8f
                else -> 6.4f
            }
            moveSpeedCurrent = baseSpeed * len.coerceAtMost(1f)
            playerPos.x += worldMoveX * moveSpeedCurrent * dt
            playerPos.z += worldMoveZ * moveSpeedCurrent * dt
            val targetYaw = Math3D.angleBetweenXZDeg(0f, 0f, worldMoveX, worldMoveZ)
            playerYawDeg = Math3D.lerpAngleDeg(playerYawDeg, targetYaw, dt * 12f)
            playerAnimTime += dt * (if (rakhsh.mounted) 9f else 7f)
        } else {
            moveSpeedCurrent = 0f
            playerAnimTime += dt * 1.5f
        }

        // Arena boundary clamp
        val maxR = environment.arenaRadius - 2f
        val distOrigin = sqrt(playerPos.x * playerPos.x + playerPos.z * playerPos.z)
        if (distOrigin > maxR) {
            playerPos.x *= maxR / distOrigin
            playerPos.z *= maxR / distOrigin
        }

        // Gravity & ground clamp
        val groundY = terrainHeight(playerPos.x, playerPos.z) + if (rakhsh.mounted) 1.05f else 0f
        playerVelY -= 22f * dt
        playerPos.y += playerVelY * dt
        if (playerPos.y <= groundY) {
            playerPos.y = groundY
            playerVelY = 0f
        }

        if (rakhsh.mounted) {
            rakhsh.pos.set(playerPos.x, terrainHeight(playerPos.x, playerPos.z), playerPos.z)
            rakhsh.yawDeg = playerYawDeg
        }
    }

    private fun updateRakhsh(dt: Float) {
        if (!currentTrial.allowsRakhsh) return
        if (rakhsh.kickCooldown > 0f) rakhsh.kickCooldown -= dt
        if (rakhsh.kickAnim > 0f) rakhsh.kickAnim = (rakhsh.kickAnim - dt * 2.5f).coerceAtLeast(0f)
        if (rakhsh.mounted) {
            rakhsh.animTime += dt * (if (moveSpeedCurrent > 0.5f) 10f else 1.5f)
            return
        }

        // Autonomous ally behavior in Khan 1 (Lion) & following in open trials
        val lion = enemies.firstOrNull { it.kind == EnemyKind.LION && it.state != AiState.DEFEATED }
        if (currentTrial == TrialId.KHAN_1_LION && lion != null && rakhsh.hp > 0f) {
            val d = rakhsh.pos.distXZ(lion.pos)
            val ang = Math3D.angleBetweenXZDeg(rakhsh.pos.x, rakhsh.pos.z, lion.pos.x, lion.pos.z)
            rakhsh.yawDeg = Math3D.lerpAngleDeg(rakhsh.yawDeg, ang, dt * 6f)
            if (d > 3.1f) {
                rakhsh.pos.x += Math3D.forwardX(rakhsh.yawDeg) * 5.2f * dt
                rakhsh.pos.z += Math3D.forwardZ(rakhsh.yawDeg) * 5.2f * dt
                rakhsh.animTime += dt * 7f
            } else if (rakhsh.kickCooldown <= 0f) {
                rakhsh.kickCooldown = 3.2f
                rakhsh.kickAnim = 1f
                damageEnemy(lion, 26f, 28f, isFire = false)
                showToast("toast_rakhsh_kick")
                onSfx?.invoke(SfxEvent.RAKHSH_KICK)
            }
            rakhsh.pos.y = terrainHeight(rakhsh.pos.x, rakhsh.pos.z)
        } else {
            // Trots gently behind Rostam when dismounted
            val d = rakhsh.pos.distXZ(playerPos)
            if (d > 6.5f) {
                val ang = Math3D.angleBetweenXZDeg(rakhsh.pos.x, rakhsh.pos.z, playerPos.x, playerPos.z)
                rakhsh.yawDeg = Math3D.lerpAngleDeg(rakhsh.yawDeg, ang, dt * 5f)
                rakhsh.pos.x += Math3D.forwardX(rakhsh.yawDeg) * 5.5f * dt
                rakhsh.pos.z += Math3D.forwardZ(rakhsh.yawDeg) * 5.5f * dt
                rakhsh.animTime += dt * 6f
                rakhsh.pos.y = terrainHeight(rakhsh.pos.x, rakhsh.pos.z)
            }
        }
    }

    private fun updateRamAndDesert(dt: Float) {
        if (currentTrial != TrialId.KHAN_2_DESERT) return
        heat = (heat + dt * (1.7f + currentLevel * 0.16f)).coerceAtMost(100f)
        thirst = (thirst - dt * (1.6f + currentLevel * 0.18f)).coerceAtLeast(0f)
        if (thirst <= 0f) {
            playerHp = (playerHp - dt * 5.5f).coerceAtLeast(0f)
        }

        val spring = props.firstOrNull { it.kind == PropKind.OASIS_SPRING } ?: return
        if (ramGuide.active) {
            val dRamSpring = ramGuide.pos.distXZ(spring.pos)
            val dRamPlayer = ramGuide.pos.distXZ(playerPos)
            if (dRamSpring > 2.2f && dRamPlayer < 15f) {
                val ang = Math3D.angleBetweenXZDeg(ramGuide.pos.x, ramGuide.pos.z, spring.pos.x, spring.pos.z)
                ramGuide.yawDeg = Math3D.lerpAngleDeg(ramGuide.yawDeg, ang, dt * 4f)
                ramGuide.pos.x += Math3D.forwardX(ramGuide.yawDeg) * 3.6f * dt
                ramGuide.pos.z += Math3D.forwardZ(ramGuide.yawDeg) * 3.6f * dt
                ramGuide.pos.y = terrainHeight(ramGuide.pos.x, ramGuide.pos.z)
                ramGuide.animTime += dt * 6f
            }
        }
        if (playerPos.distXZ(spring.pos) < 3.4f && !trialCompleted) {
            thirst = 100f
            heat = 0f
            playerHp = playerMaxHp
            onSfx?.invoke(SfxEvent.SPRING_HEAL)
            spawnBurst(spring.pos.x, spring.pos.y + 1f, spring.pos.z, 0.15f, 0.90f, 0.85f, 20)
            showToast("toast_spring_found")
            trialCompleted = true
        }
    }

    private fun updateEnemies(dt: Float) {
        val currentCount = enemies.size
        for (idx in 0 until currentCount) {
            val e = enemies[idx]
            if (e.state == AiState.DEFEATED) continue
            e.animTime += dt * 4.5f
            if (e.hitFlash > 0f) e.hitFlash = (e.hitFlash - dt * 5f).coerceAtLeast(0f)
            if (e.attackCooldown > 0f) e.attackCooldown -= dt

            // Dragon aerial phase logic
            if (e.kind == EnemyKind.DRAGON) {
                val wantAir = (e.hp / e.maxHp) in 0.35f..0.72f
                e.isAirborne = wantAir
                val targetY = terrainHeight(e.pos.x, e.pos.z) + if (wantAir) 1.65f else 0f
                e.pos.y = Math3D.lerp(e.pos.y, targetY, dt * 2.5f)
            } else {
                e.pos.y = terrainHeight(e.pos.x, e.pos.z)
            }

            // Div-e Sepid multi-phase triggers
            if (e.kind == EnemyKind.DIV_E_SEPID) {
                val ratio = e.hp / e.maxHp
                if (e.phase == 1 && ratio < 0.68f) {
                    e.phase = 2
                    showToast("toast_phase_2")
                    onSfx?.invoke(SfxEvent.ENEMY_ROAR)
                    spawnDivMinions(e.pos)
                } else if (e.phase == 2 && ratio < 0.35f) {
                    e.phase = 3
                    e.speed = 6.0f
                    e.attackDamage = 38f
                    showToast("toast_phase_3")
                    onSfx?.invoke(SfxEvent.ENEMY_ROAR)
                    spawnBurst(e.pos.x, e.pos.y + 2f, e.pos.z, 0.95f, 0.2f, 0.2f, 24)
                }
            }

            // Olad capture at <= 15% HP (his guards surrender when their champion falls)
            if (e.kind == EnemyKind.OLAD_CHAMPION && e.hp <= e.maxHp * 0.15f) {
                for (other in enemies) {
                    other.hp = 0f
                    other.state = AiState.DEFEATED
                }
                trialCompleted = true
                continue
            }

            if (e.state == AiState.STAGGER) {
                e.stateTimer -= dt
                if (e.stateTimer <= 0f) {
                    e.state = AiState.CHASE
                    e.stagger = 0f
                }
                continue
            }

            val targetPos = if (e.kind == EnemyKind.LION && !rakhsh.mounted && rakhsh.hp > 40f && rng.nextFloat() < 0.35f && e.state == AiState.PATROL)
                rakhsh.pos else playerPos

            val dist = e.pos.distXZ(targetPos)
            val angToTarget = Math3D.angleBetweenXZDeg(e.pos.x, e.pos.z, targetPos.x, targetPos.z)
            e.yawDeg = Math3D.lerpAngleDeg(e.yawDeg, angToTarget, dt * 5f)

            when (e.state) {
                AiState.PATROL, AiState.CHASE -> {
                    if (e.isAirborne && e.attackCooldown <= 0f) {
                        e.state = AiState.TELEGRAPH
                        e.stateTimer = 0.75f
                    } else if (dist <= e.attackRange && e.attackCooldown <= 0f) {
                        e.state = AiState.TELEGRAPH
                        e.stateTimer = 0.55f
                    } else if (dist > e.attackRange * 0.85f) {
                        val flank = if (e.kind == EnemyKind.DEMON_MINION) sin(e.animTime) * 0.45f else 0f
                        val moveAng = e.yawDeg + flank * 35f
                        var nx = e.pos.x + Math3D.forwardX(moveAng) * e.speed * dt
                        var nz = e.pos.z + Math3D.forwardZ(moveAng) * e.speed * dt
                        // Simple obstacle avoidance around columns, boulders, walls, obelisks, statues & tents
                        for (p in props) {
                            if (p.kind == PropKind.PERSEPOLIS_COLUMN || p.kind == PropKind.BOULDER ||
                                p.kind == PropKind.OBELISK || p.kind == PropKind.RUINED_WALL ||
                                p.kind == PropKind.STATUE_LION || p.kind == PropKind.WAR_TENT
                            ) {
                                val dx = nx - p.pos.x
                                val dz = nz - p.pos.z
                                val d2 = dx * dx + dz * dz
                                if (d2 < 3.2f && d2 > 0.01f) {
                                    val push = (1.8f - sqrt(d2)) / sqrt(d2)
                                    nx += dx * push * 0.6f
                                    nz += dz * push * 0.6f
                                }
                            }
                        }
                        e.pos.x = nx
                        e.pos.z = nz
                    }
                }
                AiState.FLANK -> {
                    e.stateTimer -= dt
                    e.pos.x += Math3D.forwardX(e.yawDeg + 75f) * e.speed * 0.7f * dt
                    e.pos.z += Math3D.forwardZ(e.yawDeg + 75f) * e.speed * 0.7f * dt
                    if (e.stateTimer <= 0f) e.state = AiState.CHASE
                }
                AiState.TELEGRAPH -> {
                    e.stateTimer -= dt
                    if (e.stateTimer <= 0f) {
                        e.state = AiState.ATTACK
                        e.stateTimer = 0.25f
                        performEnemyAttack(e)
                    }
                }
                AiState.ATTACK -> {
                    e.stateTimer -= dt
                    if (e.stateTimer <= 0f) {
                        e.attackCooldown = if (e.isBoss && e.phase >= 2) 1.35f else 1.85f
                        e.state = if (rng.nextFloat() < 0.35f) AiState.FLANK else AiState.CHASE
                        e.stateTimer = 0.9f
                    }
                }
                AiState.STAGGER, AiState.DEFEATED -> {}
            }
        }
    }

    private fun spawnDivMinions(bossPos: Vec3) {
        for (i in 0 until 2) {
            val sx = bossPos.x + if (i == 0) -5f else 5f
            val sz = bossPos.z - 3f
            enemies.add(
                EnemyEntity(
                    id = nextEntityId++, kind = EnemyKind.DEMON_MINION, nameKey = "boss_div_sepid",
                    isBoss = false, pos = Vec3(sx, terrainHeight(sx, sz), sz),
                    hp = 95f, maxHp = 95f, scale = 0.92f, speed = 4.5f, attackRange = 2.2f, attackDamage = 13f
                )
            )
        }
    }

    private fun performEnemyAttack(e: EnemyEntity) {
        if ((e.kind == EnemyKind.DRAGON && e.isAirborne) || e.kind == EnemyKind.JADU_SORCERESS) {
            // Fireball / Arcane orb projectile
            val p = projectiles.firstOrNull { !it.active } ?: return
            p.active = true
            p.fromPlayer = false
            p.isFireball = true
            p.pos.set(e.pos.x, e.pos.y + 1.8f, e.pos.z)
            val dx = playerPos.x - e.pos.x
            val dy = (playerPos.y + 1.1f) - p.pos.y
            val dz = playerPos.z - e.pos.z
            val len = sqrt(dx * dx + dy * dy + dz * dz).coerceAtLeast(0.1f)
            val spd = 16f
            p.vel.set(dx / len * spd, dy / len * spd, dz / len * spd)
            p.damage = e.attackDamage
            p.life = 3.0f
            onSfx?.invoke(SfxEvent.FIRE_BREATH)
            return
        }

        val d = e.pos.distXZ(playerPos)
        if (d <= e.attackRange + 0.9f) {
            applyDamageToPlayer(e.attackDamage)
        }
    }

    private fun applyDamageToPlayer(rawDamage: Float) {
        if (dodgeTimer > 0.1f) return // i-frames during dodge roll
        val blockedMult = if (isBlocking) 0.25f else 1.0f
        val finalDmg = rawDamage * (1f - damageReduction).coerceAtLeast(0.35f) * blockedMult
        if (rakhsh.mounted && rakhsh.hp > 0f && rng.nextFloat() < 0.3f) {
            rakhsh.hp = (rakhsh.hp - finalDmg * 0.6f).coerceAtLeast(0f)
            if (rakhsh.hp <= 0f) rakhsh.mounted = false
        } else {
            playerHp = (playerHp - finalDmg).coerceAtLeast(0f)
        }
        playerHitFlash = 1f
        cameraShake = (cameraShake + 0.45f).coerceAtMost(1f)
        onSfx?.invoke(SfxEvent.HIT_IMPACT)
    }

    fun triggerLightAttack() {
        if (trialCompleted || trialFailed || attackTimer > 0.08f) return
        if (equippedWeapon == com.example.game.model.WeaponType.BOW) {
            fireBow()
            return
        }
        if (stamina < 10f) return
        stamina -= 10f
        comboStep = (comboStep % 3) + 1
        attackIsHeavy = false
        val ground = terrainHeight(playerPos.x, playerPos.z)
        attackWasAirborne = rakhsh.mounted || playerVelY > 0.4f || (playerPos.y - ground) > 0.12f
        attackTimer = 0.34f
        attackWindowOpen = true
        onSfx?.invoke(if (equippedWeapon == com.example.game.model.WeaponType.GORZ) SfxEvent.GORZ_SWING else SfxEvent.SWORD_SLASH)
    }

    fun triggerHeavyAttack() {
        if (trialCompleted || trialFailed || attackTimer > 0.08f) return
        if (equippedWeapon == com.example.game.model.WeaponType.BOW) {
            fireBow(powerShot = true)
            return
        }
        if (stamina < 24f) return
        stamina -= 24f
        comboStep = 0
        attackIsHeavy = true
        val ground = terrainHeight(playerPos.x, playerPos.z)
        attackWasAirborne = rakhsh.mounted || playerVelY > 0.4f || (playerPos.y - ground) > 0.12f
        attackTimer = 0.50f
        attackWindowOpen = true
        onSfx?.invoke(SfxEvent.HEAVY_SLAM)
    }

    fun triggerDodge() {
        if (trialCompleted || trialFailed || dodgeTimer > 0f || stamina < 18f) return
        stamina -= 18f
        dodgeTimer = 0.42f
        onSfx?.invoke(SfxEvent.DODGE_WOOSH)
        spawnBurst(playerPos.x, playerPos.y + 0.3f, playerPos.z, 0.75f, 0.68f, 0.52f, 8)
    }

    fun triggerJump() {
        if (trialCompleted || trialFailed) return
        val ground = terrainHeight(playerPos.x, playerPos.z) + if (rakhsh.mounted) 1.05f else 0f
        if (abs(playerPos.y - ground) < 0.15f && stamina >= 12f) {
            stamina -= 12f
            playerVelY = if (rakhsh.mounted) 9.5f else 8.2f
        }
    }

    fun toggleMountRakhsh() {
        if (!currentTrial.allowsRakhsh || rakhsh.hp <= 0f) return
        if (rakhsh.mounted) {
            rakhsh.mounted = false
            playerPos.y = terrainHeight(playerPos.x, playerPos.z)
        } else if (playerPos.distXZ(rakhsh.pos) <= 3.6f) {
            rakhsh.mounted = true
            playerPos.set(rakhsh.pos.x, rakhsh.pos.y + 1.05f, rakhsh.pos.z)
        }
    }

    fun switchWeapon() {
        equippedWeapon = when (equippedWeapon) {
            com.example.game.model.WeaponType.GORZ -> com.example.game.model.WeaponType.SHAMSHIR
            com.example.game.model.WeaponType.SHAMSHIR -> com.example.game.model.WeaponType.BOW
            com.example.game.model.WeaponType.BOW -> com.example.game.model.WeaponType.GORZ
        }
        if (equippedWeapon != com.example.game.model.WeaponType.BOW) isAimingBow = false
    }

    fun cycleArrowType() {
        selectedArrow = when (selectedArrow) {
            ArrowType.IRON -> ArrowType.FIRE
            ArrowType.FIRE -> ArrowType.PIERCING
            ArrowType.PIERCING -> ArrowType.IRON
        }
    }

    fun toggleCameraMode() {
        cameraMode = if (cameraMode == CameraMode.THIRD_PERSON) CameraMode.FIRST_PERSON else CameraMode.THIRD_PERSON
    }

    fun findNearbyPickup(): WeaponPickup? {
        var best: WeaponPickup? = null
        var bestDist = 2.8f
        for (pk in pickups) {
            if (!pk.active) continue
            val d = playerPos.distXZ(pk.pos)
            if (d <= bestDist) {
                bestDist = d
                best = pk
            }
        }
        return best
    }

    fun collectNearbyPickup() {
        val pickup = findNearbyPickup() ?: return
        pickup.active = false
        when (pickup.kind) {
            PickupKind.SHAMSHIR -> {
                equippedWeapon = com.example.game.model.WeaponType.SHAMSHIR
                isAimingBow = false
                showToast("toast_got_shamshir")
                onSfx?.invoke(SfxEvent.SWORD_SLASH)
            }
            PickupKind.GORZ -> {
                equippedWeapon = com.example.game.model.WeaponType.GORZ
                isAimingBow = false
                showToast("toast_got_gorz")
                onSfx?.invoke(SfxEvent.GORZ_SWING)
            }
            PickupKind.BOW -> {
                equippedWeapon = com.example.game.model.WeaponType.BOW
                arrowsRemaining = (arrowsRemaining + 16).coerceAtMost(99)
                showToast("toast_got_bow")
                onSfx?.invoke(SfxEvent.BOW_SHOT)
            }
            PickupKind.FIRE_ARROWS -> {
                equippedWeapon = com.example.game.model.WeaponType.BOW
                selectedArrow = ArrowType.FIRE
                arrowsRemaining = (arrowsRemaining + 14).coerceAtMost(99)
                showToast("toast_got_fire_arrows")
                onSfx?.invoke(SfxEvent.SPRING_HEAL)
            }
            PickupKind.PIERCE_ARROWS -> {
                equippedWeapon = com.example.game.model.WeaponType.BOW
                selectedArrow = ArrowType.PIERCING
                arrowsRemaining = (arrowsRemaining + 14).coerceAtMost(99)
                showToast("toast_got_pierce_arrows")
                onSfx?.invoke(SfxEvent.SPRING_HEAL)
            }
            PickupKind.HEALTH_ELIXIR -> {
                playerHp = (playerHp + playerMaxHp * 0.45f).coerceAtMost(playerMaxHp)
                stamina = maxStamina
                thirst = (thirst + 45f).coerceAtMost(100f)
                showToast("toast_got_elixir")
                onSfx?.invoke(SfxEvent.SPRING_HEAL)
            }
        }
        if (pickup.kind == PickupKind.HEALTH_ELIXIR) {
            spawnBurst(pickup.pos.x, pickup.pos.y + 0.6f, pickup.pos.z, 0.96f, 0.28f, 0.35f, 16)
        } else {
            spawnBurst(pickup.pos.x, pickup.pos.y + 0.6f, pickup.pos.z, 1.0f, 0.85f, 0.25f, 14)
        }
    }

    fun fireBow(powerShot: Boolean = false) {
        if (arrowsRemaining <= 0 || stamina < 8f) return
        val p = projectiles.firstOrNull { !it.active } ?: return
        stamina -= 8f
        arrowsRemaining--
        p.active = true
        p.fromPlayer = true
        p.isFireball = false
        p.arrowType = selectedArrow
        p.pos.set(playerPos.x, playerPos.y + if (rakhsh.mounted) 2.2f else 1.45f, playerPos.z)
        val spd = if (powerShot) 38f else 32f

        val target = enemies
            .filter { it.state != AiState.DEFEATED && p.pos.distXZ(it.pos) <= 38f }
            .minByOrNull { (if (it.isAirborne) 0f else 6f) + p.pos.distXZ(it.pos) }

        val dx: Float
        val dy: Float
        val dz: Float
        if (target != null) {
            val tx = target.pos.x - p.pos.x
            val ty = (target.pos.y + 1.15f * target.scale) - p.pos.y
            val tz = target.pos.z - p.pos.z
            val dist = sqrt(tx * tx + ty * ty + tz * tz).coerceAtLeast(0.1f)
            val gravityComp = 0.028f * dist
            val vLen = sqrt(tx * tx + (ty + gravityComp) * (ty + gravityComp) + tz * tz).coerceAtLeast(0.1f)
            dx = tx / vLen
            dy = (ty + gravityComp) / vLen
            dz = tz / vLen
        } else {
            val yawRad = cameraYawDeg * Math3D.DEG_TO_RAD
            val pitchRad = -cameraPitchDeg * Math3D.DEG_TO_RAD
            dx = sin(yawRad) * cos(pitchRad)
            dy = sin(pitchRad) + 0.08f
            dz = cos(yawRad) * cos(pitchRad)
        }
        p.vel.set(dx * spd, dy * spd, dz * spd)
        val baseDmg = when (selectedArrow) {
            ArrowType.IRON -> 28f
            ArrowType.FIRE -> 36f
            ArrowType.PIERCING -> 42f
        }
        p.damage = baseDmg * (if (powerShot) 1.45f else 1f) * archeryMult
        p.life = 2.6f
        onSfx?.invoke(SfxEvent.BOW_SHOT)
    }

    private fun resolveMeleeHit() {
        val reach = if (equippedWeapon == com.example.game.model.WeaponType.GORZ) 3.8f else 3.4f
        val baseDmg = if (equippedWeapon == com.example.game.model.WeaponType.GORZ) 34f else 26f
        val comboMult = if (attackIsHeavy) 1.65f else (1f + (comboStep - 1) * 0.2f)
        val dmg = baseDmg * comboMult * meleeMult
        val staggerDmg = if (equippedWeapon == com.example.game.model.WeaponType.GORZ) 38f else 22f

        // Check Illusion Crystals in Trial 4
        if (currentTrial == TrialId.KHAN_4_SORCERESS) {
            for (prop in props) {
                if (prop.active && prop.kind == PropKind.ILLUSION_CRYSTAL && playerPos.distXZ(prop.pos) <= reach) {
                    prop.active = false
                    onSfx?.invoke(SfxEvent.CRYSTAL_SHATTER)
                    spawnBurst(prop.pos.x, prop.pos.y + 1f, prop.pos.z, 0.2f, 0.9f, 0.85f, 18)
                    showToast("toast_crystal_broken")
                    checkJaduReveal()
                }
            }
        }

        var hitAny = false
        val isJumping = playerPos.y - terrainHeight(playerPos.x, playerPos.z) > 0.25f || attackWasAirborne
        for (e in enemies) {
            if (e.state == AiState.DEFEATED) continue
            val airReachBonus = if (e.isAirborne) 0.9f else 0.5f
            val canReachAir = isJumping || rakhsh.mounted || (e.pos.y - playerPos.y <= 2.2f)
            if (e.isAirborne && !canReachAir) continue
            if (playerPos.distXZ(e.pos) <= reach + e.scale * airReachBonus) {
                val effectiveDmg = if (e.kind == EnemyKind.JADU_SORCERESS && !e.revealed) dmg * 0.15f else dmg
                damageEnemy(e, effectiveDmg, staggerDmg * (if (attackIsHeavy) 1.5f else 1f), isFire = false)
                hitAny = true
            }
        }
        attackWasAirborne = false
        if (hitAny) {
            hitStopTimer = if (attackIsHeavy) 0.065f else 0.035f
            cameraShake = (cameraShake + if (attackIsHeavy) 0.5f else 0.24f).coerceAtMost(1f)
            onSfx?.invoke(SfxEvent.HIT_IMPACT)
        }
    }

    private fun checkJaduReveal() {
        val remainingCrystals = props.count { it.active && it.kind == PropKind.ILLUSION_CRYSTAL }
        if (remainingCrystals == 0) {
            enemies.firstOrNull { it.kind == EnemyKind.JADU_SORCERESS }?.let { jadu ->
                jadu.revealed = true
                showToast("toast_jadu_revealed")
                spawnBurst(jadu.pos.x, jadu.pos.y + 1.5f, jadu.pos.z, 0.8f, 0.2f, 0.9f, 24)
            }
        }
    }

    private fun damageEnemy(e: EnemyEntity, dmg: Float, staggerGain: Float, isFire: Boolean) {
        e.hp = (e.hp - dmg).coerceAtLeast(0f)
        e.hitFlash = 1f
        e.stagger += staggerGain
        if (e.stagger >= e.maxStagger && e.state != AiState.DEFEATED) {
            e.state = AiState.STAGGER
            e.stateTimer = 1.6f
        }
        if (isFire) {
            spawnBurst(e.pos.x, e.pos.y + 1.4f, e.pos.z, 1.0f, 0.45f, 0.1f, 12)
        } else {
            spawnBurst(e.pos.x, e.pos.y + 1.3f, e.pos.z, 0.88f, 0.18f, 0.18f, 10)
        }
        if (e.hp <= 0f) {
            e.state = AiState.DEFEATED
        }
    }

    private fun updateProjectiles(dt: Float) {
        for (p in projectiles) {
            if (!p.active) continue
            p.life -= dt
            if (p.life <= 0f) { p.active = false; continue }
            p.pos.x += p.vel.x * dt
            p.pos.y += p.vel.y * dt
            p.pos.z += p.vel.z * dt
            if (!p.isFireball) p.vel.y -= 1.8f * dt

            if (p.pos.y <= terrainHeight(p.pos.x, p.pos.z)) {
                p.active = false
                continue
            }

            if (p.fromPlayer) {
                // Crystal hit check
                if (currentTrial == TrialId.KHAN_4_SORCERESS) {
                    for (prop in props) {
                        if (prop.active && prop.kind == PropKind.ILLUSION_CRYSTAL && p.pos.distXZ(prop.pos) < 1.3f) {
                            prop.active = false
                            p.active = false
                            onSfx?.invoke(SfxEvent.CRYSTAL_SHATTER)
                            spawnBurst(prop.pos.x, prop.pos.y + 1f, prop.pos.z, 0.2f, 0.9f, 0.85f, 16)
                            showToast("toast_crystal_broken")
                            checkJaduReveal()
                            break
                        }
                    }
                }
                if (!p.active) continue

                for (e in enemies) {
                    if (e.state == AiState.DEFEATED) continue
                    val targetCenterY = e.pos.y + 1.2f * e.scale
                    val dx = p.pos.x - e.pos.x
                    val dy = p.pos.y - targetCenterY
                    val dz = p.pos.z - e.pos.z
                    val hitRadius = (if (e.isAirborne) 1.65f else 1.25f) * e.scale
                    if (dx * dx + dy * dy + dz * dz <= hitRadius * hitRadius) {
                        val mult = if (e.kind == EnemyKind.JADU_SORCERESS && !e.revealed) 0.2f else 1f
                        damageEnemy(e, p.damage * mult, 18f, isFire = p.arrowType == ArrowType.FIRE)
                        onSfx?.invoke(SfxEvent.HIT_IMPACT)
                        p.active = false
                        break
                    }
                }
            } else {
                if (p.pos.distXZ(playerPos) < 1.1f && abs(p.pos.y - (playerPos.y + 1.1f)) < 1.3f) {
                    applyDamageToPlayer(p.damage)
                    p.active = false
                }
            }
        }
    }

    private fun updateParticles(dt: Float) {
        for (pt in particles) {
            if (!pt.active) continue
            pt.life -= dt
            if (pt.life <= 0f) { pt.active = false; continue }
            pt.pos.x += pt.vel.x * dt
            pt.pos.y += pt.vel.y * dt
            pt.pos.z += pt.vel.z * dt
        }
    }

    private fun checkAmbientParticles(dt: Float) {
        if (rng.nextFloat() < dt * 12f) {
            when (currentTrial) {
                TrialId.KHAN_2_DESERT -> spawnParticle(
                    playerPos.x + (rng.nextFloat() - 0.5f) * 16f,
                    playerPos.y + 0.6f + rng.nextFloat() * 2f,
                    playerPos.z + (rng.nextFloat() - 0.5f) * 16f,
                    2.5f, 0.2f, 0.8f, 0.92f, 0.76f, 0.45f, 0.14f, 0.8f
                )
                TrialId.KHAN_3_DRAGON, TrialId.KHAN_7_DIV_SEPID -> spawnParticle(
                    playerPos.x + (rng.nextFloat() - 0.5f) * 16f,
                    playerPos.y + 0.3f,
                    playerPos.z + (rng.nextFloat() - 0.5f) * 16f,
                    0.2f, 1.4f, 0.2f, 1.0f, 0.45f, 0.12f, 0.10f, 1.1f
                )
                TrialId.KHAN_4_SORCERESS -> spawnParticle(
                    (rng.nextFloat() - 0.5f) * 18f,
                    1.2f,
                    4f + (rng.nextFloat() - 0.5f) * 14f,
                    0f, 0.8f, 0f, 0.2f, 0.92f, 0.82f, 0.12f, 1.2f
                )
                else -> {}
            }
        }
    }

    private fun spawnBurst(x: Float, y: Float, z: Float, r: Float, g: Float, b: Float, count: Int) {
        for (i in 0 until count) {
            spawnParticle(
                x, y, z,
                (rng.nextFloat() - 0.5f) * 6f,
                1.5f + rng.nextFloat() * 4f,
                (rng.nextFloat() - 0.5f) * 6f,
                r, g, b, 0.15f, 0.55f
            )
        }
    }

    private fun spawnParticle(
        x: Float, y: Float, z: Float,
        vx: Float, vy: Float, vz: Float,
        r: Float, g: Float, b: Float,
        size: Float, life: Float
    ) {
        val pt = particles.firstOrNull { !it.active } ?: return
        pt.active = true
        pt.pos.set(x, y, z)
        pt.vel.set(vx, vy, vz)
        pt.r = r; pt.g = g; pt.b = b
        pt.size = size
        pt.life = life
        pt.maxLife = life
    }

    private fun checkTrialWinLoss() {
        if (playerHp <= 0f) {
            trialFailed = true
            return
        }
        if (currentTrial != TrialId.KHAN_2_DESERT) {
            if (enemies.isNotEmpty() && enemies.all { it.state == AiState.DEFEATED }) {
                trialCompleted = true
            }
        }
    }

    private fun showToast(key: String) {
        toastKey = key
        toastTimer = 2.8f
    }

    fun buildHudSnapshot(fps: Int): HudSnapshot {
        val boss = enemies.firstOrNull { it.isBoss && it.state != AiState.DEFEATED }
        val objectiveTarget = when (currentTrial) {
            TrialId.KHAN_2_DESERT -> props.firstOrNull { it.kind == PropKind.OASIS_SPRING }?.pos ?: ramGuide.pos
            TrialId.KHAN_4_SORCERESS -> {
                val crystal = props.firstOrNull { it.active && it.kind == PropKind.ILLUSION_CRYSTAL }
                crystal?.pos ?: boss?.pos ?: playerPos
            }
            else -> enemies.firstOrNull { it.state != AiState.DEFEATED }?.pos ?: playerPos
        }

        val bearingToTarget = Math3D.angleBetweenXZDeg(playerPos.x, playerPos.z, objectiveTarget.x, objectiveTarget.z)
        val relBearing = Math3D.normalizeAngleDeg(bearingToTarget - cameraYawDeg)
        val distMeters = playerPos.distXZ(objectiveTarget).toInt()

        val progressStr = when {
            currentLevel < TrialId.LEVELS_PER_SEASON && currentTrial != TrialId.KHAN_2_DESERT -> {
                val alive = enemies.count { it.state != AiState.DEFEATED }
                "${enemies.size - alive}/${enemies.size}"
            }
            currentTrial == TrialId.KHAN_4_SORCERESS -> {
                val broken = props.count { !it.active && it.kind == PropKind.ILLUSION_CRYSTAL }
                val total = props.count { it.kind == PropKind.ILLUSION_CRYSTAL }
                "$broken/$total"
            }
            currentTrial == TrialId.KHAN_6_ARZHANG -> {
                val alive = enemies.count { it.state != AiState.DEFEATED }
                "${enemies.size - alive}/${enemies.size}"
            }
            else -> ""
        }

        val objKey = if (currentLevel < TrialId.LEVELS_PER_SEASON && currentTrial != TrialId.KHAN_2_DESERT) {
            if (currentLevel >= 5) "obj_clear_elite" else "obj_clear_stage"
        } else when (currentTrial) {
            TrialId.KHAN_1_LION -> "obj_1"
            TrialId.KHAN_2_DESERT -> "obj_2"
            TrialId.KHAN_3_DRAGON -> "obj_3"
            TrialId.KHAN_4_SORCERESS -> "obj_4"
            TrialId.KHAN_5_OLAD -> "obj_5"
            TrialId.KHAN_6_ARZHANG -> "obj_6"
            TrialId.KHAN_7_DIV_SEPID -> "obj_7"
        }

        return HudSnapshot(
            trial = currentTrial,
            level = currentLevel,
            levelCount = TrialId.LEVELS_PER_SEASON,
            playerHp = playerHp,
            playerMaxHp = playerMaxHp,
            stamina = stamina,
            maxStamina = maxStamina,
            rakhshHp = rakhsh.hp,
            rakhshMaxHp = rakhsh.maxHp,
            isMounted = rakhsh.mounted,
            canMountRakhsh = currentTrial.allowsRakhsh && rakhsh.hp > 0f && (rakhsh.mounted || playerPos.distXZ(rakhsh.pos) <= 3.6f),
            thirst = thirst,
            heat = heat,
            equippedWeapon = equippedWeapon,
            selectedArrow = selectedArrow,
            arrowsRemaining = arrowsRemaining,
            isAimingBow = isAimingBow,
            isBlocking = isBlocking,
            cameraMode = cameraMode,
            bossNameKey = boss?.nameKey,
            bossHp = boss?.hp ?: 0f,
            bossMaxHp = boss?.maxHp ?: 0f,
            bossStagger = boss?.stagger ?: 0f,
            bossPhase = boss?.phase ?: 1,
            objectiveKey = objKey,
            objectiveProgress = progressStr,
            compassBearingDeg = relBearing,
            objectiveDistanceMeters = distMeters,
            comboCount = comboStep,
            combatIntensity = if (boss != null || enemies.any { it.state != AiState.DEFEATED }) 1f else 0f,
            fps = fps,
            toastMessageKey = toastKey,
            nearbyPickup = findNearbyPickup()?.kind
        )
    }

    private fun buildEnvironment(trial: TrialId, level: Int): TrialEnvironment {
        val base = when (trial) {
            TrialId.KHAN_1_LION -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.04f, 0.09f, 0.22f),
                skyBottom = Triple(0.10f, 0.19f, 0.35f),
                fogColor = Triple(0.08f, 0.14f, 0.25f),
                fogDensity = 0.022f,
                lightDir = Vec3(0.4f, 0.85f, 0.3f),
                lightColor = Triple(0.68f, 0.78f, 0.98f),
                ambientColor = Triple(0.24f, 0.28f, 0.42f)
            )
            TrialId.KHAN_2_DESERT -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.18f, 0.46f, 0.82f),
                skyBottom = Triple(0.95f, 0.78f, 0.48f),
                fogColor = Triple(0.86f, 0.72f, 0.48f),
                fogDensity = 0.020f,
                lightDir = Vec3(0.6f, 0.92f, 0.25f),
                lightColor = Triple(1.0f, 0.92f, 0.74f),
                ambientColor = Triple(0.45f, 0.38f, 0.28f)
            )
            TrialId.KHAN_3_DRAGON -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.14f, 0.06f, 0.08f),
                skyBottom = Triple(0.48f, 0.20f, 0.12f),
                fogColor = Triple(0.32f, 0.16f, 0.12f),
                fogDensity = 0.024f,
                lightDir = Vec3(-0.4f, 0.75f, 0.5f),
                lightColor = Triple(1.0f, 0.64f, 0.42f),
                ambientColor = Triple(0.36f, 0.22f, 0.18f)
            )
            TrialId.KHAN_4_SORCERESS -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.10f, 0.18f, 0.42f),
                skyBottom = Triple(0.16f, 0.56f, 0.54f),
                fogColor = Triple(0.16f, 0.36f, 0.42f),
                fogDensity = 0.020f,
                lightDir = Vec3(0.3f, 0.88f, -0.3f),
                lightColor = Triple(0.82f, 0.96f, 0.92f),
                ambientColor = Triple(0.28f, 0.36f, 0.40f)
            )
            TrialId.KHAN_5_OLAD -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.14f, 0.34f, 0.62f),
                skyBottom = Triple(0.58f, 0.72f, 0.80f),
                fogColor = Triple(0.44f, 0.54f, 0.62f),
                fogDensity = 0.017f,
                lightDir = Vec3(0.5f, 0.85f, 0.4f),
                lightColor = Triple(0.98f, 0.94f, 0.86f),
                ambientColor = Triple(0.36f, 0.38f, 0.42f)
            )
            TrialId.KHAN_6_ARZHANG -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.06f, 0.12f, 0.14f),
                skyBottom = Triple(0.20f, 0.26f, 0.22f),
                fogColor = Triple(0.14f, 0.19f, 0.18f),
                fogDensity = 0.028f,
                lightDir = Vec3(-0.3f, 0.70f, 0.6f),
                lightColor = Triple(0.75f, 0.84f, 0.74f),
                ambientColor = Triple(0.24f, 0.28f, 0.26f)
            )
            TrialId.KHAN_7_DIV_SEPID -> TrialEnvironment(
                trial = trial,
                skyTop = Triple(0.03f, 0.04f, 0.07f),
                skyBottom = Triple(0.09f, 0.10f, 0.16f),
                fogColor = Triple(0.06f, 0.07f, 0.12f),
                fogDensity = 0.030f,
                lightDir = Vec3(0.2f, 0.85f, 0.4f),
                lightColor = Triple(0.76f, 0.86f, 1.0f),
                ambientColor = Triple(0.22f, 0.24f, 0.34f)
            )
        }
        val t = (level - 1) / 6f
        val mood = 1.08f - t * 0.18f
        return base.copy(
            skyTop = Triple((base.skyTop.first * mood).coerceIn(0.02f, 1f), (base.skyTop.second * mood).coerceIn(0.02f, 1f), (base.skyTop.third * mood).coerceIn(0.03f, 1f)),
            skyBottom = Triple((base.skyBottom.first * mood).coerceIn(0.04f, 1f), (base.skyBottom.second * mood).coerceIn(0.04f, 1f), (base.skyBottom.third * mood).coerceIn(0.06f, 1f)),
            fogDensity = base.fogDensity * (0.90f + t * 0.22f),
            lightDir = Vec3(base.lightDir.x + (t - 0.5f) * 0.3f, (base.lightDir.y - t * 0.08f).coerceAtLeast(0.45f), base.lightDir.z)
        )
    }
}
