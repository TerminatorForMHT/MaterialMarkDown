package com.moji.markdown.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.moji.markdown.data.DocumentRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class SaveStatus { LOADING, DIRTY, SAVING, SAVED, ERROR }

class EditorViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val documentId: Long,
    private val repository: DocumentRepository,
) : ViewModel() {
    var value by mutableStateOf(TextFieldValue(""))
        private set
    var title by mutableStateOf("")
        private set
    var status by mutableStateOf(SaveStatus.LOADING)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var loaded by mutableStateOf(false)
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private val undoStack = ArrayDeque<TextFieldValue>()
    private val redoStack = ArrayDeque<TextFieldValue>()
    private var saveJob: Job? = null
    private var editVersion = 0L
    private var dirty = false

    private val draftKey = "draft_$documentId"
    private val selectionStartKey = "selection_start_$documentId"
    private val selectionEndKey = "selection_end_$documentId"

    init {
        viewModelScope.launch {
            runCatching { repository.loadDocument(documentId) }
                .onSuccess { document ->
                    title = document.title
                    val draft = savedStateHandle.get<String>(draftKey)
                    val content = draft ?: document.content
                    val selection = if (draft != null) {
                        TextRange(
                            savedStateHandle.get<Int>(selectionStartKey)?.coerceIn(0, content.length) ?: content.length,
                            savedStateHandle.get<Int>(selectionEndKey)?.coerceIn(0, content.length) ?: content.length,
                        )
                    } else {
                        TextRange(document.cursorPosition.coerceIn(0, content.length))
                    }
                    value = TextFieldValue(content, selection)
                    loaded = true
                    status = SaveStatus.SAVED
                    if (draft != null && draft != document.content) scheduleSave()
                }
                .onFailure {
                    error = it.message ?: "文档不可用"
                    status = SaveStatus.ERROR
                }
        }
    }

    fun onValueChange(newValue: TextFieldValue) {
        if (!loaded) return
        undoStack.addLast(value)
        if (undoStack.size > 100) undoStack.removeFirst()
        redoStack.clear()
        updateValue(newValue)
    }

    fun applyFormat(action: FormatAction) {
        onValueChange(MarkdownFormatter.apply(value, action))
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.addLast(value)
        updateValue(undoStack.removeLast())
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.addLast(value)
        updateValue(redoStack.removeLast())
    }

    private fun updateValue(newValue: TextFieldValue) {
        value = newValue
        dirty = true
        editVersion += 1
        status = SaveStatus.DIRTY
        savedStateHandle[draftKey] = newValue.text
        savedStateHandle[selectionStartKey] = newValue.selection.min
        savedStateHandle[selectionEndKey] = newValue.selection.max
        canUndo = undoStack.isNotEmpty()
        canRedo = redoStack.isNotEmpty()
        scheduleSave()
    }

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(800)
            persist()
        }
    }

    fun saveNow(onComplete: () -> Unit = {}) {
        if (!loaded || !dirty) {
            onComplete()
            return
        }
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            if (persist()) onComplete()
        }
    }

    private suspend fun persist(): Boolean {
        while (dirty) {
            val snapshot = value
            val version = editVersion
            status = SaveStatus.SAVING
            try {
                repository.saveDocument(documentId, snapshot.text, snapshot.selection.min)
            } catch (error: Exception) {
                status = SaveStatus.ERROR
                this.error = error.message ?: "保存失败"
                return false
            }
            if (version == editVersion) {
                dirty = false
                status = SaveStatus.SAVED
                savedStateHandle.remove<String>(draftKey)
                savedStateHandle.remove<Int>(selectionStartKey)
                savedStateHandle.remove<Int>(selectionEndKey)
            }
        }
        return true
    }

    fun clearError() {
        error = null
        if (dirty) status = SaveStatus.DIRTY
    }

    companion object {
        fun factory(documentId: Long, repository: DocumentRepository): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                EditorViewModel(createSavedStateHandle(), documentId, repository)
            }
        }
    }
}
