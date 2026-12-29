package fr.scores.cartes.model

data class PlayerStats(
    val name: String,
    val played: Int,
    val won: Int,
    /** Plus longue série de victoires. */
    val streak: Int,
    /** Meilleur total sur une partie ; null si plusieurs jeux sont mélangés. */
    val best: Int?,
)

/** Bilan des parties terminées, d'un seul jeu si [type] est donné. Un joueur est reconnu à son nom. */
fun playerStats(games: List<Game>, type: GameType? = null): List<PlayerStats> {
    class Result(val name: String, val won: Boolean, val total: Int?)

    val results = games.filter { it.isOver && (type == null || it.type == type) }
        .sortedBy { it.updatedAt }
        .flatMap { game ->
            val winners = game.winners.map { it.id }.toSet()
            val totals = game.entries.associate { it.id to game.total(it) }
            game.activePlayers.map { player ->
                val entry = player.teamId?.takeIf { game.teams.isNotEmpty() } ?: player.id
                // Un total n'est comparable qu'entre parties du même jeu gagnées dans le même sens.
                Result(player.name, entry in winners, totals[entry].takeIf { type != null && game.highWins == type.highWins })
            }
        }
    return results.groupBy { it.name.lowercase() }.values.map { list ->
        var run = 0
        val streak = list.maxOf { run = if (it.won) run + 1 else 0; run }
        val totals = list.mapNotNull { it.total }
        PlayerStats(
            name = list.last().name,
            played = list.size,
            won = list.count { it.won },
            streak = streak,
            best = if (type?.highWins == true) totals.maxOrNull() else totals.minOrNull(),
        )
    }.sortedWith(compareByDescending<PlayerStats> { it.won }.thenBy { it.played }.thenBy { it.name.lowercase() })
}
