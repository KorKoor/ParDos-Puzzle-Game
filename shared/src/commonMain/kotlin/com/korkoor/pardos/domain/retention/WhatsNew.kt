package com.korkoor.pardos.domain.retention

/** Una novedad que se muestra una sola vez a quien actualiza la app. [icon] es una clave que la app traduce a un dibujo. */
data class WhatsNewItem(val icon: String, val title: String, val body: String)

/**
 * Diálogo de "Novedades" tras una actualización. Se muestra una vez por versión y solo a quien ya jugaba:
 * un jugador nuevo no necesita saber qué cambió.
 */
object WhatsNew {
    /** Código de versión a partir del cual existen estas novedades. */
    const val SINCE_VERSION = 24
    const val MAX_ITEMS = 5

    val items: List<WhatsNewItem> = listOf(
        WhatsNewItem("league", "¡Feliz año nuevo!", "Fuegos artificiales, confeti y la app vestida de medianoche y oro hasta el 10 de enero."),
        WhatsNewItem("duel", "Las 12 campanadas", "Doce retos como las doce uvas. Complétalos y llévate la skin Nochevieja."),
        WhatsNewItem("chest", "Tu regalo de regreso", "Monedas del año, gemas y un cofre épico te esperan en el menú."),
        WhatsNewItem("map", "Tu año en ParDos", "Mira tus números del año y compártelos con quien quieras retar."),
        WhatsNewItem("settings", "Más jefes y secretos", "Jefe de la semana, retos bonus, Frenesí, Calma y un bestiario por completar.")
    ).also { check(it.size <= MAX_ITEMS) }

    /**
     * ¿Mostrar las novedades?
     * [lastSeenVersion] = última versión cuyas novedades ya viste (0 = ninguna); [isFreshInstall] = instalación nueva.
     */
    fun shouldShow(lastSeenVersion: Int, currentVersion: Int, isFreshInstall: Boolean): Boolean {
        if (isFreshInstall) return false
        if (currentVersion < SINCE_VERSION) return false
        return lastSeenVersion < SINCE_VERSION
    }
}
