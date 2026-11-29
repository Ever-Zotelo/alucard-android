package com.alucard.game

import android.app.Application

/** Punto de entrada de la app: crea el contenedor de dependencias una sola vez. */
class AlucardApp : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
