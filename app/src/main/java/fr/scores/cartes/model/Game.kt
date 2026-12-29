package fr.scores.cartes.model

import kotlinx.serialization.Serializable

@Serializable
data class Player(
    val id: Int,
    val name: String,
    /** Un joueur parti garde ses scores mais ne distribue plus et n'est plus classé. */
    val active: Boolean = true,
    /** Total de départ, utile pour un joueur arrivé en cours de partie. */
    val startScore: Int = 0,
    val teamId: Int? = null,
)

@Serializable
data class Team(val id: Int, val name: String)

/** [scores] est indexé par l'identifiant du joueur, ou de l'équipe pour une partie en équipes. */
@Serializable
data class Round(
    val dealerId: Int,
    val scores: Map<Int, Int>,
    /** Points en litige, remis en jeu à la manche suivante. */
    val pending: Int = 0,
    /** Null pour une saisie libre. */
    val deal: Deal? = null,
)

/** Ligne de score : un joueur ou une équipe. */
data class Entry(val id: Int, val name: String, val active: Boolean, val startScore: Int)

data class Ranked(val rank: Int, val entry: Entry, val total: Int)

@Serializable
data class Game(
    val id: String,
    val type: GameType,
    val updatedAt: Long,
    /** Dans l'ordre de distribution. */
    val players: List<Player>,
    val teams: List<Team> = emptyList(),
    val rounds: List<Round> = emptyList(),
    val dealerId: Int,
    val highWins: Boolean = type.highWins,
    val target: Int? = type.target,
    val maxRounds: Int? = type.maxRounds,
    val capotPoints: Int? = type.capotPoints,
    /** Belote marquée à la dizaine, sur 160 ; faux pour les parties créées avant cette option. */
    val rounded: Boolean = false,
    /** Terminée à la main, utile pour un jeu sans limite. */
    val finished: Boolean = false,
) {
    val contract get() = if (rounded && type == GameType.BELOTE) ContractRules.BELOTE_ARRONDIE else type.contract
    val activePlayers get() = players.filter { it.active }
    val dealer get() = players.first { it.id == dealerId }
    val nextDealer get() = players.first { it.id == activeAfter(dealerId) }

    val entries: List<Entry>
        get() = if (teams.isNotEmpty()) teams.map { Entry(it.id, it.name, true, 0) }
        else players.map { Entry(it.id, it.name, it.active, it.startScore) }

    /** Rang stable d'un joueur ou d'une équipe, pour lui garder la même couleur. */
    fun colorIndex(entryId: Int) = if (entryId < 0) -entryId - 1 else entryId

    val activeEntries get() = entries.filter { it.active }

    fun total(entry: Entry) = entry.startScore + rounds.sumOf { it.scores[entry.id] ?: 0 }

    /** Classement des participants actifs ; les ex æquo partagent le même rang. */
    val ranking: List<Ranked>
        get() {
            val totals = activeEntries.map { it to total(it) }
            return totals.map { (entry, total) ->
                Ranked(1 + totals.count { (_, o) -> if (highWins) o > total else o < total }, entry, total)
            }.sortedBy { it.rank }
        }

    val isOver: Boolean
        get() = rounds.isNotEmpty() &&
            (finished || (maxRounds != null && rounds.size >= maxRounds) ||
                (target != null && activeEntries.any { total(it) >= target }))

    val winners get() = ranking.filter { it.rank == 1 }.map { it.entry }

    /** Premier joueur actif qui suit [id] autour de la table. */
    private fun activeAfter(id: Int): Int {
        val start = players.indexOfFirst { it.id == id }
        return (1..players.size).map { players[(start + it) % players.size] }.first { it.active }.id
    }

    /** Points en litige avant la manche [index]. */
    fun pendingBefore(index: Int) = rounds.getOrNull(index - 1)?.pending ?: 0

    fun addRound(scores: Map<Int, Int>, pending: Int = 0, deal: Deal? = null) =
        copy(finished = false, rounds = rounds + Round(dealerId, scores, pending, deal), dealerId = activeAfter(dealerId))

    fun editRound(index: Int, scores: Map<Int, Int>, pending: Int = rounds[index].pending, deal: Deal? = null) =
        copy(rounds = rounds.mapIndexed { i, r -> if (i == index) r.copy(scores = scores, pending = pending, deal = deal) else r })

    /** Supprimer la dernière manche rend la donne à celui qui l'avait distribuée. */
    fun deleteRound(index: Int): Game {
        val removed = rounds[index]
        val givesBack = index == rounds.lastIndex && activePlayers.any { it.id == removed.dealerId }
        return copy(
            rounds = rounds.filterIndexed { i, _ -> i != index },
            dealerId = if (givesBack) removed.dealerId else dealerId,
        )
    }

    /** Annule la dernière saisie, correction ou suppression de manche faite depuis [before]. */
    fun undoTo(before: Game) = copy(
        rounds = before.rounds,
        dealerId = if (activePlayers.any { it.id == before.dealerId }) before.dealerId else dealerId,
        finished = before.finished,
    )

    /** Totaux successifs de [entry], départ compris. */
    fun history(entry: Entry): List<Int> = rounds.runningFold(entry.startScore) { sum, r -> sum + (r.scores[entry.id] ?: 0) }

    fun shareText(): String {
        val title = "${type.label} · ${rounds.size} manche" + if (rounds.size > 1) "s" else ""
        val lines = ranking.map { r ->
            val members = activePlayers.filter { teams.isNotEmpty() && it.teamId == r.entry.id }.joinToString(", ") { it.name }
            "${r.rank}. ${r.entry.name}" + (if (members.isEmpty()) "" else " ($members)") + " : ${r.total}"
        }
        return (listOf(title) + lines).joinToString("\n")
    }

    /** Faux si un fichier importé décrit une partie que l'application ne pourrait pas afficher. */
    val isValid: Boolean
        get() {
            val ids = players.map { it.id }
            return ids.distinct().size == ids.size && ids.none { it < 0 } && (target == null || target > 0) && activePlayers.size >= 2 &&
                activePlayers.any { it.id == dealerId } &&
                (teams.isEmpty() || (teams.size == 2 && teams.all { it.id < 0 }))
        }

    fun setDealer(id: Int) = if (activePlayers.any { it.id == id }) copy(dealerId = id) else this

    fun addPlayer(name: String, startScore: Int = 0, teamId: Int? = null) = copy(
        players = players + Player(players.maxOf { it.id } + 1, name, true, startScore, teamId),
    )

    val canRemovePlayer get() = activePlayers.size > 2

    fun removePlayer(id: Int): Game {
        if (!canRemovePlayer || activePlayers.none { it.id == id }) return this
        val left = copy(players = players.map { if (it.id == id) it.copy(active = false) else it })
        return if (dealerId == id) left.copy(dealerId = left.activeAfter(id)) else left
    }

    fun restorePlayer(id: Int) =
        copy(players = players.map { if (it.id == id) it.copy(active = true) else it })

    fun renamePlayer(id: Int, name: String) =
        copy(players = players.map { if (it.id == id) it.copy(name = name) else it })

    fun movePlayer(id: Int, offset: Int): Game {
        val from = players.indexOfFirst { it.id == id }
        val to = from + offset
        if (from < 0 || to !in players.indices) return this
        return copy(players = players.toMutableList().apply { add(to, removeAt(from)) })
    }

    /** Nouvelle partie avec les joueurs présents et les mêmes réglages ; la donne continue de tourner. */
    fun rematch(newId: String, now: Long) = copy(
        id = newId,
        updatedAt = now,
        players = activePlayers.map { it.copy(startScore = 0) },
        rounds = emptyList(),
        finished = false,
    )
}
