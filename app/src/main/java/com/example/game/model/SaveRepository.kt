package com.example.game.model

import android.content.Context
import java.io.File

data class SaveData(
    val progress: PlayerProgress = PlayerProgress(),
    val settings: GameSettings = GameSettings()
)

object SaveSerializer {

    fun toJson(data: SaveData): String {
        val p = data.progress
        val s = data.settings
        val h = s.hudLayout
        val completed = p.completedTrials.sorted().joinToString(",")
        val completedStages = p.completedStages.sorted().joinToString(",")
        return buildString {
            append("{\n")
            append("  \"progress\": {\n")
            append("    \"highestUnlockedTrial\": ${p.highestUnlockedTrial},\n")
            append("    \"completedTrials\": [$completed],\n")
            append("    \"highestUnlockedStage\": ${p.highestUnlockedStage},\n")
            append("    \"completedStages\": [$completedStages],\n")
            append("    \"xp\": ${p.xp},\n")
            append("    \"skillPoints\": ${p.skillPoints},\n")
            append("    \"strengthLevel\": ${p.strengthLevel},\n")
            append("    \"archeryLevel\": ${p.archeryLevel},\n")
            append("    \"enduranceLevel\": ${p.enduranceLevel},\n")
            append("    \"babrArmorUnlocked\": ${p.babrArmorUnlocked},\n")
            append("    \"whiteDivHelmUnlocked\": ${p.whiteDivHelmUnlocked},\n")
            append("    \"equippedArmor\": \"${p.equippedArmor.name}\"\n")
            append("  },\n")
            append("  \"settings\": {\n")
            append("    \"graphicsPreset\": \"${s.graphicsPreset.name}\",\n")
            append("    \"motionBlurEnabled\": ${s.motionBlurEnabled},\n")
            append("    \"musicVolume\": ${s.musicVolume},\n")
            append("    \"sfxVolume\": ${s.sfxVolume},\n")
            append("    \"voiceNarrationEnabled\": ${s.voiceNarrationEnabled},\n")
            append("    \"subtitlesEnabled\": ${s.subtitlesEnabled},\n")
            append("    \"cameraSensitivity\": ${s.cameraSensitivity},\n")
            append("    \"language\": \"${s.language.name}\",\n")
            append("    \"hudLayout\": {\n")
            append("      \"buttonScale\": ${h.buttonScale},\n")
            append("      \"joystick\": ${offsetJson(h.joystickOffset)},\n")
            append("      \"attack\": ${offsetJson(h.attackOffset)},\n")
            append("      \"heavy\": ${offsetJson(h.heavyOffset)},\n")
            append("      \"dodge\": ${offsetJson(h.dodgeOffset)},\n")
            append("      \"jump\": ${offsetJson(h.jumpOffset)},\n")
            append("      \"bow\": ${offsetJson(h.bowOffset)},\n")
            append("      \"mount\": ${offsetJson(h.mountOffset)},\n")
            append("      \"weapon\": ${offsetJson(h.weaponOffset)}\n")
            append("    }\n")
            append("  }\n")
            append("}")
        }
    }

    private fun offsetJson(o: HudButtonOffset): String = "{\"dx\": ${o.dx}, \"dy\": ${o.dy}}"

    fun fromJson(raw: String): SaveData {
        return runCatching {
            val root = MiniJson.parseObject(raw)
            val pObj = root["progress"] as? Map<*, *> ?: emptyMap<String, Any>()
            val completedList = (pObj["completedTrials"] as? List<*>)?.mapNotNull {
                (it as? Number)?.toInt()
            }?.toSet() ?: emptySet()

            val armorName = pObj["equippedArmor"] as? String ?: ArmorTier.CHAINMAIL.name
            val armor = ArmorTier.entries.firstOrNull { it.name == armorName } ?: ArmorTier.CHAINMAIL

            val highestTrial = intVal(pObj, "highestUnlockedTrial", 1).coerceIn(1, 7)
            val fallbackHighestStage = (highestTrial - 1) * TrialId.LEVELS_PER_SEASON + 1
            val highestStage = intVal(pObj, "highestUnlockedStage", fallbackHighestStage)
                .coerceIn(1, TrialId.TOTAL_STAGES)
            val rawCompletedStages = (pObj["completedStages"] as? List<*>)?.mapNotNull {
                (it as? Number)?.toInt()
            }?.filter { it in 1..TrialId.TOTAL_STAGES }?.toSet()
            val completedStages = rawCompletedStages ?: completedList.flatMap { t ->
                val start = (t - 1) * TrialId.LEVELS_PER_SEASON + 1
                (start until start + TrialId.LEVELS_PER_SEASON)
            }.toSet()

            val progress = PlayerProgress(
                highestUnlockedTrial = highestTrial,
                completedTrials = completedList,
                highestUnlockedStage = highestStage,
                completedStages = completedStages,
                xp = intVal(pObj, "xp", 0).coerceAtLeast(0),
                skillPoints = intVal(pObj, "skillPoints", 1).coerceAtLeast(0),
                strengthLevel = intVal(pObj, "strengthLevel", 0).coerceIn(0, 5),
                archeryLevel = intVal(pObj, "archeryLevel", 0).coerceIn(0, 5),
                enduranceLevel = intVal(pObj, "enduranceLevel", 0).coerceIn(0, 5),
                babrArmorUnlocked = boolVal(pObj, "babrArmorUnlocked", false),
                whiteDivHelmUnlocked = boolVal(pObj, "whiteDivHelmUnlocked", false),
                equippedArmor = armor
            )

            val sObj = root["settings"] as? Map<*, *> ?: emptyMap<String, Any>()
            val presetName = sObj["graphicsPreset"] as? String ?: GraphicsPreset.AUTO.name
            val preset = GraphicsPreset.entries.firstOrNull { it.name == presetName } ?: GraphicsPreset.AUTO
            val langName = sObj["language"] as? String ?: AppLanguage.EN.name
            val lang = AppLanguage.entries.firstOrNull { it.name == langName } ?: AppLanguage.EN

            val hObj = sObj["hudLayout"] as? Map<*, *> ?: emptyMap<String, Any>()
            val hud = HudLayoutConfig(
                joystickOffset = parseOffset(hObj["joystick"]),
                attackOffset = parseOffset(hObj["attack"]),
                heavyOffset = parseOffset(hObj["heavy"]),
                dodgeOffset = parseOffset(hObj["dodge"]),
                jumpOffset = parseOffset(hObj["jump"]),
                bowOffset = parseOffset(hObj["bow"]),
                mountOffset = parseOffset(hObj["mount"]),
                weaponOffset = parseOffset(hObj["weapon"]),
                buttonScale = floatVal(hObj, "buttonScale", 1.0f).coerceIn(0.75f, 1.35f)
            )

            val settings = GameSettings(
                graphicsPreset = preset,
                motionBlurEnabled = boolVal(sObj, "motionBlurEnabled", true),
                musicVolume = floatVal(sObj, "musicVolume", 0.7f).coerceIn(0f, 1f),
                sfxVolume = floatVal(sObj, "sfxVolume", 0.85f).coerceIn(0f, 1f),
                voiceNarrationEnabled = boolVal(sObj, "voiceNarrationEnabled", true),
                subtitlesEnabled = boolVal(sObj, "subtitlesEnabled", true),
                cameraSensitivity = floatVal(sObj, "cameraSensitivity", 1.0f).coerceIn(0.4f, 2.0f),
                language = lang,
                hudLayout = hud
            )
            SaveData(progress, settings)
        }.getOrElse { SaveData() }
    }

    private fun intVal(map: Map<*, *>, key: String, def: Int): Int = (map[key] as? Number)?.toInt() ?: def
    private fun floatVal(map: Map<*, *>, key: String, def: Float): Float = (map[key] as? Number)?.toFloat() ?: def
    private fun boolVal(map: Map<*, *>, key: String, def: Boolean): Boolean = (map[key] as? Boolean) ?: def

    private fun parseOffset(v: Any?): HudButtonOffset {
        val m = v as? Map<*, *> ?: return HudButtonOffset()
        return HudButtonOffset(floatVal(m, "dx", 0f), floatVal(m, "dy", 0f))
    }
}

private class MiniJson(private val s: String) {
    private var i = 0

    companion object {
        @Suppress("UNCHECKED_CAST")
        fun parseObject(raw: String): Map<String, Any?> = MiniJson(raw).readObject()
    }

    private fun skipWs() {
        while (i < s.length && s[i].isWhitespace()) i++
    }

    private fun readValue(): Any? {
        skipWs()
        if (i >= s.length) return null
        return when (s[i]) {
            '{' -> readObject()
            '[' -> readArray()
            '"' -> readString()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> readNumber()
        }
    }

    private fun readObject(): Map<String, Any?> {
        val map = linkedMapOf<String, Any?>()
        i++ // '{'
        skipWs()
        if (i < s.length && s[i] == '}') { i++; return map }
        while (i < s.length) {
            skipWs()
            val key = readString()
            skipWs()
            if (i < s.length && s[i] == ':') i++
            map[key] = readValue()
            skipWs()
            if (i < s.length && s[i] == ',') { i++; continue }
            if (i < s.length && s[i] == '}') { i++; break }
            break
        }
        return map
    }

    private fun readArray(): List<Any?> {
        val list = mutableListOf<Any?>()
        i++ // '['
        skipWs()
        if (i < s.length && s[i] == ']') { i++; return list }
        while (i < s.length) {
            list.add(readValue())
            skipWs()
            if (i < s.length && s[i] == ',') { i++; continue }
            if (i < s.length && s[i] == ']') { i++; break }
            break
        }
        return list
    }

    private fun readString(): String {
        i++ // '"'
        val sb = StringBuilder()
        while (i < s.length) {
            val c = s[i++]
            if (c == '"') break
            if (c == '\\' && i < s.length) {
                sb.append(s[i++])
            } else {
                sb.append(c)
            }
        }
        return sb.toString()
    }

    private fun readNumber(): Number {
        val start = i
        while (i < s.length && (s[i].isDigit() || s[i] == '-' || s[i] == '.' || s[i] == 'e' || s[i] == 'E' || s[i] == '+')) i++
        val token = s.substring(start, i)
        return if (token.contains('.') || token.contains('e', true)) token.toDouble() else token.toLong()
    }
}

class SaveRepository(context: Context) {
    private val file = File(context.filesDir, "haft_khan_save.json")

    fun load(defaultLanguage: AppLanguage = AppLanguage.EN): SaveData {
        if (!file.exists()) return SaveData(settings = GameSettings(language = defaultLanguage))
        return runCatching { SaveSerializer.fromJson(file.readText()) }
            .getOrElse { SaveData(settings = GameSettings(language = defaultLanguage)) }
    }

    fun save(data: SaveData) {
        runCatching { file.writeText(SaveSerializer.toJson(data)) }
    }
}
