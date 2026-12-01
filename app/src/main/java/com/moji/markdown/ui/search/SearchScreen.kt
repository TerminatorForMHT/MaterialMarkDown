package com.moji.markdown.ui.search

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moji.markdown.data.DocumentRepository
import com.moji.markdown.ui.components.relativeTime

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    repository: DocumentRepository,
    onBack: () -> Unit,
    onOpenDocument: (Long) -> Unit,
) {
    val search: SearchViewModel = viewModel(factory = SearchViewModel.factory(repository))
    val query by search.currentQuery.collectAsState()
    val filter by search.currentFilter.collectAsState()
    val results by search.results.collectAsState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }

    Scaffold(topBar = {
        TopAppBar(
            navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.Outlined.ArrowBack, "返回") } },
            title = { Text("全局搜索") },
        )
    }) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(Modifier.widthIn(max = 880.dp).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = search::setQuery,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).focusRequester(focus),
                placeholder = { Text("搜索标题、正文与代码") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = {
                    if (query.isNotEmpty()) IconButton(onClick = { search.setQuery("") }) {
                        Icon(Icons.Outlined.Clear, "清空")
                    }
                },
                singleLine = true,
            )
            LazyRow(contentPadding = PaddingValues(16.dp)) {
                items(SearchFilter.entries) { item ->
                    FilterChip(
                        selected = filter == item,
                        onClick = { search.setFilter(item) },
                        label = { Text(item.label) },
                        modifier = Modifier.padding(end = 8.dp),
                    )
                }
            }
            if (results.isEmpty() && query.isNotBlank()) {
                Column(Modifier.padding(24.dp)) {
                    Text("没有找到“$query”", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text("尝试缩短关键词或清空筛选。", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (filter != SearchFilter.ALL) {
                        TextButton(onClick = { search.setFilter(SearchFilter.ALL) }) { Text("清空筛选") }
                    }
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 28.dp)) {
                    items(results, key = { it.id }) { document ->
                        Card(onClick = { onOpenDocument(document.id) }, modifier = Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(18.dp)) {
                                Text(highlight(document.title, query, MaterialTheme.colorScheme.primary), style = MaterialTheme.typography.titleMedium)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    highlight(SearchSnippet.from(document, query), query, MaterialTheme.colorScheme.primary),
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "${relativeTime(document.updatedAt)} · ${filter.label}匹配",
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }
                }
            }
            }
        }
    }
}

private fun highlight(text: String, query: String, color: Color): AnnotatedString = buildAnnotatedString {
    append(text)
    if (query.isBlank()) return@buildAnnotatedString
    var start = 0
    while (start < text.length) {
        val index = text.indexOf(query, start, ignoreCase = true)
        if (index < 0) break
        addStyle(SpanStyle(color = color), index, index + query.length)
        start = index + query.length
    }
}
