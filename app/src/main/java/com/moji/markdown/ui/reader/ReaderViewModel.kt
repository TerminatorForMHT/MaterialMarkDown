package com.moji.markdown.ui.reader

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.moji.markdown.data.DocumentEntity
import com.moji.markdown.data.DocumentRepository
import kotlinx.coroutines.launch

class ReaderViewModel(
    private val documentId: Long,
    private val repository: DocumentRepository,
) : ViewModel() {
    var document by mutableStateOf<DocumentEntity?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    init {
        load()
        viewModelScope.launch {
            repository.observeDocument(documentId).collect { entity ->
                if (entity != null) document = entity
            }
        }
    }

    fun load() {
        viewModelScope.launch {
            runCatching { repository.loadDocument(documentId) }
                .onSuccess {
                    document = it
                    error = null
                }
                .onFailure { error = it.message ?: "文档不可用" }
        }
    }

    fun saveReadingPosition(position: Int) {
        if (document == null) return
        viewModelScope.launch { runCatching { repository.updateReadingPosition(documentId, position) } }
    }

    companion object {
        fun factory(documentId: Long, repository: DocumentRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T =
                ReaderViewModel(documentId, repository) as T
        }
    }
}
