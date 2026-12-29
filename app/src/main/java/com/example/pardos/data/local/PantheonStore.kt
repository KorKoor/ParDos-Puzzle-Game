package com.korkoor.pardos.data.local

import android.content.Context
import com.korkoor.pardos.domain.collection.ChestType
import com.korkoor.pardos.domain.level.Pantheon

/** Estrellas y premios del Panteón. Va aparte de la campaña: ganar aquí no mueve tu nivel ni tus récords del mapa. */
class PantheonStore(private val context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("pardos_pantheon", Context.MODE_PRIVATE)

    fun stars(level: Int): Int = prefs.getInt("stars_$level", 0)
    val beaten: Int get() = Pantheon.bosses.count { stars(it.id) > 0 }

    /** Un jefe se abre al vencer al anterior. */
    fun unlocked(boss: Pantheon.Boss): Boolean = boss.index == 0 || stars(boss.id - 1) > 0

    data class Reward(val coins: Int, val gems: Int, val chest: ChestType?)

    /** Guarda la victoria y paga solo la primera vez (los jefes de sala traen además un cofre). */
    fun win(level: Int, newStars: Int): Reward {
        val boss = Pantheon.bossOf(level) ?: return Reward(0, 0, null)
        val before = stars(level)
        if (newStars > before) prefs.edit().putInt("stars_$level", newStars.coerceIn(1, 3)).apply()
        if (before > 0) return Reward(0, 0, null)
        val economy = EconomyManager(context)
        val coins = Pantheon.coinsFor(boss)
        val gems = Pantheon.gemsFor(boss)
        economy.addCoins(coins)
        economy.addGems(gems)
        val chest = if (boss.isRoomBoss) (if (boss.room >= 8) ChestType.EPIC else ChestType.RARE) else null
        chest?.let { CollectionManager(context).addChests(it, 1) }
        return Reward(coins, gems, chest)
    }
}
