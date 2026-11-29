package com.alucard.game.core.feedback

import android.view.View
import com.alucard.game.AlucardApp

/**
 * Igual que setOnClickListener, pero además suena el clic y vibra según los ajustes.
 * Úsalo en todos los botones del juego para que el sonido sea coherente.
 */
fun View.setOnGameClickListener(confirm: Boolean = false, action: (View) -> Unit) {
    setOnClickListener { view ->
        val container = (view.context.applicationContext as AlucardApp).container
        if (confirm) {
            container.audio.playConfirm()
            container.haptics.confirm()
        } else {
            container.audio.playClick()
            container.haptics.tick()
        }
        action(view)
    }
}
