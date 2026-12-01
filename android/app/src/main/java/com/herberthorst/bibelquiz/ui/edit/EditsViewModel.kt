package com.herberthorst.bibelquiz.ui.edit

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herberthorst.bibelquiz.AppContainer
import com.herberthorst.bibelquiz.data.CatalogMeta
import com.herberthorst.bibelquiz.data.CatalogType
import com.herberthorst.bibelquiz.data.EditMerge
import com.herberthorst.bibelquiz.data.MergePlan
import com.herberthorst.bibelquiz.data.Question
import com.herberthorst.bibelquiz.data.QuestionContent
import com.herberthorst.bibelquiz.data.QuestionEdit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Was der Editor bearbeitet: eine vorhandene Frage oder (question = null) eine neue. */
data class EditorTarget(val question: Question?, val catalogId: String, val book: String, val content: QuestionContent) {
    val isNew: Boolean get() = question == null

    companion object {
        fun existing(q: Question) = EditorTarget(q, q.catalogId, q.book, q.content)
    }
}

/** Eigene Änderungen an den Fragen: bearbeiten, hinzufügen, teilen, zusammenführen. */
class EditsViewModel(private val container: AppContainer) : ViewModel() {
    private val repo = container.edits

    private val _edits = MutableStateFlow(emptyList<QuestionEdit>())
    val edits: StateFlow<List<QuestionEdit>> = _edits.asStateFlow()

    private val _catalogs = MutableStateFlow(emptyList<CatalogMeta>())
    val catalogs: StateFlow<List<CatalogMeta>> = _catalogs.asStateFlow()

    /** Geladene fremde Änderungen mit Konflikten, die noch entschieden werden müssen. */
    private val _merge = MutableStateFlow<MergePlan?>(null)
    val merge: StateFlow<MergePlan?> = _merge.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    val questions: StateFlow<List<Question>?> get() = container.questions

    init {
        viewModelScope.launch {
            container.questions.collect {
                _edits.value = withContext(Dispatchers.IO) { repo.load() }
                _catalogs.value = withContext(Dispatchers.IO) { container.catalogs.listInstalled() }
            }
        }
    }

    /** Katalogliste neu lesen (eine leere neue Kategorie ändert die Fragen nicht). */
    fun refreshCatalogs() {
        viewModelScope.launch { _catalogs.value = withContext(Dispatchers.IO) { container.catalogs.listInstalled() } }
    }

    fun consumeMessage() {
        _message.value = null
    }

    /** Ursprünglicher Inhalt einer mitgelieferten Frage (vor eigenen Änderungen). */
    fun originalOf(q: Question): QuestionContent? =
        if (q.added) null else _edits.value.firstOrNull { it.id == q.key }?.original ?: q.content

    fun save(target: EditorTarget, content: QuestionContent, catalogId: String = target.catalogId, book: String = target.book) {
        val clean = content.normalized()
        if (!clean.isValid) return
        val now = System.currentTimeMillis()
        val q = target.question
        update {
            when {
                q == null -> {
                    val meta = container.catalogs.listInstalled().firstOrNull { it.id == catalogId } ?: return@update null
                    repo.upsert(QuestionEdit(QuestionEdit.newId(), catalogId, meta.category, book.trim(), clean, null, now))
                    "Neue Frage gespeichert."
                }
                q.added -> {
                    val old = repo.load().firstOrNull { it.id == q.key } ?: return@update null
                    repo.upsert(old.copy(content = clean, changedAt = now))
                    "Änderung gespeichert."
                }
                else -> {
                    val original = originalOf(q) ?: q.content
                    if (clean == original.normalized()) {
                        repo.remove(q.key)
                        "Frage entspricht wieder dem Original."
                    } else {
                        repo.upsert(QuestionEdit(q.key, q.catalogId, q.category, q.book, clean, original, now))
                        "Änderung gespeichert."
                    }
                }
            }
        }
    }

    /**
     * Legt eine eigene Kategorie an (leerer Katalog, Fragen kommen als eigene Fragen dazu).
     * [testament] "AT", "NT" oder leer. [onCreated] bekommt die neue Katalog-Id.
     */
    fun createCatalog(name: String, style: CatalogType, testament: String, onCreated: (String) -> Unit = {}) {
        val title = name.trim()
        if (title.isEmpty()) return
        viewModelScope.launch {
            val id = withContext(Dispatchers.IO) { container.catalogs.createCustom(title, style, testament) }
            container.reload()
            _catalogs.value = withContext(Dispatchers.IO) { container.catalogs.listInstalled() }
            _message.value = "Kategorie „$title“ angelegt."
            onCreated(id)
        }
    }

    /** Löscht einen ganzen Katalog samt eigener Änderungen und Fragen darin. */
    fun deleteCatalog(id: String) = update {
        val meta = container.catalogs.listInstalled().firstOrNull { it.id == id } ?: return@update null
        container.catalogs.remove(id)
        repo.save(repo.load().filter { it.catalogId != id })
        "„${meta.title}“ gelöscht."
    }

    /** Geänderte Frage zurück auf das Original bzw. eigene Frage löschen. */
    fun revert(id: String) = update {
        val added = repo.load().firstOrNull { it.id == id }?.added == true
        repo.remove(id)
        if (added) "Eigene Frage gelöscht." else "Original wiederhergestellt."
    }

    fun exportText(): String = repo.export(_edits.value)

    /** Liest geteilte Änderungen; ohne Konflikte wird sofort übernommen. */
    fun importShared(bytes: ByteArray) {
        viewModelScope.launch {
            val incoming = runCatching { repo.parseShared(bytes.toString(Charsets.UTF_8)) }
                .onFailure { _message.value = it.message ?: "Datei konnte nicht gelesen werden." }
                .getOrNull() ?: return@launch
            val plan = EditMerge.plan(repo.load(), incoming)
            if (plan.conflicts.isEmpty()) apply(plan, emptySet()) else _merge.value = plan
        }
    }

    /** Konflikte entschieden: [takeTheirs] enthält die ids, bei denen die fremde Version gewinnt. */
    fun resolve(takeTheirs: Set<String>) {
        val plan = _merge.value ?: return
        _merge.value = null
        apply(plan, takeTheirs)
    }

    fun cancelMerge() {
        _merge.value = null
    }

    private fun apply(plan: MergePlan, takeTheirs: Set<String>) = update {
        repo.save(EditMerge.apply(repo.load(), plan, takeTheirs))
        val parts = buildList {
            add("${plan.incoming.size + takeTheirs.size} übernommen")
            if (plan.identical > 0) add("${plan.identical} schon vorhanden")
            val kept = plan.conflicts.size - takeTheirs.size
            if (kept > 0) add("$kept eigene behalten")
        }
        "Änderungen geladen: " + parts.joinToString(", ") + "."
    }

    private fun update(action: () -> String?) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) { action() }
            container.reload()
            _catalogs.value = withContext(Dispatchers.IO) { container.catalogs.listInstalled() }
            if (text != null) _message.value = text
        }
    }
}
