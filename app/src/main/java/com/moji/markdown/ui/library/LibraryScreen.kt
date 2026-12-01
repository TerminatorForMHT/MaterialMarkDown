package com.moji.markdown.ui.library

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.moji.markdown.data.DocumentEntity
import com.moji.markdown.ui.MainViewModel
import com.moji.markdown.ui.components.DocumentCard
import com.moji.markdown.ui.components.EmptyDocuments
import com.moji.markdown.ui.components.MojiBottomBar
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    viewModel: MainViewModel,
    onNavigate: (String) -> Unit,
    onOpenDocument: (Long) -> Unit,
    onEditDocument: (Long) -> Unit,
) {
    val documents by viewModel.documents.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var renameTarget by remember { mutableStateOf<DocumentEntity?>(null) }
    var deleteTarget by remember { mutableStateOf<DocumentEntity?>(null) }

    fun showError(text: String) {
        scope.launch { snackbar.showSnackbar(text) }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val uri = result.data?.data ?: return@rememberLauncherForActivityResult
        viewModel.openExternal(uri, onOpenDocument, ::showError)
    }

    fun createDocument() {
        viewModel.createDocument(onCreated = onEditDocument, onError = ::showError)
    }

    fun openDocumentPicker() {
        openLauncher.launch(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("text/*", "application/octet-stream"))
            addFlags(
                Intent.FLAG_GRANT_READ_URI_PERMISSION or
                    Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                    Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION,
            )
        })
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("墨记") },
                actions = {
                    IconButton(onClick = { onNavigate("search") }) {
                        Icon(Icons.Outlined.Search, contentDescription = "搜索")
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = ::createDocument,
                icon = { Icon(Icons.Outlined.Add, null) },
                text = { Text("新建文档") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = { MojiBottomBar("library", onNavigate) },
    ) { padding ->
        Box(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (documents.isEmpty()) {
                EmptyDocuments(onCreate = ::createDocument, onOpen = ::openDocumentPicker)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 920.dp),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 8.dp,
                        bottom = 96.dp,
                    ),
                ) {
                    item {
                        Text(
                            "最近编辑",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
                        )
                    }
                    item {
                        val recent = documents.first()
                        DocumentCard(
                            document = recent,
                            onClick = { onOpenDocument(recent.id) },
                            onFavorite = { viewModel.toggleFavorite(recent.id) },
                            onRename = { renameTarget = recent },
                            onDelete = { deleteTarget = recent },
                            highlighted = true,
                        )
                    }
                    item {
                        Text(
                            "全部文档",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.padding(start = 4.dp, top = 22.dp, bottom = 10.dp),
                        )
                    }
                    items(documents, key = { it.id }) { document ->
                        Column {
                            DocumentCard(
                                document = document,
                                onClick = { onOpenDocument(document.id) },
                                onFavorite = { viewModel.toggleFavorite(document.id) },
                                onRename = { renameTarget = document },
                                onDelete = { deleteTarget = document },
                            )
                            Spacer(Modifier.height(12.dp))
                        }
                    }
                }
            }
        }
    }

    renameTarget?.let { document ->
        var name by remember(document.id) { mutableStateOf(document.title) }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("重命名文档") },
            text = { OutlinedTextField(value = name, onValueChange = { name = it }, singleLine = true) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.rename(document.id, name, ::showError)
                    renameTarget = null
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("取消") } },
        )
    }

    deleteTarget?.let { document ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(if (document.sourceUri == null) "删除文档？" else "从列表移除？") },
            text = {
                Text(
                    if (document.sourceUri == null) "“${document.title}”将从本机删除，可在短时间内撤销。"
                    else "只移除墨记中的索引，不删除外部原文件。",
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.delete(
                        id = document.id,
                        onDeleted = {
                            scope.launch {
                                val result = snackbar.showSnackbar(
                                    message = if (document.sourceUri == null) "文档已删除" else "文档已移除",
                                    actionLabel = "撤销",
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    viewModel.undoDelete(::showError)
                                }
                            }
                        },
                        onError = ::showError,
                    )
                    deleteTarget = null
                }) { Text("确定") }
            },
            dismissButton = { TextButton(onClick = { deleteTarget = null }) { Text("取消") } },
        )
    }
}
