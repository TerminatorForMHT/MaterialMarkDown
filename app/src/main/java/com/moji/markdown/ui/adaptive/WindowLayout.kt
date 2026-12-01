package com.moji.markdown.ui.adaptive

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** 断点参考 Material 3 自适应布局：600dp 起用侧边导航，840dp 起用双栏主从布局。 */
enum class WindowSize { COMPACT, MEDIUM, EXPANDED }

@Immutable
data class WindowLayout(val size: WindowSize) {
    val isCompact: Boolean get() = size == WindowSize.COMPACT
    val isExpanded: Boolean get() = size == WindowSize.EXPANDED

    /** 是否使用左侧 NavigationRail 替代底部导航栏。 */
    val usesNavigationRail: Boolean get() = size != WindowSize.COMPACT

    /** 是否使用「列表 + 详情」双栏布局。 */
    val usesTwoPane: Boolean get() = size == WindowSize.EXPANDED
}

val LocalWindowLayout = staticCompositionLocalOf { WindowLayout(WindowSize.COMPACT) }

fun windowLayoutFor(width: Dp): WindowLayout = WindowLayout(
    when {
        width < 600.dp -> WindowSize.COMPACT
        width < 840.dp -> WindowSize.MEDIUM
        else -> WindowSize.EXPANDED
    },
)
