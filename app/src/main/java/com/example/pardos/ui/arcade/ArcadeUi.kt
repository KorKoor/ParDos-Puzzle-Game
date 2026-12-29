package com.korkoor.pardos.ui.arcade

import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.korkoor.pardos.audio.GameAudio
import com.korkoor.pardos.audio.Sfx
import com.korkoor.pardos.data.local.EconomyManager
import com.korkoor.pardos.domain.arcade.Arcade
import com.korkoor.pardos.domain.arcade.ArcadeMode
import com.korkoor.pardos.domain.arcade.ArcadeState
import com.korkoor.pardos.domain.arcade.ArcadeStatus
import com.korkoor.pardos.domain.arcade.BoardSpec
import com.korkoor.pardos.domain.arcade.DailyProgress
import com.korkoor.pardos.domain.arcade.DailyPuzzles
import com.korkoor.pardos.domain.arcade.LevelCode
import com.korkoor.pardos.domain.arcade.Puzzle
import com.korkoor.pardos.domain.arcade.Shape
import com.korkoor.pardos.domain.expedition.ExKind
import com.korkoor.pardos.domain.expedition.ExTile
import com.korkoor.pardos.domain.logic.Direction
import com.korkoor.pardos.domain.social.ShareText
import com.korkoor.pardos.ui.art.ArtImage
import com.korkoor.pardos.ui.board.SpecialBoard
import com.korkoor.pardos.ui.board.SpecialTile
import com.korkoor.pardos.ui.expedition.ExButton
import com.korkoor.pardos.ui.expedition.Overlay
import kotlinx.coroutines.delay

private val Deep = Color(0xFF14283F)
private val DeepSoft = Color(0xFF24466B)
private val Gilt = Color(0xFFF1C95A)

/** Qué se está viendo dentro de "Modos". */
private sealed interface Page {
    data object Hub : Page
    data object Time : Page
    data object Relax : Page
    data object Puzzles : Page
    data object Daily : Page
    data object Shapes : Page
    data class ShapePlay(val shape: Shape) : Page
    data object Editor : Page
    data class Custom(val spec: BoardSpec) : Page
}

/** Fuera de la composición para que sobreviva al giro del teléfono. */
private object ArcadeUi {
    val open = mutableStateOf(false)
    val page = mutableStateOf<Page>(Page.Hub)
    /** El nivel que se está dibujando en el editor. */
    val draft = mutableStateOf(BoardSpec(4, goal = 64))
}

private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("pardos_arcade", Context.MODE_PRIVATE)

@Composable
fun ArcadeCard(onChanged: () -> Unit) {
    var open by ArcadeUi.open
    val shape = RoundedCornerShape(24.dp)
    Row(
        Modifier.fillMaxWidth().padding(vertical = 6.dp).clip(shape)
            .background(Brush.linearGradient(listOf(Deep, DeepSoft)))
            .border(1.5.dp, Gilt.copy(alpha = 0.55f), shape)
            .clickable { GameAudio.play(Sfx.UI_POPUP); ArcadeUi.page.value = Page.Hub; open = true }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
            ArtImage("cozy.dice", Modifier.size(34.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text("MODOS", fontSize = 10.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp)
            Text("Cinco maneras de jugar", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text("Contrarreloj, acertijos, relax, formas y tus niveles", fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
        }
        Text("›", fontSize = 26.sp, color = Color.White.copy(alpha = 0.6f))
    }
    if (open) {
        val close = { open = false; onChanged() }
        Dialog(onDismissRequest = close, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
            ArcadeRoot(close)
        }
    }
}

@Composable
private fun ArcadeRoot(onClose: () -> Unit) {
    var page by ArcadeUi.page
    val back: () -> Unit = {
        when (page) {
            Page.Hub -> onClose()
            is Page.ShapePlay -> page = Page.Shapes
            is Page.Custom -> page = Page.Editor
            else -> page = Page.Hub
        }
    }
    BackHandler { back() }
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Deep, DeepSoft))).systemBarsPadding()) {
        when (val p = page) {
            Page.Hub -> Hub(back) { page = it }
            Page.Time -> EndlessGame(ArcadeMode.TIME, BoardSpec(4), "Contrarreloj", "time", back)
            Page.Relax -> EndlessGame(ArcadeMode.RELAX, BoardSpec(4), "Relax", "relax", back)
            Page.Puzzles -> PuzzleGame(back)
            Page.Daily -> DailyGame(back)
            Page.Shapes -> ShapeList(back) { page = Page.ShapePlay(it) }
            is Page.ShapePlay -> EndlessGame(ArcadeMode.SHAPE, p.shape.spec, p.shape.title, "shape_${p.shape.name}", back)
            Page.Editor -> Editor(back) { page = Page.Custom(it) }
            is Page.Custom -> EndlessGame(ArcadeMode.CUSTOM, p.spec, "Tu nivel", null, back)
        }
    }
}

@Composable
private fun Header(title: String, subtitle: String, onBack: () -> Unit, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Text("‹", fontSize = 26.sp, color = Color.White)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color.White, maxLines = 1)
            Text(subtitle, fontSize = 12.sp, color = Gilt)
        }
        trailing()
    }
}

/** Lista desplazable centrada, para que en tablets no se estire de lado a lado. */
@Composable
private fun Sheet(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), content = content)
    }
}

@Composable
private fun Option(art: String, title: String, detail: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().padding(top = 10.dp).clip(shape).background(Color.White.copy(alpha = 0.09f))
            .border(1.dp, Color.White.copy(alpha = 0.16f), shape).clickable { GameAudio.play(Sfx.UI_TAP); onClick() }.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ArtImage(art, Modifier.size(52.dp))
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color.White)
            Text(detail, fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
        }
    }
}

@Composable
private fun Hub(onBack: () -> Unit, go: (Page) -> Unit) {
    val context = LocalContext.current
    val store = remember { prefs(context) }
    Sheet {
        Header("Modos", "Partidas cortas, sin tocar tu mapa", onBack)
        Spacer(Modifier.height(6.dp))
        val daily = remember { DailyPuzzles.on(loadDaily(store), today()) }
        Option(
            "cozy.flame", "Acertijos del día",
            if (daily.marks.length >= DailyPuzzles.COUNT) "Hechos por hoy · racha ${daily.streak}" else "Tres para todos, un intento cada uno · racha ${daily.streak}"
        ) { go(Page.Daily) }
        Option("cozy.timer", "Contrarreloj", "60 segundos. Las fusiones grandes dan tiempo. Récord: ${store.getInt("time", 0)}") { go(Page.Time) }
        Option("cozy.bolt", "Un movimiento", "Acertijo ${store.getInt("puzzle", 1)}: un solo deslizamiento") { go(Page.Puzzles) }
        Option("prop.cherry_a", "Relax", "Sin reloj y sin perder. Solo juntar.") { go(Page.Relax) }
        Option("cozy.heart", "Tableros con forma", "Corazón, cruz, anillo, rombo, dos islas y portales") { go(Page.Shapes) }
        Option("cozy.sparkles", "Editor de niveles", "Dibuja un tablero y compártelo con un código") { go(Page.Editor) }
    }
}

@Composable
private fun ShapeList(onBack: () -> Unit, onPick: (Shape) -> Unit) {
    val context = LocalContext.current
    val store = remember { prefs(context) }
    Sheet {
        Header("Tableros con forma", "Forma la ficha meta", onBack)
        Spacer(Modifier.height(6.dp))
        Shape.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEach { shape ->
                    val corner = RoundedCornerShape(20.dp)
                    Column(
                        Modifier.weight(1f).clip(corner).background(Color.White.copy(alpha = 0.09f))
                            .clickable { GameAudio.play(Sfx.UI_TAP); onPick(shape) }.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        SpecialBoard(emptyList(), 110.dp, shape.spec.size, shape.spec.walls, shape.spec.portals, onCell = { onPick(shape) })
                        Text(shape.title, fontSize = 15.sp, fontWeight = FontWeight.Black, color = Color.White)
                        Text(
                            if (store.getBoolean("won_${shape.name}", false)) "Superado · récord ${store.getInt("shape_${shape.name}", 0)}" else "Meta ${shape.goal}",
                            fontSize = 11.sp, color = Gilt
                        )
                    }
                }
            }
        }
    }
}

private fun playSounds(dir: Direction, before: ArcadeState, after: ArcadeState) {
    GameAudio.swipe(dir)
    val merged = after.tiles.filter { it.merged }.map { it.value }
    GameAudio.merges(merged, merged.size)
    if (after.tiles.count { it.kind == ExKind.BOMB } < before.tiles.count { it.kind == ExKind.BOMB }) GameAudio.play(Sfx.BOARD_CLEAR)
    if (after.status == ArcadeStatus.WON) GameAudio.playLater(Sfx.WIN, 180)
    if (after.status == ArcadeStatus.LOST) GameAudio.playLater(Sfx.FAIL, 180)
}

/** Tablero centrado con su cabecera; en horizontal (o tablet) la cabecera va al lado. */
@Composable
private fun GameLayout(header: @Composable () -> Unit, footer: @Composable () -> Unit, board: @Composable (androidx.compose.ui.unit.Dp) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth > maxHeight
        val area: @Composable (Modifier) -> Unit = { modifier ->
            BoxWithConstraints(modifier, contentAlignment = Alignment.Center) { board(minOf(maxWidth, maxHeight, 620.dp)) }
        }
        if (wide) Row(Modifier.fillMaxSize().padding(14.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())) { header(); Spacer(Modifier.height(12.dp)); footer() }
            area(Modifier.weight(1.2f).fillMaxHeight())
        } else Column(Modifier.fillMaxSize().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            header()
            area(Modifier.weight(1f).fillMaxWidth())
            footer()
        }
    }
}

/** Contrarreloj, relax, tableros con forma y niveles propios. */
@Composable
private fun EndlessGame(mode: ArcadeMode, spec: BoardSpec, title: String, recordKey: String?, onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { prefs(context) }
    var run by remember { mutableIntStateOf(0) }
    var state by remember(run) { mutableStateOf(Arcade.start(mode, spec, kotlin.random.Random.nextInt(1, 1_000_000))) }
    var left by remember(run) { mutableLongStateOf(Arcade.TIME_LIMIT_MS) }
    var paid by remember(run) { mutableStateOf<Int?>(null) }
    var record by remember(run) { mutableIntStateOf(recordKey?.let { store.getInt(it, 0) } ?: 0) }
    val timeUp = mode == ArcadeMode.TIME && left <= 0L
    val over = timeUp || state.status != ArcadeStatus.PLAYING

    // El reloj solo corre mientras se juega
    if (mode == ArcadeMode.TIME) LaunchedEffect(run, over) {
        var last = System.currentTimeMillis()
        while (!over) {
            delay(100)
            val now = System.currentTimeMillis()
            left = (left - (now - last).coerceAtMost(500)).coerceAtLeast(0)
            last = now
        }
    }
    LaunchedEffect(over) {
        if (over && paid == null) {
            if (recordKey != null && state.score > record) { store.edit().putInt(recordKey, state.score).apply(); record = state.score }
            if (mode == ArcadeMode.SHAPE && state.status == ArcadeStatus.WON && recordKey != null) {
                store.edit().putBoolean("won_${recordKey.removePrefix("shape_")}", true).apply()
            }
            // Un premio pequeño, para no inflar la economía; los niveles propios no pagan
            val coins = when (mode) {
                ArcadeMode.TIME -> (state.score / 40).coerceAtMost(60)
                ArcadeMode.SHAPE -> if (state.status == ArcadeStatus.WON) 40 else 0
                else -> 0
            }
            if (coins > 0) EconomyManager(context).addCoins(coins)
            paid = coins
        }
    }

    fun swipe(dir: Direction) {
        if (over) return
        val next = Arcade.move(state, dir)
        if (next !== state) {
            playSounds(dir, state, next)
            if (next.bonusMs > 0) left += next.bonusMs
            state = next
        }
    }

    Box(Modifier.fillMaxSize()) {
        GameLayout(
            header = {
                Header(
                    title,
                    when (mode) {
                        ArcadeMode.TIME -> "${(left + 999) / 1000} s · puntos ${state.score}" + if (state.bonusMs > 0) "  +${state.bonusMs / 1000} s" else ""
                        ArcadeMode.RELAX -> "Puntos ${state.score} · sin prisa"
                        else -> "Forma la ficha ${spec.goal.takeIf { it > 0 } ?: "más alta"} · ${state.moves} jugadas"
                    },
                    onBack
                )
            },
            footer = {
                Text(
                    when (mode) {
                        ArcadeMode.TIME -> "Récord: $record · formar 32 o más da segundos"
                        ArcadeMode.RELAX -> "Si el tablero se llena, se despeja solo"
                        else -> if (spec.portals != null) "La ficha que termina en un portal sale por el otro" else "Los huecos cortan el camino de las fichas"
                    },
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                ExButton("Empezar de nuevo", true, Modifier.fillMaxWidth()) { run++ }
            },
            board = { side -> SpecialBoard(state.tiles, side, spec.size, spec.walls, spec.portals, onSwipe = { swipe(it) }) }
        )
        if (over) Overlay {
            Text(
                when { state.status == ArcadeStatus.WON -> "¡Conseguido!"; timeUp -> "¡Se acabó el tiempo!"; else -> "Sin movimientos" },
                fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center
            )
            Text("Puntos: ${state.score}" + if (recordKey != null) " · récord $record" else "", fontSize = 14.sp, color = Gilt)
            paid?.takeIf { it > 0 }?.let { Text("+$it monedas", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold) }
            Spacer(Modifier.height(16.dp))
            ExButton("Otra vez", true, Modifier.fillMaxWidth()) { run++ }
            Spacer(Modifier.height(8.dp))
            ExButton("Volver", true, Modifier.fillMaxWidth(), onClick = onBack)
        }
    }
}

@Composable
private fun PuzzleGame(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { prefs(context) }
    var level by remember { mutableIntStateOf(store.getInt("puzzle", 1)) }
    var attempt by remember { mutableIntStateOf(0) }
    val puzzle: Puzzle = remember(level) { Arcade.puzzle(level) }
    var state by remember(level, attempt) { mutableStateOf(Arcade.start(ArcadeMode.PUZZLE, puzzle.spec, level)) }

    fun swipe(dir: Direction) {
        val next = Arcade.solve(puzzle, state, dir)
        if (next !== state) {
            playSounds(dir, state, next)
            // El premio solo la primera vez que se resuelve cada acertijo
            if (next.status == ArcadeStatus.WON && level >= store.getInt("puzzle", 1)) {
                store.edit().putInt("puzzle", level + 1).apply()
                EconomyManager(context).addCoins(15)
            }
            state = next
        }
    }

    GameLayout(
        header = {
            Header("Acertijo $level", "Forma un ${puzzle.value} en la estrella", onBack)
        },
        footer = {
            when (state.status) {
                ArcadeStatus.WON -> {
                    Text("¡Exacto!", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Gilt, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    ExButton("Siguiente acertijo", true, Modifier.fillMaxWidth()) { level++ }
                }
                ArcadeStatus.LOST -> {
                    Text("Ahí no era. Mira otra vez.", fontSize = 14.sp, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    Spacer(Modifier.height(8.dp))
                    ExButton("Reintentar", true, Modifier.fillMaxWidth()) { attempt++ }
                }
                else -> Text(
                    "Tienes un solo movimiento. Solo una dirección lo consigue.",
                    fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                )
            }
        },
        board = { side -> SpecialBoard(state.tiles, side, puzzle.spec.size, star = puzzle.cell, onSwipe = { swipe(it) }) }
    )
}

private fun today(): Long {
    val now = System.currentTimeMillis()
    return (now + java.util.TimeZone.getDefault().getOffset(now)) / 86_400_000L
}

private fun loadDaily(store: android.content.SharedPreferences) = DailyProgress(
    store.getLong("daily_day", 0), store.getString("daily_marks", "") ?: "",
    store.getInt("daily_streak", 0), store.getLong("daily_last", 0)
)

@Composable
private fun DailyGame(onBack: () -> Unit) {
    val context = LocalContext.current
    val store = remember { prefs(context) }
    val day = remember { today() }
    var progress by remember { mutableStateOf(DailyPuzzles.on(loadDaily(store), day)) }
    var index by remember { mutableIntStateOf(progress.marks.length.coerceAtMost(DailyPuzzles.COUNT - 1)) }
    val done = progress.marks.length >= DailyPuzzles.COUNT
    val puzzle = remember(index) { DailyPuzzles.puzzle(day, index) }
    var state by remember(index) { mutableStateOf(Arcade.start(ArcadeMode.PUZZLE, puzzle.spec, index)) }
    var earned by remember { mutableIntStateOf(0) }
    val answered = state.status != ArcadeStatus.PLAYING

    fun swipe(dir: Direction) {
        if (done || answered) return
        val next = Arcade.solve(puzzle, state, dir)
        if (next === state) return
        playSounds(dir, state, next)
        // Se guarda en el momento: salir no regala otro intento
        val (updated, coins) = DailyPuzzles.record(progress, day, next.status == ArcadeStatus.WON)
        store.edit().putLong("daily_day", updated.day).putString("daily_marks", updated.marks)
            .putInt("daily_streak", updated.streak).putLong("daily_last", updated.lastDone).apply()
        if (coins > 0) EconomyManager(context).addCoins(coins)
        earned += coins
        progress = updated
        state = next
    }

    Box(Modifier.fillMaxSize()) {
        GameLayout(
            header = { Header("Acertijos del día", "Forma un ${puzzle.value} en la estrella", onBack) },
            footer = {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    repeat(DailyPuzzles.COUNT) { i ->
                        val mark = progress.marks.getOrNull(i)
                        Box(
                            Modifier.padding(4.dp).size(16.dp).clip(CircleShape)
                                .background(if (mark == '1') Color(0xFF6FD39A) else if (mark == '0') Color(0xFFE06A6A) else Color.White.copy(alpha = 0.2f))
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                when {
                    answered && !done -> {
                        Text(
                            if (state.status == ArcadeStatus.WON) "¡Exacto!" else "Ahí no era.",
                            fontSize = 16.sp, fontWeight = FontWeight.Black, color = Gilt, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        ExButton("Siguiente acertijo", true, Modifier.fillMaxWidth()) { index++ }
                    }
                    else -> Text(
                        "Un solo intento. Piensa antes de deslizar.",
                        fontSize = 12.sp, color = Color.White.copy(alpha = 0.6f), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            board = { side -> SpecialBoard(state.tiles, side, puzzle.spec.size, star = puzzle.cell, onSwipe = { swipe(it) }) }
        )
        if (done) Overlay {
            val hits = progress.marks.count { it == '1' }
            Text("$hits de ${DailyPuzzles.COUNT} acertados", fontSize = 22.sp, fontWeight = FontWeight.Black, color = Color.White, textAlign = TextAlign.Center)
            Text("Racha: ${progress.streak}", fontSize = 14.sp, color = Gilt)
            if (earned > 0) Text("+$earned monedas", fontSize = 15.sp, color = Color.White, fontWeight = FontWeight.Bold)
            Text("Mañana hay tres nuevos.", fontSize = 12.sp, color = Color.White.copy(alpha = 0.7f))
            Spacer(Modifier.height(16.dp))
            ExButton("Compartir", true, Modifier.fillMaxWidth()) {
                val text = DailyPuzzles.share(progress).split("\n").joinToString("\n") { com.korkoor.pardos.i18n.tr(it) } + "\n" + ShareText.STORE_URL
                val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
                context.startActivity(Intent.createChooser(send, com.korkoor.pardos.i18n.tr("Compartir")))
            }
            Spacer(Modifier.height(8.dp))
            ExButton("Volver", true, Modifier.fillMaxWidth(), onClick = onBack)
        }
    }
}

// ---------------------------------------------------------------- editor

/** Herramientas del editor: poner una ficha, un hueco, un portal o borrar. */
private enum class Tool(val label: String, val kind: ExKind?) {
    NUMBER("Número", ExKind.NORMAL), WALL("Hueco", null), ERASE("Borrar", null), PORTAL("Portal", null),
    WILD("Comodín", ExKind.WILD), BOMB("Bomba", ExKind.BOMB), MAGNET("Imán", ExKind.MAGNET), GHOST("Fantasma", ExKind.GHOST),
    ICE("Hielo", ExKind.ICE), CHAIN("Cadena", ExKind.CHAIN), ROCK("Roca", ExKind.ROCK)
}

private fun paint(spec: BoardSpec, cell: Int, tool: Tool, value: Int, firstDoor: Int?): Pair<BoardSpec, Int?> {
    var walls = spec.walls - cell
    var portals = spec.portals?.takeIf { it.first != cell && it.second != cell }
    var tiles = spec.tiles.filter { it.first != cell }
    var door = firstDoor?.takeIf { it != cell }
    when (tool) {
        Tool.WALL -> if (cell !in spec.walls) walls = walls + cell
        Tool.PORTAL -> if (door == null) { door = cell; portals = null } else { portals = door!! to cell; door = null }
        Tool.ERASE -> Unit
        else -> tiles = tiles + Triple(cell, if (tool == Tool.ROCK) 0 else if (tool.kind == ExKind.NORMAL || tool.kind == ExKind.ICE || tool.kind == ExKind.CHAIN || tool.kind == ExKind.GHOST) value else 2, tool.kind!!)
    }
    return spec.copy(walls = walls, portals = portals, tiles = tiles) to door
}

@Composable
private fun Editor(onBack: () -> Unit, onPlay: (BoardSpec) -> Unit) {
    val context = LocalContext.current
    var spec by ArcadeUi.draft
    var tool by remember { mutableStateOf(Tool.NUMBER) }
    var value by remember { mutableIntStateOf(2) }
    var door by remember { mutableStateOf<Int?>(null) }
    var code by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    val playable = spec.cells.size >= 4

    Sheet {
        Header("Editor de niveles", "Toca una casilla para pintar", onBack)
        Spacer(Modifier.height(10.dp))
        BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            val tiles = spec.tiles.mapIndexed { i, (cell, v, kind) -> ExTile(i * 1000 + cell + spec.size, v, kind, cell / spec.size, cell % spec.size) }
            val shownPortals = spec.portals ?: door?.let { it to it }
            androidx.compose.runtime.key(spec.tiles, spec.size) {
                SpecialBoard(tiles, minOf(maxWidth, 420.dp), spec.size, spec.walls, shownPortals, onCell = { cell ->
                    GameAudio.play(Sfx.UI_TAP)
                    val (next, nextDoor) = paint(spec, cell, tool, value, door)
                    spec = next
                    door = nextDoor
                })
            }
        }
        Spacer(Modifier.height(12.dp))
        Choices("Pintar", Tool.entries.map { it.label }, tool.ordinal) { tool = Tool.entries[it] }
        val values = listOf(2, 4, 8, 16, 32, 64, 128, 256)
        Choices("Número", values.map { "$it" }, values.indexOf(value)) { value = values[it] }
        val goals = listOf(0, 32, 64, 128, 256, 512, 1024)
        Choices("Meta", goals.map { if (it == 0) "Libre" else "$it" }, goals.indexOf(spec.goal)) { spec = spec.copy(goal = goals[it]) }
        val sizes = listOf(3, 4, 5, 6)
        Choices("Tamaño", sizes.map { "${it}x$it" }, sizes.indexOf(spec.size)) { spec = BoardSpec(sizes[it], goal = spec.goal); door = null }
        Spacer(Modifier.height(12.dp))
        ExButton("Jugar este nivel", playable, Modifier.fillMaxWidth()) { onPlay(spec) }
        Spacer(Modifier.height(8.dp))
        ExButton("Compartir código", playable, Modifier.fillMaxWidth()) {
            val text = "Juega mi nivel de ParDos: copia este código y pégalo en Modos › Editor\n${LevelCode.encode(spec)}\n${ShareText.STORE_URL}"
            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, com.korkoor.pardos.i18n.tr(text))
            context.startActivity(Intent.createChooser(send, "Compartir nivel"))
        }
        Spacer(Modifier.height(18.dp))
        Text("¿Te mandaron un nivel? Pega aquí el código", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
        Spacer(Modifier.height(6.dp))
        BasicTextField(
            value = code, onValueChange = { code = it; message = "" }, textStyle = TextStyle(color = Color.White, fontSize = 14.sp),
            cursorBrush = SolidColor(Gilt),
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.12f)).padding(14.dp)
        )
        if (message.isNotEmpty()) Text(message, fontSize = 12.sp, color = Gilt)
        Spacer(Modifier.height(8.dp))
        ExButton("Cargar y jugar", code.isNotBlank(), Modifier.fillMaxWidth()) {
            val loaded = LevelCode.decode(code)
            if (loaded == null) message = "Ese código no está completo o tiene un error."
            else { spec = loaded; code = ""; door = null; onPlay(loaded) }
        }
        Spacer(Modifier.height(20.dp))
    }
}

@Composable
private fun Choices(title: String, options: List<String>, selected: Int, onPick: (Int) -> Unit) {
    Text(title, fontSize = 11.sp, fontWeight = FontWeight.Black, color = Gilt, letterSpacing = 2.sp, modifier = Modifier.padding(top = 8.dp, bottom = 4.dp))
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEachIndexed { i, label ->
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(if (i == selected) Gilt else Color.White.copy(alpha = 0.12f))
                    .clickable { onPick(i) }.padding(horizontal = 14.dp, vertical = 10.dp)
            ) { Text(label, fontSize = 13.sp, fontWeight = FontWeight.Black, color = if (i == selected) Deep else Color.White) }
        }
    }
}
