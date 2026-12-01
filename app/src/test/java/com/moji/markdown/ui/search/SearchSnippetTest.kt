package com.moji.markdown.ui.search

import com.moji.markdown.data.DocumentEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SearchSnippetTest {
    private fun document(content: String) = DocumentEntity(
        id = 1,
        title = "设计笔记",
        fileName = "设计笔记.md",
        storageName = "one.md",
        content = content,
        wordCount = 10,
        createdAt = 1,
        updatedAt = 2,
    )

    @Test
    fun `body match produces focused excerpt`() {
        val snippet = SearchSnippet.from(document("第一行\n第二行包含 Material Design 关键词\n第三行"), "Material Design")
        assertTrue(snippet.contains("Material Design"))
        assertTrue(snippet.length < 100)
    }

    @Test
    fun `title only match is explained`() {
        assertEquals("标题匹配 · 设计笔记.md", SearchSnippet.from(document("没有命中"), "设计笔记"))
    }

    @Test
    fun `blank query uses first nonblank line`() {
        assertEquals("正文开始", SearchSnippet.from(document("\n正文开始\n后续"), ""))
    }
}
