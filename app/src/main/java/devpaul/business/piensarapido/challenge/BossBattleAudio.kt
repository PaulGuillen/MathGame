package devpaul.business.piensarapido.challenge

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import devpaul.business.piensarapido.R

internal enum class BossCue(val resource: Int) {
    HIT(R.raw.boss_hit), CRITICAL(R.raw.boss_critical), MISS(R.raw.boss_miss), COMBO(R.raw.boss_combo),
    TRANSFORM(R.raw.boss_transform), VICTORY(R.raw.boss_victory), DEFEAT(R.raw.boss_defeat)
}

/** Short cues use SoundPool; streamed loops crossfade and respect focus, preferences and lifecycle. */
internal class BossBattleAudio(context: Context) {
    private val app = context.applicationContext
    private val preferences = BossAudioPreferences(app)
    private val manager = app.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val handler = Handler(Looper.getMainLooper())
    private val cueHandler = Handler(Looper.getMainLooper())
    private val attributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
    private val pool = SoundPool.Builder().setMaxStreams(3).setAudioAttributes(attributes).build()
    private val sounds = mutableMapOf<BossCue, Int>()
    private val readySounds = mutableSetOf<Int>()
    private val streams = mutableListOf<Int>()
    private val players = mutableMapOf<Int, MediaPlayer>()
    private val prepared = mutableSetOf<Int>()
    private val gains = mutableMapOf(1 to 0f, 2 to 0f)
    private var active = false
    private var phaseTwo = false
    private var transforming = false
    private var foreground = false
    private var hasFocus = false
    private var focusDenied = false
    private var noisy = false
    private var ducked = false
    private var receiverRegistered = false
    private var released = false
    private var target: Pair<Float, Float>? = null
    internal var lastCue: BossCue? = null
        private set
    internal var cueCount = 0
        private set
    internal val musicPlaying get() = prepared.any { players[it]?.isPlaying == true }
    internal val effectsReady get() = readySounds.size == BossCue.values().size

    private val focusListener = AudioManager.OnAudioFocusChangeListener { change ->
        if (!released) when (change) {
            AudioManager.AUDIOFOCUS_GAIN -> { hasFocus = true; focusDenied = false; ducked = false; updateMusic() }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> { ducked = true; updateMusic() }
            else -> { hasFocus = false; focusDenied = true; stopEffects(); silenceMusic() }
        }
    }
    private val focusRequest = if (Build.VERSION.SDK_INT >= 26) AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
        .setAudioAttributes(attributes).setOnAudioFocusChangeListener(focusListener).build() else null
    private val noisyReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == AudioManager.ACTION_AUDIO_BECOMING_NOISY) { noisy = true; stopEffects(); silenceMusic(); abandonFocus() }
        }
    }
    private val preferenceListener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        if (!preferences.effectsEnabled || preferences.effectsVolume == 0f) stopEffects()
        ensureFocus(); updateMusic()
    }
    private val releaseResultFocus = Runnable { if (!active) abandonFocus() }

    init {
        pool.setOnLoadCompleteListener { _, sound, status -> if (status == 0 && !released) readySounds.add(sound) }
        BossCue.values().forEach { sounds[it] = pool.load(app, it.resource, 1) }
        preferences.observe(preferenceListener)
    }

    fun resume() {
        if (released) return
        foreground = true; noisy = false; focusDenied = false
        if (!receiverRegistered) {
            app.registerReceiver(noisyReceiver, IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY)); receiverRegistered = true
        }
        ensureFocus(); updateMusic()
    }

    fun render(state: RoundState, transition: Boolean) {
        if (released) return
        val wasActive = active
        active = state.level.mode == Mode.BOSS && state.phase != Phase.FINISHED && (!state.paused || transition)
        phaseTwo = state.hp <= state.level.maxHp / 2
        transforming = transition
        if (wasActive && !active) {
            stopEffects()
            if (state.phase == Phase.FINISHED) handler.postDelayed(releaseResultFocus, 2800)
        }
        if (active) handler.removeCallbacks(releaseResultFocus)
        ensureFocus(); updateMusic()
    }

    fun hit(hit: BossHit) {
        if (!hit.correct) cue(BossCue.MISS)
        else if (hit.combo > 0 && hit.combo % 5 == 0) {
            cue(if (hit.critical) BossCue.CRITICAL else BossCue.HIT, 1f + hit.combo.coerceAtMost(10) * .015f)
            // One delayed accent per milestone; cancel it on pause, defeat or transformation.
            cueHandler.postDelayed({ if (active && !transforming) cue(BossCue.COMBO) }, 90)
        } else cue(if (hit.critical) BossCue.CRITICAL else BossCue.HIT, 1f + hit.combo.coerceAtMost(10) * .015f)
    }

    fun cue(cue: BossCue, rate: Float = 1f) {
        if (released || !foreground || noisy || !preferences.effectsEnabled || preferences.effectsVolume == 0f) return
        ensureFocus(forCue = true)
        if (!hasFocus) return
        val sound = sounds[cue] ?: return
        if (sound !in readySounds) return // Never play an old hit when asynchronous loading finishes.
        if (cue == BossCue.TRANSFORM || cue == BossCue.VICTORY || cue == BossCue.DEFEAT) stopEffects()
        val volume = preferences.effectsVolume * if (ducked) .25f else 1f
        val stream = pool.play(sound, volume, volume, 1, 0, rate.coerceIn(.5f, 2f))
        if (stream != 0) { streams.add(stream); lastCue = cue; cueCount++ }
        if (cue == BossCue.VICTORY || cue == BossCue.DEFEAT) cueHandler.postDelayed({ if (!active) abandonFocus() }, 2500)
    }

    private fun ensureFocus(forCue: Boolean = false) {
        val audible = (preferences.musicEnabled && preferences.musicVolume > 0f) || (preferences.effectsEnabled && preferences.effectsVolume > 0f)
        if (!audible) {
            if (hasFocus) { silenceMusic(); abandonFocus() }
            return
        }
        if (released || hasFocus || focusDenied || !foreground || noisy) return
        if (!forCue && !active) return
        @Suppress("DEPRECATION")
        val result = if (Build.VERSION.SDK_INT >= 26) manager.requestAudioFocus(focusRequest!!)
            else manager.requestAudioFocus(focusListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
        hasFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
        if (!hasFocus) focusDenied = true
    }

    private fun player(phase: Int) {
        if (players.containsKey(phase) || released) return
        val media = MediaPlayer()
        try {
            media.setAudioAttributes(attributes)
            app.resources.openRawResourceFd(if (phase == 1) R.raw.boss_music_phase1 else R.raw.boss_music_phase2).use {
                media.setDataSource(it.fileDescriptor, it.startOffset, it.length)
            }
            media.isLooping = true; media.setVolume(0f, 0f)
            media.setOnPreparedListener {
                if (!released && players[phase] === media) { prepared.add(phase); target = null; updateMusic() }
            }
            media.setOnErrorListener { _, _, _ ->
                prepared.remove(phase); players.remove(phase); media.release(); true
            }
            players[phase] = media; media.prepareAsync()
        } catch (_: Exception) { players.remove(phase); media.release() }
    }

    private fun updateMusic() {
        if (released) return
        val volume = if (foreground && hasFocus && !noisy && active && preferences.musicEnabled) preferences.musicVolume *
            (if (transforming) .18f else 1f) * (if (ducked) .25f else 1f) else 0f
        val phase = if (phaseTwo && !transforming) 2 else 1
        if (volume > 0f) player(phase)
        val desired = (if (phase == 1) volume else 0f) to (if (phase == 2) volume else 0f)
        if (target == desired) return
        target = desired
        val start = gains.toMap()
        prepared.forEach { index -> if ((if (index == 1) desired.first else desired.second) > 0f && players[index]?.isPlaying == false) players[index]?.start() }
        // Audio fades use wall time and remain smooth when UI animations are disabled.
        val startTime = SystemClock.uptimeMillis()
        handler.removeCallbacks(fadeFrame)
        fadeStart = start; fadeTarget = desired; fadeStarted = startTime
        handler.post(fadeFrame)
    }
    private var fadeStart: Map<Int, Float> = emptyMap()
    private var fadeTarget = 0f to 0f
    private var fadeStarted = 0L
    private val fadeFrame = object : Runnable {
        override fun run() {
            if (released) return
            val progress = ((SystemClock.uptimeMillis() - fadeStarted) / 350f).coerceIn(0f, 1f)
            prepared.forEach { index ->
                val end = if (index == 1) fadeTarget.first else fadeTarget.second
                val gain = (fadeStart[index] ?: 0f) * (1f - progress) + end * progress
                gains[index] = gain; players[index]?.setVolume(gain, gain)
                if (progress >= 1f && end == 0f && players[index]?.isPlaying == true) players[index]?.pause()
            }
            if (progress < 1f) handler.postDelayed(this, 16)
        }
    }

    private fun stopEffects() { cueHandler.removeCallbacksAndMessages(null); streams.forEach { pool.stop(it) }; streams.clear() }
    private fun silenceMusic() {
        handler.removeCallbacks(fadeFrame); target = null
        prepared.forEach { index -> players[index]?.let { if (it.isPlaying) it.pause(); it.setVolume(0f, 0f) }; gains[index] = 0f }
    }
    private fun abandonFocus() {
        if (Build.VERSION.SDK_INT >= 26) manager.abandonAudioFocusRequest(focusRequest!!)
        else { @Suppress("DEPRECATION") manager.abandonAudioFocus(focusListener) }
        hasFocus = false
    }
    fun pause() {
        if (released) return
        foreground = false; stopEffects(); silenceMusic(); abandonFocus()
        handler.removeCallbacks(releaseResultFocus)
        if (receiverRegistered) { app.unregisterReceiver(noisyReceiver); receiverRegistered = false }
    }
    fun release() {
        if (released) return
        pause(); released = true; preferences.removeObserver(preferenceListener)
        players.values.forEach { it.release() }; players.clear(); prepared.clear(); pool.release()
    }
}
