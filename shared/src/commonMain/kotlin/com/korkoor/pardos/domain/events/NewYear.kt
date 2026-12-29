package com.korkoor.pardos.domain.events

import com.korkoor.pardos.domain.retention.Civil

/**
 * Año nuevo: del 29 de diciembre al 10 de enero la app se viste de fiesta y aparecen "Las 12 campanadas", doce retos
 * (como las doce uvas) que se cumplen jugando. Todo se calcula con el día local, sin servidor.
 */
object NewYear {
    /** ¿Estamos en la temporada de año nuevo? */
    fun isWindow(epochDay: Int): Boolean {
        val c = Civil.fromEpochDay(epochDay)
        return (c.month == 12 && c.day >= 29) || (c.month == 1 && c.day <= 10)
    }

    /** El año que se celebra: en diciembre es el que viene; en enero, el que acaba de empezar. */
    fun celebratedYear(epochDay: Int): Int {
        val c = Civil.fromEpochDay(epochDay)
        return if (c.month == 12) c.year + 1 else c.year
    }

    /** Lo que se cuenta durante la temporada (solo partidas ganadas). */
    data class Progress(
        val wins: Int = 0,
        val stars: Int = 0,
        val perfects: Int = 0,
        val merges: Int = 0,
        val maxTile: Int = 0,
        val dailies: Int = 0,
        val bosses: Int = 0
    ) {
        fun afterWin(stars: Int, merges: Int, maxTile: Int, daily: Boolean, boss: Boolean) = Progress(
            wins = wins + 1,
            stars = this.stars + stars,
            perfects = perfects + if (stars >= 3) 1 else 0,
            merges = this.merges + merges,
            maxTile = maxOf(this.maxTile, maxTile),
            dailies = dailies + if (daily) 1 else 0,
            bosses = bosses + if (boss) 1 else 0
        )
    }

    data class Bell(val number: Int, val title: String, val target: Int, val coins: Int, val gems: Int, val epicChests: Int, val current: (Progress) -> Int) {
        fun value(p: Progress): Int = current(p).coerceAtMost(target)
        fun done(p: Progress): Boolean = current(p) >= target
    }

    val bells: List<Bell> = listOf(
        Bell(1, "Gana tu primer nivel", 1, 150, 3, 0) { it.wins },
        Bell(2, "Gana 3 niveles", 3, 200, 3, 0) { it.wins },
        Bell(3, "Consigue 10 estrellas", 10, 200, 5, 0) { it.stars },
        Bell(4, "Junta 100 parejas", 100, 250, 5, 0) { it.merges },
        Bell(5, "Logra 3 estrellas en 3 niveles", 3, 250, 5, 0) { it.perfects },
        Bell(6, "Forma la ficha 256", 256, 300, 10, 1) { it.maxTile },
        Bell(7, "Completa un reto diario", 1, 300, 5, 0) { it.dailies },
        Bell(8, "Gana 10 niveles", 10, 350, 8, 0) { it.wins },
        Bell(9, "Consigue 25 estrellas", 25, 350, 8, 0) { it.stars },
        Bell(10, "Junta 500 parejas", 500, 400, 10, 0) { it.merges },
        Bell(11, "Vence a un jefe", 1, 500, 12, 0) { it.bosses },
        Bell(12, "Gana 20 niveles", 20, 1000, 50, 2) { it.wins }
    )

    /** Regalo de bienvenida (una vez por temporada): tantas monedas como el año que empieza. */
    fun giftCoins(epochDay: Int): Int = celebratedYear(epochDay)
    const val GIFT_GEMS = 27
    const val GIFT_EPIC_CHESTS = 1

    /** Texto para compartir el resumen del año. */
    fun recapText(year: Int, levels: Int, stars: Int, playerLevel: Int, bestStreak: Int): String =
        "Mi $year en ParDos\n" +
            "• $levels niveles superados\n" +
            "• $stars estrellas\n" +
            "• Nivel $playerLevel de jugador\n" +
            "• Mejor racha: $bestStreak días\n" +
            "¿Me ganas en ${year + 1}? https://play.google.com/store/apps/details?id=com.korkoor.pardos"
}
