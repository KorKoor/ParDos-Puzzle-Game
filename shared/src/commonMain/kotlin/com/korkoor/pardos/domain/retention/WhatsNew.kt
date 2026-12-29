package com.korkoor.pardos.domain.retention

/** Una novedad que se muestra una sola vez a quien actualiza la app. [icon] es una clave que la app traduce a un dibujo. */
data class WhatsNewItem(val icon: String, val title: String, val body: String)

/**
 * Diálogo de "Novedades" tras una actualización. Se muestra una vez por versión y solo a quien ya jugaba:
 * un jugador nuevo no necesita saber qué cambió.
 */
object WhatsNew {
    /** Código de versión a partir del cual existen estas novedades. */
    const val SINCE_VERSION = 26
    const val MAX_ITEMS = 5

    val items: List<WhatsNewItem> = listOf(
        WhatsNewItem("league", "Cinco modos nuevos", "Acertijos del día, contrarreloj, relax y tableros con forma."),
        WhatsNewItem("map", "Crea tus niveles", "Dibuja un tablero y compártelo con un código."),
        WhatsNewItem("chest", "Fichas nuevas", "Imán, cadena, fantasma, roca y portales en la Expedición."),
        WhatsNewItem("duel", "Jefes con más trucos", "Encadenan, revuelven, debilitan y tapan los números."),
        WhatsNewItem("settings", "Tres idiomas y tablets", "Español, inglés y portugués, y pantallas grandes.")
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
