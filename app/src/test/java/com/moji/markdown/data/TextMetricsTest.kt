package com.moji.markdown.data

import org.junit.Assert.assertEquals
import org.junit.Test

class TextMetricsTest {
    @Test
    fun `word count supports Chinese and English`() {
        assertEquals(8, TextMetrics.wordCount("你好 Markdown world，这是测试"))
    }

    @Test
    fun `empty text has zero words`() {
        assertEquals(0, TextMetrics.wordCount("  \n"))
    }

    @Test
    fun `duplicate names receive numeric suffix`() {
        val existing = setOf("笔记.md", "笔记 (2).md")
        assertEquals("笔记 (3).md", TextMetrics.uniqueFileName("笔记", existing))
    }

    @Test
    fun `invalid filename characters are replaced`() {
        assertEquals("a-b-c", TextMetrics.cleanFileName("a/b:c"))
    }
}
