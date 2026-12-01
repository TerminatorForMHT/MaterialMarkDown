package com.moji.markdown

import android.app.Application
import androidx.room.Room
import com.moji.markdown.data.AppDatabase
import com.moji.markdown.data.DocumentRepository
import com.moji.markdown.settings.SettingsRepository
import com.moji.markdown.widget.WidgetUpdateDispatcher

class AppContainer(context: Application) {
    private val database = Room.databaseBuilder(context, AppDatabase::class.java, "moji.db").build()
    val repository = DocumentRepository(context, database.documentDao()) {
        WidgetUpdateDispatcher.dispatch(context)
    }
    val settings = SettingsRepository(context)
}

class MojiApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
