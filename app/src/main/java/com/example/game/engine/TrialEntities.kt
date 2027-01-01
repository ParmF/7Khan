package com.example.game.engine

import com.example.game.model.ArrowType
import com.example.game.model.PickupKind
import com.example.game.model.TrialId

enum class EnemyKind {
    LION,
    DRAGON,
    JADU_SORCERESS,
    OLAD_CHAMPION,
    DEMON_MINION,
    ARZHANG_DIV,
    DIV_E_SEPID
}

enum class AiState {
    PATROL,
    CHASE,
    FLANK,
    TELEGRAPH,
    ATTACK,
    STAGGER,
    DEFEATED
}

data class EnemyEntity(
    val id: Int,
    val kind: EnemyKind,
    val nameKey: String,
    val isBoss: Boolean,
    val pos: Vec3 = Vec3(),
    var yawDeg: Float = 0f,
    var hp: Float,
    var maxHp: Float,
    var stagger: Float = 0f,
    var maxStagger: Float = 100f,
    var phase: Int = 1,
    var state: AiState = AiState.CHASE,
    var stateTimer: Float = 0f,
    var attackCooldown: Float = 1.2f,
    var scale: Float = 1f,
    var speed: Float = 4.2f,
    var attackRange: Float = 2.6f,
    var attackDamage: Float = 16f,
    var animTime: Float = 0f,
    var hitFlash: Float = 0f,
    var isAirborne: Boolean = false,
    var revealed: Boolean = true
)

data class PropEntity(
    val kind: PropKind,
    val pos: Vec3,
    val scale: Float = 1f,
    val yawDeg: Float = 0f,
    var active: Boolean = true
)

data class WeaponPickup(
    val id: Int,
    val kind: PickupKind,
    val pos: Vec3,
    var active: Boolean = true
)

enum class PropKind {
    PERSEPOLIS_COLUMN,
    PERSIAN_GATE,
    REED_CLUSTER,
    PALM_TREE,
    BOULDER,
    STALAGMITE,
    CAMPFIRE,
    FIRE_ALTAR,
    TORCH,
    BANNER,
    AMPHORA,
    ILLUSION_CRYSTAL,
    OASIS_SPRING,
    OBELISK,
    RUINED_WALL,
    WAR_TENT,
    TREASURE_CHEST,
    BRAZIER_STAND,
    STATUE_LION,
    DEAD_TREE,
    SHIELD_RACK
}

data class ProjectileEntity(
    var active: Boolean = false,
    var fromPlayer: Boolean = true,
    var arrowType: ArrowType = ArrowType.IRON,
    val pos: Vec3 = Vec3(),
    val vel: Vec3 = Vec3(),
    var damage: Float = 20f,
    var life: Float = 0f,
    var isFireball: Boolean = false
)

data class ParticleEntity(
    var active: Boolean = false,
    val pos: Vec3 = Vec3(),
    val vel: Vec3 = Vec3(),
    var r: Float = 1f,
    var g: Float = 0.8f,
    var b: Float = 0.2f,
    var size: Float = 0.2f,
    var life: Float = 0f,
    var maxLife: Float = 0.6f
)

data class RakhshState(
    val pos: Vec3 = Vec3(2.8f, 0f, 2.5f),
    var yawDeg: Float = 0f,
    var hp: Float = 180f,
    var maxHp: Float = 180f,
    var mounted: Boolean = false,
    var kickCooldown: Float = 0f,
    var animTime: Float = 0f,
    var kickAnim: Float = 0f
)

data class RamGuideState(
    var active: Boolean = false,
    val pos: Vec3 = Vec3(0f, 0f, 12f),
    var yawDeg: Float = 0f,
    var animTime: Float = 0f
)

data class TrialEnvironment(
    val trial: TrialId,
    val skyTop: Triple<Float, Float, Float>,
    val skyBottom: Triple<Float, Float, Float>,
    val fogColor: Triple<Float, Float, Float>,
    val fogDensity: Float,
    val lightDir: Vec3,
    val lightColor: Triple<Float, Float, Float>,
    val ambientColor: Triple<Float, Float, Float>,
    val arenaRadius: Float = 76f
)
