package com.korkoor.pardos.data.local

import android.content.Context
import com.korkoor.pardos.domain.collection.ChestType
import com.korkoor.pardos.domain.events.NewYear
import com.korkoor.pardos.domain.shop.TileSkin

/** Guarda el progreso de "Las 12 campanadas" y entrega los premios. Cada año empieza de cero. */
class NewYearStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("pardos_newyear", Context.MODE_PRIVATE)
    private val economy = EconomyManager(appContext)

    val year: Int get() = NewYear.celebratedYear(LocalDay.today())
    val active: Boolean get() = NewYear.isWindow(LocalDay.today())
    private fun key(name: String) = "${year}_$name"

    fun progress() = NewYear.Progress(
        wins = prefs.getInt(key("wins"), 0),
        stars = prefs.getInt(key("stars"), 0),
        perfects = prefs.getInt(key("perfects"), 0),
        merges = prefs.getInt(key("merges"), 0),
        maxTile = prefs.getInt(key("maxTile"), 0),
        dailies = prefs.getInt(key("dailies"), 0),
        bosses = prefs.getInt(key("bosses"), 0)
    )

    /** Se llama en cada victoria; fuera de la temporada no hace nada. */
    fun onWin(stars: Int, merges: Int, maxTile: Int, daily: Boolean, boss: Boolean) {
        if (!active) return
        val p = progress().afterWin(stars, merges, maxTile, daily, boss)
        prefs.edit()
            .putInt(key("wins"), p.wins).putInt(key("stars"), p.stars).putInt(key("perfects"), p.perfects)
            .putInt(key("merges"), p.merges).putInt(key("maxTile"), p.maxTile).putInt(key("dailies"), p.dailies)
            .putInt(key("bosses"), p.bosses).apply()
    }

    fun claimed(number: Int): Boolean = prefs.getBoolean(key("bell$number"), false)

    fun claimedCount(): Int = NewYear.bells.count { claimed(it.number) }

    fun claimableCount(): Int {
        val p = progress()
        return NewYear.bells.count { it.done(p) && !claimed(it.number) }
    }

    /** Cobra una campanada cumplida. Al cobrar la 12 se regala además la skin Nochevieja. */
    fun claim(number: Int): Boolean {
        val bell = NewYear.bells.firstOrNull { it.number == number } ?: return false
        if (claimed(number) || !bell.done(progress())) return false
        prefs.edit().putBoolean(key("bell$number"), true).apply()
        economy.addCoins(bell.coins)
        economy.addGems(bell.gems)
        if (bell.epicChests > 0) CollectionManager(appContext).addChests(ChestType.EPIC, bell.epicChests)
        if (number == NewYear.bells.size) economy.grantSkin(TileSkin.NEWYEAR)
        return true
    }

    val giftClaimed: Boolean get() = prefs.getBoolean(key("gift"), false)

    fun claimGift(): Boolean {
        if (!active || giftClaimed) return false
        prefs.edit().putBoolean(key("gift"), true).apply()
        economy.addCoins(NewYear.giftCoins(LocalDay.today()))
        economy.addGems(NewYear.GIFT_GEMS)
        CollectionManager(appContext).addChests(ChestType.EPIC, NewYear.GIFT_EPIC_CHESTS)
        return true
    }

    /** Resumen del año: (niveles superados, estrellas). */
    fun campaignTotals(): Pair<Int, Int> {
        val levels = LevelProgressStore(appContext.getSharedPreferences("pardos_storage", Context.MODE_PRIVATE))
        var won = 0
        var stars = 0
        for (level in 1..com.korkoor.pardos.domain.level.LevelCatalog.TOTAL_LEVELS) {
            val s = levels.starsFor(com.korkoor.pardos.domain.model.GameMode.CLASICO, level)
            if (s > 0) { won++; stars += s }
        }
        return won to stars
    }
}
