package com.moji.markdown

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.moji.markdown.ui.MojiApp

class MainActivity : ComponentActivity() {
    private var pendingWidgetIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingWidgetIntent = intent
        setContent {
            val app = application as MojiApplication
            MojiApp(
                application = app,
                widgetIntent = pendingWidgetIntent,
                onWidgetIntentHandled = { pendingWidgetIntent = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingWidgetIntent = intent
    }
}
