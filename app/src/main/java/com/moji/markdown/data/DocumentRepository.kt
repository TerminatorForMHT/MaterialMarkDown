package com.moji.markdown.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

class DocumentUnavailableException(message: String, cause: Throwable? = null) : IOException(message, cause)

data class DeletedDocument internal constructor(
    val document: DocumentEntity,
    internal val trashFile: File?,
)

class DocumentRepository(
    private val context: Context,
    private val dao: DocumentDao,
    private val onDocumentsChanged: () -> Unit = {},
) {
    private val documentsDir = File(context.filesDir, "documents").apply { mkdirs() }
    private val trashDir = File(context.filesDir, "trash").apply { mkdirs() }

    fun observeDocuments(): Flow<List<DocumentEntity>> = dao.observeAll()
    fun observeFavorites(): Flow<List<DocumentEntity>> = dao.observeFavorites()
    fun observeDocument(id: Long): Flow<DocumentEntity?> = dao.observeById(id)

    fun search(query: String): Flow<List<DocumentEntity>> =
        if (query.isBlank()) dao.observeAll() else dao.search(query.trim())

    suspend fun recentDocuments(limit: Int = 3): List<DocumentEntity> = withContext(Dispatchers.IO) {
        dao.getAll().sortedByDescending { it.updatedAt }.take(limit)
    }

    suspend fun loadDocument(id: Long): DocumentEntity = withContext(Dispatchers.IO) {
        val document = requireDocument(id)
        val content = readContent(document)
        if (content != document.content) {
            document.copy(content = content, wordCount = TextMetrics.wordCount(content)).also {
                dao.update(it)
            }
        } else {
            document
        }
    }

    suspend fun createDocument(requestedName: String = "未命名文档"): DocumentEntity = withContext(Dispatchers.IO) {
        val existing = dao.getAll().map { it.fileName }.toSet()
        val fileName = TextMetrics.uniqueFileName(TextMetrics.cleanFileName(requestedName), existing)
        val now = System.currentTimeMillis()
        val storageName = "${UUID.randomUUID()}.md"
        val document = DocumentEntity(
            title = fileName.removeSuffix(".md"),
            fileName = fileName,
            storageName = storageName,
            content = "",
            wordCount = 0,
            createdAt = now,
            updatedAt = now,
        )
        writeLocal(storageName, "")
        val id = dao.insert(document)
        onDocumentsChanged()
        document.copy(id = id)
    }

    suspend fun openExternalDocument(uri: Uri): DocumentEntity = withContext(Dispatchers.IO) {
        dao.getBySourceUri(uri.toString())?.let { return@withContext it }
        try {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION,
            )
        } catch (_: SecurityException) {
            context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val displayName = queryDisplayName(uri) ?: "外部文档.md"
        val content = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw DocumentUnavailableException("无法打开所选文件")
        val now = System.currentTimeMillis()
        val fileName = TextMetrics.uniqueFileName(
            TextMetrics.cleanFileName(displayName),
            dao.getAll().map { it.fileName }.toSet(),
        )
        val document = DocumentEntity(
            title = fileName.removeSuffix(".md"),
            fileName = fileName,
            storageName = UUID.randomUUID().toString(),
            content = content,
            wordCount = TextMetrics.wordCount(content),
            createdAt = now,
            updatedAt = now,
            sourceUri = uri.toString(),
        )
        val id = dao.insert(document)
        onDocumentsChanged()
        document.copy(id = id)
    }

    suspend fun saveDocument(id: Long, content: String, cursorPosition: Int): DocumentEntity = withContext(Dispatchers.IO) {
        val document = requireDocument(id)
        writeContent(document, content)
        val updated = document.copy(
            content = content,
            wordCount = TextMetrics.wordCount(content),
            updatedAt = System.currentTimeMillis(),
            cursorPosition = cursorPosition.coerceIn(0, content.length),
        )
        dao.update(updated)
        onDocumentsChanged()
        updated
    }

    suspend fun renameDocument(id: Long, requestedName: String) = withContext(Dispatchers.IO) {
        val document = requireDocument(id)
        val fileName = TextMetrics.uniqueFileName(
            TextMetrics.cleanFileName(requestedName),
            dao.getAll().filterNot { it.id == id }.map { it.fileName }.toSet(),
        )
        dao.update(document.copy(title = fileName.removeSuffix(".md"), fileName = fileName))
        onDocumentsChanged()
    }

    suspend fun toggleFavorite(id: Long) = withContext(Dispatchers.IO) {
        val document = requireDocument(id)
        dao.update(document.copy(favorite = !document.favorite))
        onDocumentsChanged()
    }

    suspend fun updateReadingPosition(id: Long, position: Int) = withContext(Dispatchers.IO) {
        val document = requireDocument(id)
        if (document.readingPosition != position) {
            dao.update(document.copy(readingPosition = position.coerceAtLeast(0)))
        }
    }

    suspend fun deleteDocument(id: Long): DeletedDocument = withContext(Dispatchers.IO) {
        val document = requireDocument(id)
        val trashFile = if (document.sourceUri == null) {
            val source = localFile(document.storageName)
            if (!source.exists()) throw DocumentUnavailableException("文件不存在，无法删除")
            File(trashDir, "${UUID.randomUUID()}.md").also { target ->
                if (!source.renameTo(target)) throw IOException("无法移动文档到撤销区")
            }
        } else {
            null
        }
        dao.delete(document)
        onDocumentsChanged()
        DeletedDocument(document, trashFile)
    }

    suspend fun restoreDocument(deleted: DeletedDocument) = withContext(Dispatchers.IO) {
        if (deleted.document.sourceUri == null) {
            val trash = requireNotNull(deleted.trashFile)
            val target = localFile(deleted.document.storageName)
            if (!trash.renameTo(target)) throw IOException("恢复文件失败")
        }
        dao.restore(deleted.document)
        onDocumentsChanged()
    }

    private suspend fun requireDocument(id: Long) =
        dao.getById(id) ?: throw DocumentUnavailableException("文档已被移除")

    private fun readContent(document: DocumentEntity): String {
        val sourceUri = document.sourceUri
        if (sourceUri != null) {
            return context.contentResolver.openInputStream(Uri.parse(sourceUri))?.bufferedReader()?.use { it.readText() }
                ?: throw DocumentUnavailableException("无法读取外部文件，请重新授权")
        }
        val file = localFile(document.storageName)
        if (!file.exists()) throw DocumentUnavailableException("Markdown 文件不可用")
        return file.readText()
    }

    private fun writeContent(document: DocumentEntity, content: String) {
        val sourceUri = document.sourceUri
        if (sourceUri != null) {
            val stream = context.contentResolver.openOutputStream(Uri.parse(sourceUri), "wt")
                ?: throw DocumentUnavailableException("外部文件不可写，请另存为本地副本")
            stream.use { it.write(content.toByteArray()) }
        } else {
            writeLocal(document.storageName, content)
        }
    }

    private fun writeLocal(storageName: String, content: String) {
        val atomicFile = AtomicFile(localFile(storageName))
        val stream = try {
            atomicFile.startWrite()
        } catch (error: IOException) {
            throw DocumentUnavailableException("无法创建保存文件", error)
        }
        try {
            stream.write(content.toByteArray())
            stream.flush()
            atomicFile.finishWrite(stream)
        } catch (error: Exception) {
            atomicFile.failWrite(stream)
            throw DocumentUnavailableException("保存失败，原文件仍然保留", error)
        }
    }

    private fun localFile(storageName: String) = File(documentsDir, storageName)

    private fun queryDisplayName(uri: Uri): String? = context.contentResolver.query(
        uri,
        arrayOf(OpenableColumns.DISPLAY_NAME),
        null,
        null,
        null,
    )?.use { cursor ->
        if (cursor.moveToFirst()) cursor.getString(0) else null
    }
}
