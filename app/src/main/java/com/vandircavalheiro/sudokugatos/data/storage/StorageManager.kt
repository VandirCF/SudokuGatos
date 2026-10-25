package com.vandircavalheiro.sudokugatos.data.storage

import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.data.database.dao.RetentionDao
import com.vandircavalheiro.sudokugatos.data.database.model.AlbumReward
import com.vandircavalheiro.sudokugatos.data.database.model.PawSeal
import com.vandircavalheiro.sudokugatos.data.database.model.StickerAward
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

enum class StickerGrant { NEW, UPGRADED_TO_SHINY, ALREADY_OWNED }

/**
 * Persistência local de patinhas do mês, figurinhas e recompensas do Álbum (B9). Só guarda e
 * garante idempotência; metas, marcos e regras ficam no PawSealManager/StickerManager (Fase 6).
 * Tudo é permanente (provisional = false) e fora de qualquer reversão do Premium.
 */
@Singleton
class StorageManager @Inject constructor(
    private val dao: RetentionDao,
    private val timeGuard: TimeGuard
) {
    /** Concede 1 patinha por (dia, missão). Retorna false se já existia. */
    suspend fun awardPaw(missionId: String, day: LocalDate = timeGuard.today()): Boolean {
        val paw = PawSeal.create(
            day = day.toString(), month = YearMonth.from(day).toString(),
            missionId = missionId, grantedAt = timeGuard.nowMillis()
        )
        return dao.insertPaw(paw) != -1L
    }

    fun pawCountFlow(month: YearMonth): Flow<Int> =
        dao.pawsOfMonth(month.toString()).map { list -> list.count { it.isValid() } }

    suspend fun pawCount(month: YearMonth): Int = dao.pawsOfMonthNow(month.toString()).count { it.isValid() }

    suspend fun pawHistory(): List<PawSeal> = dao.allPaws().filter { it.isValid() }

    suspend fun awardSticker(stickerId: String, shiny: Boolean): StickerGrant {
        val now = timeGuard.nowMillis()
        val inserted = dao.insertSticker(StickerAward.create(stickerId, shiny, now)) != -1L
        if (inserted) return StickerGrant.NEW
        if (shiny) {
            val upgraded = StickerAward.create(stickerId, true, now)
            if (dao.upgradeSticker(stickerId, now, upgraded.checksum) > 0) return StickerGrant.UPGRADED_TO_SHINY
        }
        return StickerGrant.ALREADY_OWNED
    }

    fun stickersFlow(): Flow<List<StickerAward>> = dao.stickersFlow().map { list -> list.filter { it.isValid() } }

    suspend fun stickers(): List<StickerAward> = dao.allStickers().filter { it.isValid() }

    /** Registra que uma recompensa do Álbum foi recebida. Retorna false se já tinha sido. */
    suspend fun claimAlbumReward(rewardId: String): Boolean =
        dao.insertAlbumReward(AlbumReward.create(rewardId, timeGuard.nowMillis())) != -1L

    suspend fun albumRewards(): List<AlbumReward> = dao.allAlbumRewards().filter { it.isValid() }

    fun albumRewardsFlow(): Flow<List<AlbumReward>> = dao.albumRewardsFlow().map { list -> list.filter { it.isValid() } }

    /** Somente para o menu de debug. */
    suspend fun resetAll() {
        dao.clearPaws()
        dao.clearStickers()
        dao.clearAlbumRewards()
    }
}
