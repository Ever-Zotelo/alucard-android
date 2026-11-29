package com.alucard.game.core.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.doOnAttach
import androidx.core.view.updatePadding

/**
 * Suma al padding original de la vista el espacio del notch (en horizontal suele
 * quedar a un lado), de las barras del sistema cuando se muestran y del teclado.
 *
 * Se aplica al contenedor del contenido, nunca al fondo, para que la ilustración
 * siga ocupando toda la pantalla. Usa android:padding (o left/top/right/bottom)
 * en el XML de ese contenedor, no paddingStart/paddingEnd.
 */
fun View.applySafeAreaPadding() {
    val baseLeft = paddingLeft
    val baseTop = paddingTop
    val baseRight = paddingRight
    val baseBottom = paddingBottom

    ViewCompat.setOnApplyWindowInsetsListener(this) { view, insets ->
        val safe = insets.getInsets(
            WindowInsetsCompat.Type.systemBars() or
                WindowInsetsCompat.Type.displayCutout() or
                WindowInsetsCompat.Type.ime(),
        )
        view.updatePadding(
            left = baseLeft + safe.left,
            top = baseTop + safe.top,
            right = baseRight + safe.right,
            bottom = baseBottom + safe.bottom,
        )
        insets
    }
    // Las vistas que se añaden después del primer reparto de insets (como los
    // fragments) tienen que pedirlos de nuevo al engancharse a la ventana.
    doOnAttach { ViewCompat.requestApplyInsets(it) }
}
