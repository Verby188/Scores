package fr.scores.cartes.model

import kotlinx.serialization.Serializable

/** Réglages proposés par défaut pour chaque jeu ; tous restent modifiables à la création d'une partie. */
@Serializable
enum class GameType(
    val label: String,
    val symbol: String,
    val highWins: Boolean,
    val target: Int?,
    val maxRounds: Int?,
    val teams: Boolean,
    val defaultPlayers: Int,
    val hint: String,
) {
    BELOTE("Belote", "♠", true, 1000, null, true, 4, "Deux équipes, première à 1000 points"),
    MANILLE("Manille", "♣", true, 100, null, true, 4, "Deux équipes, première à 100 points"),
    TAROT("Tarot", "★", true, null, null, false, 4, "Calcul automatique du contrat, 3 à 5 joueurs"),
    CINQ_ROIS("5 Rois", "♛", false, null, 11, false, 4, "11 manches, le plus petit total gagne"),
    TOTAL_10("Total 10", "10", true, null, 5, false, 4, "5 manches, +10 au gagnant, points négatifs pour les autres"),
    UNO("Uno", "U", true, 500, null, false, 4, "Le gagnant marque les cartes adverses, premier à 500"),
    SKYJO("Skyjo", "▦", false, 100, null, false, 4, "Fin à 100 points, le plus petit total gagne");

    val contract: ContractRules?
        get() = when (this) {
            BELOTE -> ContractRules.BELOTE
            MANILLE -> ContractRules.MANILLE
            else -> null
        }

    val capotPoints: Int?
        get() = when (this) {
            BELOTE -> 252
            MANILLE -> 68
            else -> null
        }

    /** Information propre à la manche (numérotée à partir de 1). */
    fun roundInfo(round: Int): String? =
        if (this == CINQ_ROIS && round in 1..11) "${round + 2} cartes" else null
}
