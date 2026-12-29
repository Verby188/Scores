package fr.scores.cartes.model

/** Barème des jeux à deux camps où un preneur doit faire plus de la moitié des points. */
enum class ContractRules(val total: Int, val belote: Boolean, val carryTie: Boolean, val rounded: Boolean = false) {
    /** 152 points de cartes et 10 de der. */
    BELOTE(162, true, true),

    /** La même, marquée à la dizaine. */
    BELOTE_ARRONDIE(160, true, true, true),

    /** Belote aux enchères : le preneur doit atteindre son annonce. */
    COINCHE(160, true, false, true),

    /** 60 points de cartes et 1 par pli ; seul le gagnant marque, ce qui dépasse la moitié (34). */
    MANILLE(68, false, false),
}

/**
 * Partage des points d'une donne. [first] et [second] servent à savoir qui a gagné ; quand on arrondit, ce sont
 * les points réels (sur 162) si l'un des deux n'est pas une dizaine, sinon les points déjà arrondis (sur 160).
 */
data class Split(val rules: ContractRules, val first: Int, val second: Int) {
    val markedFirst: Int
        get() = when {
            !rules.rounded -> first
            first >= second -> roundUpFromSix(first)
            else -> rules.total - roundUpFromSix(second)
        }
    val markedSecond get() = rules.total - markedFirst

    fun swapped() = Split(rules, second, first)

    // On arrondit le plus grand et l'autre reçoit la différence : le total reste 160 quel que soit le camp saisi.
    private fun roundUpFromSix(points: Int) = (points + 4) / 10 * 10

    companion object {
        fun maxInput(rules: ContractRules) = if (rules.rounded) 162 else rules.total

        /** [points] est ce qu'a fait le premier camp. */
        fun of(rules: ContractRules, points: Int): Split {
            val exact = rules.rounded && points % 10 != 0
            return Split(rules, points, (if (exact) 162 else rules.total) - points)
        }
    }
}

enum class Outcome { MADE, FAILED, TIE }

data class ContractDeal(
    val takerId: Int,
    val defenderId: Int,
    /** Partage preneur / défense, hors belote-rebelote ; ignorés en cas de capot. */
    val points: Split,
    val capotPoints: Int,
    /** Camp qui a fait tous les plis. */
    val capotId: Int? = null,
    /** Camp qui a annoncé belote-rebelote. */
    val beloteId: Int? = null,
    /** Points restés en litige à la manche précédente, pour le gagnant de celle-ci. */
    val carried: Int = 0,
    /** Annonce du preneur à la coinche ; [CAPOT_BID] pour un capot annoncé. */
    val bid: Int = 0,
    /** 2 si coinché, 4 si surcoinché. */
    val multiplier: Int = 1,
) {
    private val rules get() = points.rules

    private fun belote(id: Int) = if (id == beloteId) 20 else 0
    private val attack get() = points.first + belote(takerId)
    private val defense get() = points.second + belote(defenderId)
    private val markedAttack get() = points.markedFirst + belote(takerId)
    private val markedDefense get() = points.markedSecond + belote(defenderId)

    val outcome: Outcome
        get() = when {
            capotId != null -> if (capotId == takerId) Outcome.MADE else Outcome.FAILED
            rules == ContractRules.COINCHE ->
                if (bid != CAPOT_BID && attack >= bid) Outcome.MADE else Outcome.FAILED
            attack > defense -> Outcome.MADE
            attack < defense -> Outcome.FAILED
            else -> Outcome.TIE
        }

    /** Points remis en jeu à la manche suivante. */
    val pending get() = if (outcome == Outcome.TIE && rules.carryTie) carried + markedAttack else 0

    val scores: Map<Int, Int>
        get() = when {
            rules == ContractRules.COINCHE -> coinche()
            capotId != null -> winnerTakes(capotId, capotPoints)
            rules == ContractRules.MANILLE -> mapOf(takerId to overHalf(points.first), defenderId to overHalf(points.second))
            outcome == Outcome.MADE -> mapOf(takerId to markedAttack + carried, defenderId to markedDefense)
            outcome == Outcome.FAILED -> winnerTakes(defenderId, rules.total)
            else -> mapOf(takerId to 0, defenderId to markedDefense)
        }

    /** Le gagnant marque ses points et l'annonce, multipliés si on a coinché ; la belote-rebelote reste à part. */
    private fun coinche(): Map<Int, Int> {
        val announced = if (bid == CAPOT_BID) capotPoints else bid
        val all = if (capotId != null) capotPoints else rules.total
        return if (outcome == Outcome.MADE) {
            val made = if (capotId != null) capotPoints else points.markedFirst
            val left = if (capotId != null) 0 else points.markedSecond
            mapOf(takerId to (made + announced) * multiplier + belote(takerId), defenderId to left + belote(defenderId))
        } else {
            mapOf(takerId to belote(takerId), defenderId to (all + announced) * multiplier + belote(defenderId))
        }
    }

    private fun overHalf(points: Int) = (points - rules.total / 2).coerceAtLeast(0)

    /** Le perdant ne garde que sa belote-rebelote. */
    private fun winnerTakes(winner: Int, points: Int): Map<Int, Int> {
        val loser = if (winner == takerId) defenderId else takerId
        return mapOf(winner to points + belote(winner) + carried, loser to belote(loser))
    }

    companion object {
        const val CAPOT_BID = 250
        val BIDS = (80..160 step 10) + CAPOT_BID
    }
}
