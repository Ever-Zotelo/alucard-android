package com.alucard.game

import android.graphics.Color
import android.os.Bundle
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.alucard.game.databinding.ActivityMainBinding

/**
 * Activity única que aloja todos los menús en el grafo de navegación nav_main.
 * La partida tendrá su propia GameActivity en la Fase 5.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding

    private val audio get() = (application as AlucardApp).container.audio

    override fun onCreate(savedInstanceState: Bundle?) {
        // Dibuja detrás de las barras del sistema y del notch; cada pantalla
        // aparta su contenido con applySafeAreaPadding(). Barras siempre en
        // estilo oscuro (iconos claros), porque la app nunca usa tema claro.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        hideSystemBars()
    }

    override fun onStart() {
        super.onStart()
        audio.onForeground()
    }

    override fun onStop() {
        // La música se para al salir de la app o apagar la pantalla.
        audio.onBackground()
        super.onStop()
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        // Los diálogos y el teclado pueden volver a mostrar las barras.
        if (hasFocus) hideSystemBars()
    }

    /** Pantalla completa de videojuego; las barras aparecen un momento al deslizar desde el borde. */
    private fun hideSystemBars() {
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
}
