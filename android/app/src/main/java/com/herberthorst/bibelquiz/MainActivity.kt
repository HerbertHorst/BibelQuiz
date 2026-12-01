package com.herberthorst.bibelquiz

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.herberthorst.bibelquiz.data.Area
import com.herberthorst.bibelquiz.data.ThemeMode
import com.herberthorst.bibelquiz.games.InsertSortViewModel
import com.herberthorst.bibelquiz.ui.edit.EditsScreen
import com.herberthorst.bibelquiz.ui.edit.EditsViewModel
import com.herberthorst.bibelquiz.games.TestamentViewModel
import com.herberthorst.bibelquiz.quiz.QuizViewModel
import com.herberthorst.bibelquiz.stories.StoriesViewModel
import com.herberthorst.bibelquiz.ui.components.LocalShowScores
import com.herberthorst.bibelquiz.ui.games.SortScreen
import com.herberthorst.bibelquiz.ui.games.TestamentScreen
import com.herberthorst.bibelquiz.ui.menu.MenuScreen
import com.herberthorst.bibelquiz.ui.quiz.QuizScreen
import com.herberthorst.bibelquiz.ui.settings.SettingsScreen
import com.herberthorst.bibelquiz.ui.edit.CatalogEditScreen
import com.herberthorst.bibelquiz.ui.stories.StoryCatalogSection
import com.herberthorst.bibelquiz.ui.stories.StoryEditsScreen
import com.herberthorst.bibelquiz.ui.stories.StoryScreen
import com.herberthorst.bibelquiz.ui.settings.SettingsViewModel
import com.herberthorst.bibelquiz.ui.theme.BibelQuizTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = appContainer
        setContent {
            var themeMode by remember { mutableStateOf(container.store.themeMode) }
            BibelQuizTheme(themeMode) {
                AppRoot(
                    container = container,
                    themeMode = themeMode,
                    onThemeChange = {
                        container.store.themeMode = it
                        themeMode = it
                    },
                )
            }
        }
    }
}

/** Unterseiten, die über den Einstellungen liegen (Zurück führt dorthin). */
private val SUB_SCREENS = setOf(Screen.EDITS, Screen.STORY_EDITS, Screen.CATALOG_EDIT)

enum class Screen { MENU, QUIZ, SORT, TESTAMENT, STORIES, SETTINGS, EDITS, STORY_EDITS, CATALOG_EDIT }

private fun Area.toScreen() = when (this) {
    Area.QUIZ -> Screen.QUIZ
    Area.SORT -> Screen.SORT
    Area.TESTAMENT -> Screen.TESTAMENT
    Area.STORIES -> Screen.STORIES
}

private val StackSaver = Saver<List<Screen>, String>(
    save = { stack -> stack.joinToString(",") { it.name } },
    restore = { saved -> saved.split(",").map { Screen.valueOf(it) } },
)

/**
 * Navigation: Die App startet direkt im zuletzt genutzten Bereich, das Menü
 * liegt darunter. Zurück führt aus jedem Bereich ins Menü; im Menü schließt
 * Zurück die App (Standardverhalten der Activity).
 */
@Composable
fun AppRoot(container: AppContainer, themeMode: ThemeMode, onThemeChange: (ThemeMode) -> Unit) {
    val quizViewModel = viewModel { QuizViewModel(container, container.random) }
    val insertSortViewModel = viewModel { InsertSortViewModel(container.store, container.random) }
    val testamentViewModel = viewModel { TestamentViewModel(container.store, container.random) }
    val storiesViewModel = viewModel { StoriesViewModel(container.store, container.stories, container.random, container.meaning) }
    val settingsViewModel = viewModel { SettingsViewModel(container) }
    val editsViewModel = viewModel { EditsViewModel(container) }
    val quizState by quizViewModel.state.collectAsStateWithLifecycle()
    var showScores by remember { mutableStateOf(container.store.showScores) }

    var stack by rememberSaveable(stateSaver = StackSaver) {
        mutableStateOf(listOf(Screen.MENU, container.store.lastArea.toScreen()))
    }
    val current = stack.last()
    var editCatalogId by rememberSaveable { mutableStateOf("") }

    fun open(screen: Screen) {
        when (screen) {
            Screen.QUIZ -> container.store.lastArea = Area.QUIZ
            Screen.SORT -> container.store.lastArea = Area.SORT
            Screen.TESTAMENT -> container.store.lastArea = Area.TESTAMENT
            Screen.STORIES -> container.store.lastArea = Area.STORIES
            else -> Unit
        }
        // Fragen bearbeiten liegt über den Einstellungen; Zurück führt dorthin.
        stack = if (screen in SUB_SCREENS) stack + screen else listOf(Screen.MENU, screen)
    }

    fun back() {
        stack = stack.dropLast(1)
    }

    BackHandler(enabled = stack.size > 1) { back() }

    CompositionLocalProvider(LocalShowScores provides showScores) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            AnimatedContent(
                targetState = current,
                transitionSpec = {
                    val forward = targetState != Screen.MENU && initialState !in SUB_SCREENS
                    val enter = slideInHorizontally(tween(260)) { w -> if (forward) w / 5 else -w / 5 } + fadeIn(tween(260))
                    val exit = slideOutHorizontally(tween(200)) { w -> if (forward) -w / 5 else w / 5 } + fadeOut(tween(200))
                    enter togetherWith exit
                },
                label = "screen",
            ) { screen ->
                when (screen) {
                    Screen.MENU -> MenuScreen(
                        quizViewModel = quizViewModel,
                        sortViewModel = insertSortViewModel,
                        testamentViewModel = testamentViewModel,
                        storiesViewModel = storiesViewModel,
                        onOpen = ::open,
                    )
                    Screen.QUIZ -> QuizScreen(viewModel = quizViewModel, editsViewModel = editsViewModel, onMenu = ::back)
                    Screen.SORT -> SortScreen(viewModel = insertSortViewModel, onMenu = ::back)
                    Screen.TESTAMENT -> TestamentScreen(viewModel = testamentViewModel, onMenu = ::back)
                    Screen.STORIES -> StoryScreen(viewModel = storiesViewModel, questionSize = quizState.questionSize, onMenu = ::back)
                    Screen.SETTINGS -> SettingsScreen(
                        viewModel = settingsViewModel,
                        themeMode = themeMode,
                        onThemeChange = onThemeChange,
                        questionSize = quizState.questionSize,
                        onQuestionSizeChange = quizViewModel::setQuestionSize,
                        advanceDelay = quizState.advanceDelay,
                        onAdvanceDelayChange = quizViewModel::setAdvanceDelay,
                        showBook = quizState.showBook,
                        onShowBookChange = quizViewModel::setShowBook,
                        showScores = showScores,
                        onShowScoresChange = {
                            container.store.showScores = it
                            showScores = it
                        },
                        onProgressReset = {
                            quizViewModel.startRound()
                            insertSortViewModel.reset()
                            testamentViewModel.reset()
                            storiesViewModel.resetProgress()
                        },
                        onOpenEdits = { open(Screen.EDITS) },
                        onOpenCatalog = { id ->
                            editCatalogId = id
                            open(Screen.CATALOG_EDIT)
                        },
                        storiesSection = { snackbar ->
                            StoryCatalogSection(storiesViewModel, snackbar, onOpenEditor = { open(Screen.STORY_EDITS) })
                        },
                        onBack = ::back,
                    )
                    Screen.EDITS -> EditsScreen(viewModel = editsViewModel, onBack = ::back)
                    Screen.STORY_EDITS -> StoryEditsScreen(viewModel = storiesViewModel, onBack = ::back)
                    Screen.CATALOG_EDIT -> CatalogEditScreen(viewModel = editsViewModel, catalogId = editCatalogId, onBack = ::back)
                }
            }
        }
    }
}
