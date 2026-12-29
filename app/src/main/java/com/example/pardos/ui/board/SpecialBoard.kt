package com.korkoor.pardos.ui.board

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.korkoor.pardos.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korkoor.pardos.domain.expedition.ExKind
import com.korkoor.pardos.domain.expedition.ExTile
import com.korkoor.pardos.domain.logic.Direction
import com.korkoor.pardos.ui.art.ArtImage

private val Gilt = Color(0xFFF1C95A)

/**
 * Tablero de las fichas especiales (Expedición, modos y editor). [walls] son casillas que no existen, [portals] las dos
 * casillas conectadas, [star] la casilla objetivo de un acertijo y [fog] tapa los números. Con [onCell] se puede tocar (editor).
 */
@Composable
fun SpecialBoard(
    tiles: List<ExTile>,
    side: Dp,
    size: Int = 4,
    walls: Set<Int> = emptySet(),
    portals: Pair<Int, Int>? = null,
    star: Int? = null,
    fog: Boolean = false,
    onCell: ((Int) -> Unit)? = null,
    onSwipe: (Direction) -> Unit = {}
) {
    val gap = if (size >= 6) 5.dp else 8.dp
    val cell = (side - gap * (size + 1)) / size
    val swipe by rememberUpdatedState(onSwipe)
    val tap by rememberUpdatedState(onCell)
    Box(
        Modifier.size(side).clip(RoundedCornerShape(24.dp)).background(Color.White.copy(alpha = 0.08f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(24.dp))
            .then(
                if (onCell != null) Modifier.pointerInput(size) {
                    detectTapGestures { at ->
                        val unit = this.size.width.toFloat() / size
                        val col = (at.x / unit).toInt().coerceIn(0, size - 1)
                        val row = (at.y / unit).toInt().coerceIn(0, size - 1)
                        tap?.invoke(row * size + col)
                    }
                } else Modifier.pointerInput(Unit) {
                    var x = 0f
                    var y = 0f
                    var used = false
                    detectDragGestures(onDragStart = { x = 0f; y = 0f; used = false }) { change, drag ->
                        change.consume()
                        x += drag.x; y += drag.y
                        // una sola jugada por gesto
                        if (!used && maxOf(kotlin.math.abs(x), kotlin.math.abs(y)) > 24.dp.toPx()) {
                            used = true
                            swipe(
                                if (kotlin.math.abs(x) > kotlin.math.abs(y)) { if (x > 0) Direction.RIGHT else Direction.LEFT }
                                else { if (y > 0) Direction.DOWN else Direction.UP }
                            )
                        }
                    }
                }
            )
    ) {
        fun at(index: Int) = Modifier.offset(gap + (cell + gap) * (index % size), gap + (cell + gap) * (index / size)).size(cell)
        for (index in 0 until size * size) {
            if (index in walls) continue
            Box(at(index).clip(RoundedCornerShape(22)).background(Color.White.copy(alpha = 0.07f)))
        }
        portals?.let { (a, b) ->
            listOf(a to Color(0xFF6FD3FF), b to Color(0xFFFF9BE0)).forEach { (index, color) ->
                Box(at(index), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.size(cell * 0.82f).clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF120A24), color.copy(alpha = 0.85f))))
                            .border(2.dp, color, CircleShape)
                    )
                }
            }
        }
        tiles.sortedBy { it.id }.forEach { tile ->
            key(tile.id) {
                val px by animateDpAsState(gap + (cell + gap) * tile.col, spring(stiffness = 900f), label = "x")
                val py by animateDpAsState(gap + (cell + gap) * tile.row, spring(stiffness = 900f), label = "y")
                SpecialTile(tile, cell, Modifier.offset(px, py), fog)
            }
        }
        // La meta va por encima de las fichas: casi siempre empieza ocupada
        star?.let { index ->
            val taken = tiles.any { it.row * size + it.col == index }
            Box(at(index).border(4.dp, Gilt, RoundedCornerShape(22)), contentAlignment = if (taken) Alignment.TopEnd else Alignment.Center) {
                ArtImage("cozy.star", Modifier.size(cell * if (taken) 0.38f else 0.55f))
            }
        }
    }
}

@Composable
fun SpecialTile(tile: ExTile, size: Dp, modifier: Modifier = Modifier, fog: Boolean = false) {
    var shown by remember { mutableStateOf(!tile.born) }
    LaunchedEffect(Unit) { shown = true }
    val pop by animateFloatAsState(if (!shown) 0.3f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "pop")
    val (top, bottom) = when (tile.kind) {
        ExKind.WILD -> Color(0xFFFFE79A) to Color(0xFFE0A93B)
        ExKind.BOMB -> Color(0xFF5B5F73) to Color(0xFF23263A)
        ExKind.ICE -> Color(0xFFD6F4FF) to Color(0xFF86C8E8)
        ExKind.MAGNET -> Color(0xFFFF8A8A) to Color(0xFFC43B52)
        ExKind.ROCK -> Color(0xFF9A93A8) to Color(0xFF5C556B)
        ExKind.NORMAL, ExKind.CHAIN, ExKind.GHOST -> when (tile.value) {
            2 -> Color(0xFFFFF6E8) to Color(0xFFF2DFC2)
            4 -> Color(0xFFFCE2B6) to Color(0xFFF2CC8F)
            8 -> Color(0xFFF7B98A) to Color(0xFFEE9560)
            16 -> Color(0xFFEB8F78) to Color(0xFFDB6A57)
            32 -> Color(0xFFE07A8F) to Color(0xFFC4506E)
            64 -> Color(0xFFB27BD6) to Color(0xFF8B55B8)
            128 -> Color(0xFF8FC2A8) to Color(0xFF5E9C80)
            256 -> Color(0xFF6FB0D6) to Color(0xFF4478B0)
            512 -> Color(0xFF8A8AF0) to Color(0xFF5555C8)
            else -> Color(0xFFFFD66B) to Color(0xFFC98A1E)
        }
    }
    val dark = tile.kind == ExKind.ICE || tile.kind == ExKind.WILD || ((tile.kind == ExKind.NORMAL || tile.kind == ExKind.CHAIN || tile.kind == ExKind.GHOST) && tile.value <= 4)
    val shape = RoundedCornerShape(if (tile.kind == ExKind.GHOST) 34 else 22)
    val text = if (fog) "?" else "${tile.value}"
    Box(
        modifier.size(size).scale(pop).shadow(if (tile.merged) 10.dp else 3.dp, shape).clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom), startY = 0f), alpha = if (tile.kind == ExKind.GHOST) 0.85f else 1f)
            .border(if (tile.kind == ExKind.ICE || tile.kind == ExKind.GHOST) 3.dp else 1.dp, Color.White.copy(alpha = if (tile.kind == ExKind.ICE || tile.kind == ExKind.GHOST) 0.9f else 0.35f), shape),
        contentAlignment = Alignment.Center
    ) {
        when (tile.kind) {
            ExKind.WILD -> ArtImage("cozy.star", Modifier.size(size * 0.72f))
            ExKind.BOMB -> ArtImage("mega.bomb", Modifier.size(size * 0.84f))
            ExKind.MAGNET -> ArtImage("mega.magnet", Modifier.size(size * 0.82f))
            ExKind.ROCK -> ArtImage("prop.rock_a", Modifier.size(size * 0.92f))
            else -> {
                Text(
                    text,
                    fontSize = (size.value * (if (text.length >= 4) 0.28f else if (text.length == 3) 0.34f else 0.42f)).sp,
                    fontWeight = FontWeight.Black,
                    color = if (dark) Color(0xFF4A3520) else Color.White,
                    maxLines = 1
                )
                if (tile.kind == ExKind.ICE) ArtImage("mega.ice", Modifier.size(size))
                if (tile.kind == ExKind.CHAIN) ArtImage("mega.chain", Modifier.size(size))
                if (tile.kind == ExKind.GHOST) ArtImage("animal.GHOST", Modifier.align(Alignment.TopEnd).size(size * 0.36f))
            }
        }
    }
}
