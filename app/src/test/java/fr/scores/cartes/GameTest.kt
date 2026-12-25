package fr.scores.cartes

import fr.scores.cartes.model.*
import org.junit.Assert.*
import org.junit.Test

class GameTest {
    private fun game(type: GameType = GameType.SKYJO, n: Int = 3) =
        Game("g", type, 0, List(n) { Player(it, "J$it") }, dealerId = 0)

    @Test fun `la donne tourne et boucle`() {
        var g = game()
        val dealers = List(4) { g.dealerId.also { g = g.addRound(emptyMap()) } }
        assertEquals(listOf(0, 1, 2, 0), dealers)
    }

    @Test fun `scores positifs et negatifs`() {
        val g = game().addRound(mapOf(0 to -2, 1 to 10, 2 to 0)).addRound(mapOf(0 to -5, 1 to 3, 2 to 1))
        assertEquals(listOf(-7, 1, 13), g.ranking.map { it.total })
        assertEquals("J0", g.winners.single().name)
    }

    @Test fun `ex aequo partagent le rang`() {
        val g = game().addRound(mapOf(0 to 5, 1 to 5, 2 to 9))
        assertEquals(listOf(1, 1, 3), g.ranking.map { it.rank })
    }

    @Test fun `retirer le distributeur passe la donne au suivant`() {
        val g = game().addRound(emptyMap()).removePlayer(1)
        assertEquals(2, g.dealerId)
        assertEquals(0, g.nextDealer.id)
        assertEquals(1, g.restorePlayer(1).addRound(emptyMap()).addRound(emptyMap()).dealerId)
    }

    @Test fun `on garde au moins deux joueurs`() {
        val g = game().removePlayer(0)
        assertEquals(g, g.removePlayer(1))
    }

    @Test fun `joueur ajoute en cours de partie`() {
        val g = game().addRound(mapOf(0 to 1, 1 to 2, 2 to 3)).addPlayer("Zoé", -4)
        assertEquals(-4, g.total(g.entries.last()))
        assertEquals(3, g.setDealer(2).nextDealer.id)
    }

    @Test fun `un joueur parti ne termine pas la partie et n est pas classe`() {
        val g = game().addRound(mapOf(0 to 120, 1 to 2, 2 to 3))
        assertTrue(g.isOver)
        assertFalse(g.removePlayer(0).isOver)
        assertEquals(2, g.removePlayer(0).ranking.size)
    }

    @Test fun `supprimer la derniere manche rend la donne`() {
        val g = game().addRound(emptyMap()).addRound(emptyMap())
        assertEquals(1, g.deleteRound(1).dealerId)
        assertEquals(2, g.deleteRound(0).dealerId)
    }

    @Test fun `fin au nombre de manches`() {
        var g = game(GameType.TOTAL_10)
        repeat(4) { g = g.addRound(mapOf(0 to 10, 1 to -4, 2 to -1)) }
        assertFalse(g.isOver)
        g = g.addRound(mapOf(0 to 10, 1 to -4, 2 to -1))
        assertTrue(g.isOver)
        assertEquals("J0", g.winners.single().name)
    }

    @Test fun `en equipes les scores vont aux equipes et la donne aux joueurs`() {
        val g = Game(
            "g", GameType.BELOTE, 0, List(4) { Player(it, "J$it", teamId = -1 - it % 2) },
            listOf(Team(-1, "A"), Team(-2, "B")), dealerId = 3,
        ).addRound(mapOf(-1 to 1000, -2 to 62))
        assertEquals(0, g.dealerId)
        assertEquals("A", g.winners.single().name)
        assertTrue(g.isOver)
    }

    @Test fun `rejouer repart de zero sans les absents`() {
        val g = game(n = 4).addRound(mapOf(0 to 5)).removePlayer(3).rematch("h", 1)
        assertEquals(3, g.players.size)
        assertTrue(g.rounds.isEmpty())
        assertEquals(1, g.dealerId)
    }

    @Test fun `tarot a quatre`() {
        // Garde, 2 bouts, 49 points : (25 + 8) x 2 = 66
        val d = TarotDeal(0, null, Contract.GARDE, 2, 49)
        assertEquals(mapOf(0 to 198, 1 to -66, 2 to -66, 3 to -66), d.scores(listOf(0, 1, 2, 3)))
    }

    @Test fun `tarot chute avec petit au bout et poignee`() {
        // Petite, 1 bout, 45 points : -(25 + 6) + 10 - 20 = -41
        val d = TarotDeal(0, null, Contract.PETITE, 1, 45, Side.ATTACK, Handful.SIMPLE)
        assertEquals(mapOf(0 to -82, 1 to 41, 2 to 41), d.scores(listOf(0, 1, 2)))
    }

    @Test fun `tarot a cinq avec et sans appele`() {
        val ids = listOf(0, 1, 2, 3, 4)
        val d = TarotDeal(0, 2, Contract.GARDE, 3, 36)
        assertEquals(mapOf(0 to 100, 1 to -50, 2 to 50, 3 to -50, 4 to -50), d.scores(ids))
        assertEquals(200, d.copy(partnerId = null).scores(ids)[0])
        assertEquals(0, d.scores(ids).values.sum())
    }
}
