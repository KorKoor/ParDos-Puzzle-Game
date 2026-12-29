package com.korkoor.pardos.ui.newyear

import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import com.korkoor.pardos.i18n.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.korkoor.pardos.data.local.LocalDay
import com.korkoor.pardos.data.local.NewYearStore
import com.korkoor.pardos.data.local.ProfileManager
import com.korkoor.pardos.domain.events.NewYear
import com.korkoor.pardos.domain.retention.Civil
import com.korkoor.pardos.ui.design.InkSecondary
import com.korkoor.pardos.ui.design.Navy
import com.korkoor.pardos.ui.rewards.CardDialog
import com.korkoor.pardos.ui.rewards.DialogButton
import kotlinx.coroutines.delay

private val Night = Color(0xFF0B1030)
private val NightSoft = Color(0xFF232C66)
private val Gilt = Color(0xFFF1C95A)
private val GiltDeep = Color(0xFFA87A1F)

/** Milisegundos hasta la medianoche que estrena el año (0 si ya llegó). */
private fun millisToNewYear(): Long {
    val today = LocalDay.today()
    val target = Civil.toEpochDay(NewYear.celebratedYear(today), 1, 1)
    if (today >= target) return 0L
    val now = java.util.Calendar.getInstance()
    val sinceMidnight = (now.get(java.util.Calendar.HOUR_OF_DAY) * 3_600L + now.get(java.util.Calendar.MINUTE) * 60L + now.get(java.util.Calendar.SECOND)) * 1_000L
    return (target - today) * 86_400_000L - sinceMidnight
}

private fun countdownText(ms: Long, year: Int): String {
    if (ms <= 0) return "¡Feliz $year!"
    val s = ms / 1000
    val days = s / 86_400
    val clock = "%02d:%02d:%02d".format((s % 86_400) / 3600, (s % 3600) / 60, s % 60)
    return if (days > 0) "Faltan $days d $clock" else "Faltan $clock"
}

/** Tarjeta del menú: cuenta atrás, avance de las 12 campanadas y el resumen del año. */
@Composable
fun NewYearCard(allowGift: Boolean, onChanged: () -> Unit) {
    val context = LocalContext.current
    val store = remember { NewYearStore(context) }
    if (!store.active) return
    var version by remember { mutableIntStateOf(0) }
    var showBells by remember { mutableStateOf(false) }
    var showRecap by remember { mutableStateOf(false) }
    var showGift by remember { mutableStateOf(!store.giftClaimed) }
    var left by remember { mutableLongStateOf(millisToNewYear()) }
    LaunchedEffect(Unit) { while (true) { left = millisToNewYear(); delay(1000) } }

    val done = remember(version, showBells) { store.claimedCount() }
    val ready = remember(version, showBells) { store.claimableCount() }
    val shape = RoundedCornerShape(26.dp)
    val clock = rememberPartyClock()

    Box(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape)
            .background(Brush.verticalGradient(listOf(Night, NightSoft)))
            .border(1.5.dp, Brush.linearGradient(listOf(Gilt, GiltDeep, Gilt)), shape)
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawFireworks(clock.value, bursts = 2, alpha = 0.55f, ceiling = 0.35f)
            drawConfetti(clock.value, pieces = 12, alpha = 0.5f)
        }
        Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("AÑO NUEVO ${store.year}", fontSize = 11.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 3.sp)
            Spacer(Modifier.height(2.dp))
            Text(countdownText(left, store.year), fontSize = 24.sp, fontWeight = FontWeight.Black, color = Color.White)
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in 1..12) Box(Modifier.size(14.dp).clip(CircleShape).background(if (i <= done) Gilt else Color.White.copy(alpha = 0.18f)))
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PartyButton(if (ready > 0) "Cobrar ($ready)" else "12 campanadas", gold = true, Modifier.weight(1f)) { showBells = true }
                PartyButton("Mi ${store.year - 1}", gold = false, Modifier.weight(1f)) { showRecap = true }
            }
        }
    }

    if (showGift && allowGift) NewYearGiftDialog(store) { showGift = false; version++; onChanged() }
    else {
        if (showBells) TwelveBellsDialog(store, onClaim = { version++; onChanged() }) { showBells = false }
        if (showRecap) YearRecapDialog(store) { showRecap = false }
    }
}

@Composable
private fun PartyButton(text: String, gold: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Box(
        modifier.clip(shape)
            .background(if (gold) Brush.verticalGradient(listOf(Color(0xFFFFE79A), Gilt, GiltDeep)) else Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.2f), Color.White.copy(alpha = 0.1f))))
            .clickable(onClick = onClick).padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.Black, color = if (gold) Color(0xFF3A2806) else Color.White, maxLines = 1)
    }
}

@Composable
private fun NewYearGiftDialog(store: NewYearStore, onDone: () -> Unit) {
    CardDialog(onDone) {
        Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(20.dp)).background(Brush.verticalGradient(listOf(Night, NightSoft)))) {
            FireworksOverlay(Modifier.matchParentSize(), bursts = 3)
            Text("${store.year}", fontSize = 46.sp, fontWeight = FontWeight.Black, color = Gilt, modifier = Modifier.align(Alignment.Center))
        }
        Spacer(Modifier.height(12.dp))
        Text("¡Qué bueno verte!", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Navy, textAlign = TextAlign.Center)
        Text(
            "Tu regalo de año nuevo: ${NewYear.giftCoins(LocalDay.today())} monedas, ${NewYear.GIFT_GEMS} gemas y un cofre épico.",
            fontSize = 13.sp, color = InkSecondary, textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        DialogButton("Recibir mi regalo", GiltDeep) {
            store.claimGift()
            com.korkoor.pardos.audio.GameAudio.play(com.korkoor.pardos.audio.Sfx.WIN_BIG)
            onDone()
        }
    }
}

@Composable
private fun TwelveBellsDialog(store: NewYearStore, onClaim: () -> Unit, onDismiss: () -> Unit) {
    var version by remember { mutableIntStateOf(0) }
    val progress = remember(version) { store.progress() }
    CardDialog(onDismiss) {
        Text("LAS 12 CAMPANADAS", fontSize = 12.sp, fontWeight = FontWeight.Black, color = GiltDeep, letterSpacing = 2.sp)
        Text("Cumple las doce y llévate la skin Nochevieja", fontSize = 12.sp, color = InkSecondary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(10.dp))
        Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            NewYear.bells.forEach { bell ->
                val claimed = remember(version) { store.claimed(bell.number) }
                val ready = !claimed && bell.done(progress)
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .background(if (ready) Gilt.copy(alpha = 0.22f) else Navy.copy(alpha = 0.05f))
                        .clickable(enabled = ready) { if (store.claim(bell.number)) {
                            com.korkoor.pardos.audio.GameAudio.play(if (bell.number == 12) com.korkoor.pardos.audio.Sfx.WIN_BIG else com.korkoor.pardos.audio.Sfx.CLAIM)
                            version++; onClaim()
                        } }
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape).background(if (claimed) GiltDeep else if (ready) Gilt else Navy.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (claimed) com.korkoor.pardos.ui.art.ArtImage("cozy.star", Modifier.size(26.dp))
                        else Text("${bell.number}", fontSize = 13.sp, fontWeight = FontWeight.Black, color = if (ready) Color.White else Navy)
                    }
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(bell.title, fontSize = 13.sp, fontWeight = FontWeight.Black, color = Navy)
                        Text(
                            "${bell.value(progress)}/${bell.target}  ·  ${bell.coins} monedas + ${bell.gems} ◆" +
                                when { bell.number == 12 -> " + 2 cofres + skin"; bell.epicChests > 0 -> " + cofre épico"; else -> "" },
                            fontSize = 11.sp, color = InkSecondary
                        )
                    }
                    if (ready) Text("COBRAR", fontSize = 11.sp, fontWeight = FontWeight.Black, color = GiltDeep)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        DialogButton("Cerrar", Navy.copy(alpha = 0.7f), onClick = onDismiss)
    }
}

@Composable
private fun YearRecapDialog(store: NewYearStore, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val year = store.year - 1
    val totals = remember { store.campaignTotals() }
    val profile = remember { ProfileManager(context).getProfile() }
    val best = remember { context.getSharedPreferences("pardos_profile", android.content.Context.MODE_PRIVATE).getInt("best_streak", 0) }
    CardDialog(onDismiss) {
        Text("TU $year EN PARDOS", fontSize = 12.sp, fontWeight = FontWeight.Black, color = GiltDeep, letterSpacing = 2.sp)
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(Brush.verticalGradient(listOf(Night, NightSoft))).padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RecapLine("${totals.first}", "niveles superados")
            RecapLine("${totals.second}", "estrellas")
            RecapLine("${profile.playerLevel}", "nivel de jugador")
            RecapLine("$best", "días en tu mejor racha")
        }
        Spacer(Modifier.height(14.dp))
        DialogButton("Compartir", GiltDeep) {
            val text = NewYear.recapText(year, totals.first, totals.second, profile.playerLevel, best)
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, com.korkoor.pardos.i18n.tr(text))
            context.startActivity(Intent.createChooser(send, "Compartir"))
        }
        Spacer(Modifier.height(8.dp))
        DialogButton("Cerrar", Navy.copy(alpha = 0.7f), onClick = onDismiss)
    }
}

@Composable
private fun RecapLine(value: String, label: String) {
    Text(value, fontSize = 30.sp, fontWeight = FontWeight.Black, color = Gilt)
    Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.7f))
    Spacer(Modifier.height(6.dp))
}
