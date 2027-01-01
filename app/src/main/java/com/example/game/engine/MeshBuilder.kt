package com.example.game.engine

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Material IDs stored in vertex attribute aMatInfo.z:
 * 0 = Stone / Rock (normal-mapped)
 * 1 = Terrain Soil / Sand (normal-mapped)
 * 2 = Damascus Steel / Hammered Gold (high metallic/specular)
 * 3 = Fur / Leather / Woven Cloth
 * 4 = Persian Lapis-Gold Star Tile (user-attached texture)
 */
object MatId {
    const val STONE = 0f
    const val TERRAIN = 1f
    const val METAL = 2f
    const val CLOTH = 3f
    const val TILE = 4f
}

/**
 * Interleaved 14 floats per vertex:
 * [px, py, pz, nx, ny, nz, u, v, r, g, b, roughness, metallic, matId]
 */
class MeshData(
    val vertices: FloatArray,
    val indices: ShortArray
) {
    val indexCount: Int get() = indices.size
}

class MeshAccumulator {
    private val verts = ArrayList<Float>(2048)
    private val inds = ArrayList<Short>(2048)

    fun currentVertexCount(): Int = verts.size / 14

    fun addVertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float,
        roughness: Float = 0.65f,
        metallic: Float = 0.05f,
        matId: Float = MatId.STONE
    ) {
        verts.add(x); verts.add(y); verts.add(z)
        verts.add(nx); verts.add(ny); verts.add(nz)
        verts.add(u); verts.add(v)
        verts.add(r); verts.add(g); verts.add(b)
        verts.add(roughness); verts.add(metallic); verts.add(matId)
    }

    fun addIndex(i: Int) {
        inds.add(i.toShort())
    }

    fun addQuad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        r: Float, g: Float, b: Float,
        uScale: Float = 1f, vScale: Float = 1f,
        roughness: Float = 0.6f, metallic: Float = 0.1f, matId: Float = MatId.STONE
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len

        val base = currentVertexCount()
        addVertex(x0, y0, z0, nx, ny, nz, 0f, 0f, r, g, b, roughness, metallic, matId)
        addVertex(x1, y1, z1, nx, ny, nz, uScale, 0f, r, g, b, roughness, metallic, matId)
        addVertex(x2, y2, z2, nx, ny, nz, uScale, vScale, r, g, b, roughness, metallic, matId)
        addVertex(x3, y3, z3, nx, ny, nz, 0f, vScale, r, g, b, roughness, metallic, matId)
        addIndex(base); addIndex(base + 1); addIndex(base + 2)
        addIndex(base); addIndex(base + 2); addIndex(base + 3)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        hx: Float, hy: Float, hz: Float,
        r: Float, g: Float, b: Float,
        roughness: Float = 0.65f, metallic: Float = 0.1f, matId: Float = MatId.STONE,
        uScale: Float = 1f, vScale: Float = 1f
    ) {
        val x0 = cx - hx; val x1 = cx + hx
        val y0 = cy - hy; val y1 = cy + hy
        val z0 = cz - hz; val z1 = cz + hz
        addQuad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, r, g, b, uScale, vScale, roughness, metallic, matId)
        addQuad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, r, g, b, uScale, vScale, roughness, metallic, matId)
        addQuad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, r * 0.92f, g * 0.92f, b * 0.92f, uScale, vScale, roughness, metallic, matId)
        addQuad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, r * 0.92f, g * 0.92f, b * 0.92f, uScale, vScale, roughness, metallic, matId)
        addQuad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, r * 1.05f, g * 1.05f, b * 1.05f, uScale, vScale, roughness, metallic, matId)
        addQuad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, r * 0.7f, g * 0.7f, b * 0.7f, uScale, vScale, roughness, metallic, matId)
    }

    fun addTri(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        r: Float, g: Float, b: Float,
        roughness: Float = 0.65f, metallic: Float = 0.05f, matId: Float = MatId.CLOTH
    ) {
        val ux = x1 - x0; val uy = y1 - y0; val uz = z1 - z0
        val vx = x2 - x0; val vy = y2 - y0; val vz = z2 - z0
        var nx = uy * vz - uz * vy
        var ny = uz * vx - ux * vz
        var nz = ux * vy - uy * vx
        val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
        nx /= len; ny /= len; nz /= len

        val base = currentVertexCount()
        addVertex(x0, y0, z0, nx, ny, nz, 0f, 0f, r, g, b, roughness, metallic, matId)
        addVertex(x1, y1, z1, nx, ny, nz, 1f, 0f, r, g, b, roughness, metallic, matId)
        addVertex(x2, y2, z2, nx, ny, nz, 0.5f, 1f, r, g, b, roughness, metallic, matId)
        addIndex(base); addIndex(base + 1); addIndex(base + 2)
    }

    fun addTaperedLimb(
        cx: Float, yBottom: Float, cz: Float,
        rBottom: Float, rTop: Float, height: Float,
        segments: Int,
        r: Float, g: Float, b: Float,
        tiltZ: Float = 0f,
        fluteDepth: Float = 0f,
        roughness: Float = 0.6f,
        metallic: Float = 0.1f,
        matId: Float = MatId.CLOTH,
        uRepeat: Float = 2f,
        vRepeat: Float = 2f
    ) {
        val baseIdx = currentVertexCount()
        val yTop = yBottom + height
        for (i in 0..segments) {
            val u = i.toFloat() / segments
            val ang = u * (2f * PI.toFloat())
            val flute = if (fluteDepth > 0f) 1f - fluteDepth * (0.5f + 0.5f * cos(ang * segments * 0.5f)) else 1f
            val ca = cos(ang)
            val sa = sin(ang)
            addVertex(cx + ca * rBottom * flute, yBottom, cz + sa * rBottom * flute, ca, 0f, sa, u * uRepeat, 0f, r * 0.88f, g * 0.88f, b * 0.88f, roughness, metallic, matId)
            addVertex(cx + ca * rTop * flute, yTop, cz + sa * rTop * flute + tiltZ, ca, 0.12f, sa, u * uRepeat, vRepeat, r, g, b, roughness, metallic, matId)
        }
        for (i in 0 until segments) {
            val a = baseIdx + i * 2
            val b0 = a + 1
            val c = a + 2
            val d = a + 3
            addIndex(a); addIndex(c); addIndex(b0)
            addIndex(b0); addIndex(c); addIndex(d)
        }
        val topCenter = currentVertexCount()
        addVertex(cx, yTop, cz + tiltZ, 0f, 1f, 0f, 0.5f, 0.5f, r, g, b, roughness, metallic, matId)
        for (i in 0 until segments) {
            val b0 = baseIdx + i * 2 + 1
            val d = baseIdx + (i + 1) * 2 + 1
            addIndex(topCenter); addIndex(b0); addIndex(d)
        }
    }

    fun addEllipsoid(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        stacks: Int, slices: Int,
        r: Float, g: Float, b: Float,
        stripeFreq: Float = 0f,
        roughness: Float = 0.55f,
        metallic: Float = 0.1f,
        matId: Float = MatId.CLOTH
    ) {
        val base = currentVertexCount()
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = v * PI.toFloat() - (PI.toFloat() * 0.5f)
            val cp = cos(phi)
            val sp = sin(phi)
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * (2f * PI.toFloat())
                val ct = cos(theta)
                val st = sin(theta)
                val nx = cp * ct
                val ny = sp
                val nz = cp * st
                val stripe = if (stripeFreq > 0f && sin((ny * stripeFreq + nx * 2.2f) * 3.14f) > 0.35f) 0.30f else 1.0f
                val ao = 0.82f + 0.18f * (ny * 0.5f + 0.5f)
                addVertex(
                    cx + nx * rx, cy + ny * ry, cz + nz * rz,
                    nx, ny, nz,
                    u * 2f, v * 2f,
                    r * stripe * ao, g * stripe * ao, b * stripe * ao,
                    roughness, metallic, matId
                )
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = base + i * stride + j
                val b0 = a + stride
                val c = a + 1
                val d = b0 + 1
                addIndex(a); addIndex(b0); addIndex(c)
                addIndex(c); addIndex(b0); addIndex(d)
            }
        }
    }

    fun addHorn(
        x: Float, y: Float, z: Float,
        dirX: Float, dirY: Float, dirZ: Float,
        baseRadius: Float, length: Float,
        r: Float, g: Float, b: Float,
        roughness: Float = 0.42f, metallic: Float = 0.15f
    ) {
        val segs = 8
        val steps = 5
        val base = currentVertexCount()
        for (s in 0..steps) {
            val t = s.toFloat() / steps
            val rad = baseRadius * (1f - t * 0.90f)
            val px = x + dirX * length * t
            val py = y + dirY * length * t + t * t * length * 0.35f
            val pz = z + dirZ * length * t
            for (i in 0..segs) {
                val a = (i.toFloat() / segs) * (2f * PI.toFloat())
                val ox = cos(a) * rad
                val oz = sin(a) * rad
                addVertex(px + ox, py, pz + oz, cos(a), 0.3f, sin(a), i / segs.toFloat(), t, r, g, b, roughness, metallic, MatId.STONE)
            }
        }
        val stride = segs + 1
        for (s in 0 until steps) {
            for (i in 0 until segs) {
                val a = base + s * stride + i
                val b0 = a + stride
                addIndex(a); addIndex(b0); addIndex(a + 1)
                addIndex(a + 1); addIndex(b0); addIndex(b0 + 1)
            }
        }
    }

    fun build(): MeshData = MeshData(verts.toFloatArray(), inds.toShortArray())
}

object MeshBuilder {

    fun buildSkyDome(): MeshData {
        val acc = MeshAccumulator()
        val stacks = 12
        val slices = 24
        val rad = 165f
        val base = acc.currentVertexCount()
        for (i in 0..stacks) {
            val v = i.toFloat() / stacks
            val phi = (v - 0.15f) * (PI.toFloat() * 0.65f)
            val cp = cos(phi)
            val sp = sin(phi)
            for (j in 0..slices) {
                val u = j.toFloat() / slices
                val theta = u * 2f * PI.toFloat()
                val x = cp * cos(theta) * rad
                val y = sp * rad
                val z = cp * sin(theta) * rad
                val h = (v).coerceIn(0f, 1f)
                acc.addVertex(x, y, z, 0f, 1f, 0f, u, h, 1f, 1f, 1f, 1f, 0f, MatId.CLOTH)
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = base + i * stride + j
                val b = a + stride
                // Inward winding
                acc.addIndex(a); acc.addIndex(a + 1); acc.addIndex(b)
                acc.addIndex(a + 1); acc.addIndex(b + 1); acc.addIndex(b)
            }
        }
        return acc.build()
    }

    fun buildTerrain(
        radius: Float,
        grid: Int,
        heightFn: (Float, Float) -> Float,
        colorFn: (Float, Float, Float) -> Triple<Float, Float, Float>
    ): MeshData {
        val acc = MeshAccumulator()
        val step = (radius * 2f) / grid
        val heights = Array(grid + 1) { gz ->
            FloatArray(grid + 1) { gx ->
                val wx = -radius + gx * step
                val wz = -radius + gz * step
                heightFn(wx, wz)
            }
        }
        for (gz in 0..grid) {
            for (gx in 0..grid) {
                val wx = -radius + gx * step
                val wz = -radius + gz * step
                val h = heights[gz][gx]
                val hL = heights[gz][(gx - 1).coerceAtLeast(0)]
                val hR = heights[gz][(gx + 1).coerceAtMost(grid)]
                val hD = heights[(gz - 1).coerceAtLeast(0)][gx]
                val hU = heights[(gz + 1).coerceAtMost(grid)][gx]
                var nx = hL - hR
                var ny = 2f * step
                var nz = hD - hU
                val len = sqrt(nx * nx + ny * ny + nz * nz).coerceAtLeast(1e-5f)
                nx /= len; ny /= len; nz /= len
                val (r, g, b) = colorFn(wx, wz, h)
                acc.addVertex(wx, h, wz, nx, ny, nz, wx * 0.22f, wz * 0.22f, r, g, b, 0.88f, 0.02f, MatId.TERRAIN)
            }
        }
        val stride = grid + 1
        for (gz in 0 until grid) {
            for (gx in 0 until grid) {
                val a = gz * stride + gx
                val b = a + stride
                acc.addIndex(a); acc.addIndex(b); acc.addIndex(a + 1)
                acc.addIndex(a + 1); acc.addIndex(b); acc.addIndex(b + 1)
            }
        }
        return acc.build()
    }

    fun buildSculptedRock(seed: Int): MeshData {
        val acc = MeshAccumulator()
        val stacks = 9
        val slices = 14
        val posGrid = Array(stacks + 1) { Array(slices + 1) { FloatArray(3) } }
        for (i in 0..stacks) {
            val phi = (i.toFloat() / stacks) * PI.toFloat() - PI.toFloat() * 0.5f
            val cp = cos(phi)
            val sp = sin(phi)
            for (j in 0..slices) {
                val theta = (j.toFloat() / slices) * 2f * PI.toFloat()
                val nx = cp * cos(theta)
                val ny = sp
                val nz = cp * sin(theta)
                val disp = 0.78f +
                    0.22f * sin(nx * 3.7f + seed * 1.3f) * cos(nz * 4.1f - seed * 0.7f) +
                    0.12f * cos(ny * 5.2f + nx * 2.5f + seed)
                val squashY = if (ny < 0f) 0.55f else 0.92f
                posGrid[i][j][0] = nx * disp * 1.2f
                posGrid[i][j][1] = ny * disp * squashY + 0.35f
                posGrid[i][j][2] = nz * disp
            }
        }
        val base = acc.currentVertexCount()
        for (i in 0..stacks) {
            for (j in 0..slices) {
                val p = posGrid[i][j]
                val len = sqrt(p[0] * p[0] + p[1] * p[1] + p[2] * p[2]).coerceAtLeast(0.01f)
                val ao = 0.65f + 0.35f * (p[1] / 1.4f).coerceIn(0f, 1f)
                acc.addVertex(
                    p[0], p[1], p[2],
                    p[0] / len, p[1] / len, p[2] / len,
                    (j / slices.toFloat()) * 2f, (i / stacks.toFloat()) * 2f,
                    0.34f * ao, 0.32f * ao, 0.30f * ao,
                    0.90f, 0.03f, MatId.STONE
                )
            }
        }
        val stride = slices + 1
        for (i in 0 until stacks) {
            for (j in 0 until slices) {
                val a = base + i * stride + j
                val b = a + stride
                acc.addIndex(a); acc.addIndex(b); acc.addIndex(a + 1)
                acc.addIndex(a + 1); acc.addIndex(b); acc.addIndex(b + 1)
            }
        }
        return acc.build()
    }

    fun buildStalagmite(): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.72f, 0.04f, 4.4f, 10, 0.22f, 0.23f, 0.27f, fluteDepth = 0.14f, roughness = 0.85f, metallic = 0.05f, matId = MatId.STONE)
        acc.addTaperedLimb(0.45f, 0f, 0.28f, 0.38f, 0.03f, 2.4f, 8, 0.20f, 0.21f, 0.25f, fluteDepth = 0.12f, roughness = 0.85f, metallic = 0.05f, matId = MatId.STONE)
        return acc.build()
    }

    fun buildPersepolisColumn(height: Float, radius: Float): MeshData {
        val acc = MeshAccumulator()
        // Stepped plinth + torus base
        acc.addBox(0f, 0.18f, 0f, radius * 1.65f, 0.18f, radius * 1.65f, 0.64f, 0.58f, 0.48f, 0.82f, 0.04f, MatId.STONE)
        acc.addTaperedLimb(0f, 0.36f, 0f, radius * 1.45f, radius * 1.25f, 0.34f, 16, 0.70f, 0.64f, 0.52f, roughness = 0.75f, matId = MatId.STONE)
        // Fluted sandstone shaft
        acc.addTaperedLimb(0f, 0.70f, 0f, radius, radius * 0.86f, height - 1.75f, 24, 0.78f, 0.71f, 0.58f, fluteDepth = 0.07f, roughness = 0.76f, matId = MatId.STONE, uRepeat = 3f, vRepeat = 4f)
        // Persian Lapis-Gold Tile collar frieze
        acc.addTaperedLimb(0f, height - 1.15f, 0f, radius * 1.05f, radius * 1.12f, 0.42f, 16, 1f, 1f, 1f, roughness = 0.28f, metallic = 0.35f, matId = MatId.TILE, uRepeat = 3f, vRepeat = 1f)
        // Double-bull protome capital
        acc.addBox(0f, height - 0.52f, 0f, radius * 1.75f, 0.22f, radius * 0.92f, 0.84f, 0.72f, 0.42f, 0.45f, 0.35f, MatId.STONE)
        acc.addEllipsoid(-radius * 1.45f, height - 0.42f, 0f, radius * 0.52f, 0.26f, radius * 0.48f, 6, 8, 0.86f, 0.74f, 0.45f, roughness = 0.4f, metallic = 0.35f, matId = MatId.METAL)
        acc.addEllipsoid(radius * 1.45f, height - 0.42f, 0f, radius * 0.52f, 0.26f, radius * 0.48f, 6, 8, 0.86f, 0.74f, 0.45f, roughness = 0.4f, metallic = 0.35f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildPersianGate(): MeshData {
        val acc = MeshAccumulator()
        // Left & right carved stone piers
        acc.addBox(-2.25f, 2.2f, 0f, 0.58f, 2.2f, 0.65f, 0.74f, 0.66f, 0.52f, 0.78f, 0.04f, MatId.STONE, 1f, 3f)
        acc.addBox(2.25f, 2.2f, 0f, 0.58f, 2.2f, 0.65f, 0.74f, 0.66f, 0.52f, 0.78f, 0.04f, MatId.STONE, 1f, 3f)
        // Pointed arch voussoirs
        val steps = 12
        for (i in 0 until steps) {
            val t0 = (i / steps.toFloat()) * PI.toFloat()
            val t1 = ((i + 1) / steps.toFloat()) * PI.toFloat()
            val rIn = 1.72f
            val rOut = 2.65f
            val yBase = 3.85f
            val x0 = -cos(t0) * rIn; val y0 = yBase + sin(t0) * rIn * 1.15f
            val x1 = -cos(t1) * rIn; val y1 = yBase + sin(t1) * rIn * 1.15f
            val x2 = -cos(t1) * rOut; val y2 = yBase + sin(t1) * rOut * 1.12f
            val x3 = -cos(t0) * rOut; val y3 = yBase + sin(t0) * rOut * 1.12f
            acc.addQuad(x0, y0, 0.55f, x1, y1, 0.55f, x2, y2, 0.55f, x3, y3, 0.55f, 1f, 1f, 1f, 1f, 1f, 0.32f, 0.28f, MatId.TILE)
            acc.addQuad(x1, y1, -0.55f, x0, y0, -0.55f, x3, y3, -0.55f, x2, y2, -0.55f, 1f, 1f, 1f, 1f, 1f, 0.32f, 0.28f, MatId.TILE)
        }
        // Crown lintel frieze
        acc.addBox(0f, 6.75f, 0f, 3.05f, 0.32f, 0.72f, 0.82f, 0.70f, 0.44f, 0.48f, 0.25f, MatId.STONE, 4f, 1f)
        return acc.build()
    }

    fun buildFireAltar(): MeshData {
        val acc = MeshAccumulator()
        acc.addBox(0f, 0.20f, 0f, 0.82f, 0.20f, 0.82f, 0.64f, 0.58f, 0.48f, 0.82f, 0.05f, MatId.STONE)
        acc.addTaperedLimb(0f, 0.40f, 0f, 0.54f, 0.42f, 0.95f, 12, 0.70f, 0.63f, 0.52f, fluteDepth = 0.05f, roughness = 0.78f, matId = MatId.STONE)
        acc.addTaperedLimb(0f, 1.35f, 0f, 0.45f, 0.76f, 0.32f, 14, 0.78f, 0.64f, 0.30f, roughness = 0.35f, metallic = 0.65f, matId = MatId.METAL)
        acc.addEllipsoid(0f, 1.66f, 0f, 0.50f, 0.14f, 0.50f, 5, 10, 1.0f, 0.42f, 0.08f, roughness = 0.2f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildBanner(): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.045f, 0.035f, 3.8f, 8, 0.42f, 0.28f, 0.16f, roughness = 0.7f, matId = MatId.CLOTH)
        acc.addTaperedLimb(0f, 3.8f, 0f, 0.07f, 0.01f, 0.28f, 6, 0.92f, 0.76f, 0.22f, roughness = 0.25f, metallic = 0.88f, matId = MatId.METAL)
        acc.addQuad(0.05f, 2.2f, 0f, 1.45f, 2.35f, 0.08f, 1.45f, 3.62f, 0.05f, 0.05f, 3.65f, 0f, 1f, 1f, 1f, 2f, 1f, 0.45f, 0.15f, MatId.TILE)
        acc.addQuad(1.45f, 2.35f, 0.08f, 0.05f, 2.2f, 0f, 0.05f, 3.65f, 0f, 1.45f, 3.62f, 0.05f, 1f, 1f, 1f, 2f, 1f, 0.45f, 0.15f, MatId.TILE)
        return acc.build()
    }

    fun buildAmphora(): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.16f, 0.34f, 0.55f, 14, 0.68f, 0.34f, 0.18f, roughness = 0.72f, matId = MatId.STONE)
        acc.addTaperedLimb(0f, 0.55f, 0f, 0.34f, 0.13f, 0.38f, 14, 0.72f, 0.38f, 0.20f, roughness = 0.70f, matId = MatId.STONE)
        acc.addTaperedLimb(0f, 0.93f, 0f, 0.13f, 0.18f, 0.18f, 12, 0.74f, 0.42f, 0.22f, roughness = 0.65f, matId = MatId.STONE)
        return acc.build()
    }

    fun buildSeparShield(): MeshData {
        val acc = MeshAccumulator()
        // Convex bronze-rimmed Persian round shield (Separ)
        acc.addEllipsoid(0f, 0f, 0f, 0.44f, 0.44f, 0.08f, 8, 16, 0.54f, 0.32f, 0.14f, roughness = 0.55f, metallic = 0.2f, matId = MatId.CLOTH)
        acc.addTaperedLimb(0f, -0.02f, 0f, 0.46f, 0.46f, 0.04f, 18, 0.90f, 0.72f, 0.24f, roughness = 0.28f, metallic = 0.85f, matId = MatId.METAL)
        acc.addEllipsoid(0f, 0f, 0.08f, 0.12f, 0.12f, 0.07f, 6, 10, 0.94f, 0.78f, 0.28f, roughness = 0.22f, metallic = 0.92f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildRostamTorso(babrBayan: Boolean, whiteDivHelm: Boolean): MeshData {
        val acc = MeshAccumulator()
        val armorR = if (babrBayan) 0.86f else 0.62f
        val armorG = if (babrBayan) 0.58f else 0.66f
        val armorB = if (babrBayan) 0.24f else 0.72f
        val mat = if (babrBayan) MatId.CLOTH else MatId.METAL
        val metalness = if (babrBayan) 0.12f else 0.78f

        // Sculpted cuirass / Babr-e Bayan tiger-hide chest
        acc.addEllipsoid(0f, 1.18f, 0f, 0.35f, 0.42f, 0.24f, 12, 16, armorR, armorG, armorB, if (babrBayan) 5.0f else 0f, 0.48f, metalness, mat)
        // Lapis & Gold Persian belt sash
        acc.addTaperedLimb(0f, 0.78f, 0f, 0.27f, 0.31f, 0.20f, 14, 1f, 1f, 1f, roughness = 0.35f, metallic = 0.35f, matId = MatId.TILE, uRepeat = 3f, vRepeat = 1f)
        // Layered bronze shoulder pauldrons
        acc.addEllipsoid(-0.37f, 1.44f, 0f, 0.17f, 0.14f, 0.18f, 8, 12, 0.88f, 0.72f, 0.24f, roughness = 0.30f, metallic = 0.85f, matId = MatId.METAL)
        acc.addEllipsoid(0.37f, 1.44f, 0f, 0.17f, 0.14f, 0.18f, 8, 12, 0.88f, 0.72f, 0.24f, roughness = 0.30f, metallic = 0.85f, matId = MatId.METAL)
        // Quiver with arrows on back
        acc.addTaperedLimb(-0.16f, 1.05f, -0.24f, 0.06f, 0.08f, 0.48f, 8, 0.26f, 0.16f, 0.10f, tiltZ = -0.10f, roughness = 0.7f, matId = MatId.CLOTH)
        // Flowing crimson cape
        acc.addQuad(-0.28f, 1.48f, -0.18f, 0.28f, 1.48f, -0.18f, 0.42f, 0.45f, -0.46f, -0.42f, 0.45f, -0.46f, 0.68f, 0.12f, 0.18f, roughness = 0.75f, matId = MatId.CLOTH)
        // Head & heroic beard
        acc.addEllipsoid(0f, 1.72f, 0.02f, 0.15f, 0.17f, 0.16f, 10, 12, 0.78f, 0.60f, 0.46f, roughness = 0.6f, matId = MatId.CLOTH)
        acc.addEllipsoid(0f, 1.62f, 0.11f, 0.11f, 0.11f, 0.10f, 6, 8, 0.15f, 0.11f, 0.09f, roughness = 0.8f, matId = MatId.CLOTH)
        if (whiteDivHelm) {
            acc.addEllipsoid(0f, 1.84f, 0f, 0.21f, 0.17f, 0.22f, 10, 14, 0.90f, 0.90f, 0.94f, roughness = 0.35f, metallic = 0.4f, matId = MatId.STONE)
            acc.addHorn(-0.15f, 1.88f, 0.02f, -0.7f, 0.9f, 0.1f, 0.06f, 0.36f, 0.88f, 0.84f, 0.76f)
            acc.addHorn(0.15f, 1.88f, 0.02f, 0.7f, 0.9f, 0.1f, 0.06f, 0.36f, 0.88f, 0.84f, 0.76f)
        } else {
            // Riveted Persian Khod Helmet with gold brow rim & spire
            acc.addTaperedLimb(0f, 1.75f, 0f, 0.185f, 0.14f, 0.14f, 16, 0.72f, 0.76f, 0.82f, roughness = 0.26f, metallic = 0.88f, matId = MatId.METAL)
            acc.addTaperedLimb(0f, 1.88f, 0f, 0.14f, 0.015f, 0.20f, 14, 0.88f, 0.74f, 0.28f, roughness = 0.22f, metallic = 0.92f, matId = MatId.METAL)
            acc.addEllipsoid(0f, 2.04f, -0.06f, 0.045f, 0.14f, 0.15f, 6, 8, 0.84f, 0.16f, 0.22f, roughness = 0.75f, matId = MatId.CLOTH)
        }
        return acc.build()
    }

    fun buildLimb(radius: Float, length: Float, r: Float, g: Float, b: Float, metallic: Float = 0.1f, matId: Float = MatId.CLOTH): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, -length, 0f, radius * 0.80f, radius, length, 12, r, g, b, roughness = if (metallic > 0.5f) 0.28f else 0.65f, metallic = metallic, matId = matId)
        return acc.build()
    }

    fun buildWeaponGorz(): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.032f, 0.038f, 0.95f, 10, 0.58f, 0.42f, 0.22f, roughness = 0.45f, metallic = 0.55f, matId = MatId.METAL)
        acc.addEllipsoid(0f, 1.02f, 0.04f, 0.13f, 0.16f, 0.15f, 10, 12, 0.92f, 0.76f, 0.24f, roughness = 0.24f, metallic = 0.92f, matId = MatId.METAL)
        acc.addHorn(-0.08f, 1.08f, 0.06f, -0.8f, 0.6f, 0.3f, 0.04f, 0.24f, 0.96f, 0.86f, 0.42f, roughness = 0.22f, metallic = 0.85f)
        acc.addHorn(0.08f, 1.08f, 0.06f, 0.8f, 0.6f, 0.3f, 0.04f, 0.24f, 0.96f, 0.86f, 0.42f, roughness = 0.22f, metallic = 0.85f)
        return acc.build()
    }

    fun buildWeaponShamshir(): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.026f, 0.026f, 0.20f, 8, 0.84f, 0.66f, 0.20f, roughness = 0.3f, metallic = 0.85f, matId = MatId.METAL)
        acc.addBox(0f, 0.20f, 0f, 0.02f, 0.015f, 0.09f, 0.92f, 0.76f, 0.24f, 0.25f, 0.9f, MatId.METAL)
        for (i in 0..7) {
            val y0 = 0.21f + i * 0.115f
            val y1 = y0 + 0.115f
            val z0 = (i * i) * 0.0055f
            val z1 = ((i + 1) * (i + 1)) * 0.0055f
            val w = 0.044f * (1f - i * 0.09f)
            acc.addQuad(-0.015f, y0, z0, 0.015f, y0, z0, 0.015f, y1, z1 + w, -0.015f, y1, z1 + w, 0.86f, 0.90f, 0.96f, 1f, 1f, 0.18f, 0.95f, MatId.METAL)
            acc.addQuad(0.015f, y0, z0 - w, -0.015f, y0, z0 - w, -0.015f, y1, z1, 0.015f, y1, z1, 0.76f, 0.80f, 0.88f, 1f, 1f, 0.18f, 0.95f, MatId.METAL)
        }
        return acc.build()
    }

    fun buildWeaponBow(): MeshData {
        val acc = MeshAccumulator()
        for (i in -5..4) {
            val t0 = i / 5f
            val t1 = (i + 1) / 5f
            val y0 = t0 * 0.56f + 0.32f
            val y1 = t1 * 0.56f + 0.32f
            val z0 = 0.18f - t0 * t0 * 0.24f
            val z1 = 0.18f - t1 * t1 * 0.24f
            acc.addQuad(-0.022f, y0, z0, 0.022f, y0, z0, 0.022f, y1, z1, -0.022f, y1, z1, 0.80f, 0.58f, 0.22f, 1f, 1f, 0.45f, 0.25f, MatId.CLOTH)
        }
        // Bowstring
        acc.addQuad(-0.004f, -0.24f, -0.06f, 0.004f, -0.24f, -0.06f, 0.004f, 0.88f, -0.06f, -0.004f, 0.88f, -0.06f, 0.92f, 0.88f, 0.80f, 1f, 1f, 0.7f, 0f, MatId.CLOTH)
        return acc.build()
    }

    fun buildRakhshBody(): MeshData {
        val acc = MeshAccumulator()
        acc.addEllipsoid(0f, 1.15f, 0f, 0.40f, 0.44f, 0.92f, 12, 16, 0.60f, 0.30f, 0.14f, 2.2f, 0.55f, 0.04f, MatId.CLOTH)
        acc.addTaperedLimb(0f, 1.32f, 0.62f, 0.24f, 0.16f, 0.62f, 12, 0.56f, 0.26f, 0.12f, 0.34f, roughness = 0.55f, matId = MatId.CLOTH)
        acc.addEllipsoid(0f, 1.88f, 1.05f, 0.16f, 0.18f, 0.34f, 8, 12, 0.54f, 0.25f, 0.12f, roughness = 0.55f, matId = MatId.CLOTH)
        // Persian Lapis-Gold Saddlecloth
        acc.addEllipsoid(0f, 1.44f, -0.04f, 0.42f, 0.16f, 0.38f, 8, 12, 1f, 1f, 1f, roughness = 0.38f, metallic = 0.22f, matId = MatId.TILE)
        acc.addEllipsoid(0f, 1.65f, 0.68f, 0.07f, 0.32f, 0.18f, 6, 8, 0.16f, 0.10f, 0.08f, roughness = 0.8f, matId = MatId.CLOTH)
        acc.addTaperedLimb(0f, 0.55f, -0.92f, 0.11f, 0.05f, 0.68f, 8, 0.18f, 0.10f, 0.08f, 0.18f, roughness = 0.8f, matId = MatId.CLOTH)
        return acc.build()
    }

    fun buildLionMesh(): MeshData {
        val acc = MeshAccumulator()
        acc.addEllipsoid(0f, 0.78f, 0f, 0.34f, 0.35f, 0.72f, 10, 14, 0.82f, 0.60f, 0.24f, roughness = 0.7f, matId = MatId.CLOTH)
        acc.addEllipsoid(0f, 0.95f, 0.55f, 0.40f, 0.42f, 0.35f, 10, 14, 0.46f, 0.25f, 0.09f, roughness = 0.85f, matId = MatId.CLOTH)
        acc.addEllipsoid(0f, 0.92f, 0.82f, 0.20f, 0.19f, 0.24f, 8, 10, 0.84f, 0.62f, 0.26f, roughness = 0.7f, matId = MatId.CLOTH)
        acc.addEllipsoid(-0.08f, 1.02f, 0.94f, 0.03f, 0.03f, 0.03f, 4, 5, 1.0f, 0.65f, 0.10f, roughness = 0.2f, matId = MatId.METAL)
        acc.addEllipsoid(0.08f, 1.02f, 0.94f, 0.03f, 0.03f, 0.03f, 4, 5, 1.0f, 0.65f, 0.10f, roughness = 0.2f, matId = MatId.METAL)
        acc.addTaperedLimb(0f, 0.35f, -0.72f, 0.06f, 0.03f, 0.52f, 6, 0.72f, 0.50f, 0.18f, 0.12f, roughness = 0.75f, matId = MatId.CLOTH)
        return acc.build()
    }

    fun buildRamMesh(): MeshData {
        val acc = MeshAccumulator()
        acc.addEllipsoid(0f, 0.62f, 0f, 0.24f, 0.26f, 0.46f, 10, 12, 0.88f, 0.84f, 0.76f, roughness = 0.85f, matId = MatId.CLOTH)
        acc.addEllipsoid(0f, 0.82f, 0.42f, 0.14f, 0.15f, 0.20f, 8, 10, 0.64f, 0.54f, 0.44f, roughness = 0.75f, matId = MatId.CLOTH)
        acc.addHorn(-0.10f, 0.90f, 0.44f, -0.7f, 0.5f, -0.3f, 0.05f, 0.32f, 0.46f, 0.36f, 0.24f)
        acc.addHorn(0.10f, 0.90f, 0.44f, 0.7f, 0.5f, -0.3f, 0.05f, 0.32f, 0.46f, 0.36f, 0.24f)
        return acc.build()
    }

    fun buildDragonMesh(): MeshData {
        val acc = MeshAccumulator()
        acc.addEllipsoid(0f, 1.35f, 0f, 0.75f, 0.68f, 1.65f, 12, 16, 0.22f, 0.40f, 0.24f, 3.0f, 0.42f, 0.25f, MatId.STONE)
        acc.addTaperedLimb(0f, 1.55f, 1.25f, 0.42f, 0.26f, 1.45f, 12, 0.26f, 0.46f, 0.26f, 0.75f, roughness = 0.42f, matId = MatId.STONE)
        acc.addEllipsoid(0f, 2.95f, 2.05f, 0.36f, 0.30f, 0.58f, 10, 12, 0.34f, 0.52f, 0.26f, roughness = 0.40f, matId = MatId.STONE)
        acc.addHorn(-0.22f, 3.12f, 1.92f, -0.5f, 0.8f, -0.5f, 0.08f, 0.58f, 0.86f, 0.26f, 0.14f)
        acc.addHorn(0.22f, 3.12f, 1.92f, 0.5f, 0.8f, -0.5f, 0.08f, 0.58f, 0.86f, 0.26f, 0.14f)
        acc.addTaperedLimb(0f, 0.85f, -1.5f, 0.36f, 0.06f, 1.8f, 10, 0.20f, 0.36f, 0.20f, -1.2f, roughness = 0.45f, matId = MatId.STONE)
        acc.addQuad(-0.6f, 1.85f, 0.3f, -3.1f, 3.15f, -0.4f, -2.6f, 1.95f, -1.2f, -0.5f, 1.55f, -0.6f, 0.54f, 0.18f, 0.16f, roughness = 0.65f, matId = MatId.CLOTH)
        acc.addQuad(0.6f, 1.85f, 0.3f, 0.5f, 1.55f, -0.6f, 2.6f, 1.95f, -1.2f, 3.1f, 3.15f, -0.4f, 0.54f, 0.18f, 0.16f, roughness = 0.65f, matId = MatId.CLOTH)
        return acc.build()
    }

    fun buildBossHumanoid(
        scale: Float,
        bodyR: Float, bodyG: Float, bodyB: Float,
        accentR: Float, accentG: Float, accentB: Float,
        horned: Boolean
    ): MeshData {
        val acc = MeshAccumulator()
        acc.addEllipsoid(0f, 1.35f * scale, 0f, 0.48f * scale, 0.54f * scale, 0.34f * scale, 12, 16, bodyR, bodyG, bodyB, roughness = 0.52f, metallic = 0.18f, matId = MatId.CLOTH)
        acc.addEllipsoid(-0.48f * scale, 1.68f * scale, 0f, 0.22f * scale, 0.18f * scale, 0.22f * scale, 8, 10, accentR, accentG, accentB, roughness = 0.30f, metallic = 0.78f, matId = MatId.METAL)
        acc.addEllipsoid(0.48f * scale, 1.68f * scale, 0f, 0.22f * scale, 0.18f * scale, 0.22f * scale, 8, 10, accentR, accentG, accentB, roughness = 0.30f, metallic = 0.78f, matId = MatId.METAL)
        acc.addEllipsoid(0f, 2.02f * scale, 0.04f, 0.22f * scale, 0.24f * scale, 0.22f * scale, 10, 14, bodyR * 1.1f, bodyG * 1.1f, bodyB * 1.1f, roughness = 0.5f, matId = MatId.CLOTH)
        if (horned) {
            acc.addHorn(-0.16f * scale, 2.15f * scale, 0.04f, -0.7f, 0.95f, 0.1f, 0.08f * scale, 0.54f * scale, accentR, accentG, accentB)
            acc.addHorn(0.16f * scale, 2.15f * scale, 0.04f, 0.7f, 0.95f, 0.1f, 0.08f * scale, 0.54f * scale, accentR, accentG, accentB)
        }
        acc.addEllipsoid(-0.07f * scale, 2.06f * scale, 0.22f * scale, 0.035f * scale, 0.03f * scale, 0.03f * scale, 5, 6, 0.98f, 0.32f, 0.20f, roughness = 0.2f, matId = MatId.METAL)
        acc.addEllipsoid(0.07f * scale, 2.06f * scale, 0.22f * scale, 0.035f * scale, 0.03f * scale, 0.03f * scale, 5, 6, 0.98f, 0.32f, 0.20f, roughness = 0.2f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildCrystal(): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, 0f, 0.38f, 0.02f, 1.95f, 6, 0.18f, 0.90f, 0.85f, roughness = 0.12f, metallic = 0.2f, matId = MatId.METAL)
        acc.addTaperedLimb(0.25f, 0f, 0.15f, 0.22f, 0.02f, 1.25f, 5, 0.65f, 0.24f, 0.92f, roughness = 0.12f, metallic = 0.2f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildPalmOrReed(isReed: Boolean): MeshData {
        val acc = MeshAccumulator()
        if (isReed) {
            for (s in -1..1) {
                acc.addTaperedLimb(s * 0.12f, 0f, abs(s) * 0.1f, 0.045f, 0.012f, 2.4f - abs(s) * 0.3f, 6, 0.22f, 0.48f, 0.20f, tiltZ = s * 0.18f, roughness = 0.78f, matId = MatId.CLOTH)
            }
            acc.addEllipsoid(0f, 2.35f, 0f, 0.07f, 0.26f, 0.07f, 5, 6, 0.55f, 0.42f, 0.24f, roughness = 0.9f, matId = MatId.CLOTH)
        } else {
            acc.addTaperedLimb(0f, 0f, 0f, 0.26f, 0.16f, 4.6f, 10, 0.46f, 0.32f, 0.18f, 0.22f, roughness = 0.85f, matId = MatId.STONE)
            for (i in 0..7) {
                val a = (i / 8f) * 2f * PI.toFloat()
                val dx = cos(a) * 1.55f
                val dz = sin(a) * 1.55f
                acc.addTri(0f, 4.6f, 0.22f, dx * 0.55f, 4.95f, 0.22f + dz * 0.55f, dx, 4.05f, 0.22f + dz, 0.18f, 0.56f, 0.24f, roughness = 0.72f, matId = MatId.CLOTH)
            }
        }
        return acc.build()
    }

    fun buildArrowProjectile(r: Float, g: Float, b: Float): MeshData {
        val acc = MeshAccumulator()
        acc.addTaperedLimb(0f, 0f, -0.35f, 0.028f, 0.008f, 0.75f, 6, r, g, b, 0.75f, roughness = 0.3f, metallic = 0.85f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildUnitSphere(r: Float, g: Float, b: Float): MeshData {
        val acc = MeshAccumulator()
        acc.addEllipsoid(0f, 0f, 0f, 0.5f, 0.5f, 0.5f, 8, 12, r, g, b, roughness = 0.35f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildObelisk(): MeshData {
        val acc = MeshAccumulator()
        // Stepped sandstone base
        acc.addBox(0f, 0.32f, 0f, 1.15f, 0.32f, 1.15f, 0.62f, 0.55f, 0.45f, 0.84f, 0.05f, MatId.STONE)
        acc.addBox(0f, 0.78f, 0f, 0.88f, 0.20f, 0.88f, 0.72f, 0.65f, 0.52f, 0.78f, 0.05f, MatId.STONE)
        // Lapis-gold tile band
        acc.addBox(0f, 1.25f, 0f, 0.76f, 0.28f, 0.76f, 1f, 1f, 1f, 0.32f, 0.28f, MatId.TILE, 2f, 1f)
        // Tall tapering shaft (4-sided)
        acc.addTaperedLimb(0f, 1.52f, 0f, 0.68f, 0.38f, 5.8f, 4, 0.78f, 0.71f, 0.56f, roughness = 0.74f, matId = MatId.STONE, uRepeat = 1f, vRepeat = 4f)
        // Golden pyramidion cap
        acc.addTaperedLimb(0f, 7.32f, 0f, 0.40f, 0.02f, 1.15f, 4, 0.94f, 0.78f, 0.26f, roughness = 0.22f, metallic = 0.92f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildRuinedWall(): MeshData {
        val acc = MeshAccumulator()
        // Main weathered sandstone wall
        acc.addBox(0f, 1.15f, 0f, 2.85f, 1.15f, 0.48f, 0.70f, 0.62f, 0.49f, 0.84f, 0.04f, MatId.STONE, 3f, 2f)
        // Persian star-tile inlay stripe
        acc.addBox(0f, 1.68f, 0f, 2.87f, 0.24f, 0.51f, 1f, 1f, 1f, 0.34f, 0.24f, MatId.TILE, 4f, 1f)
        // Stepped crenellations (broken battlements)
        acc.addBox(-2.15f, 2.68f, 0f, 0.52f, 0.42f, 0.52f, 0.76f, 0.68f, 0.54f, 0.80f, 0.04f, MatId.STONE)
        acc.addBox(-0.65f, 2.55f, 0f, 0.56f, 0.28f, 0.52f, 0.74f, 0.66f, 0.52f, 0.82f, 0.04f, MatId.STONE)
        acc.addBox(0.95f, 2.74f, 0f, 0.58f, 0.48f, 0.52f, 0.76f, 0.68f, 0.54f, 0.80f, 0.04f, MatId.STONE)
        acc.addBox(2.35f, 2.45f, 0f, 0.42f, 0.20f, 0.50f, 0.68f, 0.60f, 0.48f, 0.85f, 0.04f, MatId.STONE)
        // Base plinth
        acc.addBox(0f, 0.20f, 0f, 3.05f, 0.20f, 0.64f, 0.58f, 0.52f, 0.42f, 0.86f, 0.04f, MatId.STONE)
        return acc.build()
    }

    fun buildWarTent(): MeshData {
        val acc = MeshAccumulator()
        // Corner wooden poles
        val poles = arrayOf(-2.0f to -1.7f, 2.0f to -1.7f, -2.0f to 1.7f, 2.0f to 1.7f)
        for ((px, pz) in poles) {
            acc.addTaperedLimb(px, 0f, pz, 0.08f, 0.06f, 2.65f, 8, 0.42f, 0.27f, 0.14f, roughness = 0.78f, matId = MatId.CLOTH)
        }
        // Center mast + golden finial
        acc.addTaperedLimb(0f, 0f, 0f, 0.11f, 0.08f, 4.65f, 8, 0.38f, 0.24f, 0.13f, roughness = 0.75f, matId = MatId.CLOTH)
        acc.addEllipsoid(0f, 4.80f, 0f, 0.18f, 0.26f, 0.18f, 6, 8, 0.94f, 0.78f, 0.24f, roughness = 0.22f, metallic = 0.92f, matId = MatId.METAL)
        // Royal crimson sloped tent roof (4 triangular/quad faces + back wall cloth)
        acc.addTri(-2.35f, 2.45f, 2.05f, 2.35f, 2.45f, 2.05f, 0f, 4.60f, 0f, 0.72f, 0.14f, 0.18f, roughness = 0.72f, matId = MatId.CLOTH)
        acc.addTri(2.35f, 2.45f, -2.05f, -2.35f, 2.45f, -2.05f, 0f, 4.60f, 0f, 0.66f, 0.12f, 0.16f, roughness = 0.72f, matId = MatId.CLOTH)
        acc.addTri(-2.35f, 2.45f, -2.05f, -2.35f, 2.45f, 2.05f, 0f, 4.60f, 0f, 0.84f, 0.66f, 0.22f, roughness = 0.62f, matId = MatId.CLOTH)
        acc.addTri(2.35f, 2.45f, 2.05f, 2.35f, 2.45f, -2.05f, 0f, 4.60f, 0f, 0.84f, 0.66f, 0.22f, roughness = 0.62f, matId = MatId.CLOTH)
        // Decorative Lapis-gold valance skirt around eaves
        acc.addBox(0f, 2.38f, 1.98f, 2.32f, 0.20f, 0.05f, 1f, 1f, 1f, 0.42f, 0.22f, MatId.TILE, 4f, 1f)
        acc.addBox(0f, 2.38f, -1.98f, 2.32f, 0.20f, 0.05f, 1f, 1f, 1f, 0.42f, 0.22f, MatId.TILE, 4f, 1f)
        // Back & side draped curtains
        acc.addBox(0f, 1.15f, -1.72f, 2.05f, 1.15f, 0.06f, 0.62f, 0.12f, 0.16f, 0.78f, 0.05f, MatId.CLOTH)
        acc.addBox(-2.02f, 1.15f, -0.35f, 0.06f, 1.15f, 1.35f, 0.56f, 0.11f, 0.15f, 0.78f, 0.05f, MatId.CLOTH)
        acc.addBox(2.02f, 1.15f, -0.35f, 0.06f, 1.15f, 1.35f, 0.56f, 0.11f, 0.15f, 0.78f, 0.05f, MatId.CLOTH)
        // Woven carpet inside tent
        acc.addBox(0f, 0.05f, 0.1f, 1.65f, 0.05f, 1.55f, 1f, 1f, 1f, 0.5f, 0.1f, MatId.TILE, 2f, 2f)
        return acc.build()
    }

    fun buildTreasureChest(): MeshData {
        val acc = MeshAccumulator()
        // Cedar wood body
        acc.addBox(0f, 0.34f, 0f, 0.68f, 0.34f, 0.44f, 0.42f, 0.24f, 0.12f, 0.72f, 0.08f, MatId.CLOTH)
        // Domed lid
        acc.addEllipsoid(0f, 0.68f, 0f, 0.68f, 0.22f, 0.44f, 6, 10, 0.46f, 0.26f, 0.13f, roughness = 0.68f, matId = MatId.CLOTH)
        // Hammered gold reinforcement bands
        acc.addBox(-0.42f, 0.42f, 0f, 0.06f, 0.42f, 0.47f, 0.92f, 0.74f, 0.22f, 0.24f, 0.90f, MatId.METAL)
        acc.addBox(0.42f, 0.42f, 0f, 0.06f, 0.42f, 0.47f, 0.92f, 0.74f, 0.22f, 0.24f, 0.90f, MatId.METAL)
        // Turquoise clasp lock on front
        acc.addBox(0f, 0.56f, 0.46f, 0.11f, 0.12f, 0.05f, 0.14f, 0.84f, 0.78f, 0.20f, 0.45f, MatId.METAL)
        return acc.build()
    }

    fun buildBrazierStand(): MeshData {
        val acc = MeshAccumulator()
        // Tripod wrought-iron legs
        acc.addTaperedLimb(-0.34f, 0f, 0.20f, 0.05f, 0.04f, 1.35f, 6, 0.22f, 0.20f, 0.19f, tiltZ = -0.20f, roughness = 0.42f, metallic = 0.78f, matId = MatId.METAL)
        acc.addTaperedLimb(0.34f, 0f, 0.20f, 0.05f, 0.04f, 1.35f, 6, 0.22f, 0.20f, 0.19f, tiltZ = -0.20f, roughness = 0.42f, metallic = 0.78f, matId = MatId.METAL)
        acc.addTaperedLimb(0f, 0f, -0.38f, 0.05f, 0.04f, 1.35f, 6, 0.22f, 0.20f, 0.19f, tiltZ = 0.36f, roughness = 0.42f, metallic = 0.78f, matId = MatId.METAL)
        // Golden rim fire bowl
        acc.addTaperedLimb(0f, 1.15f, 0f, 0.28f, 0.58f, 0.36f, 12, 0.82f, 0.64f, 0.26f, roughness = 0.30f, metallic = 0.82f, matId = MatId.METAL)
        // Coal bed
        acc.addEllipsoid(0f, 1.48f, 0f, 0.40f, 0.12f, 0.40f, 5, 8, 1.0f, 0.38f, 0.08f, roughness = 0.3f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildLionStatue(): MeshData {
        val acc = MeshAccumulator()
        // Stepped carved stone pedestal
        acc.addBox(0f, 0.40f, 0f, 0.95f, 0.40f, 1.45f, 0.66f, 0.60f, 0.48f, 0.82f, 0.05f, MatId.STONE)
        acc.addBox(0f, 0.86f, 0f, 0.86f, 0.08f, 1.35f, 1f, 1f, 1f, 0.36f, 0.25f, MatId.TILE, 2f, 1f)
        // Recumbent stone lion body
        acc.addEllipsoid(0f, 1.42f, -0.10f, 0.44f, 0.42f, 0.88f, 10, 12, 0.76f, 0.70f, 0.56f, roughness = 0.76f, metallic = 0.08f, matId = MatId.STONE)
        // Sculpted stone mane & head
        acc.addEllipsoid(0f, 1.82f, 0.62f, 0.48f, 0.48f, 0.40f, 10, 12, 0.68f, 0.62f, 0.48f, roughness = 0.80f, metallic = 0.08f, matId = MatId.STONE)
        acc.addEllipsoid(0f, 1.82f, 0.92f, 0.24f, 0.22f, 0.26f, 8, 10, 0.78f, 0.72f, 0.58f, roughness = 0.74f, metallic = 0.08f, matId = MatId.STONE)
        // Front outstretched paws
        acc.addBox(-0.26f, 1.06f, 0.85f, 0.16f, 0.14f, 0.36f, 0.74f, 0.68f, 0.54f, 0.78f, 0.05f, MatId.STONE)
        acc.addBox(0.26f, 1.06f, 0.85f, 0.16f, 0.14f, 0.36f, 0.74f, 0.68f, 0.54f, 0.78f, 0.05f, MatId.STONE)
        // Gold brow band
        acc.addBox(0f, 2.04f, 0.82f, 0.24f, 0.05f, 0.18f, 0.92f, 0.76f, 0.26f, 0.25f, 0.88f, MatId.METAL)
        return acc.build()
    }

    fun buildDeadTree(): MeshData {
        val acc = MeshAccumulator()
        // Gnarled trunk
        acc.addTaperedLimb(0f, 0f, 0f, 0.42f, 0.22f, 3.1f, 8, 0.30f, 0.23f, 0.18f, tiltZ = 0.35f, roughness = 0.92f, matId = MatId.STONE)
        acc.addTaperedLimb(0.05f, 2.95f, 0.30f, 0.22f, 0.06f, 2.2f, 6, 0.28f, 0.21f, 0.16f, tiltZ = -0.55f, roughness = 0.92f, matId = MatId.STONE)
        // Twisted side limbs
        acc.addTaperedLimb(0.08f, 2.2f, 0.18f, 0.16f, 0.04f, 1.85f, 6, 0.26f, 0.20f, 0.15f, tiltZ = 1.05f, roughness = 0.92f, matId = MatId.STONE)
        acc.addTaperedLimb(-0.14f, 2.4f, 0.22f, 0.15f, 0.04f, 1.75f, 6, 0.26f, 0.20f, 0.15f, tiltZ = -0.95f, roughness = 0.92f, matId = MatId.STONE)
        return acc.build()
    }

    fun buildShieldRack(): MeshData {
        val acc = MeshAccumulator()
        // Wooden A-frame crossbar
        acc.addBox(-0.95f, 0.78f, 0f, 0.08f, 0.78f, 0.10f, 0.42f, 0.27f, 0.14f, 0.78f, 0.05f, MatId.CLOTH)
        acc.addBox(0.95f, 0.78f, 0f, 0.08f, 0.78f, 0.10f, 0.42f, 0.27f, 0.14f, 0.78f, 0.05f, MatId.CLOTH)
        acc.addBox(0f, 1.38f, 0f, 1.08f, 0.09f, 0.12f, 0.46f, 0.30f, 0.16f, 0.76f, 0.05f, MatId.CLOTH)
        acc.addBox(0f, 0.45f, 0f, 1.08f, 0.08f, 0.12f, 0.46f, 0.30f, 0.16f, 0.76f, 0.05f, MatId.CLOTH)
        // Two mounted round bronze shields
        acc.addEllipsoid(-0.46f, 0.92f, 0.18f, 0.38f, 0.38f, 0.07f, 6, 12, 0.78f, 0.58f, 0.22f, roughness = 0.32f, metallic = 0.78f, matId = MatId.METAL)
        acc.addEllipsoid(0.46f, 0.92f, 0.18f, 0.38f, 0.38f, 0.07f, 6, 12, 0.18f, 0.56f, 0.62f, roughness = 0.35f, metallic = 0.65f, matId = MatId.TILE)
        // Upright spears behind rack
        acc.addTaperedLimb(-0.78f, 0f, -0.18f, 0.03f, 0.02f, 2.35f, 6, 0.44f, 0.28f, 0.15f, roughness = 0.7f, matId = MatId.CLOTH)
        acc.addTaperedLimb(0.78f, 0f, -0.18f, 0.03f, 0.02f, 2.35f, 6, 0.44f, 0.28f, 0.15f, roughness = 0.7f, matId = MatId.CLOTH)
        acc.addTaperedLimb(-0.78f, 2.35f, -0.18f, 0.05f, 0.01f, 0.32f, 4, 0.86f, 0.88f, 0.94f, roughness = 0.2f, metallic = 0.92f, matId = MatId.METAL)
        acc.addTaperedLimb(0.78f, 2.35f, -0.18f, 0.05f, 0.01f, 0.32f, 4, 0.86f, 0.88f, 0.94f, roughness = 0.2f, metallic = 0.92f, matId = MatId.METAL)
        return acc.build()
    }

    fun buildHealthElixir(): MeshData {
        val acc = MeshAccumulator()
        // Glowing ruby potion vessel with golden neck
        acc.addEllipsoid(0f, 0.32f, 0f, 0.26f, 0.30f, 0.26f, 8, 12, 0.92f, 0.16f, 0.24f, roughness = 0.16f, metallic = 0.35f, matId = MatId.METAL)
        acc.addTaperedLimb(0f, 0.56f, 0f, 0.11f, 0.15f, 0.22f, 10, 0.92f, 0.76f, 0.26f, roughness = 0.22f, metallic = 0.90f, matId = MatId.METAL)
        acc.addEllipsoid(0f, 0.82f, 0f, 0.10f, 0.09f, 0.10f, 6, 8, 0.18f, 0.88f, 0.82f, roughness = 0.20f, metallic = 0.45f, matId = MatId.METAL)
        return acc.build()
    }
}
