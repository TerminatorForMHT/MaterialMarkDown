package com.moji.markdown.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "documents", indices = [Index("updatedAt")])
data class DocumentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val fileName: String,
    val storageName: String,
    val content: String,
    val wordCount: Int,
    val createdAt: Long,
    val updatedAt: Long,
    val cursorPosition: Int = 0,
    val readingPosition: Int = 0,
    val favorite: Boolean = false,
    val sourceUri: String? = null,
)
