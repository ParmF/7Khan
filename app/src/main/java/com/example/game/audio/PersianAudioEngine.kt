package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.speech.tts.TextToSpeech
import com.example.game.engine.SfxEvent
import com.example.game.model.AppLanguage
import java.util.Locale
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class PersianAudioEngine(context: Context) {

    @Volatile private var running = false
    @Volatile var musicVolume: Float = 0.7f
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var combatIntensity: Float = 0f
    @Volatile var narrationEnabled: Boolean = true

    private var audioThread: Thread? = null
    private var sfxEnv = 0f
    private var sfxFreq = 220f
    private var sfxNoise = 0f
    private val sfxLock = Any()

    private var tts: TextToSpeech? = null
    private var ttsReady = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            ttsReady = (status == TextToSpeech.SUCCESS)
        }
    }

    fun startMusicLoop() {
        if (running) return
        running = true
        audioThread = thread(start = true, isDaemon = true, name = "PersianAudioThread") {
            val sampleRate = 22050
            val bufSamples = 1024
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(bufSamples * 2)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@thread

            runCatching { track.play() }
            val pcm = ShortArray(bufSamples)
            // Persian Dastgah-e Shur / Bayat-e Isfahan inspired frequencies (Hz)
            val scale = floatArrayOf(146.83f, 160.0f, 174.61f, 196.00f, 220.00f, 233.08f, 261.63f, 293.66f)
            val explorePattern = intArrayOf(0, 2, 3, 4, 3, 2, 1, 0, 4, 5, 4, 3, 2, 1, 0, 0)
            val combatPattern = intArrayOf(0, 4, 7, 4, 5, 3, 4, 1, 0, 4, 6, 7, 5, 4, 2, 1)

            var sampleIndex = 0L
            var stepIndex = 0
            var stepSamples = 0
            var tarPhase = 0.0
            var neyPhase = 0.0
            var tarEnv = 0f
            var dafEnv = 0f
            var currentNoteHz = 146.83f
            val rng = Random(7)

            while (running) {
                val intensity = combatIntensity
                val stepLen = if (intensity > 0.5f) (sampleRate * 0.24f).toInt() else (sampleRate * 0.42f).toInt()
                val mVol = musicVolume
                val sVol = sfxVolume

                for (i in 0 until bufSamples) {
                    if (stepSamples <= 0) {
                        stepSamples = stepLen
                        val pat = if (intensity > 0.5f) combatPattern else explorePattern
                        currentNoteHz = scale[pat[stepIndex % pat.size]]
                        tarEnv = 0.75f
                        if (intensity > 0.35f || stepIndex % 2 == 0) {
                            dafEnv = if (stepIndex % 4 == 0) 0.85f else 0.45f
                        }
                        stepIndex++
                    }
                    stepSamples--

                    tarPhase += 2.0 * PI * currentNoteHz / sampleRate
                    neyPhase += 2.0 * PI * (currentNoteHz * 0.5f) / sampleRate
                    if (tarPhase > 2.0 * PI) tarPhase -= 2.0 * PI
                    if (neyPhase > 2.0 * PI) neyPhase -= 2.0 * PI

                    // Tar / Santur plucked harmonic envelope
                    val tarWave = (sin(tarPhase) + 0.45 * sin(tarPhase * 2.0) + 0.2 * sin(tarPhase * 3.0)).toFloat() * tarEnv
                    tarEnv *= 0.99945f

                    // Ney drone pad
                    val neyWave = sin(neyPhase).toFloat() * 0.22f

                    // Daf frame drum thump + jingle burst
                    val drumTone = sin(2.0 * PI * 74.0 * (sampleIndex % stepLen) / sampleRate).toFloat()
                    val dafWave = (drumTone * 0.75f + (rng.nextFloat() - 0.5f) * 0.22f) * dafEnv * (0.25f + intensity * 0.75f)
                    dafEnv *= 0.9985f

                    var sfxSample = 0f
                    synchronized(sfxLock) {
                        if (sfxEnv > 0.005f) {
                            val t = (sampleIndex * sfxFreq / sampleRate) * 2f * PI.toFloat()
                            sfxSample = (sin(t) * (1f - sfxNoise) + (rng.nextFloat() * 2f - 1f) * sfxNoise) * sfxEnv
                            sfxEnv *= 0.9978f
                        }
                    }

                    val mix = ((tarWave * 0.32f + neyWave + dafWave * 0.35f) * mVol * 0.45f) + (sfxSample * sVol * 0.65f)
                    val clamped = mix.coerceIn(-0.95f, 0.95f)
                    pcm[i] = (clamped * 32767f).toInt().toShort()
                    sampleIndex++
                }
                runCatching { track.write(pcm, 0, bufSamples) }
            }
            runCatching {
                track.stop()
                track.release()
            }
        }
    }

    fun playSfx(event: SfxEvent) {
        synchronized(sfxLock) {
            when (event) {
                SfxEvent.GORZ_SWING -> { sfxFreq = 135f; sfxNoise = 0.55f; sfxEnv = 0.75f }
                SfxEvent.SWORD_SLASH -> { sfxFreq = 440f; sfxNoise = 0.72f; sfxEnv = 0.65f }
                SfxEvent.BOW_SHOT -> { sfxFreq = 580f; sfxNoise = 0.30f; sfxEnv = 0.60f }
                SfxEvent.HIT_IMPACT -> { sfxFreq = 110f; sfxNoise = 0.65f; sfxEnv = 0.95f }
                SfxEvent.HEAVY_SLAM -> { sfxFreq = 78f; sfxNoise = 0.50f; sfxEnv = 1.0f }
                SfxEvent.DODGE_WOOSH -> { sfxFreq = 260f; sfxNoise = 0.85f; sfxEnv = 0.45f }
                SfxEvent.RAKHSH_KICK -> { sfxFreq = 95f; sfxNoise = 0.45f; sfxEnv = 0.90f }
                SfxEvent.ENEMY_ROAR -> { sfxFreq = 118f; sfxNoise = 0.60f; sfxEnv = 0.95f }
                SfxEvent.FIRE_BREATH -> { sfxFreq = 180f; sfxNoise = 0.90f; sfxEnv = 0.85f }
                SfxEvent.CRYSTAL_SHATTER -> { sfxFreq = 920f; sfxNoise = 0.40f; sfxEnv = 0.85f }
                SfxEvent.SPRING_HEAL -> { sfxFreq = 528f; sfxNoise = 0.10f; sfxEnv = 0.80f }
            }
        }
    }

    fun speakNarration(text: String, language: AppLanguage) {
        if (!narrationEnabled || !ttsReady) return
        val locale = if (language == AppLanguage.FA) Locale("fa", "IR") else Locale.US
        tts?.language = locale
        tts?.setSpeechRate(0.92f)
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "haft_khan_narration")
    }

    fun stopNarration() {
        tts?.stop()
    }

    fun release() {
        running = false
        audioThread?.interrupt()
        audioThread = null
        tts?.stop()
        tts?.shutdown()
        tts = null
    }
}
