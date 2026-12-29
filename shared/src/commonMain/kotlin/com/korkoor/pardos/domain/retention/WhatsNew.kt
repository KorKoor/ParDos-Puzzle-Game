package com.korkoor.pardos.domain.retention

/** Una novedad que se muestra una sola vez a quien actualiza la app. [icon] es una clave que la app traduce a un dibujo. */
data class WhatsNewItem(val icon: String, val title: String, val body: String)

/**
 * Diálogo de "Novedades" tras una actualización. Se muestra una vez por versión y solo a quien ya jugaba:
 * un jugador nuevo no necesita saber qué cambió.
 */
object WhatsNew {
    /** Código de versión a partir del cual existen estas novedades. */
    const val SINCE_VERSION = 25
    const val MAX_ITEMS = 5

    val items: List<WhatsNewItem> = listOf(
        WhatsNewItem("league", "¡Feliz año nuevo!", "Fuegos, las 12 campanadas y tu regalo de regreso hasta el 10 de enero."),
        WhatsNewItem("duel", "Expedición", "Comodines, bombas, hielo y una mejora a elegir tras cada tablero."),
        WhatsNewItem("map", "El Jardín y los Guardianes", "Recupera las semillas, reconstruye tu jardín y elige compañero."),
        WhatsNewItem("chest", "El Panteón", "60 jefes en 12 salas, cada uno con sus propias reglas."),
        WhatsNewItem("settings", "Más bonito y con widget", "Álbum ilustrado, sonidos nuevos y tu racha en la pantalla de inicio.")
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
