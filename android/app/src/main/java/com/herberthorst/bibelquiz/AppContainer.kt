package com.herberthorst.bibelquiz

import android.app.Application
import android.content.Context
import com.herberthorst.bibelquiz.data.AppStore
import com.herberthorst.bibelquiz.data.CatalogIndex
import com.herberthorst.bibelquiz.data.CatalogRepository
import com.herberthorst.bibelquiz.data.EditRepository
import com.herberthorst.bibelquiz.data.Question
import com.herberthorst.bibelquiz.stories.StoryRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlin.random.Random

/** Hält die app-weiten Objekte (Speicher, Kataloge, geladene Fragen). */
class AppContainer(context: Context) {
    val store = AppStore(context.getSharedPreferences("bibelquiz", Context.MODE_PRIVATE))

    val catalogs = CatalogRepository(context.filesDir, AssetCatalogs(context))

    /** Eigene Änderungen und neue Fragen (über die Kataloge gelegt). */
    val edits = EditRepository(context.filesDir)

    /** Rätsel-Geschichten; mitgeliefert als Excel-Datei in den Assets. */
    val stories = StoryRepository(context.filesDir) {
        context.assets.open("stories/raetsel-geschichten.xlsx").use { it.readBytes() }
    }

    /** Erkennung der Rätsel-Geschichten nach Bedeutung; das Modell wird erst beim ersten Gebrauch geladen. */
    // Unter Robolectric (JVM-Tests) kann ONNX Runtime nicht laufen; Tests setzen dann einen Ersatz.
    var meaning: com.herberthorst.bibelquiz.stories.StoryMeaning? = if (android.os.Build.FINGERPRINT == "robolectric") null else com.herberthorst.bibelquiz.stories.StoryMeaning {
        com.herberthorst.bibelquiz.stories.OnnxEmbedder(
            context.assets.open("meaning/model.onnx").use { it.readBytes() },
            com.herberthorst.bibelquiz.stories.UnigramTokenizer(context.assets.open("meaning/tokenizer.json").use { it.readBytes().decodeToString() }),
        )
    }

    /** Zufallsquelle für Fragen und Lernspiele; in Tests fest vorgebbar. */
    var random: Random = Random.Default

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val loadMutex = Mutex()
    private val _questions = MutableStateFlow<List<Question>?>(null)

    /** Alle Fragen der installierten Kataloge; null solange noch geladen wird. */
    val questions: StateFlow<List<Question>?> = _questions.asStateFlow()

    init {
        scope.launch { reload() }
    }

    /** Lädt die Kataloge (neu), z. B. nach Import oder Löschen. */
    suspend fun reload() = loadMutex.withLock {
        val loaded = withContext(Dispatchers.IO) {
            catalogs.ensureSeeded()
            catalogs.loadQuestions(edits.load())
        }
        _questions.value = loaded
    }

    private class AssetCatalogs(private val context: Context) : CatalogRepository.BundledCatalogs {
        private val json = Json { ignoreUnknownKeys = true }
        override fun index(): CatalogIndex =
            json.decodeFromString(CatalogIndex.serializer(), read("catalogs/index.json"))

        override fun data(file: String): String = read("catalogs/$file")

        private fun read(path: String) = context.assets.open(path).bufferedReader().use { it.readText() }
    }
}

class BibelQuizApp : Application() {
    val container by lazy { AppContainer(this) }
}

val Context.appContainer: AppContainer
    get() = (applicationContext as BibelQuizApp).container
