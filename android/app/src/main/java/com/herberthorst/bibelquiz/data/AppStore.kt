package com.herberthorst.bibelquiz.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.herberthorst.bibelquiz.quiz.QuizFilter
import com.herberthorst.bibelquiz.quiz.QuizSession
import com.herberthorst.bibelquiz.stories.StoryLevel
import com.herberthorst.bibelquiz.stories.StorySession
import kotlinx.serialization.KSerializer
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

/** Bereiche, die beim App-Start wieder geöffnet werden können. */
enum class Area { QUIZ, SORT, TESTAMENT, STORIES }

/** Schriftgröße des Fragetexts im Quiz. */
enum class QuestionSize(val label: String, val sp: Int) { SMALL("Klein", 18), NORMAL("Normal", 22), LARGE("Groß", 26), XLARGE("Sehr groß", 30) }

/** Wartezeit nach einer Antwort, bevor die nächste Frage kommt; MANUAL = Weiter-Button. */
enum class AdvanceDelay(val label: String, val millis: Long?) {
    HALF("0,5 s", 500), ONE("1 s", 1000), TWO("2 s", 2000), THREE("3 s", 3000), MANUAL("Manuell", null),
}

enum class ThemeMode(val label: String) { SYSTEM("System"), LIGHT("Hell"), DARK("Dunkel") }

/** Persistente Einstellungen und Spielstände (ersetzt localStorage der Web-App). */
class AppStore(private val prefs: SharedPreferences) {

    private val json = Json { ignoreUnknownKeys = true }

    var lastArea: Area
        get() = prefs.getString(KEY_LAST_AREA, null)?.let { runCatching { Area.valueOf(it) }.getOrNull() } ?: Area.QUIZ
        set(value) = prefs.edit { putString(KEY_LAST_AREA, value.name) }

    var themeMode: ThemeMode
        get() = prefs.getString(KEY_THEME, null)?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() } ?: ThemeMode.DARK
        set(value) = prefs.edit { putString(KEY_THEME, value.name) }

    var quizFilter: QuizFilter
        get() = read(KEY_FILTER, QuizFilter.serializer()) ?: QuizFilter()
        set(value) = write(KEY_FILTER, QuizFilter.serializer(), value)

    var quizSession: QuizSession?
        get() = read(KEY_SESSION, QuizSession.serializer())
        set(value) = if (value == null) prefs.edit { remove(KEY_SESSION) } else write(KEY_SESSION, QuizSession.serializer(), value)

    /** Schwierigkeit je Fragetext (0–10), wie DifficultyStore der Web-App. */
    var difficulty: Map<String, Int>
        get() = read(KEY_DIFFICULTY, difficultySerializer) ?: emptyMap()
        set(value) = write(KEY_DIFFICULTY, difficultySerializer, value)

    var testamentEndless: Boolean
        get() = prefs.getBoolean(KEY_TESTAMENT_ENDLESS, false)
        set(value) = prefs.edit { putBoolean(KEY_TESTAMENT_ENDLESS, value) }

    /** Hilfe im Quiz: Bibelbuch schon vor dem Tipp zeigen. */
    var showBook: Boolean
        get() = prefs.getBoolean(KEY_SHOW_BOOK, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_BOOK, value) }

    /** Wenigste Fehler beim Einordnen aller 66 Bücher; -1 = noch nie geschafft. */
    var insertSortBest: Int
        get() = prefs.getInt(KEY_INSERT_BEST, -1)
        set(value) = prefs.edit { putInt(KEY_INSERT_BEST, value) }

    /** Hilfe bei "Bis fertig": Bibel-Nummer der eingeordneten Bücher zeigen. */
    var insertSortShowPosition: Boolean
        get() = prefs.getBoolean(KEY_INSERT_POSITION, false)
        set(value) = prefs.edit { putBoolean(KEY_INSERT_POSITION, value) }

    /** Punkte, Rekorde und Fehlerzähler anzeigen (standardmäßig aus, wirkt sonst demotivierend). */
    var showScores: Boolean
        get() = prefs.getBoolean(KEY_SHOW_SCORES, false)
        set(value) = prefs.edit { putBoolean(KEY_SHOW_SCORES, value) }

    var questionSize: QuestionSize
        get() = prefs.getString(KEY_QUESTION_SIZE, null)?.let { runCatching { QuestionSize.valueOf(it) }.getOrNull() } ?: QuestionSize.NORMAL
        set(value) = prefs.edit { putString(KEY_QUESTION_SIZE, value.name) }

    var advanceDelay: AdvanceDelay
        get() = prefs.getString(KEY_ADVANCE_DELAY, null)?.let { runCatching { AdvanceDelay.valueOf(it) }.getOrNull() } ?: AdvanceDelay.TWO
        set(value) = prefs.edit { putString(KEY_ADVANCE_DELAY, value.name) }

    /** Rätsel-Geschichten: Reihenfolge, aktuelle Geschichte, aufgedeckte Tipps. */
    var storySession: StorySession?
        get() = read(KEY_STORY_SESSION, StorySession.serializer())
        set(value) = if (value == null) prefs.edit { remove(KEY_STORY_SESSION) } else write(KEY_STORY_SESSION, StorySession.serializer(), value)

    /** Ids der gelösten Rätsel-Geschichten. */
    var solvedStories: Set<String>
        get() = read(KEY_STORIES_SOLVED, stringListSerializer)?.toSet() ?: emptySet()
        set(value) = write(KEY_STORIES_SOLVED, stringListSerializer, value.toList())

    /** Ids der Rätsel-Geschichten, die aufgelöst statt erraten wurden (gelbe Kacheln). */
    var gaveUpStories: Set<String>
        get() = read(KEY_STORIES_GAVE_UP, stringListSerializer)?.toSet() ?: emptySet()
        set(value) = write(KEY_STORIES_GAVE_UP, stringListSerializer, value.toList())

    /** Rätsel-Geschichten: gewählte Stufe. In 11.2 hieß „mittel“ noch „schwer“ (Schalter story_hard). */
    var storyLevel: StoryLevel
        get() = prefs.getString(KEY_STORY_LEVEL, null)?.let { name -> StoryLevel.entries.firstOrNull { it.name == name } }
            ?: if (prefs.getBoolean(KEY_STORY_HARD, false)) StoryLevel.MITTEL else StoryLevel.LEICHT
        set(value) = prefs.edit { putString(KEY_STORY_LEVEL, value.name); remove(KEY_STORY_HARD) }

    /** Rätsel-Geschichten zusätzlich nach Bedeutung erkennen (kleines Sprachmodell auf dem Handy, Test). */
    var meaningRecognition: Boolean
        get() = prefs.getBoolean(KEY_MEANING, true)
        set(value) = prefs.edit { putBoolean(KEY_MEANING, value) }

    fun best(game: Area): Int = prefs.getInt("best_${game.name}", 0)
    fun setBest(game: Area, value: Int) = prefs.edit { putInt("best_${game.name}", value) }

    /** Bestzeit in ms; -1 = noch keine. */
    fun bestTime(game: Area): Long = prefs.getLong("besttime_${game.name}", -1)
    fun setBestTime(game: Area, millis: Long) = prefs.edit { putLong("besttime_${game.name}", millis) }

    fun resetDifficulty() = prefs.edit { remove(KEY_DIFFICULTY) }

    /** Spielstände zurücksetzen; Einstellungen, Kataloge und Lernstand bleiben. */
    fun resetProgress() = prefs.edit {
        remove(KEY_SESSION)
        for (area in Area.entries) {
            remove("best_${area.name}")
            remove("level_${area.name}")
            remove("besttime_${area.name}")
        }
        remove(KEY_INSERT_BEST)
        remove(KEY_STORY_SESSION)
        remove(KEY_STORIES_SOLVED)
        remove(KEY_STORIES_GAVE_UP)
    }

    private fun <T> read(key: String, serializer: KSerializer<T>): T? =
        prefs.getString(key, null)?.let { runCatching { json.decodeFromString(serializer, it) }.getOrNull() }

    private fun <T> write(key: String, serializer: KSerializer<T>, value: T) =
        prefs.edit { putString(key, json.encodeToString(serializer, value)) }

    private companion object {
        const val KEY_LAST_AREA = "last_area"
        const val KEY_THEME = "theme_mode"
        const val KEY_FILTER = "quiz_filter"
        const val KEY_SESSION = "quiz_session"
        const val KEY_DIFFICULTY = "quiz_difficulty"
        const val KEY_TESTAMENT_ENDLESS = "testament_endless"
        const val KEY_SHOW_BOOK = "quiz_show_book"
        const val KEY_INSERT_BEST = "insert_sort_best"
        const val KEY_INSERT_POSITION = "insert_sort_show_position"
        const val KEY_SHOW_SCORES = "show_scores"
        const val KEY_QUESTION_SIZE = "question_size"
        const val KEY_ADVANCE_DELAY = "advance_delay"
        const val KEY_STORY_SESSION = "story_session"
        const val KEY_STORIES_SOLVED = "stories_solved"
        const val KEY_STORIES_GAVE_UP = "stories_gave_up"
        const val KEY_STORY_HARD = "story_hard"
        const val KEY_STORY_LEVEL = "story_level"
        const val KEY_MEANING = "meaning_recognition"
        val difficultySerializer = MapSerializer(String.serializer(), Int.serializer())
        val stringListSerializer = ListSerializer(String.serializer())
    }
}
