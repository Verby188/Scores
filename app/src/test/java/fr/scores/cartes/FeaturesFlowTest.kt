package fr.scores.cartes

import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.*
import androidx.lifecycle.ViewModelProvider
import org.junit.Assert.*
import org.junit.Test
import org.robolectric.Shadows.shadowOf
import java.io.File

class FeaturesFlowTest : FlowTest() {
    private val vm get() = ViewModelProvider(rule.activity)[ScoresViewModel::class.java]
    private fun keepsScreenOn() = rule.runOnIdle {
        fun any(v: android.view.View): Boolean =
            v.keepScreenOn || (v is android.view.ViewGroup && (0 until v.childCount).any { any(v.getChildAt(it)) })
        any(rule.activity.window.decorView)
    }

    @Test fun coinche_correction_dans_le_meme_formulaire_puis_annulation() {
        setup("Coinche", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        text("Saisir la manche 1").performClick()
        choose("Équipe A", 0)
        text("100").performClick()
        text("Coinché ×2").performClick()
        text("Points Équipe A").performScrollTo().performTextInput("110")
        desc("Équipe A +420, Équipe B +50").assertExists()
        shot("coinche")
        text("Enregistrer").performClick()
        text("Manche 1 enregistrée").assertIsDisplayed()

        // La correction retrouve toute la donne.
        bring("+420").performClick()
        desc("Équipe A +420, Équipe B +50").assertExists()
        text("Points Équipe A").performScrollTo().performTextReplacement("90")
        text("Contrat chuté").assertExists()
        text("Enregistrer").performClick()
        bring("+520").assertExists()

        text("Annuler").performClick()
        bring("+420").assertExists()
        text("Bob distribue").assertExists()
    }

    @Test fun annuler_une_nouvelle_manche_rend_la_donne() {
        setup("Skyjo", "Alice", "Bob", "Chloé", "David")
        assertFalse(keepsScreenOn())
        text("Commencer").performClick()
        assertTrue(keepsScreenOn())
        text("Saisir la manche 1").performClick()
        choose("Bob", 0)
        score("Alice", "5"); score("Bob", "12"); score("Chloé", "20"); score("David", "9")
        text("Score doublé pour Bob : 24").assertExists()
        shot("skyjo_double")
        text("Enregistrer").performClick()
        text("Bob distribue").assertExists()
        text("Annuler").performClick()
        text("Alice distribue").assertExists()
        text("Saisir la manche 1").assertExists()

        repeat(5) { round ->
            text("Saisir la manche ${round + 1}").performClick()
            choose("Alice", 0)
            score("Alice", "${round * 2 - 3}"); score("Bob", "${14 - round}"); score("Chloé", "${6 + round * 3}"); score("David", "11")
            text("Enregistrer").performClick()
        }
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText("Évolution"))
        text("Après la manche 5").assertExists()
        shot("courbe")
        desc("Courbe des totaux sur 5 manches").performTouchInput { click(centerLeft) }
        text("Au départ").assertExists()
        desc("Retour").performClick()
        assertFalse(keepsScreenOn())
    }

    @Test fun uno_terminer_partager_statistiques_et_sauvegarde() {
        setup("Uno", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        text("Saisir la manche 1").performClick()
        choose("Bob", 0)
        text("Points restants de Alice").performTextInput("10")
        text("Points restants de Chloé").performTextInput("25")
        text("Points restants de David").performTextInput("0")
        desc("Alice 0, Bob +35, Chloé 0, David 0").assertExists()
        text("Enregistrer").performClick()

        desc("Menu").performClick()
        text("Terminer la partie").performClick()
        text("Victoire : Bob").assertIsDisplayed()
        desc("Partager le résultat").performClick()
        val sent = shadowOf(rule.activity).nextStartedActivity.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)!!
        assertEquals("Uno · 1 manche\n1. Bob : 35\n2. Alice : 0\n2. Chloé : 0\n2. David : 0", sent.getStringExtra(Intent.EXTRA_TEXT))

        desc("Retour").performClick()
        text("Statistiques").performClick()
        text("1 victoire").assertIsDisplayed()
        text("1 partie · 100 % gagnées").assertIsDisplayed()
        text("Uno").performClick()
        text("1 partie · 100 % gagnées · meilleur score 35").assertIsDisplayed()
        shot("statistiques")
        desc("Retour").performClick()

        // Export, suppression, puis import.
        val file = Uri.fromFile(File(rule.activity.cacheDir, "export.json"))
        rule.runOnIdle { vm.exportTo(file) }
        rule.waitUntil { rule.onAllNodesWithText("1 partie exportée.").fetchSemanticsNodes().isNotEmpty() }
        rule.runOnIdle { vm.delete(vm.state.games.single().id); vm.message = null }
        text("Mes parties").assertDoesNotExist()
        rule.runOnIdle { vm.importFrom(file) }
        rule.waitUntil { vm.state.games.isNotEmpty() }
        text("Uno · terminée").assertExists()
        rule.runOnIdle { vm.importFrom(Uri.fromFile(File(rule.activity.cacheDir, "absent.json"))) }
        rule.waitUntil { vm.message?.startsWith("Ce fichier") == true }
    }

    @Test fun joueurs_habituels() {
        setup("Skyjo", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        desc("Retour").performClick()
        bring("Tarot").performClick()
        desc("Retirer le joueur 2").performClick()
        text("Joueurs habituels").performScrollTo()
        shot("habituels")
        desc("Choisir Bob").performScrollTo().performClick()
        desc("Choisir Bob").assertDoesNotExist()
        text("Commencer").performClick()
        assertEquals(listOf("Alice", "Chloé", "David", "Bob"), vm.state.games.first().players.map { it.name })

        desc("Retour").performClick()
        bring("Tarot").performClick()
        desc("Retirer le joueur 1").performClick()
        text("Modifier").performScrollTo().performClick()
        desc("Oublier Alice").performScrollTo().performClick()
        assertEquals(listOf("Bob", "Chloé", "David"), vm.state.players)
    }
}
