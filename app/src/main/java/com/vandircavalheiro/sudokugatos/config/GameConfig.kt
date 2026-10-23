package com.vandircavalheiro.sudokugatos.config

import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty

/**
 * Parâmetros centralizados do jogo (plano mestre, seção D2).
 * Nada de economia, produtos, missões ou figurinhas deve ficar fora daqui.
 * Será ligado ao Remote Config na Fase 7; estes valores são o fallback local.
 * Valores marcados como PROVISÓRIO aguardam decisão (ver PROGRESSO.md).
 */
object GameConfig {
    // Vidas
    const val STARTING_LIVES = 3
    const val MAX_LIFE_RECOVERIES_PER_GAME = 2
    const val LIFE_COST_SACHETS = 100
    const val LIFE_COST_GOLDEN_SACHETS = 5 // PROVISÓRIO; recuperar vida com ✨ é ativado na Fase 4
    const val HINT_COST_SACHETS = 50 // custo configurado; cobrança de dicas chega com o estoque de dicas (Fase 3)

    // Recompensas por partida
    const val REWARD_EASY = 10
    const val REWARD_MEDIUM = 20
    const val REWARD_HARD = 35
    const val REWARD_EXPERT = 50
    const val BONUS_ONE_LIFE = 0.0
    const val BONUS_TWO_LIVES = 0.10
    const val BONUS_PERFECT_GAME = 0.25
    const val PREMIUM_SACHET_BONUS = 0.25
    const val REWARDED_MULTIPLIER = 2

    // Temas — preços PROVISÓRIOS (decisão de mercado pendente)
    const val THEME_PRICE_GATEIRO_SACHETS = 850
    const val THEME_PRICE_ESPECIAL_GOLDEN = 350
    const val THEME_PRICE_EPICO_GOLDEN = 500 // os épicos também vêm com o Premium
    const val DEFAULT_THEME_ID = "gato_laranja"
    const val LEGENDARY_REQUIRED_THEMES = 8 // Pretinho: possuir os temas 1 a 8

    // Dicas (Fase 3): estoque inicial único e recompensa do rewarded
    const val INITIAL_HINT_STOCK = 3 // PROVISÓRIO
    const val HINT_REWARD_AMOUNT = 1

    // Anúncios (Fase 3) — somente IDs de TESTE do AdMob; os reais entram na publicação
    const val ADMOB_TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val ADMOB_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val AD_BLOCK_AFTER_EVENT_SECONDS = 90 // sem interstitial logo após revelação, compra ou rewarded
    const val REWARDED_STORE_SACHETS = 30 // PROVISÓRIO; "Sachês na loja" ganha tela na Fase 4
    const val INTERSTITIAL_EVERY_N_GAMES = 2
    const val INTERSTITIAL_MIN_COOLDOWN_SECONDS = 180 // trava de segurança, nunca gatilho
    const val INTERSTITIAL_MAX_PER_SESSION = 4 // PROVISÓRIO
    const val INTERSTITIAL_MAX_PER_DAY = 10 // PROVISÓRIO
    const val NEW_USER_AD_FREE_GAMES = 3
    const val REWARDED_MAX_PER_DAY = 10 // PROVISÓRIO
    const val PREMIUM_COMPARISON_FREQUENCY = 3

    // Pacotes de Sachês Dourados (consumíveis do Google Play; os preços vêm do Play e são definidos por você)
    const val GOLDEN_PACK_SMALL_ID = "golden_small"
    const val GOLDEN_PACK_MEDIUM_ID = "golden_medium"
    const val GOLDEN_PACK_LARGE_ID = "golden_large"
    const val GOLDEN_PACK_SMALL_AMOUNT = 250 // PROVISÓRIO
    const val GOLDEN_PACK_MEDIUM_AMOUNT = 700 // PROVISÓRIO
    const val GOLDEN_PACK_LARGE_AMOUNT = 1600 // PROVISÓRIO

    // Produtos (Fases 4 e 5)
    const val PRODUCT_NO_ADS = "no_ads"
    const val PRODUCT_PREMIUM = "premium"
    const val BASE_PLAN_MONTHLY = "premium-monthly"
    const val BASE_PLAN_YEARLY = "premium-yearly"
    const val YEARLY_TRIAL_DAYS = 7
    const val NO_ADS_OWNER_PREMIUM_DISCOUNT = 0.20 // PROVISÓRIO
    const val PREMIUM_MONTHLY_GOLDEN_BONUS = 50 // PROVISÓRIO
    const val PREMIUM_YEARLY_GOLDEN_BONUS = 700 // PROVISÓRIO
    /** Dias após a primeira cobrança confirmada (e não reembolsada) em que os ganhos Premium viram permanentes. */
    const val PREMIUM_PROMOTION_DELAY_DAYS = 30 // PROVISÓRIO

    // Missões, patinhas e figurinhas (Fase 6; valores PROVISÓRIOS)
    const val DAILY_MISSIONS_COUNT = 2
    const val MISSION_1_TYPE = "daily_challenge"
    val MISSION_2_POOL = listOf(
        "perfect_game", "complete_medium", "max_one_hint", "complete_two_games", "finish_under_minutes"
    )
    const val MISSION_SACHET_REWARD = 15
    const val PAWS_PER_MISSION = 1
    const val STICKER_THRESHOLD = 0.60
    const val SHINY_STICKER_THRESHOLD = 1.00
    const val MILESTONE_25_SACHETS = 100
    const val MILESTONE_50_SACHETS = 150
    const val MILESTONE_60_SACHETS = 200
    const val MILESTONE_100_SACHETS = 300
    const val MIN_ELIGIBLE_DAYS_FOR_STICKER = 7
    const val ALBUM_6_STICKERS_REWARD_SACHETS = 300
    const val STICKER_COLLECTION_1_ID = "colecao_1_2026_11_a_2027_10"
    val STICKER_COLLECTIONS = listOf(STICKER_COLLECTION_1_ID)
    const val STICKER_NOTIFICATIONS_MAX_PER_WEEK = 3

    // Sequência (Fase 6)
    val STREAK_REWARDS = mapOf(1 to 10, 3 to 30, 7 to 70, 30 to 300)
    const val STREAK_PROTECTION_COST_SACHETS = 150
    const val STREAK_PROTECTION_COST_GOLDEN = 10

    // Desafio Diário, missões e Álbum (Fase 6; valores PROVISÓRIOS)
    /** Dificuldade do Desafio Diário de segunda (índice 0) a domingo (índice 6). */
    val DAILY_DIFFICULTIES = listOf(
        GameDifficulty.Easy, GameDifficulty.Easy, GameDifficulty.Moderate, GameDifficulty.Moderate,
        GameDifficulty.Hard, GameDifficulty.Hard, GameDifficulty.Challenge
    )
    const val DAILY_SEED_SALT = 20_261_101L
    const val MISSION_MAX_HINTS = 1
    const val MISSION_FAST_SECONDS = 600L
    const val ALBUM_REWARD_SIX = "six_stickers"
    const val ALBUM_REWARD_TWELVE = "twelve_stickers"
    const val ALBUM_REWARD_TWELVE_SHINY = "twelve_shiny"
    const val ALBUM_12_STICKERS_REWARD_SACHETS = 500
    const val ACHIEVEMENT_COLLECTOR_THEMES = 4
    const val ACHIEVEMENT_TEN_GAMES = 10
    const val ACHIEVEMENT_HUNDRED_GAMES = 100
    const val ACHIEVEMENT_TEN_PERFECT = 10
    const val NOTIFICATION_NEAR_PAWS = 4
    const val NOTIFICATION_HOUR = 19

    // Starter Pack (Fase 7; valores PROVISÓRIOS, ver PROGRESSO.md)
    const val PRODUCT_STARTER_PACK = "starter_pack"
    const val STARTER_PACK_ENABLED = true
    /** Partidas concluídas para a oferta aparecer pela primeira vez. */
    const val STARTER_PACK_MIN_GAMES = 5
    /** Dias de duração da oferta, contados da primeira exibição (sem contagem regressiva falsa). */
    const val STARTER_PACK_WINDOW_DAYS = 7
    const val STARTER_PACK_MAX_VIEWS = 3
    const val STARTER_PACK_SACHETS = 600
    const val STARTER_PACK_GOLDEN_SACHETS = 150
    const val STARTER_PACK_THEME_ID = "gato_branco"
}
