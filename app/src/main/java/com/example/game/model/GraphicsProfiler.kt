package com.example.game.model

import android.app.ActivityManager
import android.content.Context

object GraphicsProfiler {

    fun detectDeviceTier(context: Context): GraphicsPreset {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
        val cores = Runtime.getRuntime().availableProcessors()
        return classifyHardware(totalRamGb, cores)
    }

    fun classifyHardware(totalRamGb: Float, cpuCores: Int): GraphicsPreset {
        return when {
            totalRamGb >= 7.5f && cpuCores >= 8 -> GraphicsPreset.ULTRA
            totalRamGb >= 5.5f && cpuCores >= 6 -> GraphicsPreset.HIGH
            totalRamGb >= 3.5f && cpuCores >= 4 -> GraphicsPreset.MEDIUM
            else -> GraphicsPreset.LOW
        }
    }

    fun resolveProfile(preset: GraphicsPreset, detectedTier: GraphicsPreset): QualityProfile {
        val effective = if (preset == GraphicsPreset.AUTO) detectedTier else preset
        return when (effective) {
            GraphicsPreset.LOW -> QualityProfile(
                resolvedTier = GraphicsPreset.LOW,
                targetFps = 30,
                renderScale = 0.72f,
                particleMultiplier = 0.45f,
                shadowDetail = 0,
                fogEnabled = false,
                rimLightingEnabled = false
            )
            GraphicsPreset.MEDIUM -> QualityProfile(
                resolvedTier = GraphicsPreset.MEDIUM,
                targetFps = 60,
                renderScale = 0.85f,
                particleMultiplier = 0.75f,
                shadowDetail = 1,
                fogEnabled = true,
                rimLightingEnabled = false
            )
            GraphicsPreset.HIGH -> QualityProfile(
                resolvedTier = GraphicsPreset.HIGH,
                targetFps = 60,
                renderScale = 1.0f,
                particleMultiplier = 1.0f,
                shadowDetail = 2,
                fogEnabled = true,
                rimLightingEnabled = true
            )
            GraphicsPreset.ULTRA, GraphicsPreset.AUTO -> QualityProfile(
                resolvedTier = GraphicsPreset.ULTRA,
                targetFps = 60,
                renderScale = 1.0f,
                particleMultiplier = 1.35f,
                shadowDetail = 3,
                fogEnabled = true,
                rimLightingEnabled = true
            )
        }
    }
}
