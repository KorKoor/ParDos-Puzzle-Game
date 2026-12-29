package com.korkoor.pardos.domain.arcade

import com.korkoor.pardos.domain.expedition.ExKind
import com.korkoor.pardos.domain.expedition.ExTile
import com.korkoor.pardos.domain.expedition.Expedition
import com.korkoor.pardos.domain.logic.Direction
import kotlin.random.Random

/**
 * Modos sueltos sobre el mismo motor de fichas especiales: contrarreloj, un solo movimiento, relax, tableros con forma
 * y los niveles hechos en el editor.
 */
enum class ArcadeMode { TIME, PUZZLE, RELAX, SHAPE, CUSTOM }

enum class ArcadeStatus { PLAYING, WON, LOST }

/** Un tablero: tamaño, casillas que no existen, portales, ficha a formar (0 = sin meta) y fichas colocadas al empezar. */
data class BoardSpec(
    val size: Int,
    val walls: Set<Int> = emptySet(),
    val portals: Pair<Int, Int>? = null,
    val goal: Int = 0,
    val tiles: List<Triple<Int, Int, ExKind>> = emptyList()   // casilla, valor, tipo
) {
    val cells: List<Int> get() = (0 until size * size).filter { it !in walls }
}

/** Tableros con forma: cada línea es una fila; '#' es hueco y 'O' un portal. */
enum class Shape(val title: String, val goal: Int, private val rows: List<String>) {
    HEART("Corazón", 128, listOf("#..#..#", ".......", ".......", ".......", "#.....#", "##...##", "###.###")),
    CROSS("Cruz", 128, listOf("#...#", ".....", ".....", ".....", "#...#")),
    RING("Anillo", 128, listOf(".....", ".....", "..#..", ".....", ".....")),
    DIAMOND("Rombo", 128, listOf("##.##", "#...#", ".....", "#...#", "##.##")),
    TWINS("Dos islas", 128, listOf("#######", "...#...", "...#...", "...#...", "...#...", "...#...", "#######")),
    PORTALS("Portales", 256, listOf("O...", "....", "....", "...O"));

    val spec: BoardSpec
        get() {
            val size = rows.size
            val walls = HashSet<Int>()
            val doors = ArrayList<Int>()
            rows.forEachIndexed { r, row ->
                row.forEachIndexed { c, ch ->
                    if (ch == '#') walls.add(r * size + c)
                    if (ch == 'O') doors.add(r * size + c)
                }
            }
            return BoardSpec(size, walls, if (doors.size == 2) doors[0] to doors[1] else null, goal)
        }
}

/** Un acertijo: en un solo movimiento, forma la ficha [value] en la casilla [cell]. */
data class Puzzle(val level: Int, val spec: BoardSpec, val cell: Int, val value: Int, val answer: Direction)

data class ArcadeState(
    val mode: ArcadeMode,
    val spec: BoardSpec,
    val seed: Int,
    val tiles: List<ExTile>,
    val score: Int = 0,
    val moves: Int = 0,
    val nextId: Int = 1,
    val status: ArcadeStatus = ArcadeStatus.PLAYING,
    /** Contrarreloj: tiempo extra ganado por la última jugada. */
    val bonusMs: Long = 0,
    val merges: Int = 0
)

object Arcade {
    const val TIME_LIMIT_MS = 60_000L

    private fun rng(s: ArcadeState, salt: Int) = Random(s.seed * 31 + s.moves * 257 + s.nextId * 17 + salt)

    private fun place(s: ArcadeState, value: Int, kind: ExKind, random: Random): ArcadeState {
        val used = s.tiles.mapTo(HashSet()) { it.row * s.spec.size + it.col }
        // Las fichas nuevas no nacen dentro de un portal
        val doors = s.spec.portals?.let { setOf(it.first, it.second) }.orEmpty()
        val cell = s.spec.cells.filter { it !in used && it !in doors }.randomOrNull(random) ?: return s
        return s.copy(tiles = s.tiles + ExTile(s.nextId, value, kind, cell / s.spec.size, cell % s.spec.size, born = true), nextId = s.nextId + 1)
    }

    fun start(mode: ArcadeMode, spec: BoardSpec, seed: Int): ArcadeState {
        var st = ArcadeState(mode, spec, seed, emptyList())
        for ((cell, value, kind) in spec.tiles) {
            st = st.copy(tiles = st.tiles + ExTile(st.nextId, value, kind, cell / spec.size, cell % spec.size), nextId = st.nextId + 1)
        }
        if (spec.tiles.isEmpty()) repeat(if (spec.size >= 6) 4 else 2) { st = place(st, 2, ExKind.NORMAL, rng(st, 1 + it)) }
        return st
    }

    private fun canMove(s: ArcadeState) = Expedition.canMove(s.tiles, s.spec.size, s.spec.walls, s.spec.portals)

    fun move(s: ArcadeState, dir: Direction): ArcadeState {
        if (s.status != ArcadeStatus.PLAYING) return s
        val slid = Expedition.slide(s.tiles, dir, s.spec.size, s.spec.walls, s.spec.portals)
        if (!slid.changed) return s
        var st = s.copy(tiles = slid.tiles, moves = s.moves + 1, score = s.score + slid.damage, merges = slid.merges, bonusMs = 0)

        if (st.mode == ArcadeMode.TIME) {
            val big = slid.tiles.filter { it.merged && it.value >= 32 }
            st = st.copy(bonusMs = big.sumOf { (it.value / 32).coerceAtMost(6) * 1000L })
        }
        if (st.spec.goal > 0 && st.tiles.any { it.kind == ExKind.NORMAL && it.value >= st.spec.goal }) {
            return st.copy(status = ArcadeStatus.WON)
        }

        val r = rng(st, 7)
        val roll = r.nextInt(100)
        st = when {
            st.mode == ArcadeMode.TIME && roll < 6 -> place(st, 2, ExKind.WILD, r)
            st.mode == ArcadeMode.TIME && roll < 9 -> place(st, 2, ExKind.BOMB, r)
            else -> place(st, if (r.nextInt(10) == 0) 4 else 2, ExKind.NORMAL, r)
        }
        // En tableros grandes entran dos fichas, para que haya de qué preocuparse
        if (st.spec.cells.size >= 28) st = place(st, 2, ExKind.NORMAL, rng(st, 8))

        if (!canMove(st)) {
            st = if (st.mode == ArcadeMode.RELAX) breathe(st) else st.copy(status = ArcadeStatus.LOST)
        }
        return st
    }

    /** Relax: nunca se pierde. Se van las fichas pequeñas y se sigue. */
    fun breathe(s: ArcadeState): ArcadeState =
        s.copy(tiles = s.tiles.sortedByDescending { it.value }.take(s.spec.cells.size / 2))

    // ---------------------------------------------------------------- un solo movimiento

    private fun solves(spec: BoardSpec, tiles: List<ExTile>, dir: Direction, cell: Int, value: Int): Boolean =
        Expedition.slide(tiles, dir, spec.size, spec.walls, spec.portals).tiles
            .any { it.kind == ExKind.NORMAL && it.value == value && it.row * spec.size + it.col == cell && it.merged }

    /**
     * El acertijo del nivel [level] (1, 2, 3…): siempre el mismo para el mismo nivel y con una sola dirección correcta.
     * Cuanto más alto, más fichas y aparecen las especiales.
     */
    fun puzzle(level: Int, seed: Int = level): Puzzle {
        val size = if (level < 12) 4 else 5
        var attempt = 0
        while (true) {
            val r = Random(seed * 7919 + attempt++)
            val count = (6 + level / 3).coerceAtMost(size * size - 6)
            val top = 2 + (level / 6).coerceAtMost(3)          // potencias posibles: 2..2^top
            val cells = (0 until size * size).shuffled(r).take(count)
            val tiles = cells.mapIndexed { i, cell ->
                val kind = when {
                    level >= 8 && i == 0 -> ExKind.GHOST
                    level >= 15 && i == 1 -> ExKind.MAGNET
                    level >= 22 && i == 2 -> ExKind.ICE
                    else -> ExKind.NORMAL
                }
                ExTile(i + 1, 1 shl (1 + r.nextInt(top)), kind, cell / size, cell % size)
            }
            val spec = BoardSpec(size, tiles = tiles.map { Triple(it.row * size + it.col, it.value, it.kind) })
            for (dir in Direction.entries.shuffled(r)) {
                val made = Expedition.slide(tiles, dir, size).tiles.filter { it.merged }.maxByOrNull { it.value } ?: continue
                val cell = made.row * size + made.col
                if (Direction.entries.none { it != dir && solves(spec, tiles, it, cell, made.value) }) {
                    return Puzzle(level, spec, cell, made.value, dir)
                }
            }
        }
    }

    /** Juega el acertijo: un movimiento y se gana o se pierde. */
    fun solve(p: Puzzle, s: ArcadeState, dir: Direction): ArcadeState {
        if (s.status != ArcadeStatus.PLAYING) return s
        val slid = Expedition.slide(s.tiles, dir, s.spec.size, s.spec.walls, s.spec.portals)
        if (!slid.changed) return s
        val ok = solves(s.spec, s.tiles, dir, p.cell, p.value)
        return s.copy(tiles = slid.tiles, moves = 1, merges = slid.merges, status = if (ok) ArcadeStatus.WON else ArcadeStatus.LOST)
    }
}
