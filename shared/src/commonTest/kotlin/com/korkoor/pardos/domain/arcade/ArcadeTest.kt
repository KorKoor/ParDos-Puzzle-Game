package com.korkoor.pardos.domain.arcade

import com.korkoor.pardos.domain.expedition.BossAttack
import com.korkoor.pardos.domain.expedition.ExKind
import com.korkoor.pardos.domain.expedition.ExTile
import com.korkoor.pardos.domain.expedition.Expedition
import com.korkoor.pardos.domain.logic.Direction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ArcadeTest {
    private fun tile(id: Int, value: Int, col: Int, kind: ExKind = ExKind.NORMAL, row: Int = 0) = ExTile(id, value, kind, row, col)

    @Test
    fun magnetPullsAnEqualTileFromAnywhere() {
        val slid = Expedition.slide(listOf(tile(1, 8, 0), tile(2, 2, 1, ExKind.MAGNET), tile(3, 8, 3, row = 3)), Direction.LEFT)
        assertEquals(listOf(16), slid.tiles.map { it.value })
    }

    @Test
    fun ghostJumpsOverOtherTiles() {
        val slid = Expedition.slide(listOf(tile(1, 4, 0), tile(2, 16, 1), tile(3, 4, 3, ExKind.GHOST)), Direction.LEFT)
        assertEquals(listOf(8, 16), slid.tiles.sortedBy { it.col }.map { it.value })
    }

    @Test
    fun chainedTilesDoNotMergeUntilSomethingMergesBeside() {
        val chained = listOf(tile(1, 4, 0, ExKind.CHAIN), tile(2, 4, 1))
        assertEquals(0, Expedition.slide(chained, Direction.LEFT).merges)
        val freed = Expedition.slide(chained + tile(3, 2, 0, row = 1) + tile(4, 2, 1, row = 1), Direction.LEFT)
        assertTrue(freed.tiles.none { it.kind == ExKind.CHAIN })
    }

    @Test
    fun portalsMoveATileToTheOtherDoor() {
        val slid = Expedition.slide(listOf(tile(1, 2, 2)), Direction.LEFT, portals = 0 to 15)
        assertEquals(3 to 3, slid.tiles.single().let { it.row to it.col })
    }

    @Test
    fun wallsSplitTheBoard() {
        val slid = Expedition.slide(listOf(tile(1, 2, 0), tile(2, 2, 2)), Direction.LEFT, size = 3, walls = setOf(1))
        assertEquals(0, slid.merges)
    }

    @Test
    fun everyBossAttackKeepsAValidBoard() {
        val base = Expedition.start(9).copy(tiles = listOf(tile(1, 64, 0), tile(2, 16, 1), tile(3, 4, 2), tile(4, 2, 3)), nextId = 5)
        BossAttack.entries.forEach { a ->
            val hit = Expedition.attack(base, a)
            assertEquals(hit.tiles.size, hit.tiles.map { it.row to it.col }.toSet().size, a.name)
            assertEquals(64, hit.tiles.maxOf { it.value }, a.name)
            assertEquals(hit.fog, Expedition.decode(Expedition.encode(hit))!!.fog, a.name)
        }
    }

    @Test
    fun everyPuzzleHasExactlyOneAnswer() {
        (1..40).forEach { level ->
            val p = Arcade.puzzle(level)
            val start = Arcade.start(ArcadeMode.PUZZLE, p.spec, level)
            val winners = Direction.entries.filter { Arcade.solve(p, start, it).status == ArcadeStatus.WON }
            assertEquals(listOf(p.answer), winners, "nivel $level")
        }
    }

    @Test
    fun everyShapeCanBePlayedAndRelaxNeverEnds() {
        Shape.entries.forEach { shape ->
            var s = Arcade.start(ArcadeMode.SHAPE, shape.spec, 3)
            var i = 0
            while (s.status == ArcadeStatus.PLAYING && i < 300) s = Arcade.move(s, Direction.entries[i++ % 4])
            assertTrue(s.tiles.all { it.row * shape.spec.size + it.col !in shape.spec.walls }, shape.name)
            assertTrue(s.moves > 5, shape.name)
        }
        var r = Arcade.start(ArcadeMode.RELAX, BoardSpec(4), 5)
        repeat(600) { r = Arcade.move(r, Direction.entries[(it * 7 + it / 3) % 4]) }
        assertEquals(ArcadeStatus.PLAYING, r.status)
    }

    @Test
    fun levelCodesSurviveSharing() {
        val spec = BoardSpec(4, setOf(5), 0 to 15, 128, listOf(Triple(1, 8, ExKind.GHOST), Triple(2, 0, ExKind.ROCK)))
        val code = LevelCode.encode(spec)
        assertEquals(spec, LevelCode.decode("Juega mi nivel: $code ¡suerte!"))
        assertNull(LevelCode.decode(code.dropLast(3)))
        assertNull(LevelCode.decode("hola"))
        Shape.entries.forEach { assertNotNull(LevelCode.decode(LevelCode.encode(it.spec)), it.name) }
    }
}
