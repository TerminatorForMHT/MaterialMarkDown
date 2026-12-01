package com.moji.markdown.ui.adaptive

import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WindowLayoutTest {

    @Test
    fun compactBelow600dp() {
        assertEquals(WindowSize.COMPACT, windowLayoutFor(360.dp).size)
        assertEquals(WindowSize.COMPACT, windowLayoutFor(599.dp).size)
    }

    @Test
    fun mediumUsesRailWithoutTwoPane() {
        val layout = windowLayoutFor(700.dp)
        assertEquals(WindowSize.MEDIUM, layout.size)
        assertTrue(layout.usesNavigationRail)
        assertFalse(layout.usesTwoPane)
        assertFalse(layout.isExpanded)
    }

    @Test
    fun expandedUsesTwoPane() {
        val layout = windowLayoutFor(840.dp)
        assertEquals(WindowSize.EXPANDED, layout.size)
        assertTrue(layout.usesTwoPane)
        assertTrue(layout.isExpanded)
        assertTrue(windowLayoutFor(1280.dp).usesTwoPane)
    }

    @Test
    fun phoneKeepsBottomBar() {
        assertFalse(windowLayoutFor(411.dp).usesNavigationRail)
    }
}
