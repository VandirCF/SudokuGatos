package com.vandircavalheiro.sudokugatos.retention

import com.vandircavalheiro.sudokugatos.analytics.Analytics
import com.vandircavalheiro.sudokugatos.analytics.AnalyticsEvent
import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.config.GameSettings
import kotlinx.coroutines.flow.map
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.database.model.AlbumReward
import com.vandircavalheiro.sudokugatos.data.database.model.StickerAward
import com.vandircavalheiro.sudokugatos.data.storage.StorageManager
import com.vandircavalheiro.sudokugatos.economy.Currency
import com.vandircavalheiro.sudokugatos.economy.EarnResult
import com.vandircavalheiro.sudokugatos.economy.EconomyManager
import com.vandircavalheiro.sudokugatos.economy.EconomySource
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import com.vandircavalheiro.sudokugatos.stickers.StickerCollection
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/** Estado de um espaço do Álbum (B9.7). */
sealed interface StickerSlot {
    val sticker: StickerDefinition

    data class Shiny(override val sticker: StickerDefinition, val grantedAt: Long) : StickerSlot
    data class Normal(override val sticker: StickerDefinition, val grantedAt: Long) : StickerSlot

    /** Mês encerrado sem figurinha: silhueta e nome do mês, sem cobrança. */
    data class Empty(override val sticker: StickerDefinition) : StickerSlot

    /** Mês atual: a barra de progresso das patinhas aparece aqui. */
    data class Current(override val sticker: StickerDefinition) : StickerSlot

    /** Ainda não chegou: silhueta com "?". */
    data class Future(override val sticker: StickerDefinition) : StickerSlot
}

/** Recompensas do Álbum e se já foram recebidas (permanentes, nunca revertidas). */
data class AlbumRewardsState(
    val sixStickers: Boolean,
    val twelveStickers: Boolean,
    val twelveShiny: Boolean
) {
    /** Moldura de tabuleiro exclusiva "Ano 1" e selo de perfil. */
    val hasYearFrame get() = twelveStickers
    val hasLegendaryBadge get() = twelveShiny
}

data class AlbumState(
    val collection: StickerCollection,
    val slots: List<StickerSlot>,
    val rewards: AlbumRewardsState,
    val owned: Int,
    val shiny: Int
)

/**
 * Figurinhas e Álbum (6.4): estados dos espaços, cerimônias de revelação pendentes e recompensas
 * (6 figurinhas, 12 figurinhas, 12 brilhantes). Figurinhas e recompensas do Álbum são permanentes e
 * ficam fora de qualquer reversão do Premium; nada aqui se compra nem se ganha com anúncio.
 */
@Singleton
class StickerManager @Inject constructor(
    private val storage: StorageManager,
    private val economy: EconomyManager,
    private val store: RetentionStore,
    private val timeGuard: TimeGuard,
    private val settings: GameSettings = GameSettings()
) {
    /** Registra uma revelação ainda não vista. A brilhante substitui a normal pendente. */
    suspend fun markUnseen(stickerId: String, shiny: Boolean) {
        store.update { state ->
            val entry = "$stickerId:${if (shiny) "shiny" else "normal"}"
            val without = if (shiny) state.unseenStickers - "$stickerId:normal" else state.unseenStickers
            state.copy(unseenStickers = without + entry)
        }
    }

    /** Próxima cerimônia de revelação pendente (id da figurinha e se é brilhante). */
    fun pendingCeremony(unseen: Set<String>): Pair<StickerDefinition, Boolean>? {
        val entry = unseen.sorted().firstOrNull() ?: return null
        val (id, kind) = entry.split(":").let { it[0] to it.getOrElse(1) { "normal" } }
        val sticker = StickerCatalog.collections.firstNotNullOfOrNull { c -> c.stickers.firstOrNull { it.id == id } }
            ?: return null
        return sticker to (kind == "shiny")
    }

    suspend fun markCeremonySeen(stickerId: String) {
        store.update { it.copy(unseenStickers = it.unseenStickers.filterNot { e -> e.startsWith("$stickerId:") }.toSet()) }
    }

    /**
     * Concede as recompensas do Álbum que já foram alcançadas, uma única vez cada. Retorna os ids
     * concedidos agora (para a cerimônia).
     */
    suspend fun evaluateAlbum(): List<String> {
        val owned = storage.stickers()
        val total = owned.size
        val shiny = owned.count { it.shiny }
        val granted = mutableListOf<String>()
        suspend fun claim(id: String, reached: Boolean, sachets: Int) {
            if (!reached) return
            if (!storage.claimAlbumReward(id)) return
            if (sachets > 0) {
                economy.earn(Currency.SACHET, sachets, EconomySource.ALBUM_REWARD, idempotencyKey = "album_reward:$id")
            }
            granted += id
            Analytics.track(AnalyticsEvent.ALBUM_REWARD_UNLOCKED, "reward" to id)
        }
        val size = StickerCatalog.collection1.stickers.size
        claim(GameConfig.ALBUM_REWARD_SIX, total >= 6, settings.value.album6StickersRewardSachets)
        claim(GameConfig.ALBUM_REWARD_TWELVE, total >= size, settings.value.album12StickersRewardSachets)
        claim(GameConfig.ALBUM_REWARD_TWELVE_SHINY, shiny >= size, 0)
        if (granted.isNotEmpty()) store.update { it.copy(unseenAlbumRewards = it.unseenAlbumRewards + granted) }
        return granted
    }

    suspend fun markAlbumRewardSeen(id: String) {
        store.update { it.copy(unseenAlbumRewards = it.unseenAlbumRewards - id) }
    }

    /** Estado completo do Álbum, atualizado quando figurinhas mudam ou o mês vira. */
    fun albumFlow(collection: StickerCollection = StickerCatalog.collection1): Flow<AlbumState> =
        albumsFlow().map { albums -> albums.firstOrNull { it.collection.id == collection.id } ?: albums.first() }

    /** Todas as coleções (a embutida e as cadastradas por configuração), na ordem do Álbum. */
    fun albumsFlow(): Flow<List<AlbumState>> =
        combine(
            storage.stickersFlow(), storage.albumRewardsFlow(), timeGuard.todayFlow(), settings.current
        ) { awards, claimedRewards, today, _ ->
            val byId: Map<String, StickerAward> = awards.associateBy { it.stickerId }
            val current = YearMonth.from(today)
            val rewards = rewardsOf(claimedRewards.map { it.rewardId }.toSet())
            StickerCatalog.collections.map { collection ->
                val slots = collection.stickers.map { sticker ->
                    val award = byId[sticker.id]
                    when {
                        award != null && award.shiny -> StickerSlot.Shiny(sticker, award.grantedAt)
                        award != null -> StickerSlot.Normal(sticker, award.grantedAt)
                        sticker.yearMonth == current -> StickerSlot.Current(sticker)
                        sticker.yearMonth.isBefore(current) -> StickerSlot.Empty(sticker)
                        else -> StickerSlot.Future(sticker)
                    }
                }
                AlbumState(
                    collection, slots, if (collection.id == StickerCatalog.collection1.id) rewards else AlbumRewardsState(false, false, false),
                    owned = slots.count { it is StickerSlot.Normal || it is StickerSlot.Shiny },
                    shiny = slots.count { it is StickerSlot.Shiny }
                )
            }
        }

    private suspend fun rewardsState(): AlbumRewardsState = rewardsOf(storage.albumRewards().map { it.rewardId }.toSet())

    private fun rewardsOf(claimed: Set<String>): AlbumRewardsState {
        return AlbumRewardsState(
            sixStickers = GameConfig.ALBUM_REWARD_SIX in claimed,
            twelveStickers = GameConfig.ALBUM_REWARD_TWELVE in claimed,
            twelveShiny = GameConfig.ALBUM_REWARD_TWELVE_SHINY in claimed
        )
    }

    /** Recompensas já recebidas, para decorações (moldura "Ano 1"). */
    suspend fun rewards(): AlbumRewardsState = rewardsState()

    /** Figurinha do mês atual, ou nulo se não há cadastrada ("Em breve"). */
    fun stickerForCurrentMonth(): StickerDefinition? = StickerCatalog.forMonth(timeGuard.currentMonth())

    /** Prévia do próximo mês (usada em meses de aquecimento). */
    fun stickerForNextMonth(): StickerDefinition? = StickerCatalog.forMonth(timeGuard.currentMonth().plusMonths(1))
}
