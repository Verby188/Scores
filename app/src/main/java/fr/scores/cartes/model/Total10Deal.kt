package fr.scores.cartes.model

/** Total 10 : 10 points à celui qui l'annonce, -1 par carte restante pour chacun des autres. */
data class Total10Deal(val winnerId: Int, val cardsLeft: Map<Int, Int>) {
    val scores: Map<Int, Int>
        get() = cardsLeft.mapValues { -it.value } + (winnerId to 10)

    companion object {
        /** Retrouve la donne d'une manche déjà marquée, ou null si elle a été saisie autrement. */
        fun from(scores: Map<Int, Int>): Total10Deal? {
            val winner = scores.keys.singleOrNull { scores[it] == 10 } ?: return null
            val others = scores - winner
            return if (others.values.all { it <= 0 }) Total10Deal(winner, others.mapValues { -it.value }) else null
        }
    }
}
