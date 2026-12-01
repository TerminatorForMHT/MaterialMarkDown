package com.moji.markdown.ui.reader

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moji.markdown.data.DocumentRepository
import com.moji.markdown.markdown.MarkdownView
import com.moji.markdown.ui.MainViewModel
import com.moji.markdown.ui.adaptive.LocalWindowLayout
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, FlowPreview::class)
@Composable
fun ReaderScreen(
    documentId: Long,
    repository: DocumentRepository,
    mainViewModel: MainViewModel,
    onBack: () -> Unit,
    onEdit: () -> Unit,
) {
    val reader: ReaderViewModel = viewModel(factory = ReaderViewModel.factory(documentId, repository))
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    var outlineVisible by remember { mutableStateOf(false) }
    var pendingLink by remember { mutableStateOf<String?>(null) }
    val progress by remember { derivedStateOf {
        if (scrollState.maxValue <= 0) 0 else (scrollState.value * 100 / scrollState.maxValue).coerceIn(0, 100)
    } }

    LaunchedEffect(reader.document?.id) {
        reader.document?.let { scrollState.scrollTo(it.readingPosition) }
    }
    LaunchedEffect(reader.document?.id) {
        snapshotFlow { scrollState.value }.debounce(600).collect { reader.saveReadingPosition(it) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = { reader.saveReadingPosition(scrollState.value); onBack() }) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "返回")
                    }
                },
                title = {
                    Text(reader.document?.title ?: "阅读", maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                actions = {
                    IconButton(onClick = { mainViewModel.toggleFavorite(documentId) }) {
                        Icon(
                            if (reader.document?.favorite == true) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                            contentDescription = "收藏",
                        )
                    }
                    IconButton(onClick = { reader.saveReadingPosition(scrollState.value); onEdit() }) {
                        Icon(Icons.Outlined.Edit, contentDescription = "编辑")
                    }
                },
            )
        },
        bottomBar = {
            Surface(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                shape = MaterialTheme.shapes.extraLarge,
                tonalElevation = 3.dp,
            ) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { outlineVisible = true }) {
                        Icon(Icons.Outlined.FormatListBulleted, contentDescription = "文档大纲")
                    }
                    Spacer(Modifier.weight(1f))
                    Text("已阅读 $progress%", style = MaterialTheme.typography.labelLarge)
                }
            }
        },
    ) { padding ->
        when {
            reader.error != null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(reader.error ?: "文档不可用")
                    TextButton(onClick = reader::load) { Text("重试") }
                }
            }
            reader.document != null -> {
                val document = reader.document!!
                // 宽屏限制正文行宽并居中，避免长行难以阅读
                val maxContentWidth = if (LocalWindowLayout.current.isExpanded) 760.dp else 720.dp
                Column(Modifier.fillMaxSize().padding(padding).verticalScroll(scrollState)) {
                    MarkdownView(
                        markdown = document.content,
                        // 外层 Column 已负责滚动，避免嵌套滚动
                        scrollable = false,
                        modifier = Modifier
                            .widthIn(max = maxContentWidth)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 20.dp, vertical = 24.dp),
                        onLinkClick = { pendingLink = it },
                    )
                    Spacer(Modifier.size(48.dp))
                }
                if (outlineVisible) {
                    val headings = remember(document.content) {
                        Regex("^(#{1,6})\\s+(.+)$", RegexOption.MULTILINE).findAll(document.content)
                            .map { it.groupValues[1].length to it.groupValues[2].trim() }.toList()
                    }
                    ModalBottomSheet(onDismissRequest = { outlineVisible = false }) {
                        Text("文档大纲", style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(20.dp))
                        LazyColumn(contentPadding = PaddingValues(bottom = 28.dp)) {
                            itemsIndexed(headings) { index, heading ->
                                TextButton(
                                    onClick = {
                                        outlineVisible = false
                                        scope.launch {
                                            val target = scrollState.maxValue * (index + 1) / (headings.size + 1)
                                            scrollState.animateScrollTo(target)
                                        }
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(start = (heading.first * 8).dp),
                                ) {
                                    Text(heading.second, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            else -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { Text("正在打开…") }
        }
    }

    pendingLink?.let { url ->
        AlertDialog(
            onDismissRequest = { pendingLink = null },
            title = { Text("打开外部链接？") },
            text = {
                Column {
                    Text(url)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Outlined.OpenInNew, null)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                    pendingLink = null
                }) { Text("打开") }
            },
            dismissButton = { TextButton(onClick = { pendingLink = null }) { Text("取消") } },
        )
    }
}
