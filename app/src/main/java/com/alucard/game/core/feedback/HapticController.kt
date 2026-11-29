package com.alucard.game.core.feedback

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.alucard.game.domain.settings.SettingsRepository

/** Vibración breve al pulsar, solo si el jugador la tiene activada en Opciones. */
class HapticController(
    context: Context,
    private val settingsRepository: SettingsRepository,
) {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun tick() = vibrate(TICK_MS)

    fun confirm() = vibrate(CONFIRM_MS)

    /** Vibra aunque el ajuste esté desactivado; se usa justo al activarlo, como prueba. */
    fun preview() = vibrate(CONFIRM_MS, force = true)

    private fun vibrate(durationMs: Long, force: Boolean = false) {
        if (!force && !settingsRepository.settings.value.vibrationEnabled) return
        val device = vibrator?.takeIf { it.hasVibrator() } ?: return
        device.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    private companion object {
        const val TICK_MS = 12L
        const val CONFIRM_MS = 40L
    }
}
