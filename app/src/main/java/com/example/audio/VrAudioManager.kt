package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.ConcurrentHashMap

/**
 * Complete audio manager for VR ORGANISATION:
 * - Lazy cached synthesis & playback of gapless looping BGM via AudioTrack (MODE_STATIC)
 * - External URL / uploaded audio file playback via MediaPlayer with graceful error fallback
 * - Low-latency SoundPool playback for all 33 SFX with touch-debounce & per-SFX admin overrides
 * - Lifecycle-aware auto-pause on background / logout / leaving game
 */
class VrAudioManager(private val appContext: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val sfxDir = File(appContext.cacheDir, "vr_sfx_cache").apply { mkdirs() }

    private val _audioState = MutableStateFlow(AudioSettingsState())
    val audioState: StateFlow<AudioSettingsState> = _audioState.asStateFlow()

    private val _sfxOverrides = MutableStateFlow<Map<SoundEffectId, SfxOverrideConfig>>(emptyMap())
    val sfxOverrides: StateFlow<Map<SoundEffectId, SfxOverrideConfig>> = _sfxOverrides.asStateFlow()

    private val _animationSettings = MutableStateFlow(AnimationSettings())
    val animationSettings: StateFlow<AnimationSettings> = _animationSettings.asStateFlow()

    // Cached synthesized BGM buffers (loaded lazily per channel)
    private val musicPcmCache = ConcurrentHashMap<MusicChannel, ShortArray>()
    private var activeAudioTrack: AudioTrack? = null
    private var externalMediaPlayer: MediaPlayer? = null
    private var previewPlayer: MediaPlayer? = null
    private var previewAudioTrack: AudioTrack? = null
    private var musicLoadJob: Job? = null

    // SoundPool & debouncing
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val loadedSoundIds = ConcurrentHashMap<SoundEffectId, Int>()
    private val lastPlayedTimestamp = ConcurrentHashMap<SoundEffectId, Long>()
    private var userInteracted = false

    // Admin-configured external URL or custom file URI per channel
    private val channelExternalSource = ConcurrentHashMap<MusicChannel, String>()

    init {
        preloadEssentialSfx()
    }

    private fun preloadEssentialSfx() {
        scope.launch {
            val priorityEffects = listOf(
                SoundEffectId.BUTTON_CLICK,
                SoundEffectId.TAB_SWITCH,
                SoundEffectId.GAME_SELECT,
                SoundEffectId.OPEN_WALLET,
                SoundEffectId.MENU_OPEN,
                SoundEffectId.MENU_CLOSE
            )
            priorityEffects.forEach { loadSfxIntoPool(it) }
            // Load remaining SFX in background lazily
            SoundEffectId.entries
                .filterNot { it in priorityEffects }
                .forEach { loadSfxIntoPool(it) }
        }
    }

    private fun loadSfxIntoPool(effectId: SoundEffectId): Int? {
        loadedSoundIds[effectId]?.let { return it }
        return try {
            val customUri = _sfxOverrides.value[effectId]?.customUri
            val soundId = if (!customUri.isNullOrBlank()) {
                loadCustomSfxUri(customUri) ?: loadDefaultGeneratedSfx(effectId)
            } else {
                loadDefaultGeneratedSfx(effectId)
            }
            if (soundId > 0) {
                loadedSoundIds[effectId] = soundId
                soundId
            } else null
        } catch (e: Exception) {
            Log.w(TAG, "Graceful SFX fallback for $effectId: ${e.message}")
            null
        }
    }

    private fun loadDefaultGeneratedSfx(effectId: SoundEffectId): Int {
        val wavFile = File(sfxDir, "${effectId.name.lowercase()}.wav")
        if (!wavFile.exists()) {
            PcmSynthEngine.writeSfxWavFile(effectId, wavFile)
        }
        return soundPool.load(wavFile.absolutePath, 1)
    }

    private fun loadCustomSfxUri(uriString: String): Int? {
        return try {
            val uri = Uri.parse(uriString)
            appContext.contentResolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                soundPool.load(afd, 1)
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed loading custom SFX uri ($uriString): ${e.message}")
            null
        }
    }

    fun markUserInteraction() {
        if (!userInteracted) {
            userInteracted = true
            val state = _audioState.value
            if (state.musicEnabled && state.adminMusicEnabled && !state.isMuted && !state.isMusicPlaying) {
                switchMusicChannel(state.activeChannel)
            }
        }
    }

    fun playSfx(effectId: SoundEffectId) {
        markUserInteraction()
        val state = _audioState.value
        if (!state.sfxEnabled || state.isMuted) return

        val override = _sfxOverrides.value[effectId]
        if (override != null && !override.enabled) return

        // Touch & repeat-event debounce guard
        val now = System.currentTimeMillis()
        val last = lastPlayedTimestamp[effectId] ?: 0L
        if (now - last < effectId.defaultCooldownMs) return
        lastPlayedTimestamp[effectId] = now

        val effectiveVolume = (state.sfxVolume * (override?.volume ?: 1.0f)).coerceIn(0f, 1f)
        if (effectiveVolume <= 0.01f) return

        val soundId = loadedSoundIds[effectId]
        if (soundId != null) {
            soundPool.play(soundId, effectiveVolume, effectiveVolume, 1, 0, 1.0f)
        } else {
            scope.launch {
                val newlyLoaded = loadSfxIntoPool(effectId)
                if (newlyLoaded != null) {
                    // Brief delay isn't strictly needed for fallback; next trigger is instant
                    soundPool.play(newlyLoaded, effectiveVolume, effectiveVolume, 1, 0, 1.0f)
                }
            }
        }
    }

    fun switchMusicChannel(channel: MusicChannel) {
        _audioState.update { it.copy(activeChannel = channel) }
        val state = _audioState.value
        if (!userInteracted || !state.musicEnabled || !state.adminMusicEnabled || state.isMuted) {
            stopMusicPlayback(keepPlayingFlag = false)
            return
        }

        musicLoadJob?.cancel()
        musicLoadJob = scope.launch {
            try {
                stopMusicPlaybackInternal()
                val customSource = channelExternalSource[channel]
                val effectiveVol = computeEffectiveMusicVolume()
                if (!customSource.isNullOrBlank()) {
                    val startedExternal = tryStartExternalMusic(customSource, effectiveVol, state.loopEnabled)
                    if (startedExternal) {
                        _audioState.update { it.copy(isMusicPlaying = true) }
                        return@launch
                    }
                }
                startInternalSynthTrack(channel, effectiveVol, state.loopEnabled)
                _audioState.update { it.copy(isMusicPlaying = true) }
            } catch (e: Exception) {
                Log.w(TAG, "Audio playback error handled gracefully: ${e.message}")
                _audioState.update { it.copy(isMusicPlaying = false) }
            }
        }
    }

    private fun startInternalSynthTrack(channel: MusicChannel, volume: Float, loop: Boolean) {
        val pcm = musicPcmCache.getOrPut(channel) {
            PcmSynthEngine.synthesizeMusicLoop(channel)
        }
        val byteCount = pcm.size * 2
        val track = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_GAME)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setSampleRate(PcmSynthEngine.SAMPLE_RATE)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build()
            )
            .setBufferSizeInBytes(byteCount)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        track.write(pcm, 0, pcm.size)
        if (loop) {
            track.setLoopPoints(0, pcm.size, -1)
        }
        track.setVolume(volume)
        track.play()
        activeAudioTrack = track
    }

    private fun tryStartExternalMusic(source: String, volume: Float, loop: Boolean): Boolean {
        return try {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (source.startsWith("http://") || source.startsWith("https://")) {
                    setDataSource(source)
                } else {
                    setDataSource(appContext, Uri.parse(source))
                }
                isLooping = loop
                setVolume(volume, volume)
                setOnErrorListener { _, _, _ ->
                    Log.w(TAG, "External music failed; falling back to built-in track.")
                    true
                }
                prepare()
                start()
            }
            externalMediaPlayer = mp
            true
        } catch (e: Exception) {
            Log.w(TAG, "Could not play external track ($source): ${e.message}")
            false
        }
    }

    fun togglePlayPauseMusic() {
        markUserInteraction()
        val state = _audioState.value
        if (state.isMusicPlaying) {
            pauseMusic()
        } else {
            _audioState.update { it.copy(musicEnabled = true, isMuted = false) }
            switchMusicChannel(state.activeChannel)
        }
    }

    fun pauseMusic() {
        stopMusicPlayback(keepPlayingFlag = false)
    }

    fun onAppBackgroundedOrLoggedOut() {
        stopMusicPlayback(keepPlayingFlag = false)
        stopPreview()
    }

    fun toggleMute() {
        markUserInteraction()
        val nextMuted = !_audioState.value.isMuted
        _audioState.update { it.copy(isMuted = nextMuted) }
        if (nextMuted) {
            stopMusicPlayback(keepPlayingFlag = false)
        } else if (_audioState.value.musicEnabled && _audioState.value.adminMusicEnabled) {
            switchMusicChannel(_audioState.value.activeChannel)
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        markUserInteraction()
        _audioState.update { it.copy(musicEnabled = enabled) }
        if (enabled && !_audioState.value.isMuted && _audioState.value.adminMusicEnabled) {
            switchMusicChannel(_audioState.value.activeChannel)
        } else {
            stopMusicPlayback(keepPlayingFlag = false)
        }
    }

    fun setSfxEnabled(enabled: Boolean) {
        _audioState.update { it.copy(sfxEnabled = enabled) }
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        _audioState.update { it.copy(musicVolume = clamped) }
        applyLiveMusicVolume()
    }

    fun setSfxVolume(volume: Float) {
        _audioState.update { it.copy(sfxVolume = volume.coerceIn(0f, 1f)) }
    }

    fun setLoopEnabled(loop: Boolean) {
        _audioState.update { it.copy(loopEnabled = loop) }
        if (_audioState.value.isMusicPlaying) {
            switchMusicChannel(_audioState.value.activeChannel)
        }
    }

    fun applyUserAudioPrefs(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        musicVolume: Float,
        sfxVolume: Float
    ) {
        _audioState.update {
            it.copy(
                musicEnabled = musicEnabled,
                sfxEnabled = sfxEnabled,
                musicVolume = musicVolume.coerceIn(0f, 1f),
                sfxVolume = sfxVolume.coerceIn(0f, 1f)
            )
        }
        if (!musicEnabled || _audioState.value.isMuted) {
            stopMusicPlayback(keepPlayingFlag = false)
        } else if (userInteracted && _audioState.value.adminMusicEnabled) {
            if (_audioState.value.isMusicPlaying) {
                applyLiveMusicVolume()
            } else {
                switchMusicChannel(_audioState.value.activeChannel)
            }
        }
    }

    fun applyAdminAudioConfig(
        adminMusicEnabled: Boolean,
        adminDefaultVolume: Float,
        loopEnabled: Boolean,
        channelSources: Map<MusicChannel, String?>,
        sfxConfigMap: Map<SoundEffectId, SfxOverrideConfig>,
        animations: AnimationSettings
    ) {
        channelExternalSource.clear()
        channelSources.forEach { (ch, src) ->
            if (!src.isNullOrBlank()) {
                channelExternalSource[ch] = src
            }
        }
        val previousOverrides = _sfxOverrides.value
        _sfxOverrides.value = sfxConfigMap
        _animationSettings.value = animations

        // Reload any SFX whose custom URI changed
        scope.launch {
            sfxConfigMap.forEach { (id, cfg) ->
                if (previousOverrides[id]?.customUri != cfg.customUri) {
                    loadedSoundIds.remove(id)?.let { oldId -> soundPool.unload(oldId) }
                    loadSfxIntoPool(id)
                }
            }
        }

        _audioState.update {
            it.copy(
                adminMusicEnabled = adminMusicEnabled,
                adminDefaultMusicVolume = adminDefaultVolume,
                loopEnabled = loopEnabled
            )
        }
        if (!adminMusicEnabled) {
            stopMusicPlayback(keepPlayingFlag = false)
        } else {
            applyLiveMusicVolume()
        }
    }

    fun previewMusicSource(sourceUrlOrChannel: String?, fallbackChannel: MusicChannel = MusicChannel.HOMEPAGE) {
        stopPreview()
        scope.launch {
            try {
                if (!sourceUrlOrChannel.isNullOrBlank()) {
                    val mp = MediaPlayer().apply {
                        setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        if (sourceUrlOrChannel.startsWith("http")) setDataSource(sourceUrlOrChannel)
                        else setDataSource(appContext, Uri.parse(sourceUrlOrChannel))
                        setVolume(0.75f, 0.75f)
                        prepare()
                        start()
                    }
                    previewPlayer = mp
                } else {
                    val pcm = musicPcmCache.getOrPut(fallbackChannel) {
                        PcmSynthEngine.synthesizeMusicLoop(fallbackChannel)
                    }
                    val previewLen = (pcm.size / 2).coerceAtLeast(1)
                    val track = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_MEDIA)
                                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(PcmSynthEngine.SAMPLE_RATE)
                                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(previewLen * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track.write(pcm, 0, previewLen)
                    track.setVolume(0.75f)
                    track.play()
                    previewAudioTrack = track
                }
            } catch (e: Exception) {
                Log.w(TAG, "Preview playback fallback: ${e.message}")
            }
        }
    }

    fun stopPreview() {
        try {
            previewPlayer?.apply { if (isPlaying) stop(); release() }
        } catch (_: Exception) {}
        previewPlayer = null
        try {
            previewAudioTrack?.apply { stop(); release() }
        } catch (_: Exception) {}
        previewAudioTrack = null
    }

    private fun computeEffectiveMusicVolume(): Float {
        val state = _audioState.value
        return if (state.isMuted || !state.musicEnabled || !state.adminMusicEnabled) 0f
        else state.musicVolume.coerceIn(0f, 1f)
    }

    private fun applyLiveMusicVolume() {
        val vol = computeEffectiveMusicVolume()
        try { activeAudioTrack?.setVolume(vol) } catch (_: Exception) {}
        try { externalMediaPlayer?.setVolume(vol, vol) } catch (_: Exception) {}
    }

    private fun stopMusicPlayback(keepPlayingFlag: Boolean) {
        musicLoadJob?.cancel()
        scope.launch {
            stopMusicPlaybackInternal()
            withContext(Dispatchers.Main.immediate) {
                if (!keepPlayingFlag) {
                    _audioState.update { it.copy(isMusicPlaying = false) }
                }
            }
        }
    }

    private fun stopMusicPlaybackInternal() {
        try {
            activeAudioTrack?.apply {
                if (playState == AudioTrack.PLAYSTATE_PLAYING) stop()
                release()
            }
        } catch (_: Exception) {}
        activeAudioTrack = null

        try {
            externalMediaPlayer?.apply {
                if (isPlaying) stop()
                release()
            }
        } catch (_: Exception) {}
        externalMediaPlayer = null
    }

    fun release() {
        stopMusicPlaybackInternal()
        stopPreview()
        soundPool.release()
    }

    private companion object {
        const val TAG = "VrAudioManager"
    }
}
