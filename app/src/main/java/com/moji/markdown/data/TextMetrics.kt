package com.moji.markdown.data

object TextMetrics {
    fun wordCount(text: String): Int {
        val cjk = text.count { it.code in 0x3400..0x9FFF || it.code in 0xF900..0xFAFF }
        val withoutCjk = text.filterNot { it.code in 0x3400..0x9FFF || it.code in 0xF900..0xFAFF }
        val latinWords = Regex("[A-Za-z0-9_]+(?:[-'][A-Za-z0-9_]+)*").findAll(withoutCjk).count()
        return cjk + latinWords
    }

    fun uniqueFileName(requested: String, existing: Set<String>): String {
        val normalized = requested.ifBlank { "未命名文档" }.removeSuffix(".md")
        val suffix = generateSequence(1) { it + 1 }.first { index ->
            val candidate = if (index == 1) "$normalized.md" else "$normalized ($index).md"
            candidate !in existing
        }
        return if (suffix == 1) "$normalized.md" else "$normalized ($suffix).md"
    }

    fun cleanFileName(value: String): String {
        val cleaned = value.trim().removeSuffix(".md").replace(Regex("[\\\\/:*?\"<>|]"), "-")
        return cleaned.ifBlank { "未命名文档" }
    }
}
