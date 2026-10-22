package com.kaajjo.libresudoku.config

/**
 * Parâmetros centralizados do jogo (plano mestre, seção D2).
 * Nada de economia, produtos, missões ou figurinhas deve ficar fora daqui.
 * Será ligado ao Remote Config na Fase 7; estes valores são o fallback local.
 */
object GameConfig {
    // Temas — preços PROVISÓRIOS de desenvolvimento (decisão de mercado pendente, ver PROGRESSO.md)
    const val THEME_PRICE_GATEIRO_SACHETS = 850
    const val THEME_PRICE_ESPECIAL_GOLDEN = 250

    const val DEFAULT_THEME_ID = "gato_laranja"

    // Pretinho: precisa possuir os temas 1 a 8
    const val LEGENDARY_REQUIRED_THEMES = 8

    // Figurinhas
    const val STICKER_THRESHOLD = 0.60
    const val SHINY_STICKER_THRESHOLD = 1.00
    const val MIN_ELIGIBLE_DAYS_FOR_STICKER = 7
    const val STICKER_COLLECTION_1_ID = "colecao_1_2026_11_a_2027_10"
}
