package com.herberthorst.bibelquiz.ui

import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performScrollTo
import androidx.test.espresso.Espresso
import com.herberthorst.bibelquiz.data.AdvanceDelay
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.herberthorst.bibelquiz.BibelQuizApp
import com.herberthorst.bibelquiz.MainActivity
import com.herberthorst.bibelquiz.data.Area
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import android.os.Looper
import java.time.Duration
import kotlin.random.Random

@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xhdpi")
class AppUiTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app get() = ApplicationProvider.getApplicationContext<BibelQuizApp>()

    @Before
    fun setUp() {
        app.container.random = Random(42)
    }

    private fun launch(): ActivityScenario<MainActivity> = ActivityScenario.launch(MainActivity::class.java)

    private fun waitForQuestion() = compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)

    private fun questionText(): String =
        compose.onNodeWithTag("questionText").fetchSemanticsNode().config
            .first { it.key.name == "Text" }.value.toString()

    private fun ActivityScenario<MainActivity>.back() = onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun startsInQuiz_backOpensMenu_secondBackClosesApp() {
        val scenario = launch()
        waitForQuestion()

        scenario.back()
        compose.onNodeWithText("Lernspiele").assertIsDisplayed()

        scenario.back()
        compose.waitForIdle()
        var finishing = false
        scenario.onActivity { finishing = it.isFinishing }
        assertTrue("Zurück im Menü soll die App schließen", finishing)
    }

    @Test
    fun reopensLastUsedArea() {
        val scenario = launch()
        waitForQuestion()
        scenario.back()
        compose.onNodeWithText("Bücher sortieren").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("trayBook"), 5_000)
        assertEquals(Area.SORT, app.container.store.lastArea)
        scenario.close()

        launch()
        compose.waitUntilAtLeastOneExists(hasTestTag("trayBook"), 5_000)
        compose.onNodeWithText("Bücher sortieren").assertIsDisplayed()
    }

    @Test
    fun answeringShowsPassageAndContinuesAutomatically() {
        launch()
        waitForQuestion()
        val first = questionText()
        compose.onNodeWithTag("answer0").performClick()
        compose.onAllNodesWithTag("passage")[0].assertIsDisplayed()

        // Kein Weiter-Button: nach kurzer Pause kommt automatisch die nächste Frage.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(2100))
        compose.waitForIdle()
        assertNotEquals(first, questionText())

        // Vorherige Frage lässt sich ansehen und wieder verlassen.
        compose.onNodeWithTag("reviewButton").performClick()
        compose.onNodeWithText("Vorherige Frage – nur zum Ansehen").assertIsDisplayed()
        assertEquals(first, questionText())
        compose.onNodeWithTag("backToCurrent").performClick()
        assertNotEquals(first, questionText())
    }

    @Test
    fun tipNeedsHalfSecondHold_bookHiddenUntilTip() {
        launch()
        waitForQuestion()
        compose.onNodeWithTag("bookChip").assertDoesNotExist()

        // Kurz antippen reicht nicht.
        compose.onNodeWithTag("tipButton").performTouchInput { click(center) }
        compose.waitForIdle()
        compose.onNodeWithTag("passage").assertDoesNotExist()

        // Eine halbe Sekunde halten deckt Bibelstelle und Buch auf.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("tipButton").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(300)
        compose.onNodeWithTag("passage").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(300)
        compose.onRoot().performTouchInput { up() } // der Tipp-Button ist dann schon weg
        compose.mainClock.autoAdvance = true
        compose.onAllNodesWithTag("passage")[0].assertIsDisplayed()
        compose.onNodeWithTag("bookChip").assertIsDisplayed()
    }

    @Test
    fun bookHintCanBeSwitchedOn() {
        app.container.store.showBook = true
        launch()
        waitForQuestion()
        compose.onNodeWithTag("bookChip").assertIsDisplayed()
        compose.onNodeWithTag("passage").assertDoesNotExist()
        app.container.store.showBook = false
    }

    @Test
    fun manualAdvanceWaitsForWeiter() {
        app.container.store.advanceDelay = AdvanceDelay.MANUAL
        launch()
        waitForQuestion()
        val first = questionText()
        compose.onNodeWithTag("answer0").performClick()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(4000))
        compose.waitForIdle()
        assertEquals(first, questionText())
        compose.onNodeWithTag("nextButton").performClick()
        assertNotEquals(first, questionText())
        compose.onNodeWithTag("nextButton").assertDoesNotExist()
    }

    @Test
    fun filterResetNeedsLongHold() {
        launch()
        waitForQuestion()
        compose.onNodeWithTag("filterButton").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Fragen auswählen"), 5_000)
        compose.onNodeWithTag("category_type:Zitate").performClick()
        compose.onNodeWithTag("resetFilter").performScrollTo()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("resetFilter").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("resetFilter").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.onNodeWithText("Auswahl zurückgesetzt").assertDoesNotExist()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("resetFilter").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(1600)
        compose.onNodeWithTag("resetFilter").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitUntilAtLeastOneExists(hasText("Auswahl zurückgesetzt"), 5_000)
    }

    @Test
    fun filterLimitsCategories() {
        launch()
        waitForQuestion()
        compose.onNodeWithTag("filterButton").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Fragen auswählen"), 5_000)
        compose.onNodeWithTag("category_type:Zitate").performClick()
        // Schließen übernimmt die Auswahl.
        Espresso.pressBack()
        compose.waitUntilAtLeastOneExists(hasText("2 Kategorien"), 5_000)
        assertEquals(setOf("type:Allgemeine Fragen", "zahlen"), app.container.store.quizFilter.categories)
    }

    @Test
    fun filterSheetNeverHangsHalfPulled() {
        launch()
        waitForQuestion()
        compose.onNodeWithTag("filterButton").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Fragen auswählen"), 5_000)
        compose.waitForIdle()
        fun top() = compose.onNodeWithTag("filterCount").fetchSemanticsNode().boundsInRoot.top
        val start = top()
        fun pull(tag: String, step: Float, delay: Long) = compose.onNodeWithTag(tag).performTouchInput {
            down(center)
            repeat(5) { moveBy(androidx.compose.ui.geometry.Offset(0f, step), delayMillis = delay) }
            up()
        }
        // In der Liste ziehen scrollt nur, das Fenster bleibt, wo es ist.
        pull("category_type:Zitate", 15f, 40)
        compose.waitForIdle()
        assertEquals(start, top(), 1f)
        // An der Überschrift kurz ziehen: federt zurück.
        pull("filterCount", 12f, 40)
        compose.waitForIdle()
        assertEquals(start, top(), 1f)
        // An der Überschrift nach unten wischen: gleitet hinaus und übernimmt die Auswahl.
        compose.onNodeWithTag("category_type:Zitate").performClick()
        pull("filterCount", 20f, 10)
        compose.waitUntilAtLeastOneExists(hasText("2 Kategorien"), 5_000)
    }
}
