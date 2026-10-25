package com.vandircavalheiro.sudokugatos

import android.app.Application
import android.content.Context
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.ui.util.LanguageManager
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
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
        if (BuildConfig.DEBUG) seedTestBalance()
    }

    /** Só em builds de debug: 2.000 Sachês uma única vez, para testar a compra de todos os gatos. */
    private fun seedTestBalance() {
        CoroutineScope(Dispatchers.IO).launch {
            economyManager.earn(
                Currency.SACHET, DEBUG_SEED_SACHETS, EconomySource.DEBUG, idempotencyKey = "debug_test_seed_2000"
            )
        }
    }

    @Inject
    lateinit var economyManager: EconomyManager

    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    @Inject
    lateinit var analyticsManager: com.vandircavalheiro.sudokugatos.analytics.AnalyticsManager
    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()

    private companion object {
        const val DEBUG_SEED_SACHETS = 2000
    }
}