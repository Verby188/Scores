package fr.scores.cartes.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Ce qui a été saisi pour calculer une manche ; gardé avec elle pour pouvoir la corriger dans le même formulaire. */
@Serializable
sealed interface Deal

/** Belote, coinche et manille. [points] est ce qui a été tapé, pour le premier camp si [typedFirst]. */
@Serializable
@SerialName("contrat")
data class ContractInput(
    val takerId: Int,
    val points: Int?,
    val typedFirst: Boolean,
    val capotId: Int? = null,
    val beloteId: Int? = null,
    val bid: Int? = null,
    val multiplier: Int = 1,
) : Deal

/** Total 10 : 10 points à celui qui l'annonce, -1 par carte restante pour chacun des autres. */
@Serializable
@SerialName("total10")
data class Total10Deal(val winnerId: Int, val cardsLeft: Map<Int, Int>) : Deal {
    val scores: Map<Int, Int>
        get() = cardsLeft.mapValues { -it.value } + (winnerId to 10)

    companion object {
        /** Retrouve la donne d'une manche marquée avant que les donnes soient gardées, ou null si c'est impossible. */
        fun from(scores: Map<Int, Int>): Total10Deal? {
            val winner = scores.keys.singleOrNull { scores[it] == 10 } ?: return null
            val others = scores - winner
            return if (others.values.all { it <= 0 }) Total10Deal(winner, others.mapValues { -it.value }) else null
        }
    }
}

/** Uno : [left] donne la valeur des cartes restant à chacun des autres. */
@Serializable
@SerialName("uno")
data class UnoDeal(val winnerId: Int, val left: Map<Int, Int>) : Deal {
    /** Le gagnant marque la somme ; si c'est le plus petit total qui gagne, chacun garde ses propres points. */
    fun scores(highWins: Boolean): Map<Int, Int> =
        if (highWins) left.mapValues { 0 } + (winnerId to left.values.sum()) else left + (winnerId to 0)
}

/** Skyjo : [closerId] a retourné sa dernière carte en premier. */
@Serializable
@SerialName("skyjo")
data class SkyjoDeal(val closerId: Int, val points: Map<Int, Int>) : Deal {
    /** Doublé si un autre joueur fait aussi bien ou mieux, et seulement pour un score positif. */
    val doubled: Boolean
        get() {
            val own = points.getValue(closerId)
            return own > 0 && points.any { (id, p) -> id != closerId && p <= own }
        }
    val scores get() = if (doubled) points + (closerId to points.getValue(closerId) * 2) else points
}
