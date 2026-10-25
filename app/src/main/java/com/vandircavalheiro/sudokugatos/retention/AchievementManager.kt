package com.vandircavalheiro.sudokugatos.retention

import androidx.annotation.StringRes
import com.vandircavalheiro.sudokugatos.R
import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/** Conquistas com nomes temáticos (6.5). Os ids são gravados; não renomear. */
enum class Achievement(val id: String, @StringRes val nameRes: Int, @StringRes val descRes: Int) {
    FIRST_MEOW("first_meow", R.string.ach_first_meow_name, R.string.ach_first_meow_desc),
    TEN_GAMES("ten_games", R.string.ach_ten_games_name, R.string.ach_ten_games_desc),
    HUNDRED_GAMES("hundred_games", R.string.ach_hundred_games_name, R.string.ach_hundred_games_desc),
    PERFECT_PAWS("perfect_paws", R.string.ach_perfect_paws_name, R.string.ach_perfect_paws_desc),
    TEN_PERFECT("ten_perfect", R.string.ach_ten_perfect_name, R.string.ach_ten_perfect_desc),
    EXPERT_CAT("expert_cat", R.string.ach_expert_cat_name, R.string.ach_expert_cat_desc),
    SEVEN_LIVES("seven_lives", R.string.ach_seven_lives_name, R.string.ach_seven_lives_desc),
    STREAK_30("streak_30", R.string.ach_streak_30_name, R.string.ach_streak_30_desc),
    COLLECTOR("collector", R.string.ach_collector_name, R.string.ach_collector_desc),

    /** Segue o Pretinho: some se ele sair (reversão do Premium) e volta quando ele voltar. */
    GATIL_MASTER("gatil_master", R.string.ach_gatil_master_name, R.string.ach_gatil_master_desc),
    FIRST_STICKER("first_sticker", R.string.ach_first_sticker_name, R.string.ach_first_sticker_desc),
    FIRST_SHINY("first_shiny", R.string.ach_first_shiny_name, R.string.ach_first_shiny_desc),
    ALBUM_COMPLETE("album_complete", R.string.ach_album_complete_name, R.string.ach_album_complete_desc)
}

data class AchievementItem(val achievement: Achievement, val unlockedAt: Long?) {
    val unlocked get() = unlockedAt != null
}

/**
 * Avalia e guarda as conquistas. Os dados vêm dos contadores da retenção, dos temas possuídos e das
 * figurinhas. "Mestre do Gatil" é derivada do Pretinho em tempo real (não é gravada), então acompanha
 * o destino dele, inclusive se for provisório (B2).
 */
@Singleton
class AchievementManager @Inject constructor(
    private val store: RetentionStore,
    private val storage: StorageManager,
    private val themes: ThemeManager,
    private val timeGuard: TimeGuard
) {
    /** Conquistas que o estado atual alcança (sem a "derivada", tratada à parte). */
    private suspend fun reached(state: RetentionState): Set<Achievement> {
        val owned = themes.ownedIds.first()
        val stickers = storage.stickers()
        val albumSize = StickerCatalog.collection1.stickers.size
        return buildSet {
            if (state.completedTotal >= 1) add(Achievement.FIRST_MEOW)
            if (state.completedTotal >= GameConfig.ACHIEVEMENT_TEN_GAMES) add(Achievement.TEN_GAMES)
            if (state.completedTotal >= GameConfig.ACHIEVEMENT_HUNDRED_GAMES) add(Achievement.HUNDRED_GAMES)
            if (state.perfectTotal >= 1) add(Achievement.PERFECT_PAWS)
            if (state.perfectTotal >= GameConfig.ACHIEVEMENT_TEN_PERFECT) add(Achievement.TEN_PERFECT)
            if (state.challengeCompleted >= 1) add(Achievement.EXPERT_CAT)
            if (state.streakMax >= 7) add(Achievement.SEVEN_LIVES)
            if (state.streakMax >= 30) add(Achievement.STREAK_30)
            if (owned.size >= GameConfig.ACHIEVEMENT_COLLECTOR_THEMES) add(Achievement.COLLECTOR)
            if (stickers.isNotEmpty()) add(Achievement.FIRST_STICKER)
            if (stickers.any { it.shiny }) add(Achievement.FIRST_SHINY)
            if (stickers.size >= albumSize) add(Achievement.ALBUM_COMPLETE)
        }
    }

    /** Grava as conquistas novas e as devolve (para o aviso). Repetir não gera nada. */
    /**
     * [silent] grava sem avisar: usado na primeira avaliação, para o que o jogador já tinha antes
     * desta versão não virar uma fila de cerimônias.
     */
    suspend fun evaluate(silent: Boolean = false): List<Achievement> {
        val state = store.read()
        val fresh = reached(state).filter { it.id !in state.achievements }
        if (fresh.isEmpty()) return emptyList()
        fresh.forEach { Analytics.track(AnalyticsEvent.ACHIEVEMENT_UNLOCKED, "achievement" to it.id) }
        val now = timeGuard.nowMillis()
        store.update { s ->
            val add = fresh.filter { it.id !in s.achievements }
            s.copy(
                achievements = s.achievements + add.associate { it.id to now },
                unseenAchievements = if (silent) s.unseenAchievements else s.unseenAchievements + add.map { it.id }
            )
        }
        return fresh
    }

    suspend fun markSeen(id: String) {
        store.update { it.copy(unseenAchievements = it.unseenAchievements - id) }
    }

    /** Lista completa para a tela de conquistas. */
    fun items(state: RetentionState, pretinhoOwned: Boolean): List<AchievementItem> =
        Achievement.entries.map { achievement ->
            val at = if (achievement == Achievement.GATIL_MASTER) {
                if (pretinhoOwned) state.achievements[achievement.id] ?: 0L else null
            } else state.achievements[achievement.id]
            AchievementItem(achievement, at)
        }

    companion object {
        val pretinhoId = ThemeCatalog.PRETINHO
    }
}
