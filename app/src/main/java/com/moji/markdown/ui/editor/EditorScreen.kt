package com.moji.markdown.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.Preview
import androidx.compose.material.icons.outlined.Redo
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Undo
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.moji.markdown.data.DocumentRepository
import com.moji.markdown.markdown.MarkdownView
import com.moji.markdown.ui.adaptive.LocalWindowLayout

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorScreen(
    documentId: Long,
    repository: DocumentRepository,
    onBack: () -> Unit,
    onPreview: () -> Unit,
) {
    val editor: EditorViewModel = viewModel(factory = EditorViewModel.factory(documentId, repository))
    val lifecycleOwner = LocalLifecycleOwner.current
    val layout = LocalWindowLayout.current

    fun closeAfterSave() = editor.saveNow(onBack)

    BackHandler(onBack = ::closeAfterSave)
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) editor.saveNow()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = ::closeAfterSave) {
                        Icon(Icons.Outlined.ArrowBack, contentDescription = "保存并返回")
                    }
                },
                title = {
                    Column {
                        Text(if (editor.title.isBlank()) "编辑器" else editor.title, maxLines = 1)
                        Text("Markdown 源码", style = MaterialTheme.typography.labelSmall)
                    }
                },
                actions = {
                    IconButton(onClick = editor::undo, enabled = editor.canUndo) {
                        Icon(Icons.Outlined.Undo, contentDescription = "撤销")
                    }
                    IconButton(onClick = editor::redo, enabled = editor.canRedo) {
                        Icon(Icons.Outlined.Redo, contentDescription = "重做")
                    }
                    // 宽屏下右侧已实时预览，无需再跳转预览页
                    if (!layout.isExpanded) {
                        IconButton(onClick = { editor.saveNow(onPreview) }, enabled = editor.loaded) {
                            Icon(Icons.Outlined.Preview, contentDescription = "保存并预览")
                        }
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    FormatButton(Icons.Outlined.FormatBold, "粗体") { editor.applyFormat(FormatAction.BOLD) }
                    FormatButton(Icons.Outlined.FormatItalic, "斜体") { editor.applyFormat(FormatAction.ITALIC) }
                    FormatButton(Icons.Outlined.Code, "行内代码") { editor.applyFormat(FormatAction.CODE) }
                    FormatButton(Icons.Outlined.Link, "链接") { editor.applyFormat(FormatAction.LINK) }
                    FormatButton(Icons.Outlined.Title, "二级标题") { editor.applyFormat(FormatAction.HEADING) }
                    FormatButton(Icons.Outlined.FormatListBulleted, "无序列表") { editor.applyFormat(FormatAction.BULLET) }
                    FormatButton(Icons.Outlined.FormatListNumbered, "有序列表") { editor.applyFormat(FormatAction.NUMBERED) }
                    FormatButton(Icons.Outlined.Checklist, "任务列表") { editor.applyFormat(FormatAction.TASK) }
                    FormatButton(Icons.Outlined.FormatQuote, "引用") { editor.applyFormat(FormatAction.QUOTE) }
                }
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Text(
                when (editor.status) {
                    SaveStatus.LOADING -> "正在打开…"
                    SaveStatus.DIRTY -> "有未保存更改"
                    SaveStatus.SAVING -> "正在保存…"
                    SaveStatus.SAVED -> "所有更改已保存 · UTF-8"
                    SaveStatus.ERROR -> "保存失败 · 原文件仍保留"
                },
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 5.dp),
                style = MaterialTheme.typography.labelMedium,
                color = if (editor.status == SaveStatus.ERROR) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val transformation = remember(editor.value.text) { LineNumberVisualTransformation(editor.value.text) }
            val editorTextStyle = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 14.sp,
                lineHeight = 22.sp,
            )
            val editorColors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
            )
            if (layout.isExpanded) {
                // 宽屏：左侧源码，右侧实时预览
                Row(Modifier.fillMaxSize()) {
                    TextField(
                        value = editor.value,
                        onValueChange = editor::onValueChange,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        enabled = editor.loaded,
                        textStyle = editorTextStyle,
                        visualTransformation = transformation,
                        colors = editorColors,
                    )
                    VerticalDivider()
                    Box(Modifier.weight(1f).fillMaxHeight()) {
                        MarkdownView(
                            markdown = editor.value.text,
                            modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp),
                        )
                    }
                }
            } else {
                TextField(
                    value = editor.value,
                    onValueChange = editor::onValueChange,
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    enabled = editor.loaded,
                    textStyle = editorTextStyle,
                    visualTransformation = transformation,
                    colors = editorColors,
                )
            }
        }
    }

    editor.error?.let { message ->
        AlertDialog(
            onDismissRequest = { if (editor.loaded) editor.clearError() },
            title = { Text(if (editor.loaded) "保存失败" else "文档不可用") },
            text = { Text(message) },
            confirmButton = {
                if (editor.loaded) {
                    TextButton(onClick = { editor.clearError(); editor.saveNow() }) { Text("重试") }
                } else {
                    TextButton(onClick = onBack) { Text("返回文档库") }
                }
            },
            dismissButton = {
                if (editor.loaded) {
                    TextButton(onClick = editor::clearError) { Text("知道了") }
                }
            },
        )
    }
}

@Composable
private fun FormatButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(onClick = onClick, modifier = Modifier.size(48.dp)) {
        Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
    }
}

private class LineNumberVisualTransformation(private val source: String) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val lines = source.split('\n')
        val width = lines.size.toString().length.coerceAtLeast(2)
        val prefixLength = width + 2
        val starts = ArrayList<Int>(lines.size)
        val ends = ArrayList<Int>(lines.size)
        var cursor = 0
        lines.forEach { line ->
            starts += cursor
            cursor += line.length
            ends += cursor
            cursor += 1
        }
        val transformed = buildAnnotatedString {
            lines.forEachIndexed { index, line ->
                val prefix = "${(index + 1).toString().padStart(width)}  "
                append(prefix)
                addStyle(SpanStyle(color = Color(0xFF8B8492)), length - prefix.length, length)
                append(line)
                if (index < lines.lastIndex) append('\n')
            }
        }
        fun lineForOffset(offset: Int): Int {
            val result = starts.binarySearch(offset.coerceIn(0, source.length))
            return if (result >= 0) result else (-result - 2).coerceIn(0, lines.lastIndex)
        }
        val mapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val line = lineForOffset(offset)
                return (offset + (line + 1) * prefixLength).coerceIn(0, transformed.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val contentStarts = starts.mapIndexed { index, start -> start + (index + 1) * prefixLength }
                val result = contentStarts.binarySearch(offset)
                val line = if (result >= 0) result else (-result - 2).coerceIn(0, lines.lastIndex)
                return (offset - (line + 1) * prefixLength).coerceIn(starts[line], ends[line])
            }
        }
        return TransformedText(transformed, mapping)
    }
}
