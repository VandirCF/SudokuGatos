package com.vandircavalheiro.sudokugatos

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navOptions
import com.vandircavalheiro.sudokugatos.ads.AdGuard
import com.vandircavalheiro.sudokugatos.ads.AdManager
import com.vandircavalheiro.sudokugatos.ads.LocalAdGuard
import com.vandircavalheiro.sudokugatos.ads.LocalAdManager
import com.vandircavalheiro.sudokugatos.core.PreferencesConstants
import com.vandircavalheiro.sudokugatos.billing.AccessManager
import com.vandircavalheiro.sudokugatos.retention.RetentionCoordinator
import com.vandircavalheiro.sudokugatos.retention.RetentionStore
import com.vandircavalheiro.sudokugatos.retention.StickerReminderScheduler
import com.vandircavalheiro.sudokugatos.destinations.AlbumScreenDestination
import com.vandircavalheiro.sudokugatos.ui.retention.RetentionOverlays
import com.vandircavalheiro.sudokugatos.billing.PurchaseManager
import com.vandircavalheiro.sudokugatos.destinations.GameScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.PlansScreenDestination
import com.vandircavalheiro.sudokugatos.ui.premium.AccessOverlays
import com.vandircavalheiro.sudokugatos.economy.HintsManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeStore
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import androidx.compose.runtime.remember
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import com.vandircavalheiro.sudokugatos.core.utils.GlobalExceptionHandler
import com.vandircavalheiro.sudokugatos.data.datastore.AppSettingsManager
import com.vandircavalheiro.sudokugatos.data.datastore.ThemeSettingsManager
import com.vandircavalheiro.sudokugatos.destinations.HomeScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.ImportFromFileScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.MoreScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.StatisticsScreenDestination
import com.vandircavalheiro.sudokugatos.destinations.WelcomeScreenDestination
import com.vandircavalheiro.sudokugatos.ui.app_crash.CrashActivity
import com.vandircavalheiro.sudokugatos.ui.components.navigation_bar.NavigationBarComponent
import com.vandircavalheiro.sudokugatos.ui.theme.BoardColors
import com.vandircavalheiro.sudokugatos.ui.theme.LibreSudokuTheme
import com.vandircavalheiro.sudokugatos.ui.theme.SudokuBoardColorsImpl
import com.vandircavalheiro.sudokugatos.ui.util.findActivity
import com.ramcosta.composedestinations.DestinationsNavHost
import com.ramcosta.composedestinations.annotation.DeepLink
import com.ramcosta.composedestinations.annotation.Destination
import com.ramcosta.composedestinations.navigation.DestinationsNavigator
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

val LocalBoardColors = staticCompositionLocalOf { SudokuBoardColorsImpl() }

/** Largura mínima (dp) a partir da qual o aparelho é tratado como tela grande e não fica preso em retrato. */
private const val LARGE_SCREEN_MIN_WIDTH_DP = 600

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject
    lateinit var settings: AppSettingsManager

    @Inject
    lateinit var adManager: AdManager

    @Inject
    lateinit var adGuard: AdGuard

    @Inject
    lateinit var ageGateStore: com.vandircavalheiro.sudokugatos.ads.AgeGateStore

    @Inject
    lateinit var hintsManager: HintsManager

    @Inject
    lateinit var purchaseManager: PurchaseManager

    @Inject
    lateinit var themeStore: ThemeStore

    @Inject
    lateinit var accessManager: AccessManager

    @Inject
    lateinit var retentionCoordinator: RetentionCoordinator

    @Inject
    lateinit var analyticsCoordinator: com.vandircavalheiro.sudokugatos.analytics.AnalyticsCoordinator

    @Inject
    lateinit var retentionStore: RetentionStore

    @Inject
    lateinit var trustedTimeSync: com.vandircavalheiro.sudokugatos.core.time.TrustedTimeSync

    @Inject
    lateinit var remoteConfigManager: com.vandircavalheiro.sudokugatos.config.RemoteConfigManager

    override fun onStart() {
        super.onStart()
        // ao voltar do segundo plano: reconfere compras e assinatura (reembolso, expiração, renovação)
        lifecycleScope.launch { accessManager.refresh() }
        lifecycleScope.launch { retentionCoordinator.onAppOpen() }
        // hora de rede: se a âncora do relógio for corrigida, refaz a abertura do dia com a data certa
        lifecycleScope.launch { if (trustedTimeSync.sync()) retentionCoordinator.onAppOpen() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // Ponta a ponta pela API atual (Android 15+ já aplica por padrão); as cores dos ícones das barras vêm do tema.
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Celulares continuam em retrato; telas grandes (tablets, dobráveis, desktop) giram e redimensionam livremente.
        if (resources.configuration.smallestScreenWidthDp < LARGE_SCREEN_MIN_WIDTH_DP) {
            requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
        if (!BuildConfig.DEBUG) {
            GlobalExceptionHandler.initialize(applicationContext, CrashActivity::class.java)
        }

        lifecycleScope.launch { hintsManager.grantInitialStockOnce() }
        lifecycleScope.launch { themeStore.reconcile() }
        purchaseManager.start()
        accessManager.start()
        retentionCoordinator.start()
        analyticsCoordinator.start()
        remoteConfigManager.start()
        lifecycleScope.launch {
            StickerReminderScheduler.apply(applicationContext, retentionStore.read().notificationsEnabled)
        }
        // Pergunta de idade primeiro, depois o consentimento (UMP); o SDK de anúncios só inicia se for permitido.
        lifecycleScope.launch {
            ageGateStore.bracket.filterNotNull().first()
            adManager.start(this@MainActivity)
        }

        setContent {
            val mainViewModel: MainActivityViewModel = hiltViewModel()

            val darkTheme by mainViewModel.darkTheme.collectAsStateWithLifecycle(PreferencesConstants.DEFAULT_DARK_THEME)
            val amoledBlack by mainViewModel.amoledBlack.collectAsStateWithLifecycle(PreferencesConstants.DEFAULT_AMOLED_BLACK)
            val firstLaunch by mainViewModel.firstLaunch.collectAsStateWithLifecycle(false)
            val catTheme by mainViewModel.activeTheme.collectAsStateWithLifecycle(ThemeCatalog.default)
            // começa como "respondida" para não piscar a pergunta antes de ler o que está salvo
            val ageAnswered by remember { ageGateStore.bracket.map { it != null } }
                .collectAsStateWithLifecycle(initialValue = true)
            val isDark = when (darkTheme) {
                1 -> false
                2 -> true
                else -> isSystemInDarkTheme()
            }

            LibreSudokuTheme(
                darkTheme = isDark,
                amoled = amoledBlack,
                theme = catTheme
            ) {
                val navController = rememberNavController()
                val navBackStackEntry by navController.currentBackStackEntryAsState()

                var bottomBarState by rememberSaveable { mutableStateOf(false) }

                LaunchedEffect(navBackStackEntry) {
                    bottomBarState = when (navBackStackEntry?.destination?.route) {
                        StatisticsScreenDestination.route, HomeScreenDestination.route, MoreScreenDestination.route -> true
                        else -> false
                    }
                }
                LaunchedEffect(firstLaunch) {
                    if (firstLaunch) {
                        navController.navigate(
                            route = WelcomeScreenDestination.route,
                            navOptions = navOptions {
                                popUpTo(HomeScreenDestination.route) {
                                    inclusive = true
                                }
                            }
                        )
                    }
                }

                val monetSudokuBoard by mainViewModel.monetSudokuBoard.collectAsStateWithLifecycle(
                    initialValue = PreferencesConstants.DEFAULT_MONET_SUDOKU_BOARD
                )

                val boardColors =
                    if (monetSudokuBoard) {
                        catTheme.palette(isDark).toBoardColors(catTheme.palette(isDark).error)
                    } else {
                        SudokuBoardColorsImpl(
                            foregroundColor = MaterialTheme.colorScheme.onSurface,
                            notesColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                            altForegroundColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                            errorColor = BoardColors.errorColor,
                            highlightColor = MaterialTheme.colorScheme.outline,
                            thickLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.55f),
                            thinLineColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.25f)
                        )
                    }
                CompositionLocalProvider(
                    LocalBoardColors provides boardColors,
                    LocalAdManager provides adManager,
                    LocalAdGuard provides adGuard
                ) {
                    Scaffold(
                        bottomBar = {
                            NavigationBarComponent(
                                navController = navController,
                                isVisible = bottomBarState
                            )
                        },
                        contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                    ) { paddingValues ->
                        DestinationsNavHost(
                            navGraph = NavGraphs.root,
                            navController = navController,
                            startRoute = NavGraphs.root.startRoute,
                            modifier = Modifier.padding(paddingValues)
                        )
                        val overlaysEnabled =
                            navBackStackEntry?.destination?.route?.startsWith(GameScreenDestination.route) != true
                        AccessOverlays(
                            enabled = overlaysEnabled,
                            onSeePlans = { navController.navigate(PlansScreenDestination()) }
                        )
                        RetentionOverlays(
                            enabled = overlaysEnabled,
                            onOpenAlbum = { navController.navigate(AlbumScreenDestination()) }
                        )
                        if (!ageAnswered) {
                            val currentYear = java.time.LocalDate.now().year
                            com.vandircavalheiro.sudokugatos.ui.agegate.AgeGateDialog(currentYear) { birthYear ->
                                lifecycleScope.launch { ageGateStore.answer(birthYear, currentYear) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@HiltViewModel
class MainActivityViewModel
@Inject constructor(
    themeSettingsManager: ThemeSettingsManager,
    appSettingsManager: AppSettingsManager,
    themeManager: ThemeManager
) : ViewModel() {
    val activeTheme = themeManager.activeTheme
    val darkTheme = themeSettingsManager.darkTheme
    val amoledBlack = themeSettingsManager.amoledBlack
    val firstLaunch = appSettingsManager.firstLaunch
    val monetSudokuBoard = themeSettingsManager.monetSudokuBoard
}

@Destination(
    deepLinks = [
        DeepLink(
            uriPattern = "content://",
            mimeType = "*/*",
            action = Intent.ACTION_VIEW
        )
    ]
)
@Composable
fun HandleImportFromFileDeepLink(
    navigator: DestinationsNavigator
) {
    val context = LocalContext.current
    LaunchedEffect(Unit) {
        val activity = context.findActivity()
        if (activity != null) {
            val intentData = activity.intent.data
            if (intentData != null) {
                navigator.navigate(
                    ImportFromFileScreenDestination(
                        fileUri = intentData.toString(),
                        fromDeepLink = true
                    )
                )
            }
        }
    }
}