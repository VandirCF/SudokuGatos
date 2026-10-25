package com.vandircavalheiro.sudokugatos.config

import androidx.compose.ui.graphics.Color
import com.vandircavalheiro.sudokugatos.retention.MissionKind
import com.vandircavalheiro.sudokugatos.stickers.StickerCollection
import com.vandircavalheiro.sudokugatos.stickers.StickerDefinition
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.time.YearMonth
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Parâmetros que podem ser ajustados sem nova versão do app (7.2). Cada campo tem como padrão o valor
 * local do [GameConfig], então um JSON parcial (ou nenhum) mantém o comportamento atual. As
 * coleções de figurinhas novas entram por [collections].
 */
@Serializable
data class RemoteSettings(
    val stickerThreshold: Double = GameConfig.STICKER_THRESHOLD,
    val shinyStickerThreshold: Double = GameConfig.SHINY_STICKER_THRESHOLD,
    val minEligibleDaysForSticker: Int = GameConfig.MIN_ELIGIBLE_DAYS_FOR_STICKER,
    val dailyMissionsCount: Int = GameConfig.DAILY_MISSIONS_COUNT,
    val mission2Pool: List<String> = GameConfig.MISSION_2_POOL,
    val missionSachetReward: Int = GameConfig.MISSION_SACHET_REWARD,
    val milestone25Sachets: Int = GameConfig.MILESTONE_25_SACHETS,
    val milestone50Sachets: Int = GameConfig.MILESTONE_50_SACHETS,
    val milestone60Sachets: Int = GameConfig.MILESTONE_60_SACHETS,
    val milestone100Sachets: Int = GameConfig.MILESTONE_100_SACHETS,
    val album6StickersRewardSachets: Int = GameConfig.ALBUM_6_STICKERS_REWARD_SACHETS,
    val album12StickersRewardSachets: Int = GameConfig.ALBUM_12_STICKERS_REWARD_SACHETS,
    val streakRewards: Map<Int, Int> = GameConfig.STREAK_REWARDS,
    val streakProtectionCostSachets: Int = GameConfig.STREAK_PROTECTION_COST_SACHETS,
    val streakProtectionCostGolden: Int = GameConfig.STREAK_PROTECTION_COST_GOLDEN,
    val stickerNotificationsMaxPerWeek: Int = GameConfig.STICKER_NOTIFICATIONS_MAX_PER_WEEK,
    val premiumComparisonFrequency: Int = GameConfig.PREMIUM_COMPARISON_FREQUENCY,
    val starterPack: StarterPackSettings = StarterPackSettings(),
    val collections: List<RemoteCollection> = emptyList()
)

/** Parâmetros do Starter Pack (7.3). */
@Serializable
data class StarterPackSettings(
    val enabled: Boolean = GameConfig.STARTER_PACK_ENABLED,
    val minGames: Int = GameConfig.STARTER_PACK_MIN_GAMES,
    val windowDays: Int = GameConfig.STARTER_PACK_WINDOW_DAYS,
    val maxViews: Int = GameConfig.STARTER_PACK_MAX_VIEWS,
    val sachets: Int = GameConfig.STARTER_PACK_SACHETS,
    val goldenSachets: Int = GameConfig.STARTER_PACK_GOLDEN_SACHETS,
    val themeId: String = GameConfig.STARTER_PACK_THEME_ID
)

/** Coleção de figurinhas cadastrada por configuração. Nome e descrição obrigatórios em pt, es e en. */
@Serializable
data class RemoteCollection(
    val id: String,
    /** Endereço (https) de onde baixar os assets sob demanda; vazio quando os nomes são de drawables do app. */
    val assetBaseUrl: String? = null,
    val stickers: List<RemoteSticker>
)

@Serializable
data class RemoteSticker(
    /** `AAAA-MM`, o mês em que a figurinha pode ser conquistada. */
    val id: String,
    val name: Map<String, String>,
    val description: Map<String, String>,
    /** Nome de um drawable do app ou arquivo PNG baixado de [RemoteCollection.assetBaseUrl]. */
    val assetNormal: String,
    val assetShiny: String,
    /** Cor de destaque `#RRGGBB`. */
    val accent: String = "#D9B58A"
)

/** Resultado de aplicar uma configuração recebida. */
sealed interface ConfigApplyResult {
    data object Applied : ConfigApplyResult
    data class Rejected(val reason: String) : ConfigApplyResult
}

/**
 * Valores de configuração em uso. Começa com os padrões do [GameConfig] e passa a refletir a última
 * configuração válida recebida. Valores inválidos são recusados por inteiro, sem aplicar nada pela metade.
 */
@Singleton
class GameSettings @Inject constructor() {
    private val _current = MutableStateFlow(RemoteSettings())
    val current: StateFlow<RemoteSettings> = _current.asStateFlow()
    val value: RemoteSettings get() = _current.value

    fun apply(settings: RemoteSettings) {
        _current.value = settings
        com.vandircavalheiro.sudokugatos.stickers.StickerCatalog.remoteCollections = settings.collections.map(::toCollection)
    }

    fun reset() = apply(RemoteSettings())

    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        private val LANGUAGES = listOf("pt", "es", "en")
        private val ID_FORMAT = Regex("""\d{4}-(0[1-9]|1[0-2])""")
        private val COLOR_FORMAT = Regex("""#[0-9A-Fa-f]{6}""")
        private val FILE_NAME = Regex("""[A-Za-z0-9_\-]{1,64}(\.png)?""")

        /** Lê e valida o JSON; devolve as configurações ou o motivo da recusa. */
        fun parse(raw: String): Pair<RemoteSettings?, String?> {
            val settings = runCatching { json.decodeFromString<RemoteSettings>(raw) }
                .getOrElse { return null to "json invalido: ${it.message?.take(80)}" }
            return validate(settings)?.let { null to it } ?: (settings to null)
        }

        @Suppress("CyclomaticComplexMethod", "ReturnCount")
        fun validate(s: RemoteSettings): String? {
            if (s.stickerThreshold <= 0.0 || s.stickerThreshold > 1.0) return "stickerThreshold fora de (0, 1]"
            if (s.shinyStickerThreshold < s.stickerThreshold || s.shinyStickerThreshold > 1.0) {
                return "shinyStickerThreshold deve estar entre stickerThreshold e 1"
            }
            if (s.minEligibleDaysForSticker !in 1..31) return "minEligibleDaysForSticker fora de 1..31"
            if (s.dailyMissionsCount != GameConfig.DAILY_MISSIONS_COUNT) return "dailyMissionsCount so aceita ${GameConfig.DAILY_MISSIONS_COUNT}"
            if (s.mission2Pool.isEmpty() || s.mission2Pool.any { id ->
                    MissionKind.fromId(id) == null || id == MissionKind.DAILY_CHALLENGE.id
                }
            ) return "mission2Pool vazio ou com missao desconhecida"
            val amounts = listOf(
                s.missionSachetReward, s.milestone25Sachets, s.milestone50Sachets, s.milestone60Sachets,
                s.milestone100Sachets, s.album6StickersRewardSachets, s.album12StickersRewardSachets,
                s.streakProtectionCostSachets, s.streakProtectionCostGolden
            ) + s.streakRewards.values
            if (amounts.any { it < 0 || it > MAX_AMOUNT }) return "valor de recompensa fora de 0..$MAX_AMOUNT"
            if (s.streakRewards.keys.any { it < 1 }) return "streakRewards com dia invalido"
            if (s.stickerNotificationsMaxPerWeek !in 0..14) return "stickerNotificationsMaxPerWeek fora de 0..14"
            if (s.premiumComparisonFrequency !in 0..50) return "premiumComparisonFrequency fora de 0..50"
            val pack = s.starterPack
            if (pack.minGames < 0 || pack.windowDays !in 1..60 || pack.maxViews !in 1..10) return "starterPack invalido"
            if (pack.sachets < 0 || pack.sachets > MAX_AMOUNT || pack.goldenSachets !in 0..MAX_AMOUNT) return "starterPack com valores invalidos"
            return validateCollections(s.collections)
        }

        private fun validateCollections(collections: List<RemoteCollection>): String? {
            val builtInMonths = com.vandircavalheiro.sudokugatos.stickers.StickerCatalog.collection1.stickers.map { it.yearMonth }.toSet()
            val seenIds = mutableSetOf(com.vandircavalheiro.sudokugatos.stickers.StickerCatalog.collection1.id)
            val seenMonths = mutableSetOf<YearMonth>()
            for (collection in collections) {
                if (!collection.id.matches(Regex("""[a-z0-9_]{3,64}""")) || !seenIds.add(collection.id)) {
                    return "colecao ${collection.id}: id invalido ou repetido"
                }
                if (collection.stickers.isEmpty() || collection.stickers.size > 24) return "colecao ${collection.id}: de 1 a 24 figurinhas"
                collection.assetBaseUrl?.let { if (!it.startsWith("https://")) return "colecao ${collection.id}: assetBaseUrl precisa ser https" }
                for (sticker in collection.stickers) {
                    if (!sticker.id.matches(ID_FORMAT)) return "figurinha ${sticker.id}: id deve ser AAAA-MM"
                    val month = YearMonth.parse(sticker.id)
                    if (month in builtInMonths || !seenMonths.add(month)) return "figurinha ${sticker.id}: mes ja ocupado"
                    for (lang in LANGUAGES) {
                        if (sticker.name[lang].isNullOrBlank()) return "figurinha ${sticker.id}: falta o nome em $lang"
                        if (sticker.description[lang].isNullOrBlank()) return "figurinha ${sticker.id}: falta a descricao em $lang"
                    }
                    if (!sticker.assetNormal.matches(FILE_NAME) || !sticker.assetShiny.matches(FILE_NAME)) {
                        return "figurinha ${sticker.id}: nome de asset invalido"
                    }
                    if (!sticker.accent.matches(COLOR_FORMAT)) return "figurinha ${sticker.id}: cor invalida"
                }
            }
            return null
        }

        fun toCollection(remote: RemoteCollection) = StickerCollection(
            id = remote.id,
            stickers = remote.stickers.map { sticker ->
                StickerDefinition(
                    id = sticker.id,
                    yearMonth = YearMonth.parse(sticker.id),
                    nameRes = 0,
                    descriptionRes = 0,
                    assetNormal = sticker.assetNormal,
                    assetShiny = sticker.assetShiny,
                    accentColor = Color(0xFF000000 or sticker.accent.removePrefix("#").toLong(16)),
                    collectionId = remote.id,
                    names = sticker.name,
                    descriptions = sticker.description,
                    assetBaseUrl = remote.assetBaseUrl
                )
            }
        )

        private const val MAX_AMOUNT = 100_000
    }
}
