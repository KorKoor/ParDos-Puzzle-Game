package com.korkoor.pardos.ui.pantheon

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.korkoor.pardos.audio.GameAudio
import com.korkoor.pardos.audio.Sfx
import com.korkoor.pardos.data.local.LevelProgressStore
import com.korkoor.pardos.data.local.PantheonStore
import com.korkoor.pardos.domain.garden.Garden
import com.korkoor.pardos.domain.level.Pantheon
import com.korkoor.pardos.domain.model.GameMode
import com.korkoor.pardos.ui.art.ArtImage

private val Night = Color(0xFF1C0F33)
private val Plum = Color(0xFF3A2066)
private val Gilt = Color(0xFFF1C95A)

private object PantheonUi { val open = mutableStateOf(false) }

/** Tarjeta del menú: 60 jefes en 12 salas. Se abre al llegar al nivel 30 de la campaña. */
@Composable
fun PantheonCard(onPlay: (Int) -> Unit) {
    val context = LocalContext.current
    var open by PantheonUi.open
    val store = remember { PantheonStore(context) }
    val allowed = remember {
        val levels = LevelProgressStore(context.getSharedPreferences("pardos_storage", android.content.Context.MODE_PRIVATE))
        (Pantheon.MIN_CAMPAIGN_LEVEL - 1..Pantheon.MIN_CAMPAIGN_LEVEL + 3).any { levels.starsFor(GameMode.CLASICO, it) > 0 }
    }
    val beaten = remember(open) { store.beaten }
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Night, Plum)))
            .border(1.5.dp, Gilt.copy(alpha = 0.55f), shape)
            .clickable(enabled = allowed) { GameAudio.play(Sfx.UI_POPUP); open = true }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            ArtImage("cozy.crown", Modifier.size(34.dp), silhouette = if (allowed) null else Color.White.copy(alpha = 0.3f))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("PANTEÓN", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
            Text("60 jefes en 12 salas", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(
                if (allowed) "Vencidos: $beaten de ${Pantheon.TOTAL}" else "Se abre al llegar al nivel ${Pantheon.MIN_CAMPAIGN_LEVEL}",
                fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f)
            )
        }
        if (allowed) Text("›", fontSize = 26.sp, color = Color.White.copy(alpha = 0.6f))
    }
    if (open) {
        Dialog(onDismissRequest = { open = false }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            PantheonScreen(store, onClose = { open = false }) { level ->
                open = false
                onPlay(level)
            }
        }
    }
}

@Composable
private fun PantheonScreen(store: PantheonStore, onClose: () -> Unit, onPlay: (Int) -> Unit) {
    BackHandler { onClose() }
    // Abre la lista en la sala donde toca pelear
    val current = remember { Pantheon.bosses.firstOrNull { store.stars(it.id) == 0 }?.room ?: 0 }
    val list = rememberLazyListState(current)
    var chosen by remember { mutableStateOf<Pantheon.Boss?>(null) }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Plum))).systemBarsPadding()) {
        Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onClose), contentAlignment = Alignment.Center) {
                    Text("‹", fontSize = 26.sp, color = Color.White)
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text("El Panteón", fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White)
                    Text("Vencidos: ${store.beaten} de ${Pantheon.TOTAL}", fontSize = 12.sp, color = Gilt)
                }
            }
            LazyColumn(Modifier.widthIn(max = 560.dp).fillMaxWidth().weight(1f), state = list) {
                items(Pantheon.rooms, key = { it.index }) { room ->
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp).clip(RoundedCornerShape(22.dp))
                            .background(Color.White.copy(alpha = 0.07f)).padding(12.dp)
                    ) {
                        Text("SALA ${room.index + 1}", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
                        Text(room.name, fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Spacer(Modifier.height(8.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            room.bosses.forEach { boss ->
                                BossBadge(boss, store.stars(boss.id), store.unlocked(boss), Modifier.weight(1f)) {
                                    GameAudio.play(Sfx.BOSS_INTRO)
                                    chosen = boss
                                }
                            }
                        }
                    }
                }
            }
        }
        chosen?.let { boss ->
            Box(Modifier.fillMaxSize().background(Color(0xE6120A24)).clickable { chosen = null }, contentAlignment = Alignment.Center) {
                Column(Modifier.widthIn(max = 420.dp).padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    ArtImage(Garden.guardianArt(boss.name), Modifier.size(140.dp))
                    Text(boss.name, fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text("«${boss.taunt}»", fontSize = 14.sp, color = Gilt, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (store.stars(boss.id) > 0) "Ya vencido: puedes mejorar tus estrellas"
                        else "Premio: ${Pantheon.coinsFor(boss)} monedas y ${Pantheon.gemsFor(boss)} gemas" + if (boss.isRoomBoss) " y un cofre" else "",
                        fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f), textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Gilt).clickable { onPlay(boss.id) }.padding(15.dp),
                        contentAlignment = Alignment.Center
                    ) { Text("¡A pelear!", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Night) }
                }
            }
        }
    }
}

@Composable
private fun BossBadge(boss: Pantheon.Boss, stars: Int, open: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(enabled = open, onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(52.dp).clip(CircleShape)
                .background(Color.White.copy(alpha = if (open) 0.14f else 0.05f))
                .border(if (boss.isRoomBoss) 2.dp else 1.dp, if (boss.isRoomBoss) Gilt else Color.White.copy(alpha = 0.2f), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            ArtImage(Garden.guardianArt(boss.name), Modifier.size(44.dp), silhouette = if (open) null else Color.Black.copy(alpha = 0.55f))
        }
        Row(Modifier.height(16.dp).padding(top = 3.dp)) { repeat(stars) { ArtImage("cozy.star", Modifier.size(13.dp)) } }
    }
}
