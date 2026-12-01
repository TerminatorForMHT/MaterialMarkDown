package com.moji.markdown.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.moji.markdown.data.DeletedDocument
import com.moji.markdown.data.DocumentEntity
import com.moji.markdown.data.DocumentRepository
import com.moji.markdown.settings.SettingsRepository
import com.moji.markdown.settings.ThemeMode
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class MainViewModel(
    private val repository: DocumentRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    val documents: StateFlow<List<DocumentEntity>> = repository.observeDocuments()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val favorites: StateFlow<List<DocumentEntity>> = repository.observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val themeMode: StateFlow<ThemeMode> = settings.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ThemeMode.SYSTEM)

    private var deleted: DeletedDocument? = null

    fun createDocument(onCreated: (Long) -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.createDocument() }
                .onSuccess { onCreated(it.id) }
                .onFailure { onError(it.message ?: "新建文档失败") }
        }
    }

    fun openExternal(uri: Uri, onOpened: (Long) -> Unit, onError: (String) -> Unit) {
        viewModelScope.launch {
            runCatching { repository.openExternalDocument(uri) }
                .onSuccess { onOpened(it.id) }
                .onFailure { onError(it.message ?: "无法打开文件") }
        }
    }

    fun rename(id: Long, name: String, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.renameDocument(id, name) }
                .onFailure { onError(it.message ?: "重命名失败") }
        }
    }

    fun toggleFavorite(id: Long) {
        viewModelScope.launch { runCatching { repository.toggleFavorite(id) } }
    }

    fun delete(id: Long, onDeleted: () -> Unit = {}, onError: (String) -> Unit = {}) {
        viewModelScope.launch {
            runCatching { repository.deleteDocument(id) }
                .onSuccess {
                    deleted = it
                    onDeleted()
                }
                .onFailure { onError(it.message ?: "删除失败") }
        }
    }

    fun undoDelete(onError: (String) -> Unit = {}) {
        val snapshot = deleted ?: return
        deleted = null
        viewModelScope.launch {
            runCatching { repository.restoreDocument(snapshot) }
                .onFailure {
                    deleted = snapshot
                    onError(it.message ?: "恢复失败")
                }
        }
    }

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { settings.setThemeMode(mode) }
    }

    companion object {
        fun factory(repository: DocumentRepository, settings: SettingsRepository) =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T =
                    MainViewModel(repository, settings) as T
            }
    }
}
