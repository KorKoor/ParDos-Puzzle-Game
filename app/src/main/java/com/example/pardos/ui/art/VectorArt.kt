package com.korkoor.pardos.ui.art

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.ConcurrentHashMap

/**
 * Ilustraciones propias de ParDos (piezas del álbum, cofres, iconos). Son los mismos archivos `art_*.json` que usa el iPhone
 * (se dibujan con `iosApp/tools/art`), así que no hay emojis del sistema: cada dibujo se ve igual en cualquier teléfono.
 */
private class ArtShape(val path: Path, val fill: Brush?, val stroke: Brush?, val width: Float, val cap: StrokeCap, val join: StrokeJoin, val opacity: Float, val blinkOnly: Boolean)

class Art(val width: Float, val height: Float, private val shapes: List<Any>) {
    @Suppress("UNCHECKED_CAST")
    fun draw(scope: DrawScope, silhouette: Color? = null, alpha: Float = 1f) = with(scope) {
        val s = minOf(size.width / width, size.height / height)
        translate((size.width - width * s) / 2f, (size.height - height * s) / 2f) {
            scale(s, s, pivot = Offset.Zero) {
                for (shape in shapes as List<ArtShape>) {
                    if (shape.blinkOnly) continue
                    val a = alpha * shape.opacity
                    shape.fill?.let { drawPath(shape.path, silhouette?.let { c -> SolidColor(c) } ?: it, alpha = a) }
                    if (shape.stroke != null && shape.width > 0f) drawPath(
                        shape.path, silhouette?.let { c -> SolidColor(c) } ?: shape.stroke, alpha = a,
                        style = Stroke(shape.width, cap = shape.cap, join = shape.join)
                    )
                }
            }
        }
    }
}

object ArtLibrary {
    private var raw: Map<String, JSONObject>? = null
    private val cache = ConcurrentHashMap<String, Art>()

    /** Cambia cuando terminan de leerse los archivos, para que las vistas se repinten. */
    val ready = mutableStateOf(false)

    @Synchronized
    fun load(context: Context) {
        if (raw != null) return
        val map = HashMap<String, JSONObject>()
        val assets = context.applicationContext.assets
        assets.list("").orEmpty().filter { it.startsWith("art_") && it.endsWith(".json") }.forEach { file ->
            runCatching {
                val root = JSONObject(assets.open(file).bufferedReader().use { it.readText() })
                root.keys().forEach { key -> if (!key.startsWith("@")) root.optJSONObject(key)?.let { map[key] = it } }
            }
        }
        raw = map
        ready.value = true
    }

    fun has(id: String): Boolean = raw?.containsKey(id) == true

    fun get(id: String): Art? {
        cache[id]?.let { return it }
        val json = raw?.get(id) ?: return null
        return runCatching { parse(json) }.getOrNull()?.also { cache[id] = it }
    }

    private fun parse(json: JSONObject): Art {
        val palette = json.optJSONObject("pal")
        val list = json.getJSONArray("s")
        val shapes = ArrayList<Any>(list.length())
        for (i in 0 until list.length()) {
            val o = list.getJSONObject(i)
            val path = path(o.optJSONArray("p") ?: continue)
            if (o.optInt("e") == 1) path.fillType = PathFillType.EvenOdd
            shapes.add(
                ArtShape(
                    path, paint(o.opt("f"), palette), paint(o.opt("k"), palette), o.optDouble("w", 0.0).toFloat(),
                    when (o.optInt("c")) { 1 -> StrokeCap.Round; 2 -> StrokeCap.Square; else -> StrokeCap.Butt },
                    when (o.optInt("j")) { 1 -> StrokeJoin.Round; 2 -> StrokeJoin.Bevel; else -> StrokeJoin.Miter },
                    o.optDouble("o", 1.0).toFloat(), blinkOnly = o.optInt("g") == 2
                )
            )
        }
        return Art(json.getDouble("w").toFloat(), json.getDouble("h").toFloat(), shapes)
    }

    private fun path(n: JSONArray): Path {
        val p = Path()
        fun f(i: Int) = n.getDouble(i).toFloat()
        var i = 0
        while (i < n.length()) {
            when (n.getInt(i)) {
                0 -> { p.moveTo(f(i + 1), f(i + 2)); i += 3 }
                1 -> { p.lineTo(f(i + 1), f(i + 2)); i += 3 }
                2 -> { p.cubicTo(f(i + 1), f(i + 2), f(i + 3), f(i + 4), f(i + 5), f(i + 6)); i += 7 }
                3 -> { p.close(); i += 1 }
                else -> return p
            }
        }
        return p
    }

    /** "#RRGGBB[AA]", "$ranura" de la paleta, ["m", a, b, t] mezcla o ["a", color, opacidad]. */
    private fun color(value: Any?, palette: JSONObject?, depth: Int = 0): Color? {
        if (depth > 8) return null
        if (value is String) {
            if (value.startsWith("$")) return color(palette?.opt(value.drop(1)), palette, depth + 1)
            val hex = value.removePrefix("#")
            val v = hex.toLongOrNull(16) ?: return null
            return if (hex.length == 8) Color(((v shr 8) and 0xFFFFFF) or ((v and 0xFF) shl 24))
            else Color(0xFF000000 or v)
        }
        if (value is JSONArray && value.length() >= 3) {
            if (value.optString(0) == "m") {
                val a = color(value.opt(1), palette, depth + 1) ?: return null
                val b = color(value.opt(2), palette, depth + 1) ?: return null
                return androidx.compose.ui.graphics.lerp(a, b, value.optDouble(3).toFloat())
            }
            if (value.optString(0) == "a") {
                val base = color(value.opt(1), palette, depth + 1) ?: return null
                return base.copy(alpha = base.alpha * value.optDouble(2).toFloat())
            }
        }
        return null
    }

    private fun paint(value: Any?, palette: JSONObject?): Brush? {
        if (value is JSONObject) {
            val stopsJson = value.optJSONArray("st") ?: return null
            val p = value.optJSONArray("p") ?: return null
            val stops = (0 until stopsJson.length()).mapNotNull { i ->
                val pair = stopsJson.getJSONArray(i)
                color(pair.opt(1), palette)?.let { pair.getDouble(0).toFloat() to it }
            }
            if (stops.size < 2) return stops.firstOrNull()?.let { SolidColor(it.second) }
            val arr = stops.toTypedArray()
            fun f(i: Int) = p.getDouble(i).toFloat()
            return if (value.optString("t") == "l") Brush.linearGradient(*arr, start = Offset(f(0), f(1)), end = Offset(f(2), f(3)))
            else Brush.radialGradient(*arr, center = Offset(f(0), f(1)), radius = f(2).coerceAtLeast(0.1f))
        }
        return color(value, palette)?.let { SolidColor(it) }
    }
}

/**
 * Un dibujo por su nombre. [silhouette] lo pinta de un solo color (piezas que aún no tienes).
 * Mientras se leen los archivos (solo la primera vez) no pinta nada.
 */
@Composable
fun ArtImage(id: String, modifier: Modifier = Modifier, silhouette: Color? = null) {
    val context = LocalContext.current
    val ready by ArtLibrary.ready
    LaunchedEffect(Unit) {
        if (!ArtLibrary.ready.value) kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { ArtLibrary.load(context) }
    }
    val art = if (ready) ArtLibrary.get(id) else null
    Canvas(modifier) { art?.draw(this, silhouette) }
}
