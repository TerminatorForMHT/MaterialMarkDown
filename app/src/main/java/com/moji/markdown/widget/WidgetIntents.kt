package com.moji.markdown.widget

import android.content.Context
import android.content.Intent

object WidgetIntents {
    const val EXTRA_ACTION = "com.moji.markdown.widget.extra.ACTION"
    const val EXTRA_DOCUMENT_ID = "com.moji.markdown.widget.extra.DOCUMENT_ID"

    const val ACTION_NEW = "com.moji.markdown.widget.action.NEW"
    const val ACTION_EDIT = "com.moji.markdown.widget.action.EDIT"
    const val ACTION_READ = "com.moji.markdown.widget.action.READ"
    const val ACTION_LIBRARY = "com.moji.markdown.widget.action.LIBRARY"

    private const val MAIN_ACTIVITY = "com.moji.markdown.MainActivity"

    internal fun activityIntent(
        context: Context,
        action: String,
        documentId: Long? = null,
    ): Intent = Intent()
        .setClassName(context, MAIN_ACTIVITY)
        .putExtra(EXTRA_ACTION, action)
        .apply {
            if (documentId != null) putExtra(EXTRA_DOCUMENT_ID, documentId)
        }
}
