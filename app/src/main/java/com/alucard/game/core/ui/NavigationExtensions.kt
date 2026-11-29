package com.alucard.game.core.ui

import android.os.Bundle
import androidx.annotation.IdRes
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController

/**
 * Navega solo si esta pantalla sigue siendo la actual.
 *
 * Evita el cierre por "navigation destination is unknown" cuando se pulsa dos
 * veces muy rápido o cuando un evento llega mientras ya se está cambiando de pantalla.
 */
fun Fragment.navigateFrom(@IdRes currentDestination: Int, @IdRes action: Int, args: Bundle? = null) {
    val navController = findNavController()
    if (navController.currentDestination?.id == currentDestination) {
        navController.navigate(action, args)
    }
}

/** Vuelve a la pantalla anterior si esta sigue siendo la actual. */
fun Fragment.navigateBackFrom(@IdRes currentDestination: Int) {
    val navController = findNavController()
    if (navController.currentDestination?.id == currentDestination) {
        navController.popBackStack()
    }
}
