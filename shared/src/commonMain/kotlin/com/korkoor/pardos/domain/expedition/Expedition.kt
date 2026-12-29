package com.korkoor.pardos.domain.expedition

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
 * Es independiente de la campaña (no toca niveles ni estrellas). Todo sale de una semilla, así que se puede guardar y retomar.
 */
enum class ExKind { NORMAL, WILD, BOMB, ICE }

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
    val nextId: Int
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

    private fun rng(s: ExpeditionState, salt: Int) = Random(s.seed * 31 + s.stage * 100_003 + s.moves * 257 + s.nextId * 17 + salt)

    fun start(seed: Int): ExpeditionState = setupStage(
        ExpeditionState(seed, 1, emptyList(), emptyMap(), 0, 1, 1, 0, 0, 0, 0, ExStatus.PLAYING, emptyList(), 1), 1
    )

    private fun setupStage(s: ExpeditionState, stage: Int): ExpeditionState {
        var st = s.copy(stage = stage, tiles = emptyList(), moves = 0, bossHp = bossHealth(stage), status = ExStatus.PLAYING, choices = emptyList())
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

    private fun lineCells(index: Int, dir: Direction): List<Pair<Int, Int>> = when (dir) {
        Direction.LEFT -> (0 until SIZE).map { index to it }
        Direction.RIGHT -> (SIZE - 1 downTo 0).map { index to it }
        Direction.UP -> (0 until SIZE).map { it to index }
        Direction.DOWN -> (SIZE - 1 downTo 0).map { it to index }
    }

    data class Slide(val tiles: List<ExTile>, val damage: Int, val merges: Int, val changed: Boolean)

    /** Desliza el tablero aplicando las reglas de las fichas especiales, sin añadir fichas nuevas. */
    fun slide(tiles: List<ExTile>, dir: Direction): Slide {
        val byCell = tiles.associateBy { it.row to it.col }
        val out = ArrayList<ExTile>()
        val blasts = ArrayList<Pair<Pair<Int, Int>, Int>>()   // casilla y radio
        val mergedCells = ArrayList<Pair<Int, Int>>()
        var damage = 0
        var merges = 0
        // Tu ficha más grande está a salvo de las bombas (si no, una explosión te borraría todo el avance)
        val crown = tiles.filter { it.kind == ExKind.NORMAL && it.value >= 16 }.maxByOrNull { it.value }?.id

        fun run(segment: List<Pair<Int, Int>>) {
            val line = segment.mapNotNull { byCell[it] }
            var slot = 0
            var i = 0
            while (i < line.size) {
                val a = line[i]
                val b = line.getOrNull(i + 1)
                val cell = segment[slot]
                if (b != null && (a.kind == ExKind.BOMB || b.kind == ExKind.BOMB) && a.id != crown && b.id != crown) {
                    blasts.add(cell to if (a.kind == ExKind.BOMB && b.kind == ExKind.BOMB) 2 else 1)
                    damage += (if (a.kind == ExKind.BOMB) 0 else a.value) + (if (b.kind == ExKind.BOMB) 0 else b.value)
                    merges++
                    i += 2            // ambas desaparecen: la casilla queda libre
                    continue
                }
                slot++
                val wild = b != null && (a.kind == ExKind.WILD || b.kind == ExKind.WILD) && a.kind != ExKind.BOMB && b.kind != ExKind.BOMB
                if (b != null && (wild || (a.kind == ExKind.NORMAL && b.kind == ExKind.NORMAL && a.value == b.value))) {
                    val value = when {
                        a.kind == ExKind.WILD && b.kind == ExKind.WILD -> 8
                        a.kind == ExKind.WILD -> b.value * 2
                        b.kind == ExKind.WILD -> a.value * 2
                        else -> a.value * 2
                    }
                    out.add(a.copy(value = value, kind = ExKind.NORMAL, row = cell.first, col = cell.second, merged = true, born = false))
                    mergedCells.add(cell)
                    damage += value
                    merges++
                    i += 2
                } else {
                    out.add(a.copy(row = cell.first, col = cell.second, merged = false, born = false))
                    i++
                }
            }
        }

        for (index in 0 until SIZE) {
            var segment = ArrayList<Pair<Int, Int>>()
            for (cell in lineCells(index, dir)) {
                val t = byCell[cell]
                if (t?.kind == ExKind.ICE) {
                    out.add(t.copy(merged = false, born = false))
                    run(segment)
                    segment = ArrayList()
                } else segment.add(cell)
            }
            run(segment)
        }

        var result: List<ExTile> = out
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
        // Una fusión (o explosión) al lado derrite el hielo
        result = result.map { t ->
            if (t.kind == ExKind.ICE && mergedCells.any { kotlin.math.abs(it.first - t.row) + kotlin.math.abs(it.second - t.col) == 1 })
                t.copy(kind = ExKind.NORMAL) else t
        }
        val before = tiles.map { listOf(it.id, it.row, it.col) }.toSet()
        val changed = merges > 0 || result.map { listOf(it.id, it.row, it.col) }.toSet() != before
        return Slide(result, damage, merges, changed)
    }

    fun canMove(tiles: List<ExTile>): Boolean = tiles.isEmpty() || Direction.entries.any { slide(tiles, it).changed }

    /** Una jugada completa: deslizar, ficha nueva, ataque del guardián y comprobar si se ganó o se perdió. */
    fun move(s: ExpeditionState, dir: Direction): ExpeditionState {
        if (s.status != ExStatus.PLAYING) return s
        val slid = slide(s.tiles, dir)
        if (!slid.changed) return s
        val moves = s.moves + 1
        var st = s.copy(tiles = slid.tiles, moves = moves)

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
            st = when {
                roll < wild -> place(st, 2, ExKind.WILD, r)
                roll < wild + bomb -> place(st, 2, ExKind.BOMB, r)
                else -> place(st, if (r.nextInt(10) == 0) 4 else 2, ExKind.NORMAL, r)
            }
        }

        if (st.isBoss && moves % ATTACK_EVERY == 0) {
            // ataque del guardián: congela una ficha (nunca más de tres a la vez)
            if (st.tiles.count { it.kind == ExKind.ICE } < 3) {
                val victim = st.tiles.filter { it.kind == ExKind.NORMAL && !it.born }.randomOrNull(rng(st, 9))
                if (victim != null) st = st.copy(tiles = st.tiles.map { if (it.id == victim.id) it.copy(kind = ExKind.ICE) else it })
            }
        }

        st = refill(st)
        if (!canMove(st.tiles)) st = if (st.lives > 0) rescue(st) else st.copy(status = ExStatus.LOST)
        return st
    }

    /** Si quedan huecos pero nada se puede mover (todo explotó o solo queda hielo), entra otra ficha: no es una derrota. */
    private fun refill(s: ExpeditionState): ExpeditionState {
        var st = s
        var extra = 0
        while (extra < SIZE * SIZE && (st.tiles.none { it.kind != ExKind.ICE } || !canMove(st.tiles)) && emptyCells(st.tiles).isNotEmpty()) {
            st = place(st, 2, ExKind.NORMAL, rng(st, 20 + extra))
            extra++
        }
        return st
    }

    /** Gasta una vida: se van las fichas pequeñas y el hielo, y se sigue jugando. */
    private fun rescue(s: ExpeditionState): ExpeditionState {
        val keep = s.tiles.filter { it.kind != ExKind.ICE }.sortedByDescending { it.value }.take(SIZE * SIZE / 2)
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
        listOf(s.seed, s.stage, s.moves, s.lives, s.undos, s.brooms, s.bossHp, s.coins, s.gems, s.status.ordinal, s.nextId).joinToString(","),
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
        ExpeditionState(h[0], h[1], tiles, perks, h[2], h[3], h[4], h[5], h[6], h[7], h[8], ExStatus.entries[h[9]], choices, h[10])
    } catch (e: Exception) {
        null
    }
}
