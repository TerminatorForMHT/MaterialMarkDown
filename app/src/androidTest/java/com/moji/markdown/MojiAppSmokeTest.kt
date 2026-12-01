package com.moji.markdown

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MojiAppSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun emptyLibraryIsVisibleOnFirstLaunch() {
        composeRule.onNodeWithText("墨记").assertIsDisplayed()
        composeRule.onNodeWithText("写下第一篇 Markdown").assertIsDisplayed()
    }
}
