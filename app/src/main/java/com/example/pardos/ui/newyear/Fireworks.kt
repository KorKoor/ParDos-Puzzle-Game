package com.korkoor.pardos.ui.newyear

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val Sparks = listOf(Color(0xFFFFD66B), Color(0xFFFF7A9C), Color(0xFF7FD8FF), Color(0xFFB7F28A), Color(0xFFC9A0FF), Color(0xFFFFF4D2))

private fun noise(i: Int): Float {
    val v = sin(i * 127.1f) * 43758.547f
    return v - kotlin.math.floor(v)
}

/**
 * Fuegos artificiales dibujados en el momento (sin imágenes): cada "cohete" sube, estalla en chispas que caen y se apagan,
 * y vuelve a salir en otro sitio. [bursts] = cuántos a la vez; [alpha] para usarlos de fondo sin tapar.
 */
fun DrawScope.drawFireworks(t: Float, bursts: Int = 4, alpha: Float = 1f, ceiling: Float = 0.45f) {
    val w = size.width
    val h = size.height
    for (i in 0 until bursts) {
        val period = 2.6f + noise(i + 3) * 1.4f
        val local = t / period + noise(i + 11)
        val round = local.toInt()
        val p = local - round
        val seed = i * 97 + round * 13
        val x = w * (0.1f + 0.8f * noise(seed))
        val y = h * (0.08f + ceiling * noise(seed + 1))
        val color = Sparks[(seed % Sparks.size + Sparks.size) % Sparks.size]
        if (p < 0.22f) {
            // el cohete sube dejando estela
            val up = p / 0.22f
            val cy = h * 0.85f + (y - h * 0.85f) * up
            drawLine(
                Brush.verticalGradient(listOf(color.copy(alpha = 0.9f * alpha), Color.Transparent), startY = cy, endY = cy + 40f * density),
                Offset(x, cy), Offset(x, cy + 40f * density), strokeWidth = 2.2f * density, cap = StrokeCap.Round
            )
        } else {
            val e = (p - 0.22f) / 0.78f
            val reach = (60f + 60f * noise(seed + 2)) * density
            val grow = 1f - (1f - e) * (1f - e) * (1f - e)
            val fade = (1f - e) * alpha
            if (e < 0.25f) drawCircle(
                Brush.radialGradient(listOf(color.copy(alpha = (0.25f - e) * 2f * alpha), Color.Transparent), Offset(x, y), reach),
                reach, Offset(x, y)
            )
            val rays = 18
            for (k in 0 until rays) {
                val a = (k.toFloat() / rays) * 2f * PI.toFloat() + noise(seed + 4) * 3f
                val r = reach * grow * (0.75f + 0.25f * noise(seed + k))
                val gravity = e * e * 34f * density
                val head = Offset(x + cos(a) * r, y + sin(a) * r + gravity)
                val tail = Offset(x + cos(a) * r * 0.82f, y + sin(a) * r * 0.82f + gravity * 0.8f)
                drawLine(color.copy(alpha = fade), tail, head, strokeWidth = 2f * density, cap = StrokeCap.Round)
                drawCircle(Color.White.copy(alpha = fade * 0.8f), 1.3f * density, head)
            }
        }
    }
}

/** Confeti dorado cayendo. */
fun DrawScope.drawConfetti(t: Float, pieces: Int = 26, alpha: Float = 1f) {
    val w = size.width
    val h = size.height
    for (i in 0 until pieces) {
        val speed = 0.05f + noise(i + 7) * 0.08f
        val y = ((noise(i) + t * speed) % 1f) * (h + 40f) - 20f
        val x = w * noise(i + 31) + sin(t * 1.3f + i) * 14f * density
        val spin = sin(t * 3f + i * 1.7f)
        val half = 4f * density
        drawLine(
            Sparks[i % Sparks.size].copy(alpha = alpha),
            Offset(x - half * spin, y - half * 0.5f), Offset(x + half * spin, y + half * 0.5f),
            strokeWidth = 3f * density, cap = StrokeCap.Round
        )
    }
}

/** Reloj en segundos a unos 30 fps para las animaciones de fiesta. */
@Composable
fun rememberPartyClock(): androidx.compose.runtime.State<Float> {
    val clock = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = 0L
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (start == 0L) start = now
                if (now - last >= 33_000_000L) { last = now; clock.floatValue = (now - start) / 1_000_000_000f }
            }
        }
    }
    return clock
}

/** Capa de fuegos y confeti para poner encima de una pantalla (no bloquea los toques). */
@Composable
fun FireworksOverlay(modifier: Modifier = Modifier, bursts: Int = 4, confetti: Boolean = true) {
    val clock = rememberPartyClock()
    Canvas(modifier) {
        drawFireworks(clock.value, bursts)
        if (confetti) drawConfetti(clock.value)
    }
}
