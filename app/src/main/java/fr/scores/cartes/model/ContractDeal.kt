package fr.scores.cartes.model

/** Barème des jeux à deux camps où un preneur doit faire plus de la moitié des points. */
enum class ContractRules(val total: Int, val belote: Boolean, val carryTie: Boolean) {
    /** 152 points de cartes et 10 de der. */
    BELOTE(162, true, true),

    /** 60 points de cartes et 1 par pli. */
    MANILLE(68, false, false),
}

enum class Outcome { MADE, FAILED, TIE }

data class ContractDeal(
    val rules: ContractRules,
    val takerId: Int,
    val defenderId: Int,
    /** Points faits par le preneur, hors belote-rebelote ; ignorés en cas de capot. */
    val takerPoints: Int,
    val capotPoints: Int,
    /** Camp qui a fait tous les plis. */
    val capotId: Int? = null,
    /** Camp qui a annoncé belote-rebelote. */
    val beloteId: Int? = null,
    /** Points restés en litige à la manche précédente, pour le gagnant de celle-ci. */
    val carried: Int = 0,
) {
    private fun belote(id: Int) = if (id == beloteId) 20 else 0
    private val attack get() = takerPoints + belote(takerId)
    private val defense get() = rules.total - takerPoints + belote(defenderId)

    val outcome: Outcome
        get() = when {
            capotId != null -> if (capotId == takerId) Outcome.MADE else Outcome.FAILED
            attack > defense -> Outcome.MADE
            attack < defense -> Outcome.FAILED
            else -> Outcome.TIE
        }

    /** Points remis en jeu à la manche suivante. */
    val pending get() = if (outcome == Outcome.TIE && rules.carryTie) carried + attack else 0

    val scores: Map<Int, Int>
        get() = when {
            capotId != null -> winnerTakes(capotId, capotPoints)
            outcome == Outcome.MADE -> mapOf(takerId to attack + carried, defenderId to defense)
            outcome == Outcome.FAILED -> winnerTakes(defenderId, rules.total)
            else -> mapOf(takerId to 0, defenderId to if (rules.carryTie) defense else 0)
        }

    /** Le perdant ne garde que sa belote-rebelote. */
    private fun winnerTakes(winner: Int, points: Int): Map<Int, Int> {
        val loser = if (winner == takerId) defenderId else takerId
        return mapOf(winner to points + belote(winner) + carried, loser to belote(loser))
    }
}
