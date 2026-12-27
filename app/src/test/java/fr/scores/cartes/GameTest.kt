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

    private fun belote(points: Int, capot: Int? = null, belote: Int? = null, carried: Int = 0) =
        ContractDeal(1, 2, Split.of(ContractRules.BELOTE, points), 252, capot, belote, carried)

    @Test fun `belote reussie ou chutee`() {
        assertEquals(mapOf(1 to 100, 2 to 62), belote(100).scores)
        assertEquals(mapOf(1 to 0, 2 to 162), belote(70).scores)
    }

    @Test fun `la belote-rebelote compte pour le contrat et reste au perdant`() {
        assertEquals(mapOf(1 to 95, 2 to 87), belote(75, belote = 1).scores)
        assertEquals(mapOf(1 to 20, 2 to 162), belote(60, belote = 1).scores)
        assertEquals(mapOf(1 to 0, 2 to 182), belote(85, belote = 2).scores)
    }

    @Test fun `capot de belote pour chaque camp`() {
        assertEquals(mapOf(1 to 252, 2 to 20), belote(0, capot = 1, belote = 2).scores)
        assertEquals(mapOf(1 to 20, 2 to 252), belote(0, capot = 2, belote = 1).scores)
    }

    @Test fun `litige remis en jeu et cumule`() {
        val tie = belote(81)
        assertEquals(mapOf(1 to 0, 2 to 81), tie.scores)
        assertEquals(81, tie.pending)
        assertEquals(162, belote(81, carried = 81).pending)
        assertEquals(mapOf(1 to 181, 2 to 62), belote(100, carried = 81).scores)
        assertEquals(mapOf(1 to 0, 2 to 243), belote(50, carried = 81).scores)
    }

    @Test fun `manille reussie chutee nulle et capot`() {
        fun deal(p: Int, capot: Int? = null) = ContractDeal(1, 2, Split.of(ContractRules.MANILLE, p), 34, capot)
        assertEquals(mapOf(1 to 6, 2 to 0), deal(40).scores)
        assertEquals(mapOf(1 to 0, 2 to 1), deal(33).scores)
        assertEquals(mapOf(1 to 0, 2 to 6), deal(28).scores)
        assertEquals(Outcome.FAILED, deal(28).outcome)
        assertEquals(mapOf(1 to 0, 2 to 0), deal(34).scores)
        assertEquals(0, deal(34).pending)
        assertEquals(mapOf(1 to 34, 2 to 0), deal(0, 1).scores)
    }

    @Test fun `une correction garde les points en litige`() {
        val g = game().addRound(emptyMap(), 81)
        assertEquals(81, g.editRound(0, mapOf(0 to 1)).pendingBefore(1))
        assertEquals(0, g.editRound(0, emptyMap(), 0).pendingBefore(1))
    }

    @Test fun `chelem de la defense au tarot`() {
        // Petite, 0 bout, 0 point : -(25 + 56) - 200 = -281
        val d = TarotDeal(0, null, Contract.PETITE, 0, 0, slam = Slam.DEFENSE)
        assertEquals(mapOf(0 to -562, 1 to 281, 2 to 281), d.scores(listOf(0, 1, 2)))
    }

    private fun rounded(points: Int, capot: Int? = null, belote: Int? = null) =
        ContractDeal(1, 2, Split.of(ContractRules.BELOTE_ARRONDIE, points), 250, capot, belote)

    @Test fun `belote arrondie a la dizaine`() {
        assertEquals(mapOf(1 to 100, 2 to 60), rounded(100).scores)
        assertEquals(mapOf(1 to 100, 2 to 60), rounded(97).scores)
        assertEquals(mapOf(1 to 0, 2 to 160), rounded(70).scores)
        assertEquals(mapOf(1 to 120, 2 to 60), rounded(100, belote = 1).scores)
        assertEquals(mapOf(1 to 250, 2 to 0), rounded(0, capot = 1).scores)
    }

    @Test fun `les points exacts decident du gagnant avant l arrondi`() {
        assertEquals(mapOf(1 to 80, 2 to 80), rounded(82).scores)
        assertEquals(Outcome.MADE, rounded(82).outcome)
        assertEquals(Outcome.FAILED, rounded(78).outcome)
        assertEquals(Outcome.TIE, rounded(81).outcome)
        assertEquals(Outcome.TIE, rounded(80).outcome)
        assertEquals(80, rounded(80).pending)
    }

    @Test fun `l arrondi ne depend pas du camp saisi et fait toujours 160`() {
        for (p in 0..162) if (p % 10 != 0 && (162 - p) % 10 != 0) {
            val s = Split.of(ContractRules.BELOTE_ARRONDIE, p)
            assertEquals(s, Split.of(ContractRules.BELOTE_ARRONDIE, 162 - p).swapped())
            assertEquals(160, s.markedFirst + s.markedSecond)
            assertEquals("$p", 0, s.markedFirst % 10)
            assertTrue("$p", kotlin.math.abs(s.markedFirst - p) <= 6)
        }
    }

    @Test fun `total 10`() {
        val d = Total10Deal(1, mapOf(0 to 4, 2 to 0))
        assertEquals(mapOf(0 to -4, 1 to 10, 2 to 0), d.scores)
        assertEquals(d, Total10Deal.from(d.scores))
        assertNull(Total10Deal.from(mapOf(0 to 3, 1 to 10)))
    }
}
