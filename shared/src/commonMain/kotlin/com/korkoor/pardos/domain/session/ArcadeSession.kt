package com.korkoor.pardos.domain.session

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
import com.korkoor.pardos.domain.logic.Direction

/** Los modos sueltos para la app de iPhone: guarda la partida y el borrador del editor y responde en JSON. */
class ArcadeSession {
    private var state: ArcadeState? = null
    private var puzzle: Puzzle? = null
    private var draft = BoardSpec(4, goal = 64)
    private var door: Int? = null

    private fun startMode(mode: ArcadeMode, spec: BoardSpec, seed: Int): String {
        puzzle = null
        state = Arcade.start(mode, spec, seed)
        return snapshot()
    }

    fun startTime(seed: Int): String = startMode(ArcadeMode.TIME, BoardSpec(4), seed)
    fun startRelax(seed: Int): String = startMode(ArcadeMode.RELAX, BoardSpec(4), seed)
    fun startShape(index: Int, seed: Int): String = startMode(ArcadeMode.SHAPE, Shape.entries[index].spec, seed)
    fun startDraft(seed: Int): String = startMode(ArcadeMode.CUSTOM, draft, seed)

    fun startPuzzle(level: Int): String = startQuestion(Arcade.puzzle(level.coerceAtLeast(1)))
    fun startDaily(day: Int, index: Int): String =
        startQuestion(DailyPuzzles.puzzle(day.toLong(), index.coerceIn(0, DailyPuzzles.COUNT - 1)))

    private fun startQuestion(p: Puzzle): String {
        puzzle = p
        state = Arcade.start(ArcadeMode.PUZZLE, p.spec, p.level)
        return snapshot()
    }

    /** [dir]: 0 arriba, 1 abajo, 2 izquierda, 3 derecha (igual que el tablero del iPhone). */
    fun move(dir: Int): String {
        val now = state ?: return ""
        val direction = when (dir) { 0 -> Direction.UP; 1 -> Direction.DOWN; 2 -> Direction.LEFT; else -> Direction.RIGHT }
        val question = puzzle
        state = if (question != null) Arcade.solve(question, now, direction) else Arcade.move(now, direction)
        return snapshot()
    }

    fun snapshot(): String {
        val s = state ?: return ""
        return board(s.spec, s.tiles.map { tile(it.id, it.value, it.kind, it.row, it.col, it.merged, it.born) },
            "\"status\":\"${s.status.name.lowercase()}\",\"score\":${s.score},\"moves\":${s.moves},\"bonusMs\":${s.bonusMs}," +
                "\"star\":${puzzle?.cell ?: -1},\"target\":${puzzle?.value ?: s.spec.goal}")
    }

    fun shapes(): String = Shape.entries.joinToString(",", "[", "]") { shape ->
        "{\"key\":\"${shape.name}\",\"title\":\"${shape.title}\",\"board\":${board(shape.spec, emptyList(), "\"status\":\"playing\",\"score\":0,\"moves\":0,\"bonusMs\":0,\"star\":-1,\"target\":${shape.goal}")}}"
    }

    /** Premio de una partida sin fin ya terminada. Los niveles propios y el relax no pagan. */
    fun reward(): Int {
        val s = state ?: return 0
        return when (s.mode) {
            ArcadeMode.TIME -> (s.score / 40).coerceAtMost(60)
            ArcadeMode.SHAPE -> if (s.status == ArcadeStatus.WON) 40 else 0
            else -> 0
        }
    }

    // ---------------------------------------------------------------- editor

    /** [tool]: number, wall, erase, portal o el nombre de un tipo de ficha en minúsculas. */
    fun paint(cell: Int, tool: String, value: Int): String {
        if (cell !in 0 until draft.size * draft.size) return editor()
        var walls = draft.walls - cell
        var portals = draft.portals?.takeIf { it.first != cell && it.second != cell }
        var tiles = draft.tiles.filter { it.first != cell }
        var pending = door?.takeIf { it != cell }
        when (tool) {
            "wall" -> if (cell !in draft.walls) walls = walls + cell
            "erase" -> Unit
            "portal" -> {
                val first = pending
                if (first == null) { pending = cell; portals = null } else { portals = first to cell; pending = null }
            }
            else -> {
                val kind = ExKind.entries.firstOrNull { it.name.lowercase() == tool } ?: ExKind.NORMAL
                val shown = when (kind) {
                    ExKind.ROCK -> 0
                    ExKind.NORMAL, ExKind.ICE, ExKind.CHAIN, ExKind.GHOST -> value
                    else -> 2
                }
                tiles = tiles + Triple(cell, shown, kind)
            }
        }
        door = pending
        draft = draft.copy(walls = walls, portals = portals, tiles = tiles)
        return editor()
    }

    fun setGoal(goal: Int): String { draft = draft.copy(goal = goal); return editor() }
    fun setSize(size: Int): String { draft = BoardSpec(size.coerceIn(3, 6), goal = draft.goal); door = null; return editor() }

    fun editor(): String {
        val tiles = draft.tiles.map { (cell, value, kind) -> tile(cell + 1, value, kind, cell / draft.size, cell % draft.size, false, false) }
        // Con un solo portal puesto se enseña igual, para saber dónde quedó
        val shown = draft.copy(portals = draft.portals ?: door?.let { it to it })
        return board(shown, tiles, "\"status\":\"playing\",\"score\":0,\"moves\":0,\"bonusMs\":0,\"star\":-1,\"target\":${draft.goal}")
    }

    fun playable(): Boolean = draft.cells.size >= 4
    fun code(): String = LevelCode.encode(draft)

    /** false si el código está incompleto o mal copiado. */
    fun load(text: String): Boolean {
        val loaded = LevelCode.decode(text) ?: return false
        draft = loaded
        door = null
        return true
    }

    // ---------------------------------------------------------------- acertijos del día

    fun daily(day: Int, savedDay: Int, marks: String, streak: Int, lastDone: Int): String =
        progress(DailyPuzzles.on(DailyProgress(savedDay.toLong(), marks, streak, lastDone.toLong()), day.toLong()), 0)

    fun dailyRecord(day: Int, savedDay: Int, marks: String, streak: Int, lastDone: Int, solved: Boolean): String {
        val (updated, coins) = DailyPuzzles.record(DailyProgress(savedDay.toLong(), marks, streak, lastDone.toLong()), day.toLong(), solved)
        return progress(updated, coins)
    }

    private fun progress(p: DailyProgress, coins: Int): String =
        "{\"day\":${p.day},\"marks\":\"${p.marks}\",\"streak\":${p.streak},\"lastDone\":${p.lastDone},\"coins\":$coins}"

    private fun tile(id: Int, value: Int, kind: ExKind, row: Int, col: Int, merged: Boolean, born: Boolean): String =
        "{\"id\":$id,\"value\":$value,\"kind\":\"${kind.name.lowercase()}\",\"row\":$row,\"col\":$col,\"merged\":$merged,\"born\":$born}"

    private fun board(spec: BoardSpec, tiles: List<String>, extra: String): String =
        "{\"size\":${spec.size},\"walls\":[${spec.walls.sorted().joinToString(",")}]," +
            "\"portals\":[${spec.portals?.let { "${it.first},${it.second}" }.orEmpty()}],\"tiles\":[${tiles.joinToString(",")}],$extra}"
}
