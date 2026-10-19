package com.herberthorst.bibelquiz.ui

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.herberthorst.bibelquiz.BibelQuizApp
import com.herberthorst.bibelquiz.MainActivity
import com.herberthorst.bibelquiz.data.Area
import com.herberthorst.bibelquiz.data.ThemeMode
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.random.Random

/** Erzeugt die Screenshots für die Vorschau (Ordner android/screenshots). */
@OptIn(ExperimentalTestApi::class)
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h914dp-xhdpi")
class ScreenshotTest {

    @get:Rule
    val compose = createEmptyComposeRule()

    private val app get() = ApplicationProvider.getApplicationContext<BibelQuizApp>()
    private val dir = File(System.getProperty("screenshot.dir") ?: "build/screenshots").apply { mkdirs() }

    private fun shot(name: String) {
        compose.waitForIdle()
        captureScreenRoboImage(File(dir, "$name.png").path)
    }

    private fun start(area: Area = Area.QUIZ, theme: ThemeMode = ThemeMode.LIGHT, seed: Int = 11): ActivityScenario<MainActivity> {
        app.container.random = Random(seed)
        app.container.store.themeMode = theme
        app.container.store.lastArea = area
        return ActivityScenario.launch(MainActivity::class.java)
    }

    private fun ActivityScenario<MainActivity>.back() = onActivity { it.onBackPressedDispatcher.onBackPressed() }

    @Test
    fun quiz() {
        start()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)
        shot("01_quiz")
        compose.onNodeWithTag("answer1").performClick()
        compose.mainClock.advanceTimeBy(600)
        shot("02_quiz_beantwortet")
    }

    @Test
    fun filter() {
        start()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)
        compose.onNodeWithTag("filterButton").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Fragen auswählen"), 5_000)
        compose.onNodeWithText("Altes Testament").performClick()
        compose.onNodeWithTag("book_2. Mose").performClick()
        compose.mainClock.advanceTimeBy(800)
        shot("03_fragen_auswaehlen")
    }

    @Test
    fun menu() {
        val scenario = start()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)
        scenario.back()
        compose.mainClock.advanceTimeBy(600)
        shot("04_menue")
    }

    @Test
    fun sortGame() {
        start(Area.SORT)
        compose.waitUntilAtLeastOneExists(hasText("Prüfen"), 5_000)
        shot("05_buecher_sortieren")
        compose.onNodeWithTag("gameAction").performClick()
        compose.mainClock.advanceTimeBy(600)
        shot("06_buecher_sortieren_ausgewertet")
    }

    @Test
    fun testamentGame() {
        start(Area.TESTAMENT, seed = 5)
        compose.waitUntilAtLeastOneExists(hasText("Prüfen"), 5_000)
        // Zwei Bücher beantworten, damit man die Auswahl sieht.
        compose.onAllNodes(tagEndsWith("_AT"))[0].performClick()
        compose.onAllNodes(tagEndsWith("_NT"))[1].performClick()
        compose.mainClock.advanceTimeBy(400)
        shot("07_at_oder_nt")
    }

    @Test
    fun settings() {
        val scenario = start()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)
        scenario.back()
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Wer hat gesagt – Altes Testament"), 5_000)
        compose.mainClock.advanceTimeBy(600)
        shot("08_einstellungen")
    }

    @Test
    fun darkMode() {
        val scenario = start(theme = ThemeMode.DARK, seed = 3)
        compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)
        shot("09_quiz_dunkel")
        scenario.back()
        compose.mainClock.advanceTimeBy(600)
        shot("10_menue_dunkel")
    }

    private fun tagEndsWith(suffix: String) = SemanticsMatcher("Tag endet auf $suffix") { node ->
        node.config.getOrNull(SemanticsProperties.TestTag)?.endsWith(suffix) == true
    }
}
