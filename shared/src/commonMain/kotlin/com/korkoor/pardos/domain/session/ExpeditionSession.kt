package com.korkoor.pardos.domain.session

import com.korkoor.pardos.domain.expedition.ExStatus
import com.korkoor.pardos.domain.expedition.Expedition
import com.korkoor.pardos.domain.expedition.ExpeditionState
import com.korkoor.pardos.domain.expedition.Perk
import com.korkoor.pardos.domain.garden.Companion
import com.korkoor.pardos.domain.garden.Garden
import com.korkoor.pardos.domain.level.Guardians
import com.korkoor.pardos.domain.logic.Direction

/** La Expedición y el Jardín para la app de iPhone. La app guarda el texto de [saved]; aquí vive el deshacer. */
class ExpeditionSession {
    private var state: ExpeditionState? = null
    private var history = emptyList<ExpeditionState>()

    private fun companionOf(name: String) = Companion.entries.firstOrNull { it.name == name } ?: Companion.BUNNY

    /** Retoma la partida guardada o empieza una con la ventaja del compañero. */
    fun open(saved: String, companion: String, together: Int, seed: Int): String {
        history = emptyList()
        val c = companionOf(companion)
        state = Expedition.decode(saved.ifEmpty { null }) ?: Garden.equip(Expedition.start(seed), c, Garden.bond(together))
        return snapshot()
    }

    /** [dir]: 0 arriba, 1 abajo, 2 izquierda, 3 derecha. */
    fun move(dir: Int): String {
        val now = state ?: return ""
        val direction = when (dir) { 0 -> Direction.UP; 1 -> Direction.DOWN; 2 -> Direction.LEFT; else -> Direction.RIGHT }
        val next = Expedition.move(now, direction)
        if (next !== now) {
            history = if (next.stage != now.stage || next.status != ExStatus.PLAYING) emptyList() else (history + now).takeLast(12)
            state = next
        }
        return snapshot()
    }

    fun undo(): String {
        val now = state ?: return ""
        val previous = history.lastOrNull()
        if (previous != null && now.undos > 0 && now.status == ExStatus.PLAYING) {
            history = history.dropLast(1)
            state = previous.copy(undos = now.undos - 1)
        }
        return snapshot()
    }

    fun broom(): String {
        state = state?.let { Expedition.broom(it) }
        return snapshot()
    }

    fun choose(perk: String): String {
        val now = state ?: return ""
        Perk.entries.firstOrNull { it.name == perk }?.let { state = Expedition.choose(now, it) }
        history = emptyList()
        return snapshot()
    }

    /** Texto para guardar; vacío cuando la expedición ya terminó. */
    fun saved(): String = state?.takeIf { it.status != ExStatus.LOST }?.let { Expedition.encode(it) }.orEmpty()

    fun snapshot(): String {
        val s = state ?: return ""
        val portals = Expedition.portalsOf(s)?.let { "${it.first},${it.second}" }.orEmpty()
        val tiles = s.tiles.joinToString(",") {
            "{\"id\":${it.id},\"value\":${it.value},\"kind\":\"${it.kind.name.lowercase()}\",\"row\":${it.row},\"col\":${it.col},\"merged\":${it.merged},\"born\":${it.born}}"
        }
        val board = "{\"size\":${Expedition.SIZE},\"walls\":[],\"portals\":[$portals],\"tiles\":[$tiles],\"status\":\"${s.status.name.lowercase()}\"," +
            "\"score\":0,\"moves\":${s.moves},\"bonusMs\":0,\"star\":-1,\"target\":${s.target}}"
        val choices = s.choices.joinToString(",") {
            "{\"key\":\"${it.name}\",\"title\":\"${it.title}\",\"detail\":\"${it.detail}\",\"level\":${s.level(it)}}"
        }
        return "{\"board\":$board,\"stage\":${s.stage},\"lives\":${s.lives},\"undos\":${s.undos},\"brooms\":${s.brooms}," +
            "\"canUndo\":${s.undos > 0 && history.isNotEmpty()},\"coins\":${Expedition.payout(s)},\"gems\":${s.gems},\"boss\":${s.isBoss}," +
            "\"bossHp\":${s.bossHp},\"bossMax\":${s.bossMax},\"guardian\":${quote(s.guardian)}," +
            "\"taunt\":${quote(if (s.isBoss) Guardians.tauntOf(s.guardian).orEmpty() else "")}," +
            "\"motif\":\"${Guardians.motifOf(s.guardian).name}\",\"art\":\"${Garden.guardianArt(s.guardian)}\",\"thanks\":${quote(Garden.thanksOf(s.guardian))}," +
            "\"attack\":\"${Expedition.nextAttack(s).title}\",\"attackIn\":${Expedition.ATTACK_EVERY - s.moves % Expedition.ATTACK_EVERY}," +
            "\"fog\":${s.fog > 0},\"choices\":[$choices]}"
    }

    /**
     * El jardín. [recovered]: nombres separados por "|". [bonds]: tableros superados con cada compañero, como "BUNNY:3,CAT:12".
     */
    fun garden(stars: Int, recovered: String, bonds: String): String {
        val guardians = recovered.split("|").filter { it.isNotEmpty() }
        val together = bonds.split(",").mapNotNull { e -> e.split(":").takeIf { it.size == 2 }?.let { it[0] to (it[1].toIntOrNull() ?: 0) } }.toMap()
        val items = Garden.items.joinToString(",") {
            "{\"art\":\"${it.art}\",\"name\":${quote(it.name)},\"stars\":${it.stars},\"open\":${stars >= it.stars}}"
        }
        val companions = Companion.entries.joinToString(",") {
            "{\"key\":\"${it.name}\",\"art\":\"${it.art}\",\"title\":${quote(it.title)},\"ability\":${quote(it.ability)},\"line\":${quote(it.line)}," +
                "\"needs\":${it.needs},\"open\":${guardians.size >= it.needs},\"bond\":${Garden.bond(together[it.name] ?: 0)}}"
        }
        val friends = guardians.joinToString(",") { "{\"name\":${quote(it)},\"art\":\"${Garden.guardianArt(it)}\",\"thanks\":${quote(Garden.thanksOf(it))}}" }
        val story = Garden.story.joinToString(",") {
            "{\"seeds\":${it.seeds},\"title\":${quote(it.title)},\"text\":${quote(it.text)},\"open\":${guardians.size >= it.seeds}}"
        }
        return "{\"items\":[$items],\"companions\":[$companions],\"guardians\":[$friends],\"story\":[$story]}"
    }

    private fun quote(text: String): String = "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
}
