package fr.scores.cartes

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import fr.scores.cartes.data.GameStore
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Parcours complets dans la vraie activité ; les captures vont dans app/build/captures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w400dp-h800dp-xhdpi")
class AppFlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    private fun shot(name: String) {
        val file = File("build/captures/$name.png").apply { parentFile!!.mkdirs() }
        rule.waitForIdle()
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun text(t: String) = rule.onNodeWithText(t)
    private fun desc(d: String) = rule.onNodeWithContentDescription(d)

    private fun setup(type: String, vararg names: String) {
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(type))
        text(type).performClick()
        names.forEachIndexed { i, n -> text("Joueur ${i + 1}").performScrollTo().performTextInput(n) }
    }

    private fun score(name: String, value: String) = desc("Score de $name").performScrollTo().performTextInput(value)

    @Test fun skyjo_scores_negatifs_et_joueurs_en_cours_de_partie() {
        shot("accueil")
        setup("Skyjo", "Alice", "Bob", "Chloé", "David")
        shot("creation")
        text("Commencer").performClick()
        text("Alice distribue").assertIsDisplayed()

        text("Saisir la manche 1").performClick()
        score("Alice", "3")
        desc("Changer le signe pour Alice").performClick()
        score("Bob", "12")
        score("Chloé", "-1")
        shot("saisie")
        text("Enregistrer").performClick()
        text("Bob distribue").assertIsDisplayed()

        // Bob, qui devait distribuer, s'en va ; Emma arrive avec 7 points.
        desc("Gérer les joueurs").performClick()
        desc("Retirer Bob").performClick()
        text("Retirer").performClick()
        text("Ajouter un joueur").performClick()
        text("Nom").performTextInput("Emma")
        text("Score de départ").performTextInput("7")
        text("Ajouter").performClick()
        shot("joueurs")
        desc("Retour").performClick()
        text("Chloé distribue").assertIsDisplayed()
        shot("partie")

        val saved = GameStore(File(rule.activity.filesDir, "parties.json")).load().games.single()
        assertEquals(
            listOf("Alice" to -3, "Chloé" to -1, "David" to 0, "Emma" to 7),
            saved.ranking.map { it.entry.name to it.total },
        )

        // Correction puis suppression de la manche.
        rule.onNodeWithText("+12").performScrollTo().performClick()
        desc("Supprimer la manche").performClick()
        text("Supprimer").performClick()
        text("Alice distribue").assertIsDisplayed()
    }

    @Test fun belote_en_equipes_jusqu_a_la_victoire() {
        setup("Belote", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        text("Alice, Chloé").assertExists()
        text("Saisir la manche 1").performClick()
        text("Saisie libre").performClick()
        score("Équipe A", "1010")
        score("Équipe B", "152")
        text("Enregistrer").performClick()
        text("Victoire : Équipe A").assertIsDisplayed()
        shot("belote")
        text("Rejouer").performClick()
        rule.onAllNodesWithText("Rejouer").onLast().performClick()
        text("Bob distribue").assertIsDisplayed()
        text("Saisir la manche 1").assertIsDisplayed()
    }

    /** Choisit la [n]e option portant ce nom : preneur, capot, puis belote-rebelote. */
    private fun choose(name: String, n: Int) = rule.onAllNodesWithText(name)[n].performScrollTo().performClick()

    @Test fun belote_preneur_litige_puis_capot() {
        setup("Belote", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()

        text("Saisir la manche 1").performClick()
        choose("Équipe B", 0)
        text("Points Équipe A").performScrollTo().performTextInput("81")
        text("Litige : 80 points remis en jeu").assertExists()
        text("Enregistrer").performScrollTo().performClick()
        text("80 points en litige").assertIsDisplayed()

        text("Saisir la manche 2").performClick()
        choose("Équipe A", 0)
        text("Points Équipe B").performScrollTo().performTextInput("62")
        text("Équipe A +180   Équipe B +60").assertExists()
        shot("belote_contrat")
        choose("Équipe A", 1)
        choose("Équipe B", 2)
        text("Équipe A +330   Équipe B +20").assertExists()
        shot("belote_capot")
        text("Enregistrer").performScrollTo().performClick()
        text("410").assertExists()
    }

    @Test fun manille_ecart_avec_34() {
        setup("Manille", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        text("Saisir la manche 1").performClick()
        choose("Équipe A", 0)
        text("Points Équipe A").performScrollTo().performTextInput("40")
        text("Équipe A +6   Équipe B 0").assertExists()
        choose("Équipe B", 0)
        text("Contrat chuté : le preneur ne dépasse pas 34").assertExists()
        text("Équipe A +6   Équipe B 0").assertExists()
        shot("manille")
        choose("Équipe B", 1)
        text("Équipe A 0   Équipe B +34").assertExists()
    }

    @Test fun total_10_cartes_restantes_puis_correction() {
        setup("Total 10", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        text("Saisir la manche 1").performClick()
        text("Bob").performClick()
        text("Cartes restantes de Alice").performTextInput("4")
        text("Cartes restantes de Chloé").performTextInput("2")
        text("Enregistrer").assertIsNotEnabled()
        text("Cartes restantes de David").performTextInput("0")
        text("Alice -4   Bob +10   Chloé -2   David 0").assertExists()
        shot("total10")
        text("Enregistrer").performScrollTo().performClick()
        text("+10").performScrollTo().performClick()
        text("Cartes restantes de Alice").performTextReplacement("5")
        text("Enregistrer").performScrollTo().performClick()
        rule.onAllNodesWithText("-5").assertCountEquals(2)
    }

    @Test fun tarot_calcul_du_contrat() {
        setup("Tarot", "Alice", "Bob", "Chloé", "David")
        text("Commencer").performClick()
        text("Saisir la manche 1").performClick()
        text("Alice").performClick()
        text("2").performClick()
        text("Points de la défense").performTextInput("42")
        text("Contrat réussi de 8").assertExists()
        shot("tarot")
        text("Enregistrer").performScrollTo().performClick()
        text("198").assertExists()
        rule.activityRule.scenario.recreate()
        text("198").assertExists()
    }
}
