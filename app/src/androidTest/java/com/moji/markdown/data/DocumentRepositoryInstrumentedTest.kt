package com.moji.markdown.data

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.moji.markdown.MojiApplication
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DocumentRepositoryInstrumentedTest {
    @Test
    fun markdownRoundTripAndDeleteUndo() = runBlocking {
        val application = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as MojiApplication
        val repository = application.container.repository
        val created = repository.createDocument("测试文档")
        try {
            repository.saveDocument(created.id, "# Hello\n\n中文正文", 4)
            val saved = repository.loadDocument(created.id)
            assertEquals("# Hello\n\n中文正文", saved.content)
            assertNotEquals(0, saved.wordCount)

            val deleted = repository.deleteDocument(created.id)
            repository.restoreDocument(deleted)
            assertEquals(saved.content, repository.loadDocument(created.id).content)
        } finally {
            runCatching { repository.deleteDocument(created.id) }
        }
    }
}
