package com.alucard.game.core.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import com.alucard.game.R
import com.alucard.game.domain.settings.GameSettings
import com.alucard.game.domain.settings.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * Música de fondo y efectos de sonido, siempre según los ajustes actuales.
 *
 * - Con la música desactivada o el volumen a 0 el reproductor se pausa de verdad.
 * - Se para cuando la app pasa a segundo plano y se libera al cerrarla.
 * - MainActivity llama a [onForeground] y [onBackground].
 */
class AudioController(
    context: Context,
    private val settingsRepository: SettingsRepository,
) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
        .build()

    private var musicPlayer: MediaPlayer? = null
    private var inForeground = false

    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val clickSound = soundPool.load(appContext, R.raw.sfx_click, 1)
    private val confirmSound = soundPool.load(appContext, R.raw.sfx_confirm, 1)

    init {
        scope.launch {
            settingsRepository.settings.collect(::applyMusicSettings)
        }
    }

    fun onForeground() {
        inForeground = true
        applyMusicSettings(settingsRepository.settings.value)
    }

    fun onBackground() {
        inForeground = false
        musicPlayer?.takeIf { it.isPlaying }?.pause()
    }

    fun playClick() = playEffect(clickSound)

    fun playConfirm() = playEffect(confirmSound)

    private fun playEffect(soundId: Int) {
        val level = settingsRepository.settings.value.effectsLevel
        if (level <= 0f || soundId == 0) return
        soundPool.play(soundId, level, level, 1, 0, 1f)
    }

    private fun applyMusicSettings(settings: GameSettings) {
        val level = settings.musicLevel
        if (!inForeground || level <= 0f) {
            musicPlayer?.takeIf { it.isPlaying }?.pause()
            musicPlayer?.setVolume(level, level)
            return
        }
        val player = musicPlayer ?: createMusicPlayer() ?: return
        player.setVolume(level, level)
        if (!player.isPlaying) player.start()
    }

    private fun createMusicPlayer(): MediaPlayer? {
        val player = MediaPlayer.create(
            appContext,
            R.raw.music_menu_loop,
            attributes,
            AudioManager.AUDIO_SESSION_ID_GENERATE,
        )
        if (player == null) {
            Log.w(TAG, "No se ha podido abrir la música del menú")
            return null
        }
        player.isLooping = true
        musicPlayer = player
        return player
    }

    /** Libera el reproductor y los efectos. */
    fun release() {
        musicPlayer?.release()
        musicPlayer = null
        soundPool.release()
    }

    private companion object {
        const val TAG = "AudioController"
        const val MAX_STREAMS = 4
    }
}
