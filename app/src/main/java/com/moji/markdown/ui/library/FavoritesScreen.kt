package com.moji.markdown.ui.library

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moji.markdown.ui.MainViewModel
import com.moji.markdown.ui.components.DocumentList
import com.moji.markdown.ui.components.EmptyDocuments
import com.moji.markdown.ui.components.MojiBottomBar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    viewModel: MainViewModel,
    onNavigate: (String) -> Unit,
    onOpenDocument: (Long) -> Unit,
) {
    val documents by viewModel.favorites.collectAsState()
    Scaffold(
        topBar = { TopAppBar(title = { Text("收藏") }) },
        bottomBar = { MojiBottomBar("favorites", onNavigate) },
    ) { padding ->
        if (documents.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding)) {
                EmptyDocuments(onCreate = {}, onOpen = {}, favoritesOnly = true)
            }
        } else {
            DocumentList(
                documents = documents,
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = padding.calculateTopPadding() + 8.dp,
                    bottom = padding.calculateBottomPadding() + 16.dp,
                ),
                onOpen = onOpenDocument,
                onFavorite = viewModel::toggleFavorite,
                onRename = {},
                onDelete = {},
                showMore = false,
            )
        }
    }
}
