package com.korkoor.pardos.ui.expedition

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.korkoor.pardos.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.korkoor.pardos.audio.GameAudio
import com.korkoor.pardos.audio.Sfx
import com.korkoor.pardos.data.local.EconomyManager
import com.korkoor.pardos.data.local.GardenStore
import com.korkoor.pardos.domain.garden.Garden
import com.korkoor.pardos.domain.level.Guardians
import com.korkoor.pardos.ui.art.ArtImage
import com.korkoor.pardos.ui.board.SpecialBoard
import com.korkoor.pardos.domain.expedition.ExKind
import com.korkoor.pardos.domain.expedition.ExStatus
import com.korkoor.pardos.domain.expedition.ExTile
import com.korkoor.pardos.domain.expedition.Expedition
import com.korkoor.pardos.domain.expedition.ExpeditionState
import com.korkoor.pardos.domain.logic.Direction

private val Deep = Color(0xFF14102E)
private val DeepSoft = Color(0xFF2C2356)
private val Gilt = Color(0xFFF1C95A)

/** Sonidos de una jugada: el roce, el arpegio de las fusiones, las explosiones, el hielo y el final del tablero. */
private fun playMove(dir: Direction, before: ExpeditionState, after: ExpeditionState) {
    GameAudio.swipe(dir)
    val merged = after.tiles.filter { it.merged }.map { it.value }
    GameAudio.merges(merged, merged.size)
    if (after.tiles.count { it.kind == ExKind.BOMB } < before.tiles.count { it.kind == ExKind.BOMB }) GameAudio.play(Sfx.BOARD_CLEAR)
    if (after.tiles.count { it.kind == ExKind.ICE } > before.tiles.count { it.kind == ExKind.ICE }) GameAudio.play(Sfx.FREEZE)
    else if (before.isBoss && after.moves % Expedition.ATTACK_EVERY == 0) GameAudio.play(Sfx.BOSS_PHASE)
    when (after.status) {
        ExStatus.CHOOSING -> GameAudio.playLater(if (before.isBoss) Sfx.BOSS_WIN else Sfx.WIN, 180)
        ExStatus.LOST -> GameAudio.playLater(Sfx.FAIL, 180)
        else -> Unit
    }
}

/** Guarda la expedición en curso (sobrevive a cerrar la app) y el récord. */
private class ExpeditionStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pardos_expedition", Context.MODE_PRIVATE)
    fun load(): ExpeditionState? = Expedition.decode(prefs.getString("run", null))
    fun save(s: ExpeditionState) = prefs.edit().putString("run", Expedition.encode(s)).apply()
    fun clear() = prefs.edit().remove("run").apply()
    var best: Int
        get() = prefs.getInt("best", 0)
        set(v) = prefs.edit().putInt("best", v).apply()
}

private fun newRun(garden: GardenStore): ExpeditionState =
    Garden.equip(Expedition.start(kotlin.random.Random.nextInt(1, 1_000_000)), garden.companion, garden.bond(garden.companion))

/** Fuera de la composición: al girar el teléfono el menú cambia de diseño y la expedición debe seguir abierta. */
private object ExpeditionUi { val open = mutableStateOf(false) }

/** Tarjeta del menú que abre la expedición. */
@Composable
fun ExpeditionCard(onChanged: () -> Unit) {
    val context = LocalContext.current
    var open by ExpeditionUi.open
    val store = remember { ExpeditionStore(context) }
    val running = remember(open) { store.load() }
    val best = remember(open) { store.best }
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Deep, DeepSoft)))
            .border(1.5.dp, Gilt.copy(alpha = 0.55f), shape)
            .clickable { open = true }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Gilt), contentAlignment = Alignment.Center) {
            ArtImage("cozy.star", Modifier.size(34.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("NUEVO · EXPEDICIÓN", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
            Text(if (running != null) "Seguir en el tablero ${running.stage}" else "Fichas especiales y guardianes", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(if (best > 0) "Tu récord: $best tableros" else "Elige una mejora tras cada tablero", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
        }
        Text("›", fontSize = 26.sp, color = Color.White.copy(alpha = 0.6f))
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            ExpeditionScreen { open = false; onChanged() }
        }
    }
}

@Composable
private fun ExpeditionScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val store = remember { ExpeditionStore(context) }
    val economy = remember { EconomyManager(context) }
    val garden = remember { GardenStore(context) }
    var state by remember { mutableStateOf(store.load() ?: newRun(garden)) }
    var rescued by remember { mutableStateOf<String?>(null) }
    var history by remember { mutableStateOf(emptyList<ExpeditionState>()) }
    BackHandler { onClose() }

    // Se guarda en cada cambio; al perder se paga una sola vez (primero se borra la partida guardada)
    LaunchedEffect(state) {
        if (state.status == ExStatus.LOST) {
            if (store.load() != null) {
                store.clear()
                economy.addCoins(Expedition.payout(state))
                economy.addGems(state.gems)
                if (state.stage - 1 > store.best) store.best = state.stage - 1
            }
        } else store.save(state)
    }

    fun swipe(dir: Direction) {
        val next = Expedition.move(state, dir)
        if (next !== state) {
            history = (history + state).takeLast(12)
            if (next.tiles.any { it.merged } || next.status != ExStatus.PLAYING) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (next.stage != state.stage || next.status != ExStatus.PLAYING) history = emptyList()
            playMove(dir, state, next)
            if (next.status == ExStatus.CHOOSING) {
                garden.addStageTogether()
                rescued = if (state.isBoss && garden.recover(state.guardian)) state.guardian else null
            }
            state = next
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Deep, DeepSoft))).systemBarsPadding()) {
        val wide = maxWidth > maxHeight
        val header: @Composable () -> Unit = {
            ExHeader(state, onClose)
            if (state.isBoss) Guardians.tauntOf(state.guardian)?.let {
                Text("${state.guardian}: «$it»", fontSize = 12.sp, color = Gilt, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
        val controls: @Composable () -> Unit = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExButton("Deshacer (${state.undos})", state.undos > 0 && history.isNotEmpty() && state.status == ExStatus.PLAYING, Modifier.weight(1f)) {
                    val previous = history.last()
                    history = history.dropLast(1)
                    GameAudio.play(Sfx.UNDO)
                    state = previous.copy(undos = state.undos - 1)
                }
                ExButton("Escoba (${state.brooms})", state.brooms > 0 && state.status == ExStatus.PLAYING, Modifier.weight(1f)) {
                    GameAudio.play(Sfx.HAMMER)
                    state = Expedition.broom(state)
                }
            }
        }
        val board: @Composable (Modifier) -> Unit = { modifier ->
            BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
                SpecialBoard(state.tiles, minOf(maxWidth, maxHeight, 520.dp), portals = Expedition.portalsOf(state), fog = state.fog > 0, onSwipe = { swipe(it) })
            }
        }
        if (wide) {
            Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { header(); Spacer(Modifier.height(12.dp)); controls() }
                board(Modifier.weight(1.2f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                header()
                board(Modifier.weight(1f).fillMaxWidth())
                Text("Comodín: duplica · Bomba: limpia · Imán: atrae a su pareja · Fantasma: atraviesa · Hielo, cadena y roca: fusiona al lado", fontSize = 11.sp, color = Color.White.copy(alpha = 0.55f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
                controls()
            }
        }

        if (state.status == ExStatus.CHOOSING) Overlay {
            Text("¡Tablero ${state.stage} superado!", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
            rescued?.let { name ->
                Spacer(Modifier.height(8.dp))
                ArtImage(Garden.guardianArt(name), Modifier.size(72.dp))
                Text("$name vuelve a tu jardín", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Gilt, textAlign = TextAlign.Center)
                Text("«${Garden.thanksOf(name)}»", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f), textAlign = TextAlign.Center)
                Spacer(Modifier.height(8.dp))
            }
            Text("Elige una mejora", fontSize = 13.sp, color = Gilt)
            Spacer(Modifier.height(14.dp))
            state.choices.forEach { perk ->
                val shape = RoundedCornerShape(18.dp)
                Column(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp).clip(shape).background(Color.White.copy(alpha = 0.1f))
                        .border(1.dp, Gilt.copy(alpha = 0.5f), shape).clickable {
                            GameAudio.play(Sfx.CLAIM)
                            val next = Expedition.choose(state, perk)
                            if (next.isBoss) GameAudio.playLater(Sfx.BOSS_INTRO, 250)
                            state = next
                        }.padding(14.dp)
                ) {
                    Text(perk.title + if (state.level(perk) > 0) "  nv ${state.level(perk) + 1}" else "", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text(perk.detail, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
                }
            }
        }
        if (state.status == ExStatus.LOST) Overlay {
            Text("Fin de la expedición", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
            Text("Tableros superados: ${state.stage - 1}", fontSize = 15.sp, color = Gilt, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text("+${Expedition.payout(state)} monedas  ·  +${state.gems} gemas", fontSize = 15.sp, color = Color.White)
            Spacer(Modifier.height(16.dp))
            ExButton("Otra expedición", true, Modifier.fillMaxWidth()) {
                history = emptyList()
                val fresh = newRun(garden)
                store.save(fresh)
                state = fresh
            }
            Spacer(Modifier.height(8.dp))
            ExButton("Volver al menú", true, Modifier.fillMaxWidth(), onClick = onClose)
        }
    }
}

@Composable
private fun ExHeader(s: ExpeditionState, onClose: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                Text("‹", fontSize = 26.sp, color = Color.White)
            }
            Spacer(Modifier.width(12.dp))
            if (s.isBoss) {
                Box(Modifier.size(48.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).border(1.5.dp, Gilt, CircleShape), contentAlignment = Alignment.Center) {
                    ArtImage(Garden.guardianArt(s.guardian), Modifier.size(40.dp))
                }
                Spacer(Modifier.width(10.dp))
            }
            Column(Modifier.weight(1f)) {
                Text("TABLERO ${s.stage}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
                Text(if (s.isBoss) s.guardian else "Forma la ficha ${s.target}", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ArtImage("cozy.heart", Modifier.size(20.dp))
                    Text(" ${s.lives}", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color(0xFFFF7A9C))
                }
                Text("${Expedition.payout(s)} monedas", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
            }
        }
        if (s.isBoss) {
            Spacer(Modifier.height(8.dp))
            val life by animateFloatAsState(s.bossHp.toFloat() / s.bossMax.coerceAtLeast(1), label = "life")
            Box(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f))) {
                Box(Modifier.fillMaxWidth(life.coerceIn(0f, 1f)).fillMaxHeight().background(Brush.horizontalGradient(listOf(Color(0xFFFF5A6E), Color(0xFFFFA23A)))))
            }
            Text(
                "Vida ${s.bossHp}/${s.bossMax} · ${Expedition.nextAttack(s).title} en ${Expedition.ATTACK_EVERY - s.moves % Expedition.ATTACK_EVERY} jugadas",
                fontSize = 11.sp, color = Color.White.copy(alpha = 0.7f)
            )
        }
    }
}

@Composable
internal fun ExButton(text: String, enabled: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.clip(shape)
            .background(if (enabled) Brush.verticalGradient(listOf(Color(0xFFFFE79A), Gilt, Color(0xFFC48A22))) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.1f), Color.White.copy(alpha = 0.1f))))
            .clickable(enabled = enabled, onClick = onClick).padding(vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.Black, color = if (enabled) Color(0xFF3A2806) else Color.White.copy(alpha = 0.4f), maxLines = 1)
    }
}

@Composable
internal fun Overlay(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.72f)).pointerInput(Unit) { detectDragGestures { change, _ -> change.consume() } }, contentAlignment = Alignment.Center) {
        Column(
            Modifier.padding(20.dp).widthIn(max = 420.dp).fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(DeepSoft)
                .border(1.5.dp, Gilt.copy(alpha = 0.6f), RoundedCornerShape(28.dp)).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            content = content
        )
    }
}
