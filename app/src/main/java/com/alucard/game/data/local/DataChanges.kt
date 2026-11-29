package com.alucard.game.data.local

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Aviso de que la base de datos ha cambiado, para que las pantallas abiertas
 * (amigos, sala, invitaciones) se recarguen. Todos los cambios pasan por los
 * repositorios de esta app, así que basta con este contador.
 */
class DataChanges {
    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    fun notifyChanged() = _version.update { it + 1 }
}
