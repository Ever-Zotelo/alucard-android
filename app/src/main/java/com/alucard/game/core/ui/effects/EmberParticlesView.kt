package com.alucard.game.core.ui.effects

import android.animation.TimeAnimator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View
import androidx.core.content.ContextCompat
import com.alucard.game.R
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * Capa decorativa de brasas que suben y niebla que se desplaza.
 *
 * - Las brasas son cuadrados sin suavizado, para encajar con el pixel art.
 * - La animación solo corre mientras la vista es visible y se detiene sola al
 *   salir de la pantalla, así no gasta batería en segundo plano.
 * - Si el usuario ha desactivado las animaciones del sistema, se dibuja un
 *   fotograma fijo.
 */
class EmberParticlesView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private class Ember {
        var x = 0f
        var y = 0f
        var size = 0f
        var speed = 0f
        var swayPhase = 0f
        var swayAmount = 0f
        var age = 0f
        var lifetime = 1f
        var color = 0
    }

    private class FogBank {
        var x = 0f
        var y = 0f
        var radius = 0f
        var speed = 0f
        var shader: RadialGradient? = null
    }

    private val density = resources.displayMetrics.density
    private val random = Random.Default

    private val emberColors = intArrayOf(
        ContextCompat.getColor(context, R.color.crimson_500),
        ContextCompat.getColor(context, R.color.ember_400),
        ContextCompat.getColor(context, R.color.ember_200),
    )
    private val fogColor = ContextCompat.getColor(context, R.color.fog)

    private val emberPaint = Paint().apply {
        isAntiAlias = false
        style = Paint.Style.FILL
    }
    private val fogPaint = Paint().apply { isDither = true }

    private var embers: Array<Ember> = emptyArray()
    private var fogBanks: Array<FogBank> = emptyArray()

    private val animator = TimeAnimator().apply {
        setTimeListener { _, _, deltaTime ->
            // Se limita el paso para que una pausa larga no haga saltar las partículas.
            step(deltaTime.coerceAtMost(MAX_STEP_MS) / 1000f)
            invalidate()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w == 0 || h == 0) return
        val emberCount = (w / (EMBER_SPACING_DP * density)).roundToInt().coerceIn(MIN_EMBERS, MAX_EMBERS)
        embers = Array(emberCount) { Ember().also { respawn(it, w, h, randomAge = true) } }
        fogBanks = Array(FOG_BANKS) { index -> FogBank().also { createFog(it, index, w, h) } }
    }

    private fun respawn(ember: Ember, w: Int, h: Int, randomAge: Boolean) {
        ember.x = random.nextFloat() * w
        ember.y = h + random.nextFloat() * h * 0.1f
        ember.size = (random.nextInt(1, 3) * PIXEL_DP * density)
        ember.speed = (18f + random.nextFloat() * 34f) * density
        ember.swayPhase = random.nextFloat() * (2 * PI).toFloat()
        ember.swayAmount = (4f + random.nextFloat() * 10f) * density
        ember.lifetime = 4f + random.nextFloat() * 5f
        ember.age = if (randomAge) random.nextFloat() * ember.lifetime else 0f
        if (randomAge) ember.y -= ember.speed * ember.age
        ember.color = emberColors[random.nextInt(emberColors.size)]
    }

    private fun createFog(fog: FogBank, index: Int, w: Int, h: Int) {
        fog.radius = h * (0.35f + random.nextFloat() * 0.25f)
        fog.x = w * (index + random.nextFloat()) / FOG_BANKS
        fog.y = h * (0.75f + random.nextFloat() * 0.25f)
        fog.speed = (6f + random.nextFloat() * 8f) * density * (if (index % 2 == 0) 1f else -1f)
        fog.shader = RadialGradient(
            0f, 0f, fog.radius,
            fogColor, Color.TRANSPARENT,
            Shader.TileMode.CLAMP,
        )
    }

    private fun step(seconds: Float) {
        val w = width
        val h = height
        if (w == 0 || h == 0) return
        for (ember in embers) {
            ember.age += seconds
            ember.y -= ember.speed * seconds
            if (ember.age >= ember.lifetime || ember.y < -ember.size) respawn(ember, w, h, randomAge = false)
        }
        for (fog in fogBanks) {
            fog.x += fog.speed * seconds
            if (fog.x - fog.radius > w) fog.x = -fog.radius
            if (fog.x + fog.radius < 0) fog.x = w + fog.radius
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        for (fog in fogBanks) {
            val shader = fog.shader ?: continue
            fogPaint.shader = shader
            canvas.save()
            canvas.translate(fog.x, fog.y)
            canvas.scale(1.8f, 0.6f)
            canvas.drawCircle(0f, 0f, fog.radius, fogPaint)
            canvas.restore()
        }
        val pixel = PIXEL_DP * density
        for (ember in embers) {
            val life = (ember.age / ember.lifetime).coerceIn(0f, 1f)
            // Aparece rápido, se apaga despacio y parpadea un poco.
            val fade = if (life < 0.15f) life / 0.15f else 1f - (life - 0.15f) / 0.85f
            val flicker = 0.75f + 0.25f * sin(ember.age * 9f + ember.swayPhase)
            emberPaint.color = ember.color
            emberPaint.alpha = (255 * fade * flicker).roundToInt().coerceIn(0, 255)
            val sway = sin(ember.age * 1.6f + ember.swayPhase) * ember.swayAmount
            // Se ajusta a la rejilla de "píxeles" para que no se vea borroso.
            val left = ((ember.x + sway) / pixel).roundToInt() * pixel
            val top = (ember.y / pixel).roundToInt() * pixel
            canvas.drawRect(left, top, left + ember.size, top + ember.size, emberPaint)
        }
    }

    override fun onVisibilityAggregated(isVisible: Boolean) {
        super.onVisibilityAggregated(isVisible)
        if (isVisible && ValueAnimator.areAnimatorsEnabled()) {
            if (!animator.isStarted) animator.start()
        } else {
            animator.cancel()
            invalidate()
        }
    }

    override fun onDetachedFromWindow() {
        animator.cancel()
        super.onDetachedFromWindow()
    }

    private companion object {
        const val PIXEL_DP = 2f
        const val EMBER_SPACING_DP = 26f
        const val MIN_EMBERS = 14
        const val MAX_EMBERS = 46
        const val FOG_BANKS = 4
        const val MAX_STEP_MS = 50L
    }
}
