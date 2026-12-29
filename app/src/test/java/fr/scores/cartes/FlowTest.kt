package fr.scores.cartes

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import fr.scores.cartes.data.GameStore
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Outils communs aux parcours complets dans la vraie activité ; les captures vont dans app/build/captures. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "fr-w400dp-h800dp-xhdpi")
abstract class FlowTest {
    @get:Rule val rule = createAndroidComposeRule<MainActivity>()

    protected fun shot(name: String) {
        val file = File("build/captures/$name.png").apply { parentFile!!.mkdirs() }
        rule.waitForIdle()
        rule.runOnUiThread {
            val view = rule.activity.window.decorView
            val bitmap = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(bitmap))
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    protected fun text(t: String) = rule.onNodeWithText(t)
    protected fun desc(d: String) = rule.onNodeWithContentDescription(d)

    /** Fait défiler la liste de l'écran jusqu'à ce texte. */
    protected fun bring(t: String): SemanticsNodeInteraction {
        rule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(t))
        return text(t)
    }

    protected fun setup(type: String, vararg names: String) {
        bring(type).performClick()
        names.forEachIndexed { i, n -> text("Joueur ${i + 1}").performScrollTo().performTextInput(n) }
    }

    protected fun store() = GameStore(File(rule.activity.filesDir, "parties.json")).load()

    protected fun score(name: String, value: String) = desc("Score de $name").performScrollTo().performTextInput(value)

    /** Choisit la [n]e option portant ce nom : preneur, capot, puis belote-rebelote. */
    protected fun choose(name: String, n: Int) = rule.onAllNodesWithText(name)[n].performScrollTo().performClick()
}
