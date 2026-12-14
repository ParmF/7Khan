package com.example.game.engine

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun set(nx: Float, ny: Float, nz: Float): Vec3 {
        x = nx; y = ny; z = nz
        return this
    }

    fun distSqXZ(other: Vec3): Float {
        val dx = x - other.x
        val dz = z - other.z
        return dx * dx + dz * dz
    }

    fun distXZ(other: Vec3): Float = sqrt(distSqXZ(other))

    fun dist3D(other: Vec3): Float {
        val dx = x - other.x
        val dy = y - other.y
        val dz = z - other.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun copyFrom(o: Vec3) {
        x = o.x; y = o.y; z = o.z
    }
}

object Math3D {
    const val DEG_TO_RAD = 0.017453292f
    const val RAD_TO_DEG = 57.29578f

    fun clamp(v: Float, min: Float, max: Float): Float =
        if (v < min) min else if (v > max) max else v

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t

    fun lerpAngleDeg(a: Float, b: Float, t: Float): Float {
        var diff = (b - a) % 360f
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f
        return a + diff * t
    }

    fun angleBetweenXZDeg(fromX: Float, fromZ: Float, toX: Float, toZ: Float): Float {
        return atan2(toX - fromX, toZ - fromZ) * RAD_TO_DEG
    }

    fun normalizeAngleDeg(deg: Float): Float {
        var a = deg % 360f
        if (a > 180f) a -= 360f
        if (a < -180f) a += 360f
        return a
    }

    fun forwardX(yawDeg: Float): Float = sin(yawDeg * DEG_TO_RAD)
    fun forwardZ(yawDeg: Float): Float = cos(yawDeg * DEG_TO_RAD)

    fun dot2D(ax: Float, az: Float, bx: Float, bz: Float): Float = ax * bx + az * bz

    fun raySphereIntersect(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        radius: Float,
        maxDist: Float
    ): Float? {
        val fx = ox - cx
        val fy = oy - cy
        val fz = oz - cz
        val b = 2f * (fx * dx + fy * dy + fz * dz)
        val c = fx * fx + fy * fy + fz * fz - radius * radius
        val disc = b * b - 4f * c
        if (disc < 0f) return null
        val t = (-b - sqrt(disc)) * 0.5f
        return if (t in 0f..maxDist) t else null
    }
}
