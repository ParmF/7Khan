package com.example.game.engine

import android.content.Context
import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.ArmorTier
import com.example.game.model.ArrowType
import com.example.game.model.CameraMode
import com.example.game.model.HudSnapshot
import com.example.game.model.PickupKind
import com.example.game.model.QualityProfile
import com.example.game.model.TrialId
import com.example.game.model.WeaponType
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

private class GpuMesh(mesh: MeshData) {
    val vboId: Int
    val iboId: Int
    val indexCount: Int = mesh.indexCount

    init {
        val bufs = IntArray(2)
        GLES30.glGenBuffers(2, bufs, 0)
        vboId = bufs[0]
        iboId = bufs[1]

        val vBuf: FloatBuffer = ByteBuffer.allocateDirect(mesh.vertices.size * 4)
            .order(ByteOrder.nativeOrder()).asFloatBuffer().apply {
                put(mesh.vertices); position(0)
            }
        val iBuf: ShortBuffer = ByteBuffer.allocateDirect(mesh.indices.size * 2)
            .order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                put(mesh.indices); position(0)
            }

        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBufferData(GLES30.GL_ARRAY_BUFFER, mesh.vertices.size * 4, vBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glBufferData(GLES30.GL_ELEMENT_ARRAY_BUFFER, mesh.indices.size * 2, iBuf, GLES30.GL_STATIC_DRAW)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun drawPbr() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        val stride = 14 * 4
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 3, GLES30.GL_FLOAT, false, stride, 3 * 4)
        GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glEnableVertexAttribArray(3); GLES30.glVertexAttribPointer(3, 3, GLES30.GL_FLOAT, false, stride, 8 * 4)
        GLES30.glEnableVertexAttribArray(4); GLES30.glVertexAttribPointer(4, 3, GLES30.GL_FLOAT, false, stride, 11 * 4)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun drawShadowOnly() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        GLES30.glEnableVertexAttribArray(0)
        GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, 14 * 4, 0)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun drawSky() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, vboId)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, iboId)
        val stride = 14 * 4
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 3, GLES30.GL_FLOAT, false, stride, 0)
        GLES30.glEnableVertexAttribArray(2); GLES30.glVertexAttribPointer(2, 2, GLES30.GL_FLOAT, false, stride, 6 * 4)
        GLES30.glDrawElements(GLES30.GL_TRIANGLES, indexCount, GLES30.GL_UNSIGNED_SHORT, 0)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
        GLES30.glBindBuffer(GLES30.GL_ELEMENT_ARRAY_BUFFER, 0)
    }

    fun release() {
        GLES30.glDeleteBuffers(2, intArrayOf(vboId, iboId), 0)
    }
}

class HaftKhanRenderer(
    private val context: Context,
    private val sim: GameSimulation,
    private val onHudUpdate: (HudSnapshot) -> Unit,
    private val onTrialEnded: (completed: Boolean) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var qualityProfile: QualityProfile = QualityProfile(
        resolvedTier = com.example.game.model.GraphicsPreset.HIGH,
        targetFps = 60, renderScale = 1f, particleMultiplier = 1f, shadowDetail = 2, fogEnabled = true, rimLightingEnabled = true
    )
    @Volatile var paused: Boolean = false
    @Volatile var equippedArmor: ArmorTier = ArmorTier.CHAINMAIL
    @Volatile var motionBlurEnabled: Boolean = true

    private lateinit var textures: TextureLibrary

    private var pbrProg = 0
    private var shadowProg = 0
    private var skyProg = 0
    private var bloomExtractProg = 0
    private var blurProg = 0
    private var compositeProg = 0
    private var quadVbo = 0

    // Shadow map FBO
    private val shadowSize = 1024
    private var shadowFbo = 0
    private var shadowDepthTex = 0

    // Post-process FBOs
    private var sceneFbo = 0
    private var sceneColorTex = 0
    private var sceneDepthRb = 0
    private var bloomFboA = 0
    private var bloomTexA = 0
    private var bloomFboB = 0
    private var bloomTexB = 0
    private var fboWidth = 0
    private var fboHeight = 0

    // Matrices
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val lightProj = FloatArray(16)
    private val lightView = FloatArray(16)
    private val lightVP = FloatArray(16)
    private val lightMVP = FloatArray(16)

    private var surfaceWidth = 1280
    private var surfaceHeight = 720
    private var worldTime = 0f

    // Point light buffers
    private val ptPosArr = FloatArray(16)
    private val ptColArr = FloatArray(12)

    // Meshes
    private var terrainMesh: GpuMesh? = null
    private var builtTerrainTrial: TrialId? = null
    private var builtTerrainLevel: Int = 0
    private var rostamMesh: GpuMesh? = null
    private var builtArmor: ArmorTier? = null

    private lateinit var skyDomeMesh: GpuMesh
    private lateinit var limbArmMesh: GpuMesh
    private lateinit var limbLegMesh: GpuMesh
    private lateinit var horseLegMesh: GpuMesh
    private lateinit var shieldMesh: GpuMesh
    private lateinit var gorzMesh: GpuMesh
    private lateinit var shamshirMesh: GpuMesh
    private lateinit var bowMesh: GpuMesh
    private lateinit var rakhshMesh: GpuMesh
    private lateinit var lionMesh: GpuMesh
    private lateinit var ramMesh: GpuMesh
    private lateinit var dragonMesh: GpuMesh
    private lateinit var jaduDisguiseMesh: GpuMesh
    private lateinit var jaduDemonMesh: GpuMesh
    private lateinit var oladMesh: GpuMesh
    private lateinit var minionMesh: GpuMesh
    private lateinit var arzhangMesh: GpuMesh
    private lateinit var divSepidMesh: GpuMesh
    private lateinit var columnMesh: GpuMesh
    private lateinit var gateMesh: GpuMesh
    private lateinit var fireAltarMesh: GpuMesh
    private lateinit var bannerMesh: GpuMesh
    private lateinit var amphoraMesh: GpuMesh
    private lateinit var rockMeshes: Array<GpuMesh>
    private lateinit var stalagmiteMesh: GpuMesh
    private lateinit var reedMesh: GpuMesh
    private lateinit var palmMesh: GpuMesh
    private lateinit var crystalMesh: GpuMesh
    private lateinit var springMesh: GpuMesh
    private lateinit var campfireMesh: GpuMesh
    private lateinit var obeliskMesh: GpuMesh
    private lateinit var ruinedWallMesh: GpuMesh
    private lateinit var warTentMesh: GpuMesh
    private lateinit var treasureChestMesh: GpuMesh
    private lateinit var brazierStandMesh: GpuMesh
    private lateinit var lionStatueMesh: GpuMesh
    private lateinit var deadTreeMesh: GpuMesh
    private lateinit var shieldRackMesh: GpuMesh
    private lateinit var elixirMesh: GpuMesh
    private lateinit var arrowMesh: GpuMesh
    private lateinit var sphereMesh: GpuMesh

    private var lastFrameNs = System.nanoTime()
    private var hudAccum = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var currentFps = 60
    private var endNotified = false

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glCullFace(GLES30.GL_BACK)

        textures = TextureLibrary(context)
        pbrProg = ShaderPrograms.compileProgram(ShaderPrograms.PBR_VS, ShaderPrograms.PBR_FS)
        shadowProg = ShaderPrograms.compileProgram(ShaderPrograms.SHADOW_VS, ShaderPrograms.SHADOW_FS)
        skyProg = ShaderPrograms.compileProgram(ShaderPrograms.SKY_VS, ShaderPrograms.SKY_FS)
        bloomExtractProg = ShaderPrograms.compileProgram(ShaderPrograms.QUAD_VS, ShaderPrograms.BLOOM_EXTRACT_FS)
        blurProg = ShaderPrograms.compileProgram(ShaderPrograms.QUAD_VS, ShaderPrograms.BLUR_FS)
        compositeProg = ShaderPrograms.compileProgram(ShaderPrograms.QUAD_VS, ShaderPrograms.COMPOSITE_FS)
        quadVbo = ShaderPrograms.createFullscreenQuadVbo()

        initShadowFbo()
        initStaticMeshes()
        rebuildDynamicMeshesIfNeeded()
        lastFrameNs = System.nanoTime()
    }

    private fun initShadowFbo() {
        val fbos = IntArray(1)
        val texs = IntArray(1)
        GLES30.glGenFramebuffers(1, fbos, 0)
        GLES30.glGenTextures(1, texs, 0)
        shadowFbo = fbos[0]
        shadowDepthTex = texs[0]

        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, shadowDepthTex)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_DEPTH_COMPONENT24, shadowSize, shadowSize, 0, GLES30.GL_DEPTH_COMPONENT, GLES30.GL_UNSIGNED_INT, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_NEAREST)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_TEXTURE_2D, shadowDepthTex, 0)
        GLES30.glDrawBuffers(1, intArrayOf(GLES30.GL_NONE), 0)
        GLES30.glReadBuffer(GLES30.GL_NONE)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun ensurePostFbos(w: Int, h: Int) {
        if (w == fboWidth && h == fboHeight && sceneFbo != 0) return
        if (sceneFbo != 0) {
            GLES30.glDeleteFramebuffers(3, intArrayOf(sceneFbo, bloomFboA, bloomFboB), 0)
            GLES30.glDeleteTextures(3, intArrayOf(sceneColorTex, bloomTexA, bloomTexB), 0)
            GLES30.glDeleteRenderbuffers(1, intArrayOf(sceneDepthRb), 0)
        }
        fboWidth = w.coerceAtLeast(64)
        fboHeight = h.coerceAtLeast(64)

        val fbos = IntArray(3)
        val texs = IntArray(3)
        val rbs = IntArray(1)
        GLES30.glGenFramebuffers(3, fbos, 0)
        GLES30.glGenTextures(3, texs, 0)
        GLES30.glGenRenderbuffers(1, rbs, 0)

        sceneFbo = fbos[0]; bloomFboA = fbos[1]; bloomFboB = fbos[2]
        sceneColorTex = texs[0]; bloomTexA = texs[1]; bloomTexB = texs[2]
        sceneDepthRb = rbs[0]

        // Main scene color + depth
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
        GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, fboWidth, fboHeight, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)

        GLES30.glBindRenderbuffer(GLES30.GL_RENDERBUFFER, sceneDepthRb)
        GLES30.glRenderbufferStorage(GLES30.GL_RENDERBUFFER, GLES30.GL_DEPTH_COMPONENT24, fboWidth, fboHeight)

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
        GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, sceneColorTex, 0)
        GLES30.glFramebufferRenderbuffer(GLES30.GL_FRAMEBUFFER, GLES30.GL_DEPTH_ATTACHMENT, GLES30.GL_RENDERBUFFER, sceneDepthRb)

        // Quarter-res bloom buffers
        val bw = (fboWidth / 4).coerceAtLeast(32)
        val bh = (fboHeight / 4).coerceAtLeast(32)
        for (i in 0..1) {
            val fbo = if (i == 0) bloomFboA else bloomFboB
            val tex = if (i == 0) bloomTexA else bloomTexB
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, tex)
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, bw, bh, 0, GLES30.GL_RGBA, GLES30.GL_UNSIGNED_BYTE, null)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE)
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, fbo)
            GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0, GLES30.GL_TEXTURE_2D, tex, 0)
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun initStaticMeshes() {
        skyDomeMesh = GpuMesh(MeshBuilder.buildSkyDome())
        limbArmMesh = GpuMesh(MeshBuilder.buildLimb(0.105f, 0.58f, 0.72f, 0.68f, 0.58f, metallic = 0.65f, matId = MatId.METAL))
        limbLegMesh = GpuMesh(MeshBuilder.buildLimb(0.13f, 0.78f, 0.24f, 0.28f, 0.36f))
        horseLegMesh = GpuMesh(MeshBuilder.buildLimb(0.11f, 0.88f, 0.52f, 0.24f, 0.11f))
        shieldMesh = GpuMesh(MeshBuilder.buildSeparShield())
        gorzMesh = GpuMesh(MeshBuilder.buildWeaponGorz())
        shamshirMesh = GpuMesh(MeshBuilder.buildWeaponShamshir())
        bowMesh = GpuMesh(MeshBuilder.buildWeaponBow())
        rakhshMesh = GpuMesh(MeshBuilder.buildRakhshBody())
        lionMesh = GpuMesh(MeshBuilder.buildLionMesh())
        ramMesh = GpuMesh(MeshBuilder.buildRamMesh())
        dragonMesh = GpuMesh(MeshBuilder.buildDragonMesh())
        jaduDisguiseMesh = GpuMesh(MeshBuilder.buildBossHumanoid(1.0f, 0.16f, 0.68f, 0.62f, 0.90f, 0.74f, 0.25f, false))
        jaduDemonMesh = GpuMesh(MeshBuilder.buildBossHumanoid(1.22f, 0.48f, 0.12f, 0.42f, 0.85f, 0.24f, 0.92f, true))
        oladMesh = GpuMesh(MeshBuilder.buildBossHumanoid(1.08f, 0.24f, 0.36f, 0.56f, 0.86f, 0.72f, 0.24f, false))
        minionMesh = GpuMesh(MeshBuilder.buildBossHumanoid(0.86f, 0.28f, 0.20f, 0.26f, 0.68f, 0.22f, 0.22f, true))
        arzhangMesh = GpuMesh(MeshBuilder.buildBossHumanoid(1.36f, 0.36f, 0.16f, 0.16f, 0.88f, 0.62f, 0.22f, true))
        divSepidMesh = GpuMesh(MeshBuilder.buildBossHumanoid(1.62f, 0.86f, 0.87f, 0.92f, 0.20f, 0.84f, 0.82f, true))
        columnMesh = GpuMesh(MeshBuilder.buildPersepolisColumn(5.8f, 0.54f))
        gateMesh = GpuMesh(MeshBuilder.buildPersianGate())
        fireAltarMesh = GpuMesh(MeshBuilder.buildFireAltar())
        bannerMesh = GpuMesh(MeshBuilder.buildBanner())
        amphoraMesh = GpuMesh(MeshBuilder.buildAmphora())
        rockMeshes = Array(3) { GpuMesh(MeshBuilder.buildSculptedRock(it + 1)) }
        stalagmiteMesh = GpuMesh(MeshBuilder.buildStalagmite())
        reedMesh = GpuMesh(MeshBuilder.buildPalmOrReed(isReed = true))
        palmMesh = GpuMesh(MeshBuilder.buildPalmOrReed(isReed = false))
        crystalMesh = GpuMesh(MeshBuilder.buildCrystal())
        springMesh = GpuMesh(MeshBuilder.buildUnitSphere(0.12f, 0.82f, 0.84f))
        campfireMesh = GpuMesh(MeshBuilder.buildUnitSphere(0.98f, 0.52f, 0.14f))
        obeliskMesh = GpuMesh(MeshBuilder.buildObelisk())
        ruinedWallMesh = GpuMesh(MeshBuilder.buildRuinedWall())
        warTentMesh = GpuMesh(MeshBuilder.buildWarTent())
        treasureChestMesh = GpuMesh(MeshBuilder.buildTreasureChest())
        brazierStandMesh = GpuMesh(MeshBuilder.buildBrazierStand())
        lionStatueMesh = GpuMesh(MeshBuilder.buildLionStatue())
        deadTreeMesh = GpuMesh(MeshBuilder.buildDeadTree())
        shieldRackMesh = GpuMesh(MeshBuilder.buildShieldRack())
        elixirMesh = GpuMesh(MeshBuilder.buildHealthElixir())
        arrowMesh = GpuMesh(MeshBuilder.buildArrowProjectile(0.92f, 0.76f, 0.28f))
        sphereMesh = GpuMesh(MeshBuilder.buildUnitSphere(1f, 1f, 1f))
    }

    private fun rebuildDynamicMeshesIfNeeded() {
        if (builtTerrainTrial != sim.currentTrial || builtTerrainLevel != sim.currentLevel) {
            terrainMesh?.release()
            val trial = sim.currentTrial
            terrainMesh = GpuMesh(
                MeshBuilder.buildTerrain(sim.environment.arenaRadius + 10f, 64, { x, z ->
                    sim.terrainHeight(x, z)
                }, { x, z, h ->
                    val n = 0.08f * sin(x * 0.3f) * cos(z * 0.3f)
                    when (trial) {
                        TrialId.KHAN_1_LION -> Triple(0.16f + n, 0.28f + n, 0.18f + n)
                        TrialId.KHAN_2_DESERT -> Triple(0.86f + n, 0.70f + n, 0.44f + n)
                        TrialId.KHAN_3_DRAGON -> Triple(0.34f + h * 0.03f, 0.23f + n, 0.19f + n)
                        TrialId.KHAN_4_SORCERESS -> Triple(0.22f + n, 0.40f + n, 0.34f + n)
                        TrialId.KHAN_5_OLAD -> Triple(0.28f + n, 0.42f + n, 0.24f + n)
                        TrialId.KHAN_6_ARZHANG -> Triple(0.19f + n, 0.25f + n, 0.19f + n)
                        TrialId.KHAN_7_DIV_SEPID -> Triple(0.13f + n, 0.14f + n, 0.20f + n)
                    }
                })
            )
            builtTerrainTrial = trial
            builtTerrainLevel = sim.currentLevel
        }
        if (builtArmor != equippedArmor) {
            rostamMesh?.release()
            rostamMesh = GpuMesh(
                MeshBuilder.buildRostamTorso(
                    babrBayan = equippedArmor != ArmorTier.CHAINMAIL,
                    whiteDivHelm = equippedArmor == ArmorTier.DIV_E_SEPID_HELM
                )
            )
            builtArmor = equippedArmor
        }
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        surfaceWidth = width.coerceAtLeast(1)
        surfaceHeight = height.coerceAtLeast(1)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        worldTime += dt

        fpsFrames++
        fpsAccum += dt
        if (fpsAccum >= 0.5f) {
            currentFps = (fpsFrames / fpsAccum).toInt().coerceIn(1, 120)
            fpsFrames = 0
            fpsAccum = 0f
        }

        if (!paused) {
            sim.step(dt)
            if ((sim.trialCompleted || sim.trialFailed) && !endNotified) {
                endNotified = true
                onTrialEnded(sim.trialCompleted)
            } else if (!sim.trialCompleted && !sim.trialFailed) {
                endNotified = false
            }
        }

        rebuildDynamicMeshesIfNeeded()

        hudAccum += dt
        if (hudAccum >= 0.033f) {
            hudAccum = 0f
            onHudUpdate(sim.buildHudSnapshot(currentFps))
        }

        val scale = qualityProfile.renderScale.coerceIn(0.6f, 1.0f)
        val rw = (surfaceWidth * scale).toInt()
        val rh = (surfaceHeight * scale).toInt()
        ensurePostFbos(rw, rh)

        renderShadowPass()
        renderMainSceneToFbo()
        renderPostProcess()
    }

    private fun renderShadowPass() {
        val env = sim.environment
        val lLen = sqrt(env.lightDir.x * env.lightDir.x + env.lightDir.y * env.lightDir.y + env.lightDir.z * env.lightDir.z)
        val lx = env.lightDir.x / lLen
        val ly = env.lightDir.y / lLen
        val lz = env.lightDir.z / lLen

        Matrix.orthoM(lightProj, 0, -28f, 28f, -28f, 28f, 1f, 80f)
        Matrix.setLookAtM(
            lightView, 0,
            sim.playerPos.x + lx * 34f, sim.playerPos.y + ly * 34f, sim.playerPos.z + lz * 34f,
            sim.playerPos.x, sim.playerPos.y, sim.playerPos.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(lightVP, 0, lightProj, 0, lightView, 0)

        if (qualityProfile.shadowDetail <= 0) return

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, shadowFbo)
        GLES30.glViewport(0, 0, shadowSize, shadowSize)
        GLES30.glClear(GLES30.GL_DEPTH_BUFFER_BIT)
        GLES30.glUseProgram(shadowProg)
        GLES30.glCullFace(GLES30.GL_FRONT)

        val uLightMvp = GLES30.glGetUniformLocation(shadowProg, "uLightMVP")
        for (prop in sim.props) {
            if (!prop.active || prop.kind == PropKind.REED_CLUSTER || prop.kind == PropKind.OASIS_SPRING || prop.kind == PropKind.AMPHORA) continue
            if (prop.pos.distXZ(sim.playerPos) > 36f) continue
            val mesh = meshForProp(prop, 0) ?: continue
            drawShadowMesh(mesh, uLightMvp, prop.pos.x, prop.pos.y, prop.pos.z, prop.yawDeg, prop.scale, prop.scale, prop.scale)
        }
        if (sim.cameraMode == CameraMode.THIRD_PERSON) {
            rostamMesh?.let { drawShadowMesh(it, uLightMvp, sim.playerPos.x, sim.playerPos.y, sim.playerPos.z, sim.playerYawDeg, 1f, 1f, 1f) }
        }
        if (sim.currentTrial.allowsRakhsh && sim.rakhsh.hp > 0f) {
            drawShadowMesh(rakhshMesh, uLightMvp, sim.rakhsh.pos.x, sim.rakhsh.pos.y, sim.rakhsh.pos.z, sim.rakhsh.yawDeg, 1f, 1f, 1f)
        }
        for (e in sim.enemies) {
            if (e.state == AiState.DEFEATED) continue
            drawShadowMesh(meshForEnemy(e), uLightMvp, e.pos.x, e.pos.y, e.pos.z, e.yawDeg, 1f, 1f, 1f)
        }

        GLES30.glCullFace(GLES30.GL_BACK)
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun renderMainSceneToFbo() {
        val env = sim.environment
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, sceneFbo)
        GLES30.glViewport(0, 0, fboWidth, fboHeight)
        GLES30.glClearColor(env.skyBottom.first, env.skyBottom.second, env.skyBottom.third, 1f)
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        val aspect = fboWidth.toFloat() / fboHeight.toFloat()
        val fov = when {
            sim.isAimingBow -> 44f
            sim.rakhsh.mounted -> 64f
            else -> 58f
        }
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.15f, 260f)

        val shakeX = if (sim.cameraShake > 0f) sin(sim.playerAnimTime * 45f) * sim.cameraShake * 0.22f else 0f
        val shakeY = if (sim.cameraShake > 0f) cos(sim.playerAnimTime * 53f) * sim.cameraShake * 0.16f else 0f
        val yawRad = sim.cameraYawDeg * Math3D.DEG_TO_RAD
        val pitchRad = sim.cameraPitchDeg * Math3D.DEG_TO_RAD

        val camX: Float; val camY: Float; val camZ: Float
        val lookX: Float; val lookY: Float; val lookZ: Float

        if (sim.cameraMode == CameraMode.FIRST_PERSON) {
            val bob = if (sim.moveSpeedCurrent > 0.4f) sin(sim.playerAnimTime * 2f) * 0.045f else sin(worldTime * 2f) * 0.012f
            val eyeH = (if (sim.rakhsh.mounted) 2.25f else 1.68f) + bob
            camX = sim.playerPos.x + shakeX * 0.5f
            camY = sim.playerPos.y + eyeH + shakeY * 0.5f
            camZ = sim.playerPos.z
            lookX = camX + sin(yawRad) * cos(pitchRad) * 10f
            lookY = camY - sin(pitchRad) * 10f
            lookZ = camZ + cos(yawRad) * cos(pitchRad) * 10f
        } else {
            val dist = if (sim.isAimingBow) 3.1f else if (sim.rakhsh.mounted) 6.4f else 5.0f
            val targetY = sim.playerPos.y + if (sim.rakhsh.mounted) 1.9f else 1.45f
            camX = sim.playerPos.x - sin(yawRad) * cos(pitchRad) * dist + shakeX
            camY = (sim.playerPos.y + 1.6f + sin(pitchRad) * dist + shakeY)
                .coerceAtLeast(sim.terrainHeight(sim.playerPos.x, sim.playerPos.z) + 0.6f)
            camZ = sim.playerPos.z - cos(yawRad) * cos(pitchRad) * dist
            lookX = sim.playerPos.x + sin(yawRad) * 1.4f
            lookY = targetY
            lookZ = sim.playerPos.z + cos(yawRad) * 1.4f
        }

        Matrix.setLookAtM(viewMatrix, 0, camX, camY, camZ, lookX, lookY, lookZ, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        // 1. Sky Dome
        renderSkyDome(camX, camY, camZ)

        // 2. Bind PBR Shader & Material Textures
        GLES30.glUseProgram(pbrProg)
        bindTextures()
        uploadEnvironmentUniforms(camX, camY, camZ)
        uploadPointLights()

        // 3. Terrain
        terrainMesh?.let { drawPbrMesh(it, 0f, 0f, 0f, 0f, 1f, 1f, 1f) }

        // 4. Props (Columns, Gates, Fire Altars, Banners, Amphorae, Rocks, Stalagmites, Reeds, Palms)
        for (idx in sim.props.indices) {
            val prop = sim.props[idx]
            if (!prop.active) continue
            val mesh = meshForProp(prop, idx) ?: continue
            val em = when (prop.kind) {
                PropKind.ILLUSION_CRYSTAL -> 0.65f
                PropKind.OASIS_SPRING -> 0.25f
                PropKind.CAMPFIRE -> 1.15f
                else -> 0f
            }
            val sway = if (prop.kind == PropKind.REED_CLUSTER) sin(worldTime * 2.4f + prop.pos.x) * 4f else 0f
            val flicker = if (prop.kind == PropKind.CAMPFIRE) 0.9f + 0.25f * sin(worldTime * 16f) else 1f
            val sy = if (prop.kind == PropKind.OASIS_SPRING) 0.16f else prop.scale * flicker
            val sx = if (prop.kind == PropKind.OASIS_SPRING) prop.scale * 2.2f else prop.scale * flicker
            val sz = if (prop.kind == PropKind.OASIS_SPRING) prop.scale * 2.2f else prop.scale * flicker
            val yOff = if (prop.kind == PropKind.CAMPFIRE) 0.25f else if (prop.kind == PropKind.OASIS_SPRING) 0.05f else 0f
            drawPbrMesh(mesh, prop.pos.x, prop.pos.y + yOff, prop.pos.z, prop.yawDeg, sx, sy, sz, emissive = em, pitchDeg = sway)

            if (prop.kind == PropKind.FIRE_ALTAR) {
                val fl = 0.85f + 0.25f * sin(worldTime * 18f + prop.pos.x)
                drawPbrMesh(campfireMesh, prop.pos.x, prop.pos.y + 1.82f * prop.scale, prop.pos.z, 0f, 0.42f * fl, 0.58f * fl, 0.42f * fl, emissive = 1.25f)
            } else if (prop.kind == PropKind.BRAZIER_STAND) {
                val fl = 0.85f + 0.24f * sin(worldTime * 19f + prop.pos.z)
                drawPbrMesh(campfireMesh, prop.pos.x, prop.pos.y + 1.56f * prop.scale, prop.pos.z, 0f, 0.30f * fl, 0.44f * fl, 0.30f * fl, emissive = 1.20f)
            }
        }

        // 4b. Ground Weapon, Arrow & Health Elixir Pickups
        for (pk in sim.pickups) {
            if (!pk.active) continue
            val pulse = 0.85f + 0.15f * sin(worldTime * 4f + pk.id)
            drawPbrMesh(springMesh, pk.pos.x, pk.pos.y + 0.04f, pk.pos.z, worldTime * 35f, 0.78f * pulse, 0.06f, 0.78f * pulse, emissive = 0.72f)
            val mesh = when (pk.kind) {
                PickupKind.SHAMSHIR -> shamshirMesh
                PickupKind.GORZ -> gorzMesh
                PickupKind.BOW -> bowMesh
                PickupKind.FIRE_ARROWS, PickupKind.PIERCE_ARROWS -> arrowMesh
                PickupKind.HEALTH_ELIXIR -> elixirMesh
            }
            val hoverY = pk.pos.y + 0.55f + 0.10f * sin(worldTime * 3.2f + pk.id)
            val spinYaw = worldTime * 55f + pk.id * 45f
            val em = when (pk.kind) {
                PickupKind.HEALTH_ELIXIR -> 0.60f
                PickupKind.FIRE_ARROWS -> 0.55f
                else -> 0.25f
            }
            drawPbrMesh(mesh, pk.pos.x, hoverY, pk.pos.z, spinYaw, 1.35f, 1.35f, 1.35f, emissive = em, pitchDeg = if (pk.kind == PickupKind.HEALTH_ELIXIR) 0f else 35f)
        }

        // 5. Rostam (3P full articulated body + shield, or 1P PUBG/Batman armored arms + shield + weapon)
        if (sim.cameraMode == CameraMode.THIRD_PERSON) {
            drawRostamThirdPerson()
        } else {
            drawRostamFirstPerson(camX, camY, camZ)
        }

        // 6. Rakhsh
        if (sim.currentTrial.allowsRakhsh && sim.rakhsh.hp > 0f) {
            drawRakhsh()
        }

        // 7. Guiding Ram
        if (sim.ramGuide.active) {
            val bob = abs(sin(sim.ramGuide.animTime)) * 0.12f
            drawPbrMesh(ramMesh, sim.ramGuide.pos.x, sim.ramGuide.pos.y + bob, sim.ramGuide.pos.z, sim.ramGuide.yawDeg, 1f, 1f, 1f)
        }

        // 8. Enemies & Bosses
        for (e in sim.enemies) {
            if (e.state == AiState.DEFEATED) continue
            drawEnemy(e)
        }

        // 9. Projectiles & Particles
        for (p in sim.projectiles) {
            if (!p.active) continue
            if (p.isFireball) {
                drawPbrMesh(sphereMesh, p.pos.x, p.pos.y, p.pos.z, 0f, 0.45f, 0.45f, 0.45f, emissive = 1.25f)
            } else {
                val yaw = Math3D.angleBetweenXZDeg(0f, 0f, p.vel.x, p.vel.z)
                val em = if (p.arrowType == ArrowType.FIRE) 0.95f else 0.15f
                drawPbrMesh(arrowMesh, p.pos.x, p.pos.y, p.pos.z, yaw, 1f, 1f, 1f, emissive = em)
            }
        }

        val maxParticles = (GameSimulation.MAX_PARTICLES * qualityProfile.particleMultiplier).toInt().coerceAtMost(GameSimulation.MAX_PARTICLES)
        for (i in 0 until maxParticles) {
            val pt = sim.particles[i]
            if (!pt.active) continue
            val s = pt.size * (pt.life / pt.maxLife)
            drawPbrMesh(sphereMesh, pt.pos.x, pt.pos.y, pt.pos.z, 0f, s, s, s, emissive = 0.85f)
        }

        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
    }

    private fun renderSkyDome(camX: Float, camY: Float, camZ: Float) {
        val env = sim.environment
        GLES30.glDisable(GLES30.GL_CULL_FACE)
        GLES30.glDepthMask(false)
        GLES30.glUseProgram(skyProg)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, camX, camY - 12f, camZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(skyProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProg, "uSkyTop"), env.skyTop.first, env.skyTop.second, env.skyTop.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProg, "uSkyBottom"), env.skyBottom.first, env.skyBottom.second, env.skyBottom.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProg, "uLightDir"), env.lightDir.x, env.lightDir.y, env.lightDir.z)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(skyProg, "uLightColor"), env.lightColor.first, env.lightColor.second, env.lightColor.third)
        val isNight = if (sim.currentTrial == TrialId.KHAN_1_LION || sim.currentTrial == TrialId.KHAN_6_ARZHANG || sim.currentTrial == TrialId.KHAN_7_DIV_SEPID) 1f else 0f
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProg, "uIsNight"), isNight)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(skyProg, "uTime"), worldTime)
        skyDomeMesh.drawSky()
        GLES30.glDepthMask(true)
        GLES30.glEnable(GLES30.GL_CULL_FACE)
    }

    private fun renderPostProcess() {
        val bw = (fboWidth / 4).coerceAtLeast(32)
        val bh = (fboHeight / 4).coerceAtLeast(32)
        GLES30.glDisable(GLES30.GL_DEPTH_TEST)
        GLES30.glDisable(GLES30.GL_CULL_FACE)

        if (qualityProfile.shadowDetail >= 1) {
            // Bright extract -> bloomFboA
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bloomFboA)
            GLES30.glViewport(0, 0, bw, bh)
            GLES30.glUseProgram(bloomExtractProg)
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
            GLES30.glUniform1i(GLES30.glGetUniformLocation(bloomExtractProg, "uScene"), 0)
            drawQuad()

            // Horizontal blur -> bloomFboB
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bloomFboB)
            GLES30.glUseProgram(blurProg)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTexA)
            GLES30.glUniform1i(GLES30.glGetUniformLocation(blurProg, "uTex"), 0)
            GLES30.glUniform2f(GLES30.glGetUniformLocation(blurProg, "uDir"), 1f / bw, 0f)
            drawQuad()

            // Vertical blur -> bloomFboA
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, bloomFboA)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTexB)
            GLES30.glUniform2f(GLES30.glGetUniformLocation(blurProg, "uDir"), 0f, 1f / bh)
            drawQuad()
        }

        // Final Composite -> Screen
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0)
        GLES30.glViewport(0, 0, surfaceWidth, surfaceHeight)
        GLES30.glUseProgram(compositeProg)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, sceneColorTex)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(compositeProg, "uScene"), 0)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE1)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, bloomTexA)
        GLES30.glUniform1i(GLES30.glGetUniformLocation(compositeProg, "uBloom"), 1)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(compositeProg, "uBloomStrength"), if (qualityProfile.shadowDetail >= 1) 0.55f else 0f)
        val motion = if (motionBlurEnabled && (sim.dodgeTimer > 0f || sim.rakhsh.mounted && sim.moveSpeedCurrent > 4f)) 1f else 0f
        GLES30.glUniform1f(GLES30.glGetUniformLocation(compositeProg, "uMotionBlur"), motion)
        drawQuad()

        GLES30.glEnable(GLES30.GL_CULL_FACE)
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
    }

    private fun drawQuad() {
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, quadVbo)
        GLES30.glEnableVertexAttribArray(0); GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 4 * 4, 0)
        GLES30.glEnableVertexAttribArray(1); GLES30.glVertexAttribPointer(1, 2, GLES30.GL_FLOAT, false, 4 * 4, 2 * 4)
        GLES30.glDrawArrays(GLES30.GL_TRIANGLES, 0, 6)
        GLES30.glBindBuffer(GLES30.GL_ARRAY_BUFFER, 0)
    }

    private fun bindTextures() {
        val units = intArrayOf(
            textures.tileTexId,
            textures.stoneTexId,
            textures.stoneNormalId,
            textures.terrainTexId,
            textures.terrainNormalId,
            textures.metalTexId,
            textures.clothTexId,
            shadowDepthTex
        )
        val names = arrayOf(
            "uTexTile", "uTexStone", "uTexStoneNorm", "uTexTerrain", "uTexTerrainNorm", "uTexMetal", "uTexCloth", "uShadowMap"
        )
        for (i in units.indices) {
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + i)
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, units[i])
            GLES30.glUniform1i(GLES30.glGetUniformLocation(pbrProg, names[i]), i)
        }
    }

    private fun uploadEnvironmentUniforms(camX: Float, camY: Float, camZ: Float) {
        val env = sim.environment
        val lLen = sqrt(env.lightDir.x * env.lightDir.x + env.lightDir.y * env.lightDir.y + env.lightDir.z * env.lightDir.z)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(pbrProg, "uLightDir"), env.lightDir.x / lLen, env.lightDir.y / lLen, env.lightDir.z / lLen)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(pbrProg, "uLightColor"), env.lightColor.first, env.lightColor.second, env.lightColor.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(pbrProg, "uAmbient"), env.ambientColor.first, env.ambientColor.second, env.ambientColor.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(pbrProg, "uSkyBottom"), env.skyBottom.first, env.skyBottom.second, env.skyBottom.third)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(pbrProg, "uCamPos"), camX, camY, camZ)
        GLES30.glUniform3f(GLES30.glGetUniformLocation(pbrProg, "uFogColor"), env.fogColor.first, env.fogColor.second, env.fogColor.third)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uFogDensity"), if (qualityProfile.fogEnabled) env.fogDensity else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uRimEnabled"), if (qualityProfile.rimLightingEnabled) 1f else 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uShadowEnabled"), if (qualityProfile.shadowDetail > 0) 1f else 0f)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(pbrProg, "uLightVP"), 1, false, lightVP, 0)
    }

    private fun uploadPointLights() {
        ptPosArr.fill(0f)
        ptColArr.fill(0f)
        val bestIdx = IntArray(4) { -1 }
        val bestDist = FloatArray(4) { Float.MAX_VALUE }
        for (i in sim.props.indices) {
            val prop = sim.props[i]
            if (!prop.active) continue
            if (prop.kind != PropKind.FIRE_ALTAR && prop.kind != PropKind.CAMPFIRE &&
                prop.kind != PropKind.BRAZIER_STAND && prop.kind != PropKind.ILLUSION_CRYSTAL) continue
            val dx = prop.pos.x - sim.playerPos.x
            val dz = prop.pos.z - sim.playerPos.z
            val d2 = dx * dx + dz * dz
            for (slot in 0 until 4) {
                if (d2 < bestDist[slot]) {
                    for (shift in 3 downTo slot + 1) {
                        bestDist[shift] = bestDist[shift - 1]
                        bestIdx[shift] = bestIdx[shift - 1]
                    }
                    bestDist[slot] = d2
                    bestIdx[slot] = i
                    break
                }
            }
        }

        val flicker = 0.88f + 0.12f * sin(worldTime * 17f)
        for (slot in 0 until 4) {
            val idx = bestIdx[slot]
            if (idx < 0) continue
            val prop = sim.props[idx]
            val base = slot * 4
            val cBase = slot * 3
            when (prop.kind) {
                PropKind.FIRE_ALTAR, PropKind.CAMPFIRE, PropKind.BRAZIER_STAND -> {
                    val isBrazier = prop.kind == PropKind.BRAZIER_STAND
                    ptPosArr[base] = prop.pos.x
                    ptPosArr[base + 1] = prop.pos.y + if (isBrazier) 1.65f * prop.scale else 1.9f
                    ptPosArr[base + 2] = prop.pos.z
                    ptPosArr[base + 3] = if (isBrazier) 14f else 17f
                    ptColArr[cBase] = 1.0f * flicker
                    ptColArr[cBase + 1] = (if (isBrazier) 0.56f else 0.52f) * flicker
                    ptColArr[cBase + 2] = 0.16f * flicker
                }
                PropKind.ILLUSION_CRYSTAL -> {
                    ptPosArr[base] = prop.pos.x
                    ptPosArr[base + 1] = prop.pos.y + 1.2f
                    ptPosArr[base + 2] = prop.pos.z
                    ptPosArr[base + 3] = 14f
                    ptColArr[cBase] = 0.18f
                    ptColArr[cBase + 1] = 0.92f
                    ptColArr[cBase + 2] = 0.86f
                }
                else -> {}
            }
        }
        GLES30.glUniform4fv(GLES30.glGetUniformLocation(pbrProg, "uPointLightPos"), 4, ptPosArr, 0)
        GLES30.glUniform3fv(GLES30.glGetUniformLocation(pbrProg, "uPointLightCol"), 4, ptColArr, 0)
    }

    private fun meshForProp(prop: PropEntity, idx: Int): GpuMesh? = when (prop.kind) {
        PropKind.PERSEPOLIS_COLUMN -> columnMesh
        PropKind.PERSIAN_GATE -> gateMesh
        PropKind.FIRE_ALTAR -> fireAltarMesh
        PropKind.BANNER -> bannerMesh
        PropKind.AMPHORA -> amphoraMesh
        PropKind.BOULDER -> rockMeshes[idx % rockMeshes.size]
        PropKind.STALAGMITE -> stalagmiteMesh
        PropKind.REED_CLUSTER -> reedMesh
        PropKind.PALM_TREE -> palmMesh
        PropKind.ILLUSION_CRYSTAL -> crystalMesh
        PropKind.OASIS_SPRING -> springMesh
        PropKind.CAMPFIRE -> campfireMesh
        PropKind.TORCH -> fireAltarMesh
        PropKind.OBELISK -> obeliskMesh
        PropKind.RUINED_WALL -> ruinedWallMesh
        PropKind.WAR_TENT -> warTentMesh
        PropKind.TREASURE_CHEST -> treasureChestMesh
        PropKind.BRAZIER_STAND -> brazierStandMesh
        PropKind.STATUE_LION -> lionStatueMesh
        PropKind.DEAD_TREE -> deadTreeMesh
        PropKind.SHIELD_RACK -> shieldRackMesh
    }

    private fun meshForEnemy(e: EnemyEntity): GpuMesh = when (e.kind) {
        EnemyKind.LION -> lionMesh
        EnemyKind.DRAGON -> dragonMesh
        EnemyKind.JADU_SORCERESS -> if (e.revealed) jaduDemonMesh else jaduDisguiseMesh
        EnemyKind.OLAD_CHAMPION -> oladMesh
        EnemyKind.DEMON_MINION -> minionMesh
        EnemyKind.ARZHANG_DIV -> arzhangMesh
        EnemyKind.DIV_E_SEPID -> divSepidMesh
    }

    private fun drawRostamThirdPerson() {
        val px = sim.playerPos.x
        val py = sim.playerPos.y
        val pz = sim.playerPos.z
        val yaw = sim.playerYawDeg
        val moving = sim.moveSpeedCurrent > 0.3f && !sim.rakhsh.mounted
        val swing = if (moving) sin(sim.playerAnimTime) * 32f else 0f
        val dodgeSpin = if (sim.dodgeTimer > 0f) (1f - sim.dodgeTimer / 0.42f) * 360f else 0f

        rostamMesh?.let {
            drawPbrMesh(it, px, py, pz, yaw, 1f, 1f, 1f, hitFlash = sim.playerHitFlash, pitchDeg = dodgeSpin * 0.25f)
        }
        if (!sim.rakhsh.mounted) {
            drawLocalLimb(limbLegMesh, px, py + 0.78f, pz, yaw, -0.17f, 0f, 0f, swing)
            drawLocalLimb(limbLegMesh, px, py + 0.78f, pz, yaw, 0.17f, 0f, 0f, -swing)
        }

        val attackSwing = if (sim.attackTimer > 0f) {
            val t = 1f - (sim.attackTimer / if (sim.attackIsHeavy) 0.5f else 0.34f)
            -65f + t * 145f
        } else if (sim.isBlocking) -45f else -swing * 0.6f

        // Left arm + Separ Round Shield
        drawLocalLimb(limbArmMesh, px, py + 1.42f, pz, yaw, -0.40f, 0f, 0f, if (sim.isBlocking) -75f else swing * 0.6f)
        drawLocalLimb(shieldMesh, px, py + if (sim.isBlocking) 1.32f else 1.12f, pz, yaw + if (sim.isBlocking) 22f else -15f, -0.46f, 0f, if (sim.isBlocking) 0.35f else 0.14f, 0f)

        // Right arm + Weapon
        drawLocalLimb(limbArmMesh, px, py + 1.42f, pz, yaw, 0.40f, 0f, 0f, attackSwing)
        val weaponMesh = when (sim.equippedWeapon) {
            WeaponType.GORZ -> gorzMesh
            WeaponType.SHAMSHIR -> shamshirMesh
            WeaponType.BOW -> bowMesh
        }
        drawLocalLimb(weaponMesh, px, py + 1.15f, pz, yaw, 0.44f, 0f, 0.22f, attackSwing - 35f)
    }

    private fun drawRostamFirstPerson(camX: Float, camY: Float, camZ: Float) {
        val weaponMesh = when (sim.equippedWeapon) {
            WeaponType.GORZ -> gorzMesh
            WeaponType.SHAMSHIR -> shamshirMesh
            WeaponType.BOW -> bowMesh
        }
        val bob = if (sim.moveSpeedCurrent > 0.4f) sin(sim.playerAnimTime * 2f) * 0.03f else 0f
        val swing = if (sim.attackTimer > 0f) (1f - sim.attackTimer * 2.5f) * 70f else 0f
        val yaw = sim.cameraYawDeg
        val yawRad = yaw * Math3D.DEG_TO_RAD
        val fx = sin(yawRad); val fz = cos(yawRad)
        val rx = cos(yawRad); val rz = -sin(yawRad)

        // Left armored forearm + Separ Shield in viewmodel (raised when blocking)
        val shieldRaise = if (sim.isBlocking) 0.28f else 0f
        drawPbrMesh(
            shieldMesh,
            camX + fx * (0.48f - shieldRaise * 0.1f) - rx * (0.36f - shieldRaise * 0.22f),
            camY - 0.34f + shieldRaise + bob,
            camZ + fz * (0.48f - shieldRaise * 0.1f) - rz * (0.36f - shieldRaise * 0.22f),
            yaw + 15f, 0.65f, 0.65f, 0.65f
        )

        // Right armored forearm + active Weapon
        val armX = camX + fx * 0.44f + rx * 0.32f
        val armZ = camZ + fz * 0.44f + rz * 0.32f
        drawPbrMesh(limbArmMesh, armX, camY - 0.24f + bob, armZ, yaw, 0.72f, 0.72f, 0.72f, pitchDeg = -85f - swing)
        drawPbrMesh(weaponMesh, armX + fx * 0.12f, camY - 0.46f + bob, armZ + fz * 0.12f, yaw + 10f, 0.68f, 0.68f, 0.68f, pitchDeg = -28f - swing)
    }

    private fun drawRakhsh() {
        val rx = sim.rakhsh.pos.x
        val ry = sim.rakhsh.pos.y
        val rz = sim.rakhsh.pos.z
        val yaw = sim.rakhsh.yawDeg
        val gallop = sin(sim.rakhsh.animTime) * 34f
        val kick = sim.rakhsh.kickAnim * 68f

        drawPbrMesh(rakhshMesh, rx, ry, rz, yaw, 1f, 1f, 1f, pitchDeg = -kick * 0.2f)
        drawLocalLimb(horseLegMesh, rx, ry + 0.90f, rz, yaw, -0.24f, 0f, 0.55f, gallop)
        drawLocalLimb(horseLegMesh, rx, ry + 0.90f, rz, yaw, 0.24f, 0f, 0.55f, -gallop)
        drawLocalLimb(horseLegMesh, rx, ry + 0.90f, rz, yaw, -0.24f, 0f, -0.58f, -gallop + kick)
        drawLocalLimb(horseLegMesh, rx, ry + 0.90f, rz, yaw, 0.24f, 0f, -0.58f, gallop + kick)
    }

    private fun drawEnemy(e: EnemyEntity) {
        val em = when {
            e.state == AiState.TELEGRAPH -> 0.60f
            e.kind == EnemyKind.DIV_E_SEPID && e.phase == 3 -> 0.40f
            else -> 0f
        }
        val hoverBob = if (e.isAirborne) sin(e.animTime * 1.8f) * 0.4f else 0f
        drawPbrMesh(meshForEnemy(e), e.pos.x, e.pos.y + hoverBob, e.pos.z, e.yawDeg, 1f, 1f, 1f, hitFlash = e.hitFlash, emissive = em)

        if (e.kind == EnemyKind.LION) {
            val stride = sin(e.animTime * 1.4f) * 32f
            drawLocalLimb(horseLegMesh, e.pos.x, e.pos.y + 0.72f, e.pos.z, e.yawDeg, -0.22f, 0f, 0.45f, stride)
            drawLocalLimb(horseLegMesh, e.pos.x, e.pos.y + 0.72f, e.pos.z, e.yawDeg, 0.22f, 0f, 0.45f, -stride)
            drawLocalLimb(horseLegMesh, e.pos.x, e.pos.y + 0.72f, e.pos.z, e.yawDeg, -0.22f, 0f, -0.45f, -stride)
            drawLocalLimb(horseLegMesh, e.pos.x, e.pos.y + 0.72f, e.pos.z, e.yawDeg, 0.22f, 0f, -0.45f, stride)
        } else if (e.kind != EnemyKind.DRAGON) {
            val stride = sin(e.animTime) * 26f
            val s = e.scale
            drawLocalLimb(limbLegMesh, e.pos.x, e.pos.y + 0.85f * s, e.pos.z, e.yawDeg, -0.20f * s, 0f, 0f, stride, scale = s)
            drawLocalLimb(limbLegMesh, e.pos.x, e.pos.y + 0.85f * s, e.pos.z, e.yawDeg, 0.20f * s, 0f, 0f, -stride, scale = s)
        }
    }

    private fun drawLocalLimb(
        mesh: GpuMesh,
        rootX: Float, rootY: Float, rootZ: Float,
        yawDeg: Float, localX: Float, localY: Float, localZ: Float,
        pitchDeg: Float, scale: Float = 1f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, rootX, rootY, rootZ)
        Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        Matrix.translateM(modelMatrix, 0, localX, localY, localZ)
        Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (scale != 1f) Matrix.scaleM(modelMatrix, 0, scale, scale, scale)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(pbrProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(pbrProg, "uModel"), 1, false, modelMatrix, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uHitFlash"), 0f)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uEmissive"), 0f)
        mesh.drawPbr()
    }

    private fun drawPbrMesh(
        mesh: GpuMesh,
        x: Float, y: Float, z: Float,
        yawDeg: Float, sx: Float, sy: Float, sz: Float,
        hitFlash: Float = 0f, emissive: Float = 0f, pitchDeg: Float = 0f
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (pitchDeg != 0f) Matrix.rotateM(modelMatrix, 0, pitchDeg, 1f, 0f, 0f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)

        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(pbrProg, "uMVP"), 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(GLES30.glGetUniformLocation(pbrProg, "uModel"), 1, false, modelMatrix, 0)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uHitFlash"), hitFlash)
        GLES30.glUniform1f(GLES30.glGetUniformLocation(pbrProg, "uEmissive"), emissive)
        mesh.drawPbr()
    }

    private fun drawShadowMesh(
        mesh: GpuMesh, uLightMvp: Int,
        x: Float, y: Float, z: Float, yawDeg: Float, sx: Float, sy: Float, sz: Float
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, x, y, z)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (sx != 1f || sy != 1f || sz != 1f) Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(lightMVP, 0, lightVP, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uLightMvp, 1, false, lightMVP, 0)
        mesh.drawShadowOnly()
    }
}
