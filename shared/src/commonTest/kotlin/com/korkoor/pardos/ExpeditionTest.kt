package com.korkoor.pardos

import com.korkoor.pardos.domain.expedition.ExKind
import com.korkoor.pardos.domain.expedition.ExStatus
import com.korkoor.pardos.domain.expedition.ExTile
import com.korkoor.pardos.domain.expedition.Expedition
import com.korkoor.pardos.domain.logic.Direction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ExpeditionTest {
    private var id = 0
    private fun t(v: Int, r: Int, c: Int, k: ExKind = ExKind.NORMAL) = ExTile(++id, v, k, r, c)

    @Test fun wildDoublesWhateverItTouches() {
        val s = Expedition.slide(listOf(t(16, 0, 0), t(2, 0, 1, ExKind.WILD)), Direction.LEFT)
        assertEquals(listOf(32), s.tiles.map { it.value })
        assertEquals(ExKind.NORMAL, s.tiles.single().kind)
    }

    @Test fun bombClearsItselfItsTargetAndNeighbors() {
        val s = Expedition.slide(listOf(t(8, 0, 0), t(2, 0, 3, ExKind.BOMB), t(64, 1, 0), t(4, 3, 3)), Direction.LEFT)
        assertEquals(listOf(64, 4), s.tiles.map { it.value })   // la mayor (64) se salva
        assertEquals(8, s.damage)
    }

    @Test fun iceStaysPutAndMeltsWithAMergeNextToIt() {
        val ice = t(8, 1, 1, ExKind.ICE)
        val s = Expedition.slide(listOf(ice, t(2, 0, 2), t(2, 0, 3)), Direction.LEFT)
        val after = s.tiles.first { it.id == ice.id }
        assertEquals(1 to 1, after.row to after.col)
        assertEquals(ExKind.ICE, after.kind)   // la fusión quedó en (0,0): no es vecina
        val s2 = Expedition.slide(listOf(t(8, 1, 0, ExKind.ICE), t(2, 0, 0), t(2, 0, 3)), Direction.LEFT)
        assertEquals(ExKind.NORMAL, s2.tiles.first { it.row == 1 }.kind)
    }

    @Test fun savedRunResumesExactlyAndBadDataIsIgnored() {
        var s = Expedition.start(42)
        repeat(12) { s = Expedition.move(s, Direction.entries[it % 4]) }
        val back = Expedition.decode(Expedition.encode(s))!!
        assertEquals(Expedition.encode(s), Expedition.encode(back))
        assertNull(Expedition.decode("basura"))
        assertNull(Expedition.decode(null))
    }

    /** Un jugador sencillo (la jugada que más fusiona) llega lejos, nunca se atasca ni rompe el tablero. */
    @Test fun aSimpleBotPlaysManyRunsWithoutBreakingAnyRule() {
        var cleared = 0
        for (seed in 1..60) {
            var s = Expedition.start(seed)
            var steps = 0
            while (s.status != ExStatus.LOST && s.stage <= 9 && steps < 8000) {
                steps++
                s = if (s.status == ExStatus.CHOOSING) {
                    cleared++
                    Expedition.choose(s, s.choices.first())
                } else {
                    val best = Direction.entries.map { it to Expedition.slide(s.tiles, it, portals = Expedition.portalsOf(s)) }.filter { it.second.changed }
                        .maxByOrNull { it.second.damage * 10 + (16 - it.second.tiles.size) - it.first.ordinal }
                    assertTrue(best != null, "en juego siempre hay una jugada (semilla $seed, etapa ${s.stage})")
                    Expedition.move(s, best.first)
                }
                assertEquals(s.tiles.size, s.tiles.map { it.row to it.col }.toSet().size, "dos fichas en la misma casilla")
                assertTrue(s.tiles.all { it.row in 0..3 && it.col in 0..3 })
            }
            assertTrue(steps < 8000, "la partida $seed no termina: etapa ${s.stage} estado ${s.status} jefe ${s.bossHp} jugadas ${s.moves} vidas ${s.lives} opciones ${s.choices} " + s.tiles.joinToString { "${it.value}${it.kind}@${it.row}${it.col}" })
        }
        println("EXPEDICION tableros superados en 60 partidas: $cleared")
        assertTrue(cleared >= 120, "de media se superan al menos 2 tableros: $cleared")
    }
}
