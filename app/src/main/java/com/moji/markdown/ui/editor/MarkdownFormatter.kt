package com.moji.markdown.ui.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue

enum class FormatAction { BOLD, ITALIC, CODE, LINK, HEADING, BULLET, NUMBERED, TASK, QUOTE }

object MarkdownFormatter {
    fun apply(value: TextFieldValue, action: FormatAction): TextFieldValue = when (action) {
        FormatAction.BOLD -> wrap(value, "**", "**", "粗体文字")
        FormatAction.ITALIC -> wrap(value, "*", "*", "斜体文字")
        FormatAction.CODE -> wrap(value, "`", "`", "代码")
        FormatAction.LINK -> link(value)
        FormatAction.HEADING -> prefixLines(value, "## ")
        FormatAction.BULLET -> prefixLines(value, "- ")
        FormatAction.NUMBERED -> numbered(value)
        FormatAction.TASK -> prefixLines(value, "- [ ] ")
        FormatAction.QUOTE -> prefixLines(value, "> ")
    }

    private fun wrap(value: TextFieldValue, before: String, after: String, placeholder: String): TextFieldValue {
        val start = value.selection.min
        val end = value.selection.max
        val selected = value.text.substring(start, end).ifEmpty { placeholder }
        val replaced = value.text.replaceRange(start, end, before + selected + after)
        val selection = if (value.selection.collapsed) {
            TextRange(start + before.length, start + before.length + selected.length)
        } else {
            TextRange(start + before.length + selected.length + after.length)
        }
        return value.copy(text = replaced, selection = selection)
    }

    private fun link(value: TextFieldValue): TextFieldValue {
        val start = value.selection.min
        val end = value.selection.max
        val label = value.text.substring(start, end).ifEmpty { "链接文字" }
        val inserted = "[$label](https://)"
        val text = value.text.replaceRange(start, end, inserted)
        val urlStart = start + label.length + 3
        return value.copy(text = text, selection = TextRange(urlStart, urlStart + 8))
    }

    private fun prefixLines(value: TextFieldValue, prefix: String): TextFieldValue {
        val start = value.text.lastIndexOf('\n', (value.selection.min - 1).coerceAtLeast(0))
            .takeIf { value.selection.min > 0 }?.plus(1) ?: 0
        val selectionEnd = value.selection.max
        val end = value.text.indexOf('\n', selectionEnd).takeIf { it >= 0 } ?: value.text.length
        val block = value.text.substring(start, end)
        val updated = block.lines().joinToString("\n") { line -> prefix + line }
        val text = value.text.replaceRange(start, end, updated)
        return value.copy(text = text, selection = TextRange(start + updated.length))
    }

    private fun numbered(value: TextFieldValue): TextFieldValue {
        val start = value.text.lastIndexOf('\n', (value.selection.min - 1).coerceAtLeast(0))
            .takeIf { value.selection.min > 0 }?.plus(1) ?: 0
        val end = value.text.indexOf('\n', value.selection.max).takeIf { it >= 0 } ?: value.text.length
        val updated = value.text.substring(start, end).lines()
            .mapIndexed { index, line -> "${index + 1}. $line" }
            .joinToString("\n")
        return value.copy(
            text = value.text.replaceRange(start, end, updated),
            selection = TextRange(start + updated.length),
        )
    }
}
