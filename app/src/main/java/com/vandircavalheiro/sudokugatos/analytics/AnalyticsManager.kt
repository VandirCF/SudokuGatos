package com.vandircavalheiro.sudokugatos.analytics

import android.content.Context
import android.util.Log
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Eventos de analytics (D3). Os ids são gravados/enviados; não renomear. Nenhum evento carrega dado
 * pessoal: só enumerações curtas (dificuldade, origem, plano, mês) e contagens.
 */
enum class AnalyticsEvent(val id: String) {
    // Jogo
    GAME_STARTED("game_started"),
    GAME_COMPLETED("game_completed"),
    GAME_ABANDONED("game_abandoned"),
    LIFE_LOST("life_lost"),
    LIFE_RECOVERED("life_recovered"),

    // Anúncios
    REWARDED_AD_OFFERED("rewarded_ad_offered"),
    REWARDED_AD_STARTED("rewarded_ad_started"),
    REWARDED_AD_COMPLETED("rewarded_ad_completed"),
    REWARDED_AD_FAILED("rewarded_ad_failed"),
    INTERSTITIAL_ELIGIBLE("interstitial_eligible"),
    INTERSTITIAL_SHOWN("interstitial_shown"),
    INTERSTITIAL_SKIPPED("interstitial_skipped"),

    // Economia
    SACHETS_EARNED("sachets_earned"),
    SACHETS_SPENT("sachets_spent"),
    GOLDEN_SACHETS_PURCHASED("golden_sachets_purchased"),
    GOLDEN_SACHETS_SPENT("golden_sachets_spent"),

    // Temas
    THEME_PREVIEWED("theme_previewed"),
    THEME_UNLOCKED("theme_unlocked"),
    THEME_SELECTED("theme_selected"),
    COLLECTION_COMPLETED("collection_completed"),

    // Produtos
    NO_ADS_VIEWED("no_ads_viewed"),
    NO_ADS_PURCHASED("no_ads_purchased"),
    NO_ADS_REFUNDED("no_ads_refunded"),
    PREMIUM_OFFER_VIEWED("premium_offer_viewed"),
    PREMIUM_PURCHASED("premium_purchased"),
    PREMIUM_TRIAL_STARTED("premium_trial_started"),
    PREMIUM_TRIAL_CONVERTED("premium_trial_converted"),
    PREMIUM_TRIAL_ENDED_UNPAID("premium_trial_ended_unpaid"),
    PREMIUM_FIRST_CYCLE_CONFIRMED("premium_first_cycle_confirmed"),
    PREMIUM_RENEWED("premium_renewed"),
    PREMIUM_PLAN_CHANGED("premium_plan_changed"),
    PREMIUM_ON_HOLD("premium_on_hold"),
    PREMIUM_EXPIRED("premium_expired"),
    PREMIUM_REFUNDED("premium_refunded"),
    PREMIUM_REVERSAL_APPLIED("premium_reversal_applied"),
    STARTER_PACK_VIEWED("starter_pack_viewed"),
    STARTER_PACK_PURCHASED("starter_pack_purchased"),
    STARTER_PACK_REFUNDED("starter_pack_refunded"),

    // Retenção
    DAILY_CHALLENGE_STARTED("daily_challenge_started"),
    DAILY_CHALLENGE_COMPLETED("daily_challenge_completed"),
    STREAK_UPDATED("streak_updated"),
    STREAK_PROTECTED("streak_protected"),
    MISSION_COMPLETED("mission_completed"),
    ACHIEVEMENT_UNLOCKED("achievement_unlocked"),

    // Patinhas e figurinhas
    PAW_SEAL_EARNED("paw_seal_earned"),
    MONTHLY_MILESTONE_REACHED("monthly_milestone_reached"),
    STICKER_EARNED("sticker_earned"),
    STICKER_MONTH_MISSED("sticker_month_missed"),
    ALBUM_VIEWED("album_viewed"),
    STICKER_SHARED("sticker_shared"),
    ALBUM_REWARD_UNLOCKED("album_reward_unlocked"),
    STICKER_MISSING_FOR_MONTH("sticker_missing_for_month"),
    SUSPICIOUS_DATE_CHANGE("suspicious_date_change"),

    // Configuração e calendário
    REMOTE_CONFIG_APPLIED("remote_config_applied"),
    COLLECTION_CALENDAR_ALERT("collection_calendar_alert")
}

data class AnalyticsRecord(val event: AnalyticsEvent, val params: Map<String, String>, val atMillis: Long)

/** Destino dos eventos (Firebase, outro serviço ou o log local). */
interface AnalyticsBackend {
    fun log(event: String, params: Map<String, String>)
}

/** Backend local: escreve no log. É o padrão enquanto não há serviço de analytics configurado. */
@Singleton
class LogcatAnalyticsBackend @Inject constructor() : AnalyticsBackend {
    override fun log(event: String, params: Map<String, String>) {
        Log.i(TAG, if (params.isEmpty()) event else "$event $params")
    }

    private companion object {
        const val TAG = "Analytics"
    }
}

/** Preferência do jogador: ajudar a melhorar o jogo com estatísticas anônimas (padrão: ligado). */
@Singleton
class AnalyticsSettings @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("analytics", Context.MODE_PRIVATE)

    var enabled: Boolean
        get() = prefs.getBoolean(KEY_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_ENABLED, value).apply()
        }

    private companion object {
        const val KEY_ENABLED = "enabled"
    }
}

/**
 * Camada abstrata de analytics (7.1). Recebe o evento e os parâmetros, descarta qualquer valor nulo
 * ou longo demais e entrega a cada backend, respeitando a preferência do jogador. Guarda os últimos
 * eventos em memória para o menu de debug.
 */
@Singleton
class AnalyticsManager(
    private val clock: () -> Long,
    private val enabled: () -> Boolean,
    private val backends: List<AnalyticsBackend>
) {
    @Inject
    constructor(timeGuard: TimeGuard, settings: AnalyticsSettings, log: LogcatAnalyticsBackend) :
        this({ timeGuard.nowMillis() }, { settings.enabled }, listOf(log))

    private val _recent = MutableStateFlow<List<AnalyticsRecord>>(emptyList())
    val recent: StateFlow<List<AnalyticsRecord>> = _recent.asStateFlow()

    fun track(event: AnalyticsEvent, vararg params: Pair<String, Any?>) {
        if (!enabled()) return
        val clean = params.mapNotNull { (key, value) ->
            value?.toString()?.takeIf { it.isNotEmpty() }?.let { key to it.take(MAX_VALUE_LENGTH) }
        }.toMap()
        _recent.update { (it + AnalyticsRecord(event, clean, clock())).takeLast(MAX_RECENT) }
        backends.forEach { runCatching { it.log(event.id, clean) } }
    }

    fun clearRecent() {
        _recent.value = emptyList()
    }

    companion object {
        const val MAX_RECENT = 200
        private const val MAX_VALUE_LENGTH = 40

        /** Sem backends e desligado: usado como padrão em classes e testes que não medem nada. */
        fun disabled() = AnalyticsManager({ 0L }, { false }, emptyList())
    }
}
