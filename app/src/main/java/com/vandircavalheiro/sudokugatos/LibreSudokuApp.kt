package com.vandircavalheiro.sudokugatos

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.vandircavalheiro.sudokugatos.ui.util.LanguageManager
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class LibreSudokuApp : Application(), Configuration.Provider {
    override fun attachBaseContext(base: Context?) {
        super.attachBaseContext(base)
    }

    override fun onCreate() {
        super.onCreate()
        LanguageManager.ensureInitialLocale(this)
        com.vandircavalheiro.sudokugatos.analytics.Analytics.manager = analyticsManager
    }

    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    @Inject
    lateinit var analyticsManager: com.vandircavalheiro.sudokugatos.analytics.AnalyticsManager
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()

}