package com.moji.markdown.ui.search

import com.moji.markdown.data.DocumentEntity

object SearchSnippet {
    fun from(document: DocumentEntity, query: String): String {
        if (query.isBlank()) return document.content.lineSequence().firstOrNull { it.isNotBlank() }?.take(100) ?: "空白文档"
        val index = document.content.indexOf(query, ignoreCase = true)
        if (index < 0) return "标题匹配 · ${document.fileName}"
        val start = (index - 36).coerceAtLeast(0)
        val end = (index + query.length + 72).coerceAtMost(document.content.length)
        return buildString {
            if (start > 0) append('…')
            append(document.content.substring(start, end).replace(Regex("\\s+"), " ").trim())
            if (end < document.content.length) append('…')
        }
    }
}
