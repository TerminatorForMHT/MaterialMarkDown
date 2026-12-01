package com.moji.markdown.ui.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.moji.markdown.data.DocumentEntity
import com.moji.markdown.data.DocumentRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class SearchViewModel(private val repository: DocumentRepository) : ViewModel() {
    private val query = MutableStateFlow("")
    private val filter = MutableStateFlow(SearchFilter.ALL)

    val currentQuery: StateFlow<String> = query
    val currentFilter: StateFlow<SearchFilter> = filter

    val results: StateFlow<List<DocumentEntity>> = combine(query, filter, ::Pair)
        .debounce { if (it.first.isBlank()) 0L else 300L }
        .flatMapLatest { (text, selectedFilter) ->
            repository.search(text).map { documents ->
                documents.filter { document -> matches(document, text, selectedFilter) }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setQuery(value: String) {
        query.value = value
    }

    fun setFilter(value: SearchFilter) {
        filter.value = value
    }

    private fun matches(document: DocumentEntity, text: String, selectedFilter: SearchFilter): Boolean {
        if (text.isBlank()) return selectedFilter == SearchFilter.ALL || selectedFilter == SearchFilter.TITLE
        return when (selectedFilter) {
            SearchFilter.ALL -> true
            SearchFilter.TITLE -> document.title.contains(text, true)
            SearchFilter.BODY -> document.content.contains(text, true)
            SearchFilter.CODE -> Regex("```[\\s\\S]*?```").findAll(document.content)
                .any { it.value.contains(text, true) }
        }
    }

    companion object {
        fun factory(repository: DocumentRepository) = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = SearchViewModel(repository) as T
        }
    }
}

enum class SearchFilter(val label: String) {
    ALL("全部"),
    TITLE("标题"),
    BODY("正文"),
    CODE("代码块"),
}
