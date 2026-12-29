package com.korkoor.pardos.domain.garden

import com.korkoor.pardos.domain.expedition.ExpeditionState
import com.korkoor.pardos.domain.expedition.Perk

/**
 * El Jardín y los Guardianes: los guardianes se llevaron las semillas del jardín. Al vencerlos en la Expedición vuelven con
 * ellas y se quedan a vivir allí. El jardín además se reconstruye con las estrellas de la campaña (no es otra moneda: las
 * estrellas no se gastan, solo abren adornos).
 */
data class GardenItem(val art: String, val name: String, val stars: Int)

/** Un compañero da una ventaja al empezar cada expedición y crece al superar tableros con él. */
enum class Companion(val art: String, val title: String, val perk: Perk, val needs: Int, val ability: String, val line: String) {
    BUNNY("animal.BUNNY", "Brote", Perk.UNDO, 0, "Empiezas con más deshacer", "Si te equivocas, saltamos atrás juntos."),
    CAT("animal.CAT", "Miga", Perk.WILDS, 1, "Aparecen más comodines", "Encontré algo brillante. Te va a gustar."),
    BEAR("animal.BEAR", "Nuez", Perk.BROOM, 2, "Empiezas con escobas", "Yo barro, tú piensas."),
    PANDA("animal.PANDA", "Bambú", Perk.SEED, 3, "Cada tablero empieza con una ficha grande", "Planté una antes de que llegaras."),
    TURTLE("animal.TURTLE", "Coral", Perk.LIFE, 5, "Una vida extra", "Despacio se llega. Y si no, repetimos."),
    OWL("animal.OWL", "Luna", Perk.CALM, 7, "Algunas jugadas no traen ficha nueva", "Respira. El tablero también puede esperar."),
    DRAGON("animal.DRAGON", "Ascua", Perk.MIGHT, 10, "Más daño a los guardianes", "A ese le gano con un estornudo."),
    RACCOON("animal.RACCOON", "Pillo", Perk.GOLD, 14, "Más monedas al volver", "Lo que encuentre es nuestro. Mayormente.")
}

/** Una página de la historia; se abre al recuperar [seeds] guardianes. */
data class StoryPage(val seeds: Int, val title: String, val text: String)

object Garden {
    val items: List<GardenItem> = listOf(
        GardenItem("prop.flower_a", "Primeras flores", 0),
        GardenItem("prop.rock_a", "Piedra de meditar", 10),
        GardenItem("prop.bush_a", "Arbusto", 25),
        GardenItem("prop.fence", "Cerca", 45),
        GardenItem("prop.mushroom", "Seta", 70),
        GardenItem("prop.lamp_post", "Farol", 100),
        GardenItem("prop.bamboo_a", "Bambú", 140),
        GardenItem("prop.stump", "Tocón", 180),
        GardenItem("prop.cherry_a", "Cerezo", 240),
        GardenItem("prop.signpost", "Cartel del jardín", 320),
        GardenItem("prop.pines_a", "Pinos", 420),
        GardenItem("prop.lanterns_a", "Linternas", 550),
        GardenItem("prop.firefly", "Luciérnagas", 700),
        GardenItem("prop.river_a", "Río", 900)
    )

    fun unlocked(stars: Int): List<GardenItem> = items.filter { stars >= it.stars }
    fun next(stars: Int): GardenItem? = items.firstOrNull { stars < it.stars }

    /** Caras que puede tener un guardián; el mismo nombre siempre da la misma cara. */
    private val faces = listOf("OWL", "DRAGON", "WOLF", "BAT", "GHOST", "PHOENIX", "LION", "FOX", "RACCOON", "TIGER", "PUMPKIN", "ROBOT", "ALIEN", "BEAR", "TURTLE", "CAT")
    fun guardianArt(name: String): String = "animal." + faces[name.sumOf { it.code }.mod(faces.size)]

    private val thanks = listOf(
        "Toma, tu semilla. La cuidé... casi siempre.",
        "Jugaste limpio. Me quedo a regar.",
        "No me llevé nada que no quisiera devolver.",
        "Aquí se está mejor que en la sombra.",
        "¿Puedo quedarme junto a las flores?",
        "La próxima partida te echo una mano.",
        "Hacía mucho que nadie me ganaba. Gracias.",
        "El jardín suena distinto contigo aquí."
    )

    fun thanksOf(name: String): String = thanks[name.sumOf { it.code * 7 }.mod(thanks.size)]

    val story: List<StoryPage> = listOf(
        StoryPage(0, "El jardín dormido", "Una noche, el jardín donde nacían los números se quedó sin semillas. Los guardianes se las llevaron para que nadie las pisara, y sin ellas todo se apagó. Junta fichas, gana tableros y ve a buscarlas."),
        StoryPage(1, "La primera semilla", "Brotó algo pequeño entre las piedras. El guardián que venciste no era malo: solo tenía miedo de que la semilla se perdiera. Ahora vive aquí."),
        StoryPage(3, "Voces en el agua", "Con tres semillas volvió el rumor del río. Los guardianes cuentan que hubo un Gran Silencio, y que cada uno guardó lo que pudo."),
        StoryPage(6, "La noche de los faroles", "Ya son seis. Por primera vez alguien encendió un farol. Dicen que la semilla más antigua sigue muy lejos, donde los tableros se cierran solos."),
        StoryPage(10, "El cerezo recuerda", "El cerezo floreció con diez semillas. En su corteza hay marcas: alguien, hace mucho, sumaba aquí cada tarde. Se parecen a las tuyas."),
        StoryPage(16, "Casi primavera", "El jardín está lleno de pasos. Los guardianes ya no vigilan: juegan. Solo faltan las semillas de los más tercos."),
        StoryPage(24, "El jardín despierto", "Todas las semillas han vuelto. Nadie tiene que guardarlas ya, porque ahora hay quien las cuide. Gracias por quedarte.")
    )

    fun openPages(seeds: Int): List<StoryPage> = story.filter { seeds >= it.seeds }

    fun unlockedCompanions(seeds: Int): List<Companion> = Companion.entries.filter { seeds >= it.needs }

    /** Vínculo 1 a 3 según los tableros superados juntos. */
    fun bond(stagesTogether: Int): Int = when {
        stagesTogether >= 30 -> 3
        stagesTogether >= 10 -> 2
        else -> 1
    }

    /** Aplica la ventaja del compañero a una expedición recién empezada. */
    fun equip(run: ExpeditionState, companion: Companion, bond: Int): ExpeditionState {
        val level = when (companion.perk) {
            Perk.LIFE -> if (bond >= 3) 2 else 1
            Perk.CALM -> if (bond >= 3) 2 else 1
            else -> bond
        }.coerceIn(1, companion.perk.max)
        val st = run.copy(perks = run.perks + (companion.perk to level))
        return when (companion.perk) {
            Perk.UNDO -> st.copy(undos = st.undos + 1 + level)
            Perk.BROOM -> st.copy(brooms = st.brooms + level)
            Perk.LIFE -> st.copy(lives = st.lives + level)
            else -> st
        }
    }
}
