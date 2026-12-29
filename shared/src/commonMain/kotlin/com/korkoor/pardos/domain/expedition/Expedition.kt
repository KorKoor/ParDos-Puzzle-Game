package com.korkoor.pardos.domain.expedition

import com.korkoor.pardos.domain.level.BossMotif
import com.korkoor.pardos.domain.level.Guardians
import com.korkoor.pardos.domain.logic.Direction
import kotlin.random.Random

/**
 * Expedición: partidas cortas de tablero en tablero. Tras cada tablero se elige una mejora entre tres; si se llena el tablero
 * sin vidas, la expedición termina. Cada tercer tablero es un guardián que se vence haciendo fusiones (cada fusión le quita
 * vida) y que ataca congelando fichas. Tiene fichas especiales:
 *  - COMODÍN: se fusiona con cualquier ficha y la duplica.
 *  - BOMBA: al chocar con una ficha, las dos desaparecen junto con sus vecinas.
 *  - HIELO: no se mueve hasta que ocurre una fusión a su lado.
 *  - IMÁN: al chocar con un número, atrae otra ficha igual de cualquier parte y se fusionan.
 *  - CADENA: se mueve pero no se fusiona hasta que ocurre una fusión a su lado.
 *  - FANTASMA: atraviesa las fichas para alcanzar a una igual que esté más adelante.
 *  - ROCA: no se mueve y se rompe con una fusión a su lado (la lanzan algunos guardianes).
 * También hay PORTALES (dos casillas: la ficha que termina en una salta a la otra).
 * Es independiente de la campaña (no toca niveles ni estrellas). Todo sale de una semilla, así que se puede guardar y retomar.
 */
enum class ExKind { NORMAL, WILD, BOMB, ICE, MAGNET, CHAIN, GHOST, ROCK }

/** Fichas que no se mueven. */
val ExKind.isFixed: Boolean get() = this == ExKind.ICE || this == ExKind.ROCK
/** Fichas con un número que se puede fusionar. */
val ExKind.isNumber: Boolean get() = this == ExKind.NORMAL || this == ExKind.GHOST

/** Lo que hace un guardián cuando ataca. */
enum class BossAttack(val title: String) {
    ICE("congela una ficha"), CHAIN("encadena una ficha"), ROCK("lanza una roca"),
    SHUFFLE("revuelve el tablero"), DRAIN("debilita una ficha"), FOG("tapa los números")
}

data class ExTile(val id: Int, val value: Int, val kind: ExKind, val row: Int, val col: Int, val merged: Boolean = false, val born: Boolean = false)

enum class Perk(val title: String, val detail: String, val max: Int) {
    WILDS("Comodines", "Aparecen más comodines", 3),
    BOMBS("Dinamita", "Aparecen más bombas", 3),
    MIGHT("Fuerza", "+30 % de daño a los guardianes", 3),
    LIFE("Segundo aliento", "+1 vida: al llenarse, se limpia media mesa", 3),
    UNDO("Marcha atrás", "+3 deshacer", 9),
    BROOM("Escoba", "+1 barrida de las 4 fichas más pequeñas", 9),
    SEED("Semilla", "Cada tablero empieza con una ficha grande", 3),
    CALM("Calma", "Algunas jugadas no traen ficha nueva", 2),
    GOLD("Oro", "+50 % de monedas al volver", 3)
}

enum class ExStatus { PLAYING, CHOOSING, LOST }

data class ExpeditionState(
    val seed: Int,
    val stage: Int,
    val tiles: List<ExTile>,
    val perks: Map<Perk, Int>,
    val moves: Int,
    val lives: Int,
    val undos: Int,
    val brooms: Int,
    val bossHp: Int,
    val coins: Int,
    val gems: Int,
    val status: ExStatus,
    val choices: List<Perk>,
    val nextId: Int,
    val fog: Int = 0
) {
    val isBoss: Boolean get() = Expedition.isBoss(stage)
    val bossMax: Int get() = Expedition.bossHealth(stage)
    val target: Int get() = Expedition.targetTile(stage)
    fun level(p: Perk): Int = perks[p] ?: 0
    val guardian: String get() = Guardians.names[(seed.mod(1000) + stage) % Guardians.names.size]
}

object Expedition {
    const val SIZE = 4
    const val ATTACK_EVERY = 6

    fun isBoss(stage: Int): Boolean = stage % 3 == 0
    fun targetTile(stage: Int): Int = 1 shl (5 + (stage - 1) / 2).coerceAtMost(10)
    fun bossHealth(stage: Int): Int = if (isBoss(stage)) 120 + stage * 60 else 0

    /** El ataque propio de cada guardián depende de su estilo; se turna con el hielo. */
    fun signatureOf(name: String): BossAttack = when (Guardians.motifOf(name)) {
        BossMotif.EYE -> BossAttack.FOG
        BossMotif.WALL, BossMotif.STONE -> BossAttack.ROCK
        BossMotif.FIRE, BossMotif.GOLD -> BossAttack.DRAIN
        BossMotif.CLOCK, BossMotif.GEARS, BossMotif.STORM -> BossAttack.SHUFFLE
        BossMotif.MAZE -> BossAttack.CHAIN
        else -> BossAttack.ICE
    }

    fun nextAttack(s: ExpeditionState): BossAttack = if ((s.moves / ATTACK_EVERY) % 2 == 0) signatureOf(s.guardian) else BossAttack.ICE

    /** Cada cuarto tablero (si no hay guardián) tiene dos portales. */
    fun portalsOf(s: ExpeditionState): Pair<Int, Int>? {
        if (s.isBoss || s.stage % 4 != 0) return null
        val cells = (0 until SIZE * SIZE).shuffled(Random(s.seed * 31 + s.stage))
        return cells[0] to cells[1]
    }

    private fun rng(s: ExpeditionState, salt: Int) = Random(s.seed * 31 + s.stage * 100_003 + s.moves * 257 + s.nextId * 17 + salt)

    fun start(seed: Int): ExpeditionState = setupStage(
        ExpeditionState(seed, 1, emptyList(), emptyMap(), 0, 1, 1, 0, 0, 0, 0, ExStatus.PLAYING, emptyList(), 1), 1
    )

    private fun setupStage(s: ExpeditionState, stage: Int): ExpeditionState {
        var st = s.copy(stage = stage, tiles = emptyList(), moves = 0, bossHp = bossHealth(stage), fog = 0, status = ExStatus.PLAYING, choices = emptyList())
        val seedLevel = st.level(Perk.SEED)
        if (seedLevel > 0) st = place(st, 8 shl seedLevel, ExKind.NORMAL, rng(st, 1))
        repeat(2) { st = place(st, 2, ExKind.NORMAL, rng(st, 2 + it)) }
        return st
    }

    private fun emptyCells(tiles: List<ExTile>): List<Pair<Int, Int>> {
        val used = tiles.mapTo(HashSet()) { it.row to it.col }
        return (0 until SIZE).flatMap { r -> (0 until SIZE).map { r to it } }.filter { it !in used }
    }

    private fun place(s: ExpeditionState, value: Int, kind: ExKind, random: Random): ExpeditionState {
        val cell = emptyCells(s.tiles).randomOrNull(random) ?: return s
        return s.copy(tiles = s.tiles + ExTile(s.nextId, value, kind, cell.first, cell.second, born = true), nextId = s.nextId + 1)
    }

    private fun lineCells(index: Int, dir: Direction, size: Int): List<Pair<Int, Int>> = when (dir) {
        Direction.LEFT -> (0 until size).map { index to it }
        Direction.RIGHT -> (size - 1 downTo 0).map { index to it }
        Direction.UP -> (0 until size).map { it to index }
        Direction.DOWN -> (size - 1 downTo 0).map { it to index }
    }

    data class Slide(val tiles: List<ExTile>, val damage: Int, val merges: Int, val changed: Boolean)

    /**
     * Desliza el tablero aplicando las reglas de las fichas especiales, sin añadir fichas nuevas.
     * [walls] son casillas fuera del tablero (índice fila*size+columna) y [portals] el par de casillas conectadas.
     */
    fun slide(tiles: List<ExTile>, dir: Direction, size: Int = SIZE, walls: Set<Int> = emptySet(), portals: Pair<Int, Int>? = null): Slide {
        val byCell = tiles.associateBy { it.row to it.col }
        val out = ArrayList<ExTile>()
        val blasts = ArrayList<Pair<Pair<Int, Int>, Int>>()   // casilla y radio
        val mergedCells = ArrayList<Pair<Int, Int>>()
        val pulled = ArrayList<Int>()                         // fichas formadas con un imán
        var damage = 0
        var merges = 0
        // Tu ficha más grande está a salvo de las bombas (si no, una explosión te borraría todo el avance)
        val crown = tiles.filter { it.kind.isNumber && it.value >= 16 }.maxByOrNull { it.value }?.id

        fun run(segment: List<Pair<Int, Int>>) {
            val line = ArrayList(segment.mapNotNull { byCell[it] })
            // El fantasma atraviesa las fichas hasta una igual que esté más adelante (si es la vecina, se fusionan como siempre)
            val boosted = HashSet<Int>()
            var g = 0
            while (g < line.size) {
                val ghost = line[g]
                val target = if (ghost.kind == ExKind.GHOST) (g - 2 downTo 0).firstOrNull {
                    line[it].kind == ExKind.NORMAL && line[it].value == ghost.value && line[it].id !in boosted
                } else null
                if (target != null) {
                    val value = line[target].value * 2
                    line[target] = line[target].copy(value = value)
                    boosted.add(line[target].id)
                    line.removeAt(g)
                    damage += value
                    merges++
                } else g++
            }
            var slot = 0
            var i = 0
            while (i < line.size) {
                val a = line[i]
                val b = line.getOrNull(i + 1)?.takeIf { it.id !in boosted }
                val cell = segment[slot]
                val free = a.id !in boosted && b != null
                if (free && (a.kind == ExKind.BOMB || b!!.kind == ExKind.BOMB) && a.id != crown && b!!.id != crown) {
                    blasts.add(cell to if (a.kind == ExKind.BOMB && b.kind == ExKind.BOMB) 2 else 1)
                    damage += (if (a.kind == ExKind.BOMB) 0 else a.value) + (if (b.kind == ExKind.BOMB) 0 else b.value)
                    merges++
                    i += 2            // ambas desaparecen: la casilla queda libre
                    continue
                }
                slot++
                val wild = free && (a.kind == ExKind.WILD || b!!.kind == ExKind.WILD) &&
                    (a.kind == ExKind.WILD || a.kind.isNumber) && (b.kind == ExKind.WILD || b.kind.isNumber)
                val magnet = free && ((a.kind == ExKind.MAGNET && b!!.kind.isNumber) || (b!!.kind == ExKind.MAGNET && a.kind.isNumber))
                val same = free && a.kind.isNumber && b!!.kind.isNumber && a.value == b.value
                if (wild || magnet || same) {
                    val other = b!!
                    val value = when {
                        a.kind == ExKind.WILD && other.kind == ExKind.WILD -> 8
                        a.kind == ExKind.WILD -> other.value * 2
                        other.kind == ExKind.WILD -> a.value * 2
                        a.kind == ExKind.MAGNET -> other.value
                        other.kind == ExKind.MAGNET -> a.value
                        else -> a.value * 2
                    }
                    out.add(a.copy(value = value, kind = ExKind.NORMAL, row = cell.first, col = cell.second, merged = true, born = false))
                    if (magnet) pulled.add(a.id)
                    mergedCells.add(cell)
                    damage += value
                    merges++
                    i += 2
                } else {
                    val hit = a.id in boosted
                    if (hit) mergedCells.add(cell)
                    out.add(a.copy(row = cell.first, col = cell.second, merged = hit, born = false))
                    i++
                }
            }
        }

        for (index in 0 until size) {
            var segment = ArrayList<Pair<Int, Int>>()
            for (cell in lineCells(index, dir, size)) {
                val t = byCell[cell]
                val wall = cell.first * size + cell.second in walls
                if (wall || t?.kind?.isFixed == true) {
                    if (t != null) out.add(t.copy(merged = false, born = false))
                    run(segment)
                    segment = ArrayList()
                } else segment.add(cell)
            }
            run(segment)
        }

        var result: List<ExTile> = out
        // El imán trae otra ficha igual, esté donde esté
        for (id in pulled) {
            val center = result.firstOrNull { it.id == id } ?: continue
            val prey = result.firstOrNull { it.id != id && it.kind == ExKind.NORMAL && it.value == center.value } ?: continue
            result = result.filter { it.id != prey.id }.map { if (it.id == id) it.copy(value = it.value * 2) else it }
            damage += center.value * 2
            merges++
        }
        for ((center, radius) in blasts) {
            val hit = result.filter {
                val dr = kotlin.math.abs(it.row - center.first)
                val dc = kotlin.math.abs(it.col - center.second)
                it.id != crown && if (radius > 1) dr <= 1 && dc <= 1 else dr + dc <= 1
            }
            damage += hit.filter { it.kind != ExKind.BOMB }.sumOf { it.value }
            result = result - hit.toSet()
            mergedCells.add(center)
        }
        // Una fusión (o explosión) al lado derrite el hielo, rompe la cadena y parte la roca
        fun beside(t: ExTile) = mergedCells.any { kotlin.math.abs(it.first - t.row) + kotlin.math.abs(it.second - t.col) == 1 }
        result = result.filterNot { it.kind == ExKind.ROCK && beside(it) }.map { t ->
            if ((t.kind == ExKind.ICE || t.kind == ExKind.CHAIN) && beside(t)) t.copy(kind = ExKind.NORMAL) else t
        }
        // Portales: la ficha que acaba de llegar a uno salta al otro si está libre
        if (portals != null) {
            val before = tiles.associate { it.id to (it.row * size + it.col) }
            for ((from, to) in listOf(portals.first to portals.second, portals.second to portals.first)) {
                val traveller = result.firstOrNull { it.row * size + it.col == from && before[it.id] != from && !it.kind.isFixed } ?: continue
                if (result.none { it.row * size + it.col == to }) {
                    result = result.map { if (it.id == traveller.id) it.copy(row = to / size, col = to % size) else it }
                    break
                }
            }
        }
        val before = tiles.map { listOf(it.id, it.row, it.col) }.toSet()
        val changed = merges > 0 || result.map { listOf(it.id, it.row, it.col) }.toSet() != before
        return Slide(result, damage, merges, changed)
    }

    fun canMove(tiles: List<ExTile>, size: Int = SIZE, walls: Set<Int> = emptySet(), portals: Pair<Int, Int>? = null): Boolean =
        tiles.isEmpty() || Direction.entries.any { slide(tiles, it, size, walls, portals).changed }

    /** Una jugada completa: deslizar, ficha nueva, ataque del guardián y comprobar si se ganó o se perdió. */
    fun move(s: ExpeditionState, dir: Direction): ExpeditionState {
        if (s.status != ExStatus.PLAYING) return s
        val slid = slide(s.tiles, dir, portals = portalsOf(s))
        if (!slid.changed) return s
        val moves = s.moves + 1
        var st = s.copy(tiles = slid.tiles, moves = moves, fog = (s.fog - 1).coerceAtLeast(0))

        if (st.isBoss) {
            val hit = slid.damage * (100 + 30 * st.level(Perk.MIGHT)) / 100
            st = st.copy(bossHp = (st.bossHp - hit).coerceAtLeast(0))
            if (st.bossHp == 0) return clearStage(st)
        } else if (st.tiles.any { it.kind == ExKind.NORMAL && it.value >= st.target }) {
            return clearStage(st)
        }

        val calm = st.level(Perk.CALM)
        val skipSpawn = calm > 0 && moves % (if (calm == 1) 6 else 4) == 0
        if (!skipSpawn) {
            val r = rng(st, 7)
            val roll = r.nextInt(100)
            val wild = if (st.stage > 1 || st.level(Perk.WILDS) > 0) 3 + 5 * st.level(Perk.WILDS) else 0
            val bomb = if (st.stage > 2 || st.level(Perk.BOMBS) > 0) 2 + 3 * st.level(Perk.BOMBS) else 0
            val magnet = if (st.stage >= 3) 3 else 0
            val ghost = if (st.stage >= 4) 4 else 0
            st = when {
                roll < wild -> place(st, 2, ExKind.WILD, r)
                roll < wild + bomb -> place(st, 2, ExKind.BOMB, r)
                roll < wild + bomb + magnet -> place(st, 2, ExKind.MAGNET, r)
                roll < wild + bomb + magnet + ghost -> place(st, 2, ExKind.GHOST, r)
                else -> place(st, if (r.nextInt(10) == 0) 4 else 2, ExKind.NORMAL, r)
            }
        }

        if (st.isBoss && moves % ATTACK_EVERY == 0) st = attack(st, nextAttack(s.copy(moves = moves - 1)))

        st = refill(st)
        if (!canMove(st.tiles, portals = portalsOf(st))) st = if (st.lives > 0) rescue(st) else st.copy(status = ExStatus.LOST)
        return st
    }

    /** El golpe del guardián. */
    fun attack(s: ExpeditionState, kind: BossAttack): ExpeditionState {
        val r = rng(s, 9)
        fun victim() = s.tiles.filter { it.kind == ExKind.NORMAL && !it.born }.randomOrNull(r)
        fun turn(to: ExKind): ExpeditionState {
            // nunca más de tres bloqueos a la vez
            if (s.tiles.count { it.kind == to } >= 3) return s
            val v = victim() ?: return s
            return s.copy(tiles = s.tiles.map { if (it.id == v.id) it.copy(kind = to) else it })
        }
        return when (kind) {
            BossAttack.ICE -> turn(ExKind.ICE)
            BossAttack.CHAIN -> turn(ExKind.CHAIN)
            BossAttack.ROCK -> if (s.tiles.count { it.kind == ExKind.ROCK } >= 2 || emptyCells(s.tiles).size < 3) s else place(s, 0, ExKind.ROCK, r)
            BossAttack.FOG -> s.copy(fog = 4)
            BossAttack.DRAIN -> {
                val v = s.tiles.filter { it.kind == ExKind.NORMAL && it.value >= 4 }.sortedByDescending { it.value }.drop(1).firstOrNull() ?: return s
                s.copy(tiles = s.tiles.map { if (it.id == v.id) it.copy(value = it.value / 2) else it })
            }
            BossAttack.SHUFFLE -> {
                val loose = s.tiles.filter { !it.kind.isFixed }
                val cells = loose.map { it.row to it.col }.shuffled(r)
                val moved = loose.mapIndexed { i, t -> t.copy(row = cells[i].first, col = cells[i].second) }.associateBy { it.id }
                s.copy(tiles = s.tiles.map { moved[it.id] ?: it })
            }
        }
    }

    /** Si quedan huecos pero nada se puede mover (todo explotó o solo queda hielo), entra otra ficha: no es una derrota. */
    private fun refill(s: ExpeditionState): ExpeditionState {
        var st = s
        var extra = 0
        while (extra < SIZE * SIZE && (st.tiles.none { !it.kind.isFixed } || !canMove(st.tiles, portals = portalsOf(st))) && emptyCells(st.tiles).isNotEmpty()) {
            st = place(st, 2, ExKind.NORMAL, rng(st, 20 + extra))
            extra++
        }
        return st
    }

    /** Gasta una vida: se van las fichas pequeñas y el hielo, y se sigue jugando. */
    private fun rescue(s: ExpeditionState): ExpeditionState {
        val keep = s.tiles.filter { !it.kind.isFixed }.sortedByDescending { it.value }.take(SIZE * SIZE / 2)
        return refill(s.copy(tiles = keep, lives = s.lives - 1))
    }

    fun broom(s: ExpeditionState): ExpeditionState {
        if (s.status != ExStatus.PLAYING || s.brooms <= 0 || s.tiles.size <= 4) return s
        val gone = s.tiles.sortedBy { it.value }.take(4).toSet()
        return refill(s.copy(tiles = s.tiles - gone, brooms = s.brooms - 1))
    }

    private fun clearStage(s: ExpeditionState): ExpeditionState {
        val coins = 30 + 10 * s.stage + if (s.isBoss) 100 else 0
        val pool = Perk.entries.filter { s.level(it) < it.max }
        return s.copy(
            status = ExStatus.CHOOSING, coins = s.coins + coins, gems = s.gems + if (s.isBoss) 5 else 0,
            choices = pool.shuffled(rng(s, 13)).take(3)
        )
    }

    fun choose(s: ExpeditionState, perk: Perk): ExpeditionState {
        if (s.status != ExStatus.CHOOSING || perk !in s.choices) return s
        var st = s.copy(perks = s.perks + (perk to s.level(perk) + 1))
        st = when (perk) {
            Perk.LIFE -> st.copy(lives = st.lives + 1)
            Perk.UNDO -> st.copy(undos = st.undos + 3)
            Perk.BROOM -> st.copy(brooms = st.brooms + 1)
            else -> st
        }
        return setupStage(st, st.stage + 1)
    }

    /** Monedas que se entregan al terminar (con la mejora Oro). */
    fun payout(s: ExpeditionState): Int = s.coins * (100 + 50 * s.level(Perk.GOLD)) / 100

    // ---------------------------------------------------------------- guardar y retomar

    fun encode(s: ExpeditionState): String = listOf(
        listOf(s.seed, s.stage, s.moves, s.lives, s.undos, s.brooms, s.bossHp, s.coins, s.gems, s.status.ordinal, s.nextId, s.fog).joinToString(","),
        s.tiles.joinToString(";") { "${it.id},${it.value},${it.kind.ordinal},${it.row},${it.col}" },
        s.perks.entries.joinToString(";") { "${it.key.ordinal},${it.value}" },
        s.choices.joinToString(",") { it.ordinal.toString() }
    ).joinToString("|")

    fun decode(text: String?): ExpeditionState? = try {
        val parts = text!!.split("|")
        val h = parts[0].split(",").map { it.toInt() }
        val tiles = parts[1].split(";").filter { it.isNotEmpty() }.map { e ->
            val v = e.split(",").map { it.toInt() }
            ExTile(v[0], v[1], ExKind.entries[v[2]], v[3], v[4])
        }
        val perks = parts[2].split(";").filter { it.isNotEmpty() }.associate { e ->
            val v = e.split(",").map { it.toInt() }
            Perk.entries[v[0]] to v[1]
        }
        val choices = parts[3].split(",").filter { it.isNotEmpty() }.map { Perk.entries[it.toInt()] }
        ExpeditionState(h[0], h[1], tiles, perks, h[2], h[3], h[4], h[5], h[6], h[7], h[8], ExStatus.entries[h[9]], choices, h[10], h.getOrElse(11) { 0 })
    } catch (e: Exception) {
        null
    }
}
