package com.herberthorst.bibelquiz.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.herberthorst.bibelquiz.AppContainer
import com.herberthorst.bibelquiz.data.CatalogImport
import com.herberthorst.bibelquiz.data.CatalogMeta
import com.herberthorst.bibelquiz.data.CatalogType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SettingsViewModel(private val container: AppContainer) : ViewModel() {

    private val _catalogs = MutableStateFlow(emptyList<CatalogMeta>())
    val catalogs: StateFlow<List<CatalogMeta>> = _catalogs.asStateFlow()

    /** Anzahl eigener Änderungen: (geändert, neu). */
    private val _editCount = MutableStateFlow(0 to 0)
    val editCount: StateFlow<Pair<Int, Int>> = _editCount.asStateFlow()

    /** Kurze Rückmeldung für die Snackbar. */
    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        viewModelScope.launch {
            container.questions.collect { refreshList() }
        }
    }

    fun consumeMessage() {
        _message.value = null
    }

    fun import(fileName: String, bytes: ByteArray, title: String, type: CatalogType, replaceId: String?) {
        viewModelScope.launch {
            val result = runCatching {
                withContext(Dispatchers.Default) {
                    CatalogImport.parse(fileName, bytes, title, type, replaceId)
                }
            }
            result.onFailure {
                _message.value = "Fehler beim Import: ${it.message ?: it.javaClass.simpleName}"
            }
            val imported = result.getOrNull() ?: return@launch
            if (imported.meta.questionCount == 0) {
                _message.value = "Keine gültigen Fragen gefunden. Spalten prüfen: question, choice1–4, answer (1–4)."
                return@launch
            }
            withContext(Dispatchers.IO) { container.catalogs.addOrReplace(imported.meta, imported.data) }
            container.reload()
            var text = "„${imported.meta.title}“: ${imported.meta.questionCount} Fragen aus ${imported.meta.books.size} Büchern importiert."
            if (imported.skippedIncomplete > 0) text += " ${imported.skippedIncomplete} unvollständige Zeile(n) übersprungen."
            _message.value = text
        }
    }

    fun delete(meta: CatalogMeta) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { container.catalogs.remove(meta.id) }
            container.reload()
            _message.value = "„${meta.title}“ gelöscht."
        }
    }

    fun restoreBundled() {
        viewModelScope.launch {
            withContext(Dispatchers.IO) { container.catalogs.restoreBundled() }
            container.reload()
            _message.value = "Mitgelieferte Kataloge wiederhergestellt."
        }
    }

    fun resetDifficulty() {
        container.store.resetDifficulty()
        _message.value = "Schwierigkeitsstufen zurückgesetzt."
    }

    fun resetProgress() {
        container.store.resetProgress()
        _message.value = "Spielstände zurückgesetzt."
    }

    private suspend fun refreshList() {
        _catalogs.value = withContext(Dispatchers.IO) { container.catalogs.listInstalled() }
        val edits = withContext(Dispatchers.IO) { container.edits.load() }
        _editCount.value = edits.count { !it.added } to edits.count { it.added }
    }
}
