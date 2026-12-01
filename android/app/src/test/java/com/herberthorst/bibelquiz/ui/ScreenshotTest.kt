package com.herberthorst.bibelquiz.ui

import android.os.Looper
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToKey
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.performTouchInput
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.herberthorst.bibelquiz.BibelQuizApp
import com.herberthorst.bibelquiz.MainActivity
import com.herberthorst.bibelquiz.data.Area
import com.herberthorst.bibelquiz.data.BibleBooks
import com.herberthorst.bibelquiz.data.BibleBooks.Testament
import com.herberthorst.bibelquiz.data.ThemeMode
import com.herberthorst.bibelquiz.games.InsertSortGame
import com.herberthorst.bibelquiz.games.InsertSortViewModel
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.ViewModelProvider
import com.herberthorst.bibelquiz.quiz.QuizFilter
import androidx.compose.ui.test.performTextReplacement
import com.herberthorst.bibelquiz.ui.edit.EditsViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.herberthorst.bibelquiz.stories.BookRef
import com.herberthorst.bibelquiz.stories.GuessPart
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import com.herberthorst.bibelquiz.stories.StoryGame
import com.herberthorst.bibelquiz.stories.StoryLevel
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.Duration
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
        compose.mainClock.advanceTimeBy(700)
        compose.waitForIdle()
        captureScreenRoboImage(File(dir, "$name.png").path)
    }

    private fun start(area: Area = Area.QUIZ, theme: ThemeMode = ThemeMode.DARK, seed: Int = 11, meaning: Boolean = false): ActivityScenario<MainActivity> {
        app.container.random = Random(seed)
        // Sprachmodell nur in den Tests, die es zeigen (es rechnet im Hintergrund und würde sonst mitzählen).
        app.container.store.meaningRecognition = meaning
        // Native Grafik einmal auf dem Haupt-Thread starten; sonst bricht Robolectric ab, wenn zuerst ein
        // Hintergrund-Thread ein Bild lädt („Class not found: java/nio/FloatBuffer“).
        android.graphics.Bitmap.createBitmap(1, 1, android.graphics.Bitmap.Config.ARGB_8888).recycle()
        app.container.store.themeMode = theme
        app.container.store.lastArea = area
        return ActivityScenario.launch(MainActivity::class.java)
    }

    private fun waitForQuestion() = compose.waitUntilAtLeastOneExists(hasTestTag("questionText"), 15_000)

    private fun ActivityScenario<MainActivity>.back() = onActivity { it.onBackPressedDispatcher.onBackPressed() }

    private fun idle(ms: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(ms))
        compose.waitForIdle()
    }

    /** Index der richtigen Antwort finden: antippen und auf das Häkchen schauen ist nicht möglich, daher über den Text. */
    private fun correctSlot(): Int {
        val question = compose.onNodeWithTag("questionText").fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.Text)!!.first().text.trim('„', '“')
        val q = app.container.questions.value!!.first { it.text == question || "„${it.text}“" == question }
        val right = q.choices[q.correct.first()]
        return (0..3).first { slot ->
            compose.onNodeWithTag("answer$slot").fetchSemanticsNode().config
                .getOrNull(SemanticsProperties.Text)?.any { it.text == right } == true
        }
    }

    @Test
    fun quiz() {
        val scenario = start()
        waitForQuestion()
        shot("01_quiz")

        // Tipp: halb gedrückt (Balken läuft), dann aufgedeckt.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("tipButton").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(260)
        captureScreenRoboImage(File(dir, "01b_quiz_tipp_halten.png").path)
        compose.mainClock.advanceTimeBy(400)
        compose.onRoot().performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        shot("01c_quiz_tipp")

        compose.onNodeWithTag("answer${correctSlot()}").performClick()
        shot("02_quiz_richtig")
        idle(2100)

        compose.onNodeWithTag("answer${(correctSlot() + 1) % 4}").performClick()
        shot("03_quiz_falsch")
        idle(2100)

        compose.onNodeWithTag("reviewButton").performClick()
        shot("04_quiz_vorherige_frage")
        scenario.close()
    }

    @Test
    fun quizManualLargeFont() {
        app.container.store.advanceDelay = com.herberthorst.bibelquiz.data.AdvanceDelay.MANUAL
        app.container.store.questionSize = com.herberthorst.bibelquiz.data.QuestionSize.LARGE
        start(seed = 4)
        waitForQuestion()
        compose.onNodeWithTag("answer${(correctSlot() + 1) % 4}").performClick()
        idle(2500)
        shot("02b_quiz_manuell_weiter_gross")
    }

    @Test
    fun quizRoundFinished() {
        app.container.store.quizFilter = QuizFilter(
            categories = setOf("type:Allgemeine Fragen"),
            excludedBooks = setOf("1. Mose", "Josua", "Ruth", "1. Samuel", "1. Könige", "Esther"),
        )
        start()
        waitForQuestion()
        compose.onNodeWithTag("answer${correctSlot()}").performClick()
        idle(2100)
        compose.waitUntilAtLeastOneExists(hasText("Runde geschafft!"), 5_000)
        shot("05_quiz_runde_geschafft")
    }

    @Test
    fun filter() {
        start()
        waitForQuestion()
        compose.onNodeWithTag("filterButton").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Fragen auswählen"), 5_000)
        compose.onNodeWithText("Altes Testament").performClick()
        compose.onNodeWithTag("book_2. Mose").performClick()
        shot("06_fragen_auswaehlen")
        compose.onNodeWithText("Falsche Fragen wiederholen").performScrollTo()
        compose.onNodeWithTag("resetFilter").performScrollTo()
        shot("07_fragen_auswaehlen_unten")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("resetFilter").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(800)
        captureScreenRoboImage(File(dir, "07b_zuruecksetzen_halten.png").path)
        compose.mainClock.advanceTimeBy(800)
        compose.onNodeWithTag("resetFilter").performTouchInput { up() }
        compose.mainClock.autoAdvance = true
        compose.waitUntilAtLeastOneExists(hasText("Auswahl zurückgesetzt"), 5_000)
        shot("07c_zurueckgesetzt")
    }

    @Test
    fun menuAndSettings() {
        val scenario = start()
        waitForQuestion()
        scenario.back()
        shot("08_menue")
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Wer hat gesagt – Altes Testament"), 5_000)
        shot("15_einstellungen")
        compose.onNodeWithText("Spielstände zurücksetzen").performScrollTo()
        shot("15b_einstellungen_lernstand")
        compose.onNodeWithTag("excelHelpButton").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("excelHelp"), 5_000)
        shot("27_excel_hilfe")
    }

    private fun insertVm(scenario: ActivityScenario<MainActivity>): InsertSortViewModel {
        lateinit var vm: InsertSortViewModel
        scenario.onActivity { vm = ViewModelProvider(it)[InsertSortViewModel::class.java] }
        return vm
    }

    private fun placeCorrectly(scenario: ActivityScenario<MainActivity>, times: Int) {
        val vm = insertVm(scenario)
        val game = InsertSortGame()
        repeat(times) {
            scenario.onActivity {
                val s = vm.state.value
                s.current?.let { book -> vm.drop(game.correctIndex(s.placed, book)) }
            }
        }
        idle(1200)
    }

    @Test
    fun sortWithScoresShowsStopwatch() {
        app.container.store.showScores = true
        val scenario = start(Area.SORT, seed = 12)
        compose.waitUntilAtLeastOneExists(hasTestTag("trayBook"), 5_000)
        compose.onNodeWithTag("stopwatch").assertExists()
        placeCorrectly(scenario, 70)
        compose.waitUntilAtLeastOneExists(hasTestTag("timeSummary"), 5_000)
        check(app.container.store.bestTime(Area.SORT) >= 0)
        shot("26_sortieren_mit_zeit")
    }

    @Test
    fun insertSortGame() {
        val scenario = start(Area.SORT, seed = 12)
        compose.waitUntilAtLeastOneExists(hasTestTag("trayBook"), 5_000)
        placeCorrectly(scenario, 6)
        shot("19_sortieren_bis_fertig")

        // Das nächste Buch an eine falsche Stelle ziehen: Linie zeigt, wo es landet.
        val vm = insertVm(scenario)
        val s = vm.state.value
        val game = InsertSortGame()
        val right = game.correctIndex(s.placed, s.current!!)
        val wrong = (0..s.placed.size).maxBy { kotlin.math.abs(it - right) }
        val targetY = if (wrong < s.placed.size) {
            compose.onNodeWithTag("insertItem_${s.placed[wrong]}").fetchSemanticsNode().boundsInRoot.top - 8f
        } else {
            compose.onNodeWithTag("insertItem_${s.placed.last()}").fetchSemanticsNode().boundsInRoot.bottom + 20f
        }
        val tray = compose.onNodeWithTag("trayBook").fetchSemanticsNode().boundsInRoot
        val dy = targetY - tray.center.y
        // Während des Ziehens läuft die Auto-Scroll-Schleife, daher Uhr manuell.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("trayBook").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(50)
        repeat(10) {
            compose.onNodeWithTag("trayBook").performTouchInput { moveBy(Offset(-3f, dy / 10)) }
            compose.mainClock.advanceTimeBy(32)
        }
        compose.mainClock.advanceTimeBy(200)
        captureScreenRoboImage(File(dir, "20_sortieren_ziehen.png").path)
        compose.onNodeWithTag("trayBook").performTouchInput { up() }
        compose.mainClock.advanceTimeBy(220)
        captureScreenRoboImage(File(dir, "21_sortieren_falsch.png").path)
        compose.mainClock.autoAdvance = true
        idle(1000)
        check(vm.state.value.wrongBook != null) { "Buch sollte falsch liegen" }

        compose.onNodeWithTag("revealButton").performClick()
        idle(1200)
        check(vm.state.value.wrongBook == null)

        // Hilfe: Bibel-Nummer an den eingeordneten Büchern (standardmäßig aus).
        check(compose.onAllNodesWithTag("biblePosition", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("positionHint").performClick()
        placeCorrectly(scenario, 3)
        check(compose.onAllNodesWithTag("biblePosition", useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty())
        shot("23_sortieren_hilfe")
        compose.onNodeWithTag("positionHint").performClick()

        placeCorrectly(scenario, 70)
        compose.waitUntilAtLeastOneExists(hasText("Alle 66 Bücher eingeordnet!"), 5_000)
        shot("22_sortieren_geschafft")
    }

    private fun handBook(slot: Int): String? =
        compose.onAllNodesWithTag("handCard$slot", useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()
            ?.let { card -> (card.children.flatMap { it.children + it } + card) }
            ?.firstNotNullOfOrNull { node -> node.config.getOrNull(SemanticsProperties.Text)?.firstOrNull()?.text?.replace("\u00A0", " ") }

    /** Buch antippen, dann die Kiste antippen. */
    private fun place(right: Boolean, slot: Int = 0) {
        val s = (0 until 3).firstOrNull { handBook((slot + it) % 3) != null }?.let { (slot + it) % 3 } ?: return
        val book = handBook(s)!!
        val correct = BibleBooks.testamentOf(book)
        val answer = if (right) correct else if (correct == Testament.OT) Testament.NT else Testament.OT
        compose.onNodeWithTag("handCard$s").performClick()
        compose.onNodeWithTag("box_${answer.short}").performClick()
        compose.waitForIdle()
    }

    @Test
    fun testamentGame() {
        start(Area.TESTAMENT, seed = 5)
        compose.waitUntilAtLeastOneExists(hasTestTag("handCard0"), 5_000)
        shot("11_at_oder_nt")

        repeat(5) { place(right = true, slot = it) }
        // Buch halb nach oben ziehen: AT-Kiste leuchtet auf.
        compose.onNodeWithTag("handCard1").performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(0f, -60f))
            moveBy(androidx.compose.ui.geometry.Offset(0f, -60f))
            moveBy(androidx.compose.ui.geometry.Offset(0f, -60f))
        }
        shot("12_at_oder_nt_ziehen")
        compose.onNodeWithTag("handCard1").performTouchInput { moveBy(Offset(0f, 60f)) }
        compose.onNodeWithTag("handCard1").performTouchInput { up() }
        compose.waitForIdle()

        repeat(6) { place(right = true, slot = it) }
        // Richtig gezogen: schwebt schrumpfend an die Kante der Kiste.
        val right = handBook(0)!!
        dragCard(0, if (BibleBooks.testamentOf(right) == Testament.OT) -1f else 1f)
        compose.mainClock.advanceTimeBy(180)
        captureScreenRoboImage(File(dir, "12b_at_oder_nt_reinschweben.png").path)
        compose.mainClock.autoAdvance = true
        idle(1000)

        // Falsch gezogen: rot, rüttelt an Ort und Stelle, fliegt seitlich raus.
        val wrong = handBook(2)!!
        dragCard(2, if (BibleBooks.testamentOf(wrong) == Testament.OT) 1f else -1f)
        compose.mainClock.advanceTimeBy(140)
        captureScreenRoboImage(File(dir, "13_at_oder_nt_falsch.png").path)
        compose.mainClock.advanceTimeBy(400)
        captureScreenRoboImage(File(dir, "13b_at_oder_nt_rausfliegen.png").path)
        compose.mainClock.autoAdvance = true
        idle(1000)
        check(app.container.store.best(Area.TESTAMENT) >= 0)
    }

    /** Karte per Finger nach oben (-1) oder unten (1) ziehen und loslassen; Uhr bleibt angehalten. */
    private fun dragCard(slot: Int, direction: Float) {
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("handCard$slot").performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(4f, direction * 35f)) }
            up()
        }
    }

    @Test
    fun scoresCanBeSwitchedOn() {
        app.container.store.showScores = true
        start(Area.TESTAMENT, seed = 5)
        compose.waitUntilAtLeastOneExists(hasTestTag("handCard0"), 5_000)
        repeat(4) { place(right = true, slot = it) }
        place(right = false, slot = 1)
        idle(1000)
        compose.onNodeWithText("Serie 0").assertExists()
        shot("24_at_oder_nt_mit_punkten")
    }

    @Test
    fun lastBooksComeBackAfterWrongDrop() {
        start(Area.TESTAMENT, seed = 6)
        compose.waitUntilAtLeastOneExists(hasTestTag("handCard0"), 5_000)
        repeat(63) { place(right = true) }
        // Nur noch drei Bücher, nichts rückt nach: falsch gezogene kommen zurück.
        for (slot in 0 until 3) {
            val book = handBook(slot)!!
            dragCard(slot, if (BibleBooks.testamentOf(book) == Testament.OT) 1f else -1f)
            compose.mainClock.autoAdvance = true
            idle(1500)
            compose.onNodeWithTag("handCard$slot").assertIsDisplayed()
            check(handBook(slot) == book) { "Platz $slot: ${handBook(slot)} statt $book" }
        }
        shot("25_at_oder_nt_letzte_zurueck")
        repeat(3) { place(right = true) }
        compose.waitUntilAtLeastOneExists(hasText("Alle 66 Bücher sortiert!"), 5_000)
    }

    @Test
    fun testamentFinished() {
        start(Area.TESTAMENT, seed = 6)
        compose.waitUntilAtLeastOneExists(hasTestTag("handCard0"), 5_000)
        repeat(66) { place(right = true) }
        compose.waitUntilAtLeastOneExists(hasText("Alle 66 Bücher sortiert!"), 5_000)
        shot("14_at_oder_nt_geschafft")
    }

    private fun storiesVm(scenario: ActivityScenario<MainActivity>): StoriesViewModel {
        lateinit var vm: StoriesViewModel
        scenario.onActivity { vm = ViewModelProvider(it)[StoriesViewModel::class.java] }
        return vm
    }

    private fun guess(text: String) {
        compose.onNodeWithTag("guessInput").performTextClearance()
        compose.onNodeWithTag("guessInput").performTextInput(text)
        compose.onNodeWithTag("guessButton").performClick()
        compose.waitForIdle()
    }

    private fun openTile(scenario: ActivityScenario<MainActivity>, index: Int = 0): com.herberthorst.bibelquiz.stories.Story {
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 15_000)
        val story = storiesVm(scenario).state.value.playable[index]
        compose.onNodeWithTag("storyOverview").performScrollToKey(story.id)
        compose.onNodeWithTag("storyTile_${story.id}").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("storyText"), 5_000)
        return story
    }

    /** Vorschaubilder der Kacheln laden im Hintergrund. */
    private fun overviewShot(name: String) {
        repeat(3) { Thread.sleep(300); compose.mainClock.advanceTimeBy(100); compose.waitForIdle() }
        shot(name)
    }

    @Test
    fun stories() {
        val scenario = start(Area.STORIES, seed = 7)
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 15_000)
        overviewShot("32_raetsel_uebersicht")
        val story = openTile(scenario, index = 1)
        compose.waitUntilAtLeastOneExists(hasTestTag("storyImage"), 5_000)
        shot("33_raetsel_geschichte")

        // Zwei Tippstufen aufdecken und ein Buch eintippen (Vorschläge erscheinen).
        compose.onNodeWithTag("tipButton").performClick()
        compose.onNodeWithTag("tipButton").performClick()
        compose.onNodeWithTag("guessInput").performTextInput(story.answer.book.take(3))
        compose.onNodeWithTag("tips").performScrollTo()
        shot("34_raetsel_tipps")

        // Falsches Buch: rot direkt über der Eingabe. Richtiges Buch, falsches Kapitel: Buch grün.
        val wrongBook = if (story.answer.book == "Daniel") "Esther" else "Daniel"
        guess("$wrongBook 3")
        check(storiesVm(scenario).state.value.lastGuess!!.bookPart == GuessPart.WRONG)
        compose.onNodeWithTag("guessResult").assertExists()
        shot("35_raetsel_falsch")
        // Weit daneben (mehr als 5 Kapitel), sonst würde knapp daneben gelb aufgelöst.
        val wrongChapter = (1..200).first { c -> story.answer.chapters.all { kotlin.math.abs(it - c) > StoryGame.CHAPTER_TOLERANCE } }
        guess("${story.answer.book} $wrongChapter")
        check(storiesVm(scenario).state.value.bookFound)
        // Buch erraten: Buch steht fest, nur noch das Kapitel (Zahlentastatur) eintippen.
        compose.onNodeWithTag("bookFixed").assertExists()
        compose.onNodeWithTag("chapterInput").performTextInput("${wrongChapter + 1}x")
        compose.onNodeWithTag("chapterInput").assert(hasText("${wrongChapter + 1}"))
        compose.onNodeWithTag("chapterInput").performTextClearance()
        shot("36_raetsel_buch_gruen")

        compose.onNodeWithTag("chapterInput").performTextInput("${story.answer.chapters.first()}")
        compose.onNodeWithTag("guessButton").performClick()
        compose.waitForIdle()
        compose.waitUntilAtLeastOneExists(hasTestTag("solution"), 5_000)
        check(storiesVm(scenario).state.value.solved)
        shot("37_raetsel_geloest")

        // Zurück zur Übersicht: die gelöste Kachel ist grün.
        compose.onNodeWithTag("overviewButton").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 5_000)
        check(storiesVm(scenario).state.value.solvedIds.contains(story.id))
        overviewShot("38_raetsel_uebersicht_gruen")
    }

    @Test
    fun storiesLight() {
        val scenario = start(Area.STORIES, theme = ThemeMode.LIGHT, seed = 3)
        val story = openTile(scenario)
        compose.onNodeWithTag("tipButton").performClick()
        // Buchvorschläge ohne Nummer und mit „o“ statt „ö“.
        compose.onNodeWithTag("guessInput").performTextInput("Konige 2")
        compose.waitUntilAtLeastOneExists(hasTestTag("suggestion_1. Könige"), 5_000)
        compose.onNodeWithTag("suggestion_2. Könige").assertExists()
        shot("39_raetsel_buch_vorschlaege_hell")
        compose.onNodeWithTag("suggestion_2. Könige").performClick()
        compose.onNodeWithTag("guessInput").assert(hasText("2. Könige 2"))
        compose.onNodeWithTag("guessButton").performClick()
        compose.waitForIdle()
        shot("40_raetsel_hell")
        compose.onNodeWithTag("giveUpButton").performScrollTo().performClick()
        compose.onNodeWithTag("confirmGiveUp").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("solution"), 5_000)
        check(storiesVm(scenario).state.value.gaveUp)
        shot("41_raetsel_aufgeloest_hell")

        // Aufgelöst ohne Erraten: gelb in der Übersicht. Zurück-Taste führt zur Übersicht.
        scenario.back()
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 5_000)
        check(storiesVm(scenario).state.value.gaveUpIds.contains(story.id))
        overviewShot("42_raetsel_uebersicht_hell")

        // Stufe „schwer“: nur noch schwere Geschichten.
        compose.onNodeWithTag("levelSchwer").performClick()
        compose.waitForIdle()
        check(storiesVm(scenario).state.value.playable.all { it.level == StoryLevel.SCHWER })
        overviewShot("43_raetsel_schwer_hell")
    }

    @Test
    fun storyDescribed() {
        val scenario = start(Area.STORIES, seed = 7)
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 15_000)
        val index = storiesVm(scenario).state.value.playable.indexOfFirst { it.title == "Der Turmbau zu Babel" }
        openTile(scenario, index)
        compose.onNodeWithTag("keywordPanel").assertExists()

        // Erst beim Abschicken wird etwas grün, nicht schon beim Tippen.
        val vm = storiesVm(scenario)
        compose.onNodeWithTag("guessInput").performTextInput("Turm")
        compose.waitForIdle()
        check(vm.state.value.found.isEmpty())
        // Nichts getroffen: rote Rückmeldung.
        guess("Bananen")
        check(vm.state.value.lastDescription!!.hits.isEmpty())
        shot("59_raetsel_kein_stichwort")
        // Buchname ohne Nummer: "Mose" deckt schon einen Teil des Buchs auf.
        guess("Mose")
        check(vm.state.value.bookHint == "Mose" && !vm.state.value.bookFound)
        compose.onNodeWithTag("bookHint").assertExists()
        shot("60_raetsel_buch_teilweise")

        // Beschreiben statt Bibelstelle: ein Stichwort reicht noch nicht.
        guess("die Menschen bauen einen riesigen Turm")
        check(vm.state.value.found.isNotEmpty() && !vm.state.value.recognized)
        compose.onNodeWithTag("descriptionResult").assertExists()
        compose.onNodeWithTag("keywordPanel").performScrollTo()
        shot("55_raetsel_beschreiben")

        guess("dann versteht keiner mehr die Sprache des anderen")
        check(vm.state.value.recognized)
        compose.onNodeWithTag("recognized").performScrollTo()
        shot("56_raetsel_erkannt")

        // Erkannt: „Auflösen“ ohne Nachfrage, die Geschichte zählt als gelöst.
        compose.onNodeWithTag("giveUpButton").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("solution"), 5_000)
        check(vm.state.value.solved)
        shot("57_raetsel_erkannt_aufgeloest")
    }

    @Test
    fun chapterTolerance() {
        val scenario = start(Area.STORIES, theme = ThemeMode.LIGHT, seed = 11)
        val story = openTile(scenario, index = 2)
        val vm = storiesVm(scenario)
        val chapter = story.answer.chapters.first()
        // Weit daneben: Hinweis „früher“ bzw. „später“.
        guess("${story.answer.book} ${chapter + 12}")
        check(!vm.state.value.finished && vm.state.value.lastGuess!!.chapterOffset!! < 0)
        compose.onNodeWithTag("chapterHint").assertExists()
        compose.onNodeWithTag("feedbackText").assert(hasText("früher", substring = true))
        compose.onNodeWithTag("chapterHint").performScrollTo()
        shot("61_raetsel_kapitel_frueher")

        // Bis 5 Kapitel daneben: gelb aufgelöst.
        val near = (chapter + 1..chapter + StoryGame.CHAPTER_TOLERANCE).first { it !in story.answer.chapters }
        compose.onNodeWithTag("chapterInput").performTextInput("$near")
        compose.onNodeWithTag("guessButton").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("solution"), 5_000)
        check(vm.state.value.gaveUp && !vm.state.value.solved && vm.state.value.nearMiss != null)
        compose.onNodeWithTag("solutionTitle").assert(hasText("Knapp daneben!"))
        shot("62_raetsel_knapp_daneben")
        compose.onNodeWithTag("overviewButton").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 5_000)
        check(vm.state.value.status(story.id) == com.herberthorst.bibelquiz.stories.StoryStatus.GAVE_UP)
    }

    /** Wartet, bis das Sprachmodell (im Hintergrund) die letzte Beschreibung bewertet hat. */
    private fun waitForMeaning(vm: StoriesViewModel) {
        repeat(200) {
            if (vm.state.value.lastDescription?.meaning != null) return
            Thread.sleep(50)
            idle(50)
        }
        error("Sprachmodell hat nicht geantwortet")
    }

    @Test
    fun storyByMeaning() {
        // ONNX Runtime läuft nicht unter Robolectric: hier antwortet ein Ersatz so, wie das echte Modell
        // (StoryMeaningModelTest prüft dieselben Sätze mit dem echten Modell).
        app.container.meaning = object : com.herberthorst.bibelquiz.stories.StoryMeaning({ error("kein Modell") }) {
            override suspend fun prepare(stories: List<com.herberthorst.bibelquiz.stories.Story>) {}
            override suspend fun judge(
                stories: List<com.herberthorst.bibelquiz.stories.Story>, target: com.herberthorst.bibelquiz.stories.Story,
                input: String, keywordPoints: Int,
            ) = when (input) {
                "die jünger sind im boot" -> com.herberthorst.bibelquiz.stories.Meaning.NEAR
                "ein junge gibt sein essen her und tausende leute werden satt und es bleiben zwölf körbe übrig" -> com.herberthorst.bibelquiz.stories.Meaning.RECOGNIZED
                else -> com.herberthorst.bibelquiz.stories.Meaning.NONE
            }
        }
        val scenario = start(Area.STORIES, seed = 7, meaning = true)
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 15_000)
        val vm = storiesVm(scenario)
        val petrus = vm.state.value.playable.indexOfFirst { it.title == "Petrus geht auf dem Wasser" }
        openTile(scenario, petrus)
        // Zu ungenau für „erkannt“, aber das Modell sagt: nah dran.
        guess("die jünger sind im boot")
        waitForMeaning(vm)
        check(vm.state.value.lastDescription!!.meaning == com.herberthorst.bibelquiz.stories.Meaning.NEAR) { vm.state.value.lastDescription.toString() }
        check(!vm.state.value.recognized)
        compose.onNodeWithTag("keywordPanel").performScrollTo()
        shot("63_raetsel_nah_dran")

        scenario.back()
        val speisung = vm.state.value.playable.indexOfFirst { it.title == "Die Speisung der Fünftausend" }
        openTile(scenario, speisung)
        // Ohne Namen und fast ohne Stichwörter: das Modell erkennt die Geschichte trotzdem.
        guess("ein junge gibt sein essen her und tausende leute werden satt und es bleiben zwölf körbe übrig")
        waitForMeaning(vm)
        check(!vm.state.value.keywordsRecognized && vm.state.value.recognized) { vm.state.value.lastDescription.toString() }
        compose.onNodeWithTag("recognized").performScrollTo()
        shot("64_raetsel_nach_bedeutung_erkannt")

    }

    @Test
    fun meaningSetting() {
        app.container.meaning = object : com.herberthorst.bibelquiz.stories.StoryMeaning({ error("kein Modell") }) {
            override suspend fun prepare(stories: List<com.herberthorst.bibelquiz.stories.Story>) {}
        }
        val scenario = start(Area.STORIES, seed = 5, meaning = true)
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 15_000)
        scenario.back()
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.onNodeWithTag("openStoryEdits").performScrollTo()
        shot("65_einstellungen_bedeutung")
        compose.onNodeWithTag("meaningSwitch").performClick()
        compose.waitForIdle()
        check(!app.container.store.meaningRecognition)
    }

    @Test
    fun storyEditor() {
        val scenario = start(Area.STORIES, seed = 5)
        compose.waitUntilAtLeastOneExists(hasTestTag("storyOverview"), 15_000)
        scenario.back()
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.onNodeWithTag("openStoryEdits").performScrollTo()
        shot("44_einstellungen_geschichten")
        compose.onNodeWithTag("openStoryEdits").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("searchStories"), 5_000)
        shot("45_geschichten_liste")
        val vm = storiesVm(scenario)
        val first = vm.state.value.stories.first()
        compose.onNodeWithTag("storyRow_${first.id}").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("textField"), 5_000)
        shot("46_geschichte_bearbeiten")
        // Stichwörter direkt im Editor ausprobieren.
        compose.onNodeWithTag("keywordTryField").performScrollTo().performTextInput(first.summary.take(80))
        compose.onNodeWithTag("keywordTryResult").performScrollTo()
        shot("58_stichwoerter_ausprobieren")
        compose.onNodeWithTag("keywordTryField").performTextClearance()
        compose.onNodeWithTag("teaserField").performScrollTo()
        compose.onNodeWithTag("teaserField").performTextReplacement("Neuer Rätseltitel")
        compose.onNodeWithTag("saveStory").performClick()
        compose.waitForIdle()
        assertEquals("Neuer Rätseltitel", vm.state.value.stories.first { it.id == first.id }.teaser)

        // Neue Geschichte anlegen.
        compose.onNodeWithTag("addStory").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("textField"), 5_000)
        compose.onNodeWithTag("textField").performTextReplacement("Er schlief im Schiff, während die anderen um ihr Leben fürchteten.")
        compose.onNodeWithTag("storyBookPicker").performClick()
        compose.onNodeWithText("Jona").performScrollTo().performClick()
        compose.onNodeWithTag("chapterField").performTextReplacement("1")
        // Zweite richtige Bibelstelle: Buch aus der Liste, Kapitel als Zahl.
        compose.onNodeWithTag("addAlso").performScrollTo().performClick()
        compose.onNodeWithTag("alsoBook0").performScrollTo().performClick()
        compose.onNodeWithText("Markus").performScrollTo().performClick()
        compose.onNodeWithTag("alsoChapter0").performTextReplacement("4")
        compose.onNodeWithTag("titleField").performScrollTo().performTextReplacement("Jona im Sturm")
        compose.onNodeWithTag("alsoBook0").performScrollTo()
        shot("47_neue_geschichte")
        compose.onNodeWithTag("saveStory").performClick()
        compose.waitForIdle()
        val added = vm.state.value.stories.last()
        assertEquals("Jona im Sturm", added.title)
        assertEquals(BookRef("Jona", listOf(1)), added.answer)
        assertEquals(listOf(BookRef("Markus", listOf(4))), added.alsoCorrect)

        // Verlauf: beide Änderungen sichtbar, die neue Geschichte lässt sich wieder entfernen.
        compose.onNodeWithTag("storyHistory").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("storyHistoryRow"), 5_000)
        assertEquals(2, vm.history.value.size)
        shot("48_geschichten_verlauf")
        compose.onAllNodesWithText("Wieder entfernen")[0].performClick()
        compose.onNodeWithTag("confirmStoryUndo").performClick()
        compose.waitForIdle()
        assertTrue(vm.state.value.stories.none { it.title == "Jona im Sturm" })
        assertEquals(1, vm.history.value.size)
    }

    @Test
    fun catalogEditing() {
        val scenario = start()
        waitForQuestion()
        scenario.back()
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.onNodeWithTag("catalog_zitate-nt").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("searchCatalog"), 5_000)
        shot("49_katalog_bearbeiten")

        // Neue Frage im NT-Katalog: nur Bücher des Neuen Testaments.
        compose.onNodeWithTag("addCatalogQuestion").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionField"), 5_000)
        compose.onNodeWithTag("bookPicker").performClick()
        compose.onAllNodesWithText("Matthäus").onLast().assertExists()
        assertEquals(0, compose.onAllNodesWithText("Ruth").fetchSemanticsNodes().size)
        shot("50_neue_frage_nur_nt")
        compose.onAllNodesWithText("Markus").onLast().performClick()
        compose.onNodeWithTag("questionField").performTextReplacement("Wer sagte: Steh auf, nimm dein Bett?")
        listOf("Jesus", "Petrus", "Johannes", "Jakobus").forEachIndexed { i, t -> compose.onNodeWithTag("choice$i").performScrollTo().performTextReplacement(t) }
        compose.onNodeWithTag("saveQuestion").performClick()
        settle { app.container.edits.load().size == 1 }

        // Verlauf des Katalogs: eigene Frage wieder löschen.
        idle(300)
        compose.onNodeWithTag("catalogHistory").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("historyRow"), 5_000)
        shot("51_katalog_verlauf")
        compose.onNodeWithText("Frage löschen").performClick()
        compose.onNodeWithTag("confirmUndo").performClick()
        settle { app.container.edits.load().isEmpty() }
        compose.onNodeWithContentDescription("Schließen").performClick()

        // Ganzen Katalog löschen, mit Sicherheitsfrage.
        compose.onNodeWithTag("deleteCatalog").performClick()
        shot("52_katalog_loeschen")
        compose.onNodeWithTag("confirmDeleteCatalog").performClick()
        settle { app.container.catalogs.listInstalled().none { it.id == "zitate-nt" } }
    }

    @Test
    fun newCategory() {
        val scenario = start()
        waitForQuestion()
        scenario.back()
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.onNodeWithTag("newCatalog").performScrollTo().performClick()
        compose.onNodeWithTag("newCatalogName").performTextInput("Gleichnisse")
        compose.onNodeWithTag("newCatalogTestament_NT").performClick()
        shot("53_neue_kategorie")
        compose.onNodeWithTag("createCatalog").performClick()
        settle { app.container.catalogs.listInstalled().any { it.custom } }
        idle(500)
        compose.waitUntilAtLeastOneExists(hasTestTag("addCatalogQuestion"), 5_000)
        val meta = app.container.catalogs.listInstalled().single { it.custom }
        assertEquals("NT", meta.testament)
        compose.onNodeWithTag("addCatalogQuestion").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionField"), 5_000)
        compose.onNodeWithTag("bookPicker").performClick()
        compose.onNodeWithText("Lukas").performClick()
        compose.onNodeWithTag("questionField").performTextReplacement("Wie viele Schafe hatte der Hirte?")
        listOf("100", "99", "10", "12").forEachIndexed { i, t -> compose.onNodeWithTag("choice$i").performScrollTo().performTextReplacement(t) }
        compose.onNodeWithTag("saveQuestion").performClick()
        settle { app.container.questions.value!!.any { it.catalogId == meta.id } }
        val categories = com.herberthorst.bibelquiz.data.QuizCategories.fromQuestions(app.container.questions.value!!)
        assertTrue(categories.any { it.label == "Gleichnisse" })
        idle(300)
        shot("54_eigene_kategorie")
    }

    @Test
    fun lightMode() {
        val scenario = start(theme = ThemeMode.LIGHT, seed = 3)
        waitForQuestion()
        shot("16_quiz_hell")
        scenario.back()
        shot("17_menue_hell")
        scenario.close()

        start(Area.TESTAMENT, theme = ThemeMode.LIGHT, seed = 8)
        compose.waitUntilAtLeastOneExists(hasTestTag("handCard0"), 5_000)
        repeat(8) { place(right = true, slot = it) }
        shot("18_at_oder_nt_hell")
    }

    /** Wartet auf Hintergrundarbeit (Speichern, Neuladen), die über den Main-Looper zurückkommt. */
    private fun settle(condition: () -> Boolean) {
        repeat(100) {
            if (condition()) return
            Thread.sleep(20)
            idle(50)
        }
        check(condition()) { "Bedingung nicht erfüllt" }
    }

    private fun editsVm(scenario: ActivityScenario<MainActivity>): EditsViewModel {
        lateinit var vm: EditsViewModel
        scenario.onActivity { vm = ViewModelProvider(it)[EditsViewModel::class.java] }
        return vm
    }

    @Test
    fun questionEditorAndSharing() {
        val scenario = start()
        waitForQuestion()
        val before = app.container.questions.value!!.size
        // Im Quiz: Stift antippen, Tippfehler korrigieren, zweite richtige Antwort, Antwort dazu.
        compose.onNodeWithTag("editQuestion").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionField"), 5_000)
        compose.onNodeWithTag("questionField").performTextReplacement("Korrigierte Frage?")
        compose.onNodeWithTag("addChoice").performScrollTo().performClick()
        compose.onNodeWithTag("choice4").performTextReplacement("Neue Antwort")
        compose.onNodeWithTag("correct4").performClick()
        compose.onNodeWithTag("removeChoice3").performScrollTo().performClick()
        shot("28_frage_bearbeiten")
        compose.onNodeWithTag("saveQuestion").performClick()
        compose.waitUntilAtLeastOneExists(hasText("Korrigierte Frage?", substring = true), 5_000)
        val edit = app.container.edits.load().single()
        assertEquals("Korrigierte Frage?", edit.content.question)
        assertEquals(4, edit.content.choices.size)
        assertEquals(2, edit.content.correct.size)
        assertEquals(before, app.container.questions.value!!.size)

        // Einstellungen > Fragen bearbeiten: Änderungen nachvollziehen, neue Frage anlegen.
        scenario.back()
        compose.onNodeWithText("Einstellungen & Kataloge").performClick()
        compose.onNodeWithTag("openEdits").performScrollTo().performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("editRow"), 5_000)
        compose.onNodeWithTag("addQuestion").performClick()
        compose.waitUntilAtLeastOneExists(hasTestTag("questionField"), 5_000)
        compose.onNodeWithTag("bookPicker").performClick()
        compose.onNodeWithText("Ruth").performScrollTo().performClick()
        compose.onNodeWithTag("questionField").performTextReplacement("Wo du hingehst, da will ich auch hingehen.")
        listOf("Ruth", "Noomi", "Orpa", "Boas").forEachIndexed { i, t -> compose.onNodeWithTag("choice$i").performScrollTo().performTextReplacement(t) }
        shot("29_neue_frage")
        compose.onNodeWithTag("saveQuestion").performClick()
        settle { app.container.edits.load().size == 2 }
        settle { app.container.questions.value!!.size == before + 1 }
        idle(500)
        shot("30_fragen_aenderungen")

        // Teilen öffnet das Teilen-Menü mit der Datei.
        compose.onNodeWithTag("shareEdits").performClick()
        scenario.onActivity {
            val intent = shadowOf(it).nextStartedActivity
            assertEquals(android.content.Intent.ACTION_CHOOSER, intent.action)
        }

        // Freund hat dieselbe Frage anders geändert: Zusammenführen mit Auswahl.
        val friend = edit.copy(content = edit.content.copy(question = "Frage vom Freund?"), changedAt = 5)
        val other = edit.copy(id = "neu/freund", original = null, book = "Ruth", content = edit.content.copy(question = "Ganz neue Frage vom Freund"))
        val json = app.container.edits.export(listOf(friend, other))
        editsVm(scenario).importShared(json.toByteArray())
        compose.waitUntilAtLeastOneExists(hasTestTag("theirs0"), 5_000)
        compose.onNodeWithTag("theirs0").performClick()
        shot("31_zusammenfuehren")
        compose.onNodeWithTag("mergeDone").performClick()
        settle { app.container.edits.load().size == 3 }
        assertEquals("Frage vom Freund?", app.container.edits.load().first { it.id == edit.id }.content.question)
    }
}
