package com.example.game.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.opengl.GLES30
import android.opengl.GLUtils
import com.example.R
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Multi-texture PBR material library with GL_REPEAT mipmapped textures:
 * - tileTexId: User-attached Persian Lapis-Gold geometric tile
 * - stoneTexId / stoneNormalId: Persepolis carved limestone & rock relief
 * - terrainTexId / terrainNormalId: Organic soil, sand ripples, and rocky earth
 * - metalTexId: Brushed Damascus steel & hammered gold/bronze
 * - clothTexId: Fur, tiger-hide weave, and woven tapestry cloth
 */
class TextureLibrary(context: Context) {

    val tileTexId: Int
    val stoneTexId: Int
    val stoneNormalId: Int
    val terrainTexId: Int
    val terrainNormalId: Int
    val metalTexId: Int
    val clothTexId: Int

    init {
        tileTexId = loadDrawableTexture(context, R.drawable.tex_persian_tile)

        val (stBmp, stNorm) = generateMaterialPair(256, MaterialKind.STONE)
        stoneTexId = uploadBitmap(stBmp)
        stoneNormalId = uploadBitmap(stNorm)
        stBmp.recycle(); stNorm.recycle()

        val (trBmp, trNorm) = generateMaterialPair(256, MaterialKind.TERRAIN)
        terrainTexId = uploadBitmap(trBmp)
        terrainNormalId = uploadBitmap(trNorm)
        trBmp.recycle(); trNorm.recycle()

        val (mtBmp, _) = generateMaterialPair(256, MaterialKind.METAL)
        metalTexId = uploadBitmap(mtBmp)
        mtBmp.recycle()

        val (clBmp, _) = generateMaterialPair(256, MaterialKind.CLOTH)
        clothTexId = uploadBitmap(clBmp)
        clBmp.recycle()
    }

    private enum class MaterialKind { STONE, TERRAIN, METAL, CLOTH }

    private fun loadDrawableTexture(context: Context, resId: Int): Int {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        val bmp = BitmapFactory.decodeResource(context.resources, resId, opts)
        val id = uploadBitmap(bmp)
        bmp.recycle()
        return id
    }

    private fun uploadBitmap(bmp: Bitmap): Int {
        val ids = IntArray(1)
        GLES30.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, id)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, 0)
        return id
    }

    private fun generateMaterialPair(size: Int, kind: MaterialKind): Pair<Bitmap, Bitmap> {
        val hf = FloatArray(size * size)
        val albedo = IntArray(size * size)

        for (y in 0 until size) {
            val ly = y / size.toFloat()
            for (x in 0 until size) {
                val lx = x / size.toFloat()
                val n1 = tileableNoise(lx * 8f, ly * 8f, 8f, 11)
                val n2 = tileableNoise(lx * 24f, ly * 24f, 24f, 37)
                val n3 = tileableNoise(lx * 48f, ly * 48f, 48f, 83)

                var h = 0.5f
                var shade = 1.0f
                when (kind) {
                    MaterialKind.STONE -> {
                        val row = floor(ly * 4f).toInt()
                        val seamY = abs(((ly * 4f) % 1f) - 0.5f)
                        val shiftX = if (row % 2 == 0) 0f else 0.5f
                        val seamX = abs((((lx + shiftX) * 2f) % 1f) - 0.5f)
                        val mortar = if (seamY > 0.46f || seamX > 0.47f) 0.52f else 1.0f
                        h = (0.45f * n1 + 0.35f * n2 + 0.20f * n3) * mortar
                        shade = (0.72f + 0.28f * h) * (0.80f + 0.20f * mortar)
                    }
                    MaterialKind.TERRAIN -> {
                        val ripple = 0.5f + 0.5f * sin((lx * 6f + n1 * 1.2f) * 6.28318f)
                        h = 0.36f * ripple + 0.38f * n2 + 0.26f * n3
                        shade = 0.74f + 0.26f * h
                    }
                    MaterialKind.METAL -> {
                        val damascus = 0.5f + 0.5f * sin((lx * 14f + n1 * 3.5f) * 6.28318f)
                        h = 0.48f * damascus + 0.32f * n2 + 0.20f * n3
                        shade = 0.80f + 0.20f * h
                    }
                    MaterialKind.CLOTH -> {
                        val weave = (sin(lx * 80f * 6.283f) * sin(ly * 80f * 6.283f)) * 0.5f + 0.5f
                        h = 0.45f * n2 + 0.35f * weave + 0.20f * n3
                        shade = 0.76f + 0.24f * h
                    }
                }
                hf[y * size + x] = h
                val v = (shade.coerceIn(0f, 1f) * 255f).toInt()
                albedo[y * size + x] = (0xFF shl 24) or (v shl 16) or (v shl 8) or v
            }
        }

        val normal = IntArray(size * size)
        val str = if (kind == MaterialKind.STONE) 4.0f else 2.8f
        for (y in 0 until size) {
            val yU = (y - 1 + size) % size
            val yD = (y + 1) % size
            for (x in 0 until size) {
                val xL = (x - 1 + size) % size
                val xR = (x + 1) % size
                val dx = (hf[y * size + xR] - hf[y * size + xL]) * str
                val dy = (hf[yD * size + x] - hf[yU * size + x]) * str
                var nx = -dx
                var ny = -dy
                var nz = 1f
                val len = sqrt(nx * nx + ny * ny + nz * nz)
                nx /= len; ny /= len; nz /= len
                val r = ((nx * 0.5f + 0.5f).coerceIn(0f, 1f) * 255f).toInt()
                val g = ((ny * 0.5f + 0.5f).coerceIn(0f, 1f) * 255f).toInt()
                val b = ((nz * 0.5f + 0.5f).coerceIn(0f, 1f) * 255f).toInt()
                normal[y * size + x] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
            }
        }

        return Bitmap.createBitmap(albedo, size, size, Bitmap.Config.ARGB_8888) to
            Bitmap.createBitmap(normal, size, size, Bitmap.Config.ARGB_8888)
    }

    private fun tileableNoise(x: Float, y: Float, period: Float, seed: Int): Float {
        val ix0 = floor(x).toInt()
        val iy0 = floor(y).toInt()
        val p = period.toInt().coerceAtLeast(1)
        val ix1 = (ix0 + 1) % p
        val iy1 = (iy0 + 1) % p
        val mx0 = ((ix0 % p) + p) % p
        val my0 = ((iy0 % p) + p) % p
        val fx = x - ix0
        val fy = y - iy0
        val ux = fx * fx * (3f - 2f * fx)
        val uy = fy * fy * (3f - 2f * fy)

        val a = hash2(mx0, my0, seed)
        val b = hash2(ix1, my0, seed)
        val c = hash2(mx0, iy1, seed)
        val d = hash2(ix1, iy1, seed)
        val ab = a + (b - a) * ux
        val cd = c + (d - c) * ux
        return ab + (cd - ab) * uy
    }

    private fun hash2(x: Int, y: Int, seed: Int): Float {
        var h = x * 374761393 + y * 668265263 + seed * 1442695041
        h = (h xor (h ushr 13)) * 1274126177
        return ((h xor (h ushr 16)) and 0xFFFF) / 65535f
    }

    fun release() {
        GLES30.glDeleteTextures(
            7,
            intArrayOf(tileTexId, stoneTexId, stoneNormalId, terrainTexId, terrainNormalId, metalTexId, clothTexId),
            0
        )
    }
}
