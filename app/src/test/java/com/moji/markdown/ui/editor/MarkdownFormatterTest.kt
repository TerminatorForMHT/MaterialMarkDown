package com.moji.markdown.ui.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownFormatterTest {
    @Test
    fun `bold wraps selected text`() {
        val result = MarkdownFormatter.apply(TextFieldValue("hello", TextRange(0, 5)), FormatAction.BOLD)
        assertEquals("**hello**", result.text)
        assertEquals(TextRange(9), result.selection)
    }

    @Test
    fun `bold inserts selectable placeholder without selection`() {
        val result = MarkdownFormatter.apply(TextFieldValue("", TextRange.Zero), FormatAction.BOLD)
        assertEquals("**粗体文字**", result.text)
        assertEquals(TextRange(2, 6), result.selection)
    }

    @Test
    fun `bullet prefixes every selected line`() {
        val result = MarkdownFormatter.apply(TextFieldValue("one\ntwo", TextRange(0, 7)), FormatAction.BULLET)
        assertEquals("- one\n- two", result.text)
    }

    @Test
    fun `numbered list increments each line`() {
        val result = MarkdownFormatter.apply(TextFieldValue("one\ntwo", TextRange(0, 7)), FormatAction.NUMBERED)
        assertEquals("1. one\n2. two", result.text)
    }

    @Test
    fun `link selects URL for replacement`() {
        val result = MarkdownFormatter.apply(TextFieldValue("site", TextRange(0, 4)), FormatAction.LINK)
        assertEquals("[site](https://)", result.text)
        assertEquals("https://", result.text.substring(result.selection.min, result.selection.max))
    }
}
