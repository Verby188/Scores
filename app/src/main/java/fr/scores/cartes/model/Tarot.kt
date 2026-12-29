package fr.scores.cartes.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlin.math.abs

enum class Contract(val label: String, val multiplier: Int) {
    PETITE("Petite", 1), GARDE("Garde", 2), GARDE_SANS("Garde sans", 4), GARDE_CONTRE("Garde contre", 6)
}

enum class Side(val label: String, val sign: Int) { NONE("Non", 0), ATTACK("Attaque", 1), DEFENSE("Défense", -1) }

enum class Handful(val label: String, val points: Int) {
    NONE("Aucune", 0), SIMPLE("Simple", 20), DOUBLE("Double", 30), TRIPLE("Triple", 40)
}

enum class Slam(val label: String, val points: Int) {
    NONE("Aucun", 0), ANNOUNCED("Annoncé réussi", 400), UNANNOUNCED("Non annoncé", 200), FAILED("Annoncé chuté", -200),
    DEFENSE("Par la défense", -200)
}

@Serializable
@SerialName("tarot")
data class TarotDeal(
    val takerId: Int,
    /** Joueur appelé, à 5 joueurs ; null si le preneur joue seul. */
    val partnerId: Int?,
    val contract: Contract,
    val oudlers: Int,
    val points: Int,
    val petitAuBout: Side = Side.NONE,
    val handful: Handful = Handful.NONE,
    val slam: Slam = Slam.NONE,
) : Deal {
    val margin get() = points - NEEDED[oudlers]
    val made get() = margin >= 0

    /** Points que chaque défenseur donne à l'attaque (négatif si le contrat chute). */
    val value: Int
        get() {
            val sign = if (made) 1 else -1
            return (sign * (25 + abs(margin)) + petitAuBout.sign * 10) * contract.multiplier +
                sign * handful.points + slam.points
        }

    fun scores(playerIds: List<Int>): Map<Int, Int> {
        val partner = partnerId?.takeIf { it != takerId && it in playerIds }
        val defenders = playerIds.count { it != takerId && it != partner }
        return playerIds.associateWith { id ->
            when (id) {
                takerId -> value * (defenders - if (partner != null) 1 else 0)
                partner -> value
                else -> -value
            }
        }
    }

    companion object {
        /** Points à atteindre selon le nombre de bouts (0 à 3). */
        val NEEDED = listOf(56, 51, 41, 36)
    }
}
