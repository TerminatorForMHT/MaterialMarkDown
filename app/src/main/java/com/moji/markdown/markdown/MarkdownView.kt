package com.moji.markdown.markdown

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.rememberAsyncImagePainter
import org.commonmark.ext.gfm.strikethrough.StrikethroughExtension
import org.commonmark.ext.gfm.tables.TablesExtension
import org.commonmark.ext.task.list.items.TaskListItemsExtension
import org.commonmark.node.BlockQuote
import org.commonmark.node.BulletList
import org.commonmark.node.Code
import org.commonmark.node.Document
import org.commonmark.node.Emphasis
import org.commonmark.node.FencedCodeBlock
import org.commonmark.node.Heading
import org.commonmark.node.HtmlBlock
import org.commonmark.node.HtmlInline
import org.commonmark.node.Image
import org.commonmark.node.Link
import org.commonmark.node.ListItem
import org.commonmark.node.Node
import org.commonmark.node.OrderedList
import org.commonmark.node.Paragraph
import org.commonmark.node.StrongEmphasis
import org.commonmark.node.Text
import org.commonmark.node.ThematicBreak
import org.commonmark.parser.Parser

private const val LINK_TAG = "MojiMarkdown::link"

/**
 * Renders CommonMark + GFM as Material3 Compose UI.
 *
 * @param markdown Raw CommonMark string.
 * @param modifier Outer modifier applied to the scrollable column.
 * @param scrollable 是否由自身负责滚动。若外层已有 verticalScroll，需传 false，避免嵌套滚动崩溃。
 * @param onLinkClick Called when the user taps a link; null/empty URL is ignored.
 */
@Composable
fun MarkdownView(
    markdown: String,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    onLinkClick: (String) -> Unit = {},
) {
    val parser = remember {
        Parser.builder().extensions(listOf(
            TablesExtension.create(),
            StrikethroughExtension.create(),
            TaskListItemsExtension.create(),
        )).build()
    }
    val document = remember(markdown) { parser.parse(markdown) as Document }
    val blocks: List<Node> = remember(document) { collectChildren(document) }

    if (scrollable) {
        LazyColumn(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            itemsIndexed(blocks) { _, node -> BlockNode(node, onLinkClick) }
            item { Spacer(Modifier.height(32.dp)) }
        }
    } else {
        Column(
            modifier = modifier,
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            blocks.forEach { node -> BlockNode(node, onLinkClick) }
            Spacer(Modifier.height(32.dp))
        }
    }
}

// ------- Block dispatch -------

@Composable
private fun BlockNode(node: Node, onLinkClick: (String) -> Unit) {
    when (node) {
        is Heading -> HeadingBlock(node, onLinkClick)
        is Paragraph -> ParagraphBlock(node, onLinkClick)
        is FencedCodeBlock -> CodeBlock(node.literal ?: "")
        is BlockQuote -> QuoteBlock(node, onLinkClick)
        is BulletList -> ListBlock(node, ordered = false, startIndex = 1, onLinkClick = onLinkClick)
        is OrderedList -> ListBlock(node, ordered = true, startIndex = node.markerStartNumber, onLinkClick = onLinkClick)
        is ThematicBreak -> Divider()
        is Image -> ImageBlock(node)
        is HtmlBlock -> if (!node.literal.isNullOrBlank()) RawHtmlFallback(node.literal!!)
        else -> Column {
            node.children().forEach { child -> BlockNode(child, onLinkClick) }
        }
    }
}

// ------- Blocks -------

@Composable
private fun HeadingBlock(node: Heading, onLinkClick: (String) -> Unit) {
    val level = node.level.coerceIn(1, 6)
    val base = MaterialTheme.typography
    val style = when (level) {
        1 -> base.headlineLarge.copy(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp)
        2 -> base.headlineMedium.copy(fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 34.sp)
        3 -> base.headlineSmall.copy(fontWeight = FontWeight.SemiBold, fontSize = 22.sp, lineHeight = 28.sp)
        4 -> base.titleLarge.copy(fontWeight = FontWeight.SemiBold)
        5 -> base.titleMedium.copy(fontWeight = FontWeight.Medium)
        else -> base.titleSmall.copy(fontWeight = FontWeight.Medium)
    }
    InlineClickable(
        node = node,
        style = style.copy(color = MaterialTheme.colorScheme.onSurface),
        onLinkClick = onLinkClick,
    )
}

@Composable
private fun ParagraphBlock(node: Paragraph, onLinkClick: (String) -> Unit) {
    InlineClickable(
        node = node,
        style = MaterialTheme.typography.bodyLarge.copy(
            lineHeight = 24.sp,
            color = MaterialTheme.colorScheme.onSurface,
        ),
        onLinkClick = onLinkClick,
    )
}

@Composable
private fun CodeBlock(code: String) {
    val bg = MaterialTheme.colorScheme.surfaceVariant
    val fg = MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(bg)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .padding(14.dp),
    ) {
        Text(
            text = code.trim('\n'),
            style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = fg),
        )
    }
}

@Composable
private fun QuoteBlock(node: BlockQuote, onLinkClick: (String) -> Unit) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            Modifier
                .width(4.dp)
                .height(40.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(MaterialTheme.colorScheme.primary),
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.fillMaxWidth()) {
            node.children().forEach { child ->
                BlockNode(child, onLinkClick)
            }
        }
    }
}

@Composable
private fun ListBlock(
    node: Node,
    ordered: Boolean,
    startIndex: Int,
    onLinkClick: (String) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var index = startIndex
        val taskMarkerClass = runCatching {
            Class.forName("org.commonmark.ext.task.list.items.TaskListItemMarker")
        }.getOrNull()
        node.children().forEach { child ->
            if (child !is ListItem) return@forEach
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
            ) {
                val marker = when {
                    taskMarkerClass != null && taskMarkerClass.isInstance(child.firstChild) -> {
                        val done = runCatching {
                            taskMarkerClass.getMethod("isChecked").invoke(child.firstChild) as Boolean
                        }.getOrDefault(false)
                        if (done) "☑" else "☐"
                    }
                    ordered -> "${index++}."
                    else -> "•"
                }
                Text(
                    text = marker,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.width(28.dp),
                    color = MaterialTheme.colorScheme.primary,
                )
                Column(Modifier.fillMaxWidth()) {
                    child.children().forEach { itemChild ->
                        if (itemChild !is Paragraph) {
                            BlockNode(itemChild, onLinkClick)
                        } else {
                            InlineClickable(
                                node = itemChild,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    lineHeight = 22.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                onLinkClick = onLinkClick,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Divider() {
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(MaterialTheme.colorScheme.outlineVariant),
    )
}

@Composable
private fun ImageBlock(node: Image) {
    val url = node.destination ?: return
    val alt = node.title
    Image(
        painter = rememberAsyncImagePainter(url),
        contentDescription = alt,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp)),
    )
}

@Composable
private fun RawHtmlFallback(html: String) {
    val plain = html.replace(Regex("<[^>]+>"), "").trim()
    if (plain.isNotBlank()) {
        Text(
            text = plain,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ------- Inline rendering -------

/** Renders inline content of [node] as ClickableText, dispatching links via [onLinkClick]. */
@Composable
private fun InlineClickable(
    node: Node,
    style: TextStyle,
    onLinkClick: (String) -> Unit,
) {
    val annotated = buildInline(node, onLinkClick)
    ClickableText(
        text = annotated,
        style = style,
        onClick = { offset ->
            annotated.getStringAnnotations(
                tag = LINK_TAG,
                start = offset,
                end = offset,
            ).firstOrNull()?.let { onLinkClick(it.item) }
        },
    )
}

@Composable
private fun buildInline(node: Node, onLinkClick: (String) -> Unit): AnnotatedString = buildAnnotatedString {
    appendInlineChildren(node, onLinkClick)
}

@Composable
private fun AnnotatedString.Builder.appendInlineChildren(node: Node, onLinkClick: (String) -> Unit) {
    var child: Node? = node.firstChild
    while (child != null) {
        val current = child
        child = current.next
        appendInlineNode(current, onLinkClick)
    }
}

@Composable
private fun AnnotatedString.Builder.appendInlineNode(node: Node, onLinkClick: (String) -> Unit) {
    val strikethroughClass = StrikethroughClassHolder.cls
    when (node) {
        is Text -> append(node.literal ?: "")
        is Code -> withStyle(
            SpanStyle(
                fontFamily = FontFamily.Monospace,
                background = MaterialTheme.colorScheme.surfaceVariant,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        ) {
            append(" ${node.literal} ")
        }
        is StrongEmphasis -> withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            appendInlineChildren(node, onLinkClick)
        }
        is Emphasis -> withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
            appendInlineChildren(node, onLinkClick)
        }
        is Link -> {
            val url = node.destination ?: ""
            if (url.isNotBlank()) {
                pushStringAnnotation(tag = LINK_TAG, annotation = url)
                withStyle(
                    SpanStyle(
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = TextDecoration.Underline,
                    ),
                ) {
                    appendInlineChildren(node, onLinkClick)
                }
                pop()
            } else {
                appendInlineChildren(node, onLinkClick)
            }
        }
        is Image -> {
            val url = node.destination ?: ""
            val alt = node.children().filterIsInstance<Text>()
                .joinToString("") { it.literal ?: "" }
                .ifBlank { "image" }
            if (url.isNotBlank()) {
                pushStringAnnotation(tag = LINK_TAG, annotation = url)
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) { append("[$alt]") }
                pop()
            } else {
                append("[$alt]")
            }
        }
        is HtmlInline -> { /* skip */ }
        else -> if (strikethroughClass != null && strikethroughClass.isInstance(node)) {
            withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                appendInlineChildren(node, onLinkClick)
            }
        } else {
            appendInlineChildren(node, onLinkClick)
        }
    }
}

// ------- Helpers -------

private fun collectChildren(node: Node): List<Node> {
    val out = ArrayList<Node>(4)
    var c: Node? = node.firstChild
    while (c != null) {
        out.add(c)
        c = c.next
    }
    return out
}

private fun Node.children(): List<Node> = collectChildren(this)

private object StrikethroughClassHolder {
    val cls: Class<*>? = runCatching {
        Class.forName("org.commonmark.ext.gfm.strikethrough.Strikethrough")
    }.getOrNull()
}
