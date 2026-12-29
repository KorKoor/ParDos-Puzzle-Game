package com.korkoor.pardos.ui.garden

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.korkoor.pardos.audio.GameAudio
import com.korkoor.pardos.audio.Sfx
import com.korkoor.pardos.data.local.GardenStore
import com.korkoor.pardos.data.local.RetentionManager
import com.korkoor.pardos.domain.garden.Companion
import com.korkoor.pardos.domain.garden.Garden
import com.korkoor.pardos.domain.garden.StoryPage
import com.korkoor.pardos.domain.level.Guardians
import com.korkoor.pardos.ui.art.ArtImage
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.sin

private val Deep = Color(0xFF12332F)
private val DeepSoft = Color(0xFF1F5146)
private val Gilt = Color(0xFFF1C95A)

/** Fuera de la composición para que siga abierto al girar el teléfono. */
private object GardenUi { val open = mutableStateOf(false) }

/** Tarjeta del menú que abre el jardín. */
@Composable
fun GardenCard() {
    val context = LocalContext.current
    var open by GardenUi.open
    val store = remember { GardenStore(context) }
    val seeds = remember(open) { store.recovered.size }
    val fresh = remember(open) { Garden.openPages(seeds).any { it.seeds > store.readUpTo } }
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Deep, DeepSoft)))
            .border(1.5.dp, Gilt.copy(alpha = 0.55f), shape)
            .clickable { GameAudio.play(Sfx.UI_POPUP); open = true }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Color(0xFFDDF3D8)), contentAlignment = Alignment.Center) {
            ArtImage("prop.cherry_a", Modifier.size(40.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (fresh) "HAY HISTORIA NUEVA" else "TU JARDÍN", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
            Text("El Jardín y los Guardianes", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Semillas recuperadas: $seeds de ${Guardians.names.toSet().size}", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
        }
        Text("›", fontSize = 26.sp, color = Color.White.copy(alpha = 0.6f))
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            GardenScreen { open = false }
        }
    }
}

@Composable
private fun GardenScreen(onClose: () -> Unit) {
    val context = LocalContext.current
    val store = remember { GardenStore(context) }
    val stars = remember { RetentionManager(context).playerStats().totalStars }
    val recovered = remember { store.recovered.toList().sorted() }
    val seeds = recovered.size
    var companion by remember { mutableStateOf(store.companion) }
    var speaking by remember { mutableStateOf<Pair<String, String>?>(null) }
    var page by remember { mutableStateOf(Garden.openPages(seeds).firstOrNull { it.seeds > store.readUpTo }) }
    BackHandler { onClose() }

    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Deep, DeepSoft))).systemBarsPadding()) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                        Text("‹", fontSize = 26.sp, color = Color.White)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Tu jardín", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text("$stars estrellas · $seeds semillas", fontSize = 12.sp, color = Gilt)
                    }
                    Box(
                        Modifier.clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f))
                            .clickable { GameAudio.play(Sfx.UI_POPUP); page = Garden.openPages(seeds).last() }.padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ArtImage("mega.story", Modifier.size(20.dp))
                            Text("  Historia", fontSize = 12.sp, fontWeight = FontWeight.Black, color = Color.White)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Scene(stars, recovered) { name ->
                    GameAudio.mergeNote(2 + name.length % 7)
                    speaking = name to Garden.thanksOf(name)
                }
                Spacer(Modifier.height(10.dp))
                val line = speaking
                Text(
                    when {
                        line != null -> "${line.first}: «${line.second}»"
                        seeds == 0 -> "Vence a un guardián en la Expedición (tablero 3) y vendrá a vivir aquí."
                        else -> "Toca a un guardián para saludarlo."
                    },
                    fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Garden.next(stars)?.let { next ->
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.1f)).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ArtImage(next.art, Modifier.size(44.dp), silhouette = Color.White.copy(alpha = 0.35f))
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Sigue: ${next.name}", fontSize = 14.sp, fontWeight = FontWeight.Black, color = Color.White)
                            Text("Faltan ${next.stars - stars} estrellas de la campaña", fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Text("COMPAÑEROS", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
                Text("El que elijas te acompaña desde tu próxima expedición.", fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f))
                Companion.entries.forEach { c ->
                    CompanionRow(c, seeds, store.bond(c), c == companion) {
                        GameAudio.play(Sfx.CLAIM)
                        store.companion = c
                        companion = c
                        speaking = c.title to c.line
                    }
                }
            }
        }
        page?.let { p ->
            StoryOverlay(p, seeds, onPick = { page = it }) {
                store.readUpTo = maxOf(store.readUpTo, Garden.openPages(seeds).last().seeds)
                page = null
            }
        }
    }
}

/** El paisaje: cielo según la hora, colinas, los adornos ya abiertos y los guardianes paseando. */
@Composable
private fun Scene(stars: Int, guardians: List<String>, onTap: (String) -> Unit) {
    val hour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val night = hour < 7 || hour >= 19
    val loop = rememberInfiniteTransition(label = "garden")
    val t by loop.animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart), label = "bob")
    BoxWithConstraints(
        Modifier.fillMaxWidth().aspectRatio(0.95f).clip(RoundedCornerShape(26.dp)).border(2.dp, Gilt.copy(alpha = 0.6f), RoundedCornerShape(26.dp))
    ) {
        val w = maxWidth
        val h = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.verticalGradient(if (night) listOf(Color(0xFF101A45), Color(0xFF3B4B8C)) else listOf(Color(0xFF9ED7F5), Color(0xFFEAF8FF))))
            val sun = Offset(size.width * 0.82f, size.height * 0.14f)
            drawCircle(Brush.radialGradient(listOf((if (night) Color(0xFFF4F1DD) else Color(0xFFFFE58A)).copy(alpha = 0.6f), Color.Transparent), sun, size.width * 0.18f), size.width * 0.18f, sun)
            drawCircle(if (night) Color(0xFFF4F1DD) else Color(0xFFFFD54F), size.width * 0.065f, sun)
            if (night) for (i in 0 until 28) {
                val x = (i * 73 % 100) / 100f * size.width
                val y = (i * 41 % 45) / 100f * size.height
                val a = 0.35f + 0.55f * ((sin((t * 2 * PI + i).toFloat()) + 1f) / 2f)
                drawCircle(Color.White.copy(alpha = a), size.width * 0.005f, Offset(x, y))
            }
            drawOval(if (night) Color(0xFF2C5C55) else Color(0xFFA8DC8E), Offset(-size.width * 0.4f, size.height * 0.40f), Size(size.width * 1.2f, size.height * 0.5f))
            drawOval(if (night) Color(0xFF25504A) else Color(0xFF93D07D), Offset(size.width * 0.3f, size.height * 0.44f), Size(size.width * 1.2f, size.height * 0.5f))
            drawRect(
                Brush.verticalGradient(if (night) listOf(Color(0xFF2F6B4F), Color(0xFF1C4434)) else listOf(Color(0xFF7FC768), Color(0xFF58A44F)), size.height * 0.62f, size.height),
                Offset(0f, size.height * 0.62f), Size(size.width, size.height * 0.38f)
            )
        }
        Garden.unlocked(stars).forEach { item ->
            val spot = spots[item.art] ?: return@forEach
            ArtImage(item.art, Modifier.offset(w * spot[0] - w * spot[2] / 2f, h * spot[1] - w * spot[2] / 2f).size(w * spot[2]))
        }
        guardians.take(places.size).forEachIndexed { i, name ->
            val (x, y) = places[i]
            val bob = sin((t * 2 * PI + i * 0.9).toFloat()) * 0.008f
            ArtImage(
                Garden.guardianArt(name),
                Modifier.offset(w * x - w * 0.075f, h * (y + bob) - w * 0.075f).size(w * 0.15f).clickable { onTap(name) }
            )
        }
        if (guardians.size > places.size) Text(
            "+${guardians.size - places.size}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(10.dp).clip(RoundedCornerShape(10.dp)).background(Color(0x88000000)).padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/** Dónde va cada adorno: centro x, centro y y tamaño, en fracciones del paisaje (de atrás hacia delante). */
private val spots: Map<String, FloatArray> = mapOf(
    "prop.pines_a" to floatArrayOf(0.14f, 0.45f, 0.34f),
    "prop.cherry_a" to floatArrayOf(0.74f, 0.50f, 0.40f),
    "prop.bamboo_a" to floatArrayOf(0.92f, 0.60f, 0.26f),
    "prop.lanterns_a" to floatArrayOf(0.34f, 0.24f, 0.36f),
    "prop.river_a" to floatArrayOf(0.50f, 0.66f, 0.62f),
    "prop.fence" to floatArrayOf(0.20f, 0.64f, 0.30f),
    "prop.lamp_post" to floatArrayOf(0.46f, 0.55f, 0.20f),
    "prop.signpost" to floatArrayOf(0.08f, 0.74f, 0.16f),
    "prop.bush_a" to floatArrayOf(0.30f, 0.76f, 0.20f),
    "prop.stump" to floatArrayOf(0.66f, 0.80f, 0.16f),
    "prop.rock_a" to floatArrayOf(0.86f, 0.86f, 0.18f),
    "prop.mushroom" to floatArrayOf(0.14f, 0.90f, 0.13f),
    "prop.flower_a" to floatArrayOf(0.46f, 0.92f, 0.18f),
    "prop.firefly" to floatArrayOf(0.60f, 0.40f, 0.22f)
)

private val places: List<Pair<Float, Float>> = listOf(
    0.56f to 0.80f, 0.24f to 0.86f, 0.76f to 0.70f, 0.40f to 0.70f, 0.90f to 0.76f, 0.10f to 0.60f,
    0.66f to 0.92f, 0.34f to 0.93f, 0.62f to 0.62f, 0.17f to 0.73f, 0.83f to 0.94f, 0.50f to 0.67f
)

@Composable
private fun CompanionRow(c: Companion, seeds: Int, bond: Int, selected: Boolean, onPick: () -> Unit) {
    val owned = seeds >= c.needs
    val shape = RoundedCornerShape(18.dp)
    Row(
        Modifier.fillMaxWidth().padding(top = 8.dp).clip(shape)
            .background(Color.White.copy(alpha = if (selected) 0.2f else 0.08f))
            .border(if (selected) 2.dp else 1.dp, if (selected) Gilt else Color.White.copy(alpha = 0.15f), shape)
            .clickable(enabled = owned, onClick = onPick).padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtImage(c.art, Modifier.size(52.dp), silhouette = if (owned) null else Color.Black.copy(alpha = 0.45f))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(if (owned) c.title else "Aún dormido", fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(if (owned) c.ability else "Recupera ${c.needs} semillas", fontSize = 12.sp, color = Color.White.copy(alpha = 0.65f))
        }
        if (owned) Column(horizontalAlignment = Alignment.End) {
            if (selected) Text("CONTIGO", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Gilt)
            Row(horizontalArrangement = Arrangement.spacedBy(1.dp)) { repeat(bond) { ArtImage("cozy.heart", Modifier.size(14.dp)) } }
        }
    }
}

@Composable
private fun StoryOverlay(p: StoryPage, seeds: Int, onPick: (StoryPage) -> Unit, onClose: () -> Unit) {
    val pages = Garden.openPages(seeds)
    val index = pages.indexOf(p)
    Box(Modifier.fillMaxSize().background(Color(0xF70B201D)).clickable(enabled = false) {}, contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 460.dp).padding(22.dp).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            ArtImage(if (p.seeds == 0) "prop.dead_forest_a" else "prop.cherry_a", Modifier.size(150.dp))
            Text("CAPÍTULO ${index + 1} DE ${Garden.story.size}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
            Text(p.title, fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(p.text, fontSize = 15.sp, lineHeight = 22.sp, color = Color.White.copy(alpha = 0.85f), textAlign = TextAlign.Center)
            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (index > 0) StoryButton("Anterior", false) { onPick(pages[index - 1]) }
                if (index < pages.lastIndex) StoryButton("Siguiente", true) { onPick(pages[index + 1]) }
                else StoryButton("Al jardín", true, onClose)
            }
        }
    }
}

@Composable
private fun StoryButton(label: String, main: Boolean, onClick: () -> Unit) {
    Box(
        Modifier.clip(RoundedCornerShape(16.dp)).background(if (main) Gilt else Color.White.copy(alpha = 0.14f))
            .clickable { GameAudio.play(Sfx.CARD_FLIP); onClick() }.padding(horizontal = 24.dp, vertical = 13.dp)
    ) {
        Text(label, fontSize = 14.sp, fontWeight = FontWeight.Black, color = if (main) Deep else Color.White)
    }
}
