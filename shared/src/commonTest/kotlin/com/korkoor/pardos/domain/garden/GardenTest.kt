package com.korkoor.pardos.domain.garden

import com.korkoor.pardos.domain.expedition.Expedition
import com.korkoor.pardos.domain.level.Guardians
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class GardenTest {
    @Test
    fun alwaysSomethingToUnlockUntilTheEnd() {
        assertEquals(1, Garden.unlocked(0).size)
        assertEquals(Garden.items, Garden.items.sortedBy { it.stars })
        assertEquals(null, Garden.next(10_000))
    }

    @Test
    fun everyStoryPageAndCompanionIsReachable() {
        val most = Guardians.names.toSet().size
        assertTrue(Garden.story.all { it.seeds <= most })
        assertTrue(Companion.entries.all { it.needs <= most })
        assertEquals(listOf(Companion.BUNNY), Garden.unlockedCompanions(0))
    }

    @Test
    fun everyCompanionGivesItsAdvantage() {
        Companion.entries.forEach { c ->
            (1..3).forEach { bond ->
                val run = Garden.equip(Expedition.start(5), c, bond)
                assertTrue(run.level(c.perk) in 1..c.perk.max)
                assertTrue(Expedition.decode(Expedition.encode(run))!!.level(c.perk) == run.level(c.perk))
            }
        }
    }
}
