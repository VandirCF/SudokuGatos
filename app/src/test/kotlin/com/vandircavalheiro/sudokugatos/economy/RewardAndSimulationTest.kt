package com.vandircavalheiro.sudokugatos.economy

import com.vandircavalheiro.sudokugatos.config.GameConfig
import com.vandircavalheiro.sudokugatos.core.qqwing.GameDifficulty
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardAndSimulationTest {
    private val rewards = RewardManager(mockk<EconomyManager>())
    private val lives = LivesManager(mockk<EconomyManager>())

    @Test
    fun rewardsMatchTheFormulaForEveryDifficultyAndLives() {
        // base x (1 + bonus): 3 vidas = +25%, 2 vidas = +10%, 1 vida = +0%
        val expected = mapOf(
            GameDifficulty.Easy to listOf(10, 11, 13),
            GameDifficulty.Moderate to listOf(20, 22, 25),
            GameDifficulty.Hard to listOf(35, 39, 44),
            GameDifficulty.Challenge to listOf(50, 55, 63)
        )
        for ((difficulty, values) in expected) {
            assertEquals(difficulty.name, values[0], rewards.calculate(difficulty, 1).total)
            assertEquals(difficulty.name, values[1], rewards.calculate(difficulty, 2).total)
            assertEquals(difficulty.name, values[2], rewards.calculate(difficulty, 3).total)
        }
        assertEquals(10, rewards.calculate(GameDifficulty.Simple, 1).total)
    }

    @Test
    fun customAndUnspecifiedPuzzlesDoNotEarnSachets() {
        assertEquals(0, rewards.calculate(GameDifficulty.Custom, 3).total)
        assertEquals(0, rewards.calculate(GameDifficulty.Unspecified, 3).total)
    }

    @Test
    fun premiumPartIsSeparateAndDoublingMultipliesTheTotal() {
        val premium = rewards.calculate(GameDifficulty.Moderate, 3, premiumActive = true)
        assertEquals(25, premium.commonPart)
        assertEquals(6, premium.premiumPart)
        assertEquals(31, premium.total)

        val doubled = rewards.calculate(GameDifficulty.Moderate, 3, premiumActive = true, doubled = true)
        assertEquals(50, doubled.commonPart)
        assertEquals(12, doubled.premiumPart)
        assertEquals(62, doubled.total)

        assertEquals(0, rewards.calculate(GameDifficulty.Moderate, 3).premiumPart)
    }

    @Test
    fun livesAreDerivedFromMistakesAndRecoveries() {
        assertEquals(3, lives.livesLeft(mistakes = 0, recoveries = 0))
        assertEquals(1, lives.livesLeft(mistakes = 2, recoveries = 0))
        assertEquals(0, lives.livesLeft(mistakes = 3, recoveries = 0))
        assertEquals(1, lives.livesLeft(mistakes = 3, recoveries = 1))
        assertEquals(0, lives.livesLeft(mistakes = 9, recoveries = 0))
        assertTrue(lives.canRecover(1))
        assertEquals(false, lives.canRecover(GameConfig.MAX_LIFE_RECOVERIES_PER_GAME))
    }

    /**
     * Simulação de 1 semana (plano B1): um tema Gateiro deve ser comprável em ~7 dias.
     * Missões e marcos usam os valores PROVISÓRIOS do GameConfig (Fase 6).
     */
    @Test
    fun aTypicalWeekBuysAGateiroThemeInAboutSevenDays() {
        val livesMix = mapOf(3 to 0.5, 2 to 0.3, 1 to 0.2)

        fun expectedReward(difficulty: GameDifficulty) =
            livesMix.entries.sumOf { (left, p) -> p * rewards.calculate(difficulty, left).total }

        val games = 3.5 * expectedReward(GameDifficulty.Moderate)
        val daily = expectedReward(GameDifficulty.Hard)
        val missions = GameConfig.DAILY_MISSIONS_COUNT * GameConfig.MISSION_SACHET_REWARD.toDouble()
        val streak = GameConfig.STREAK_REWARDS.values.sum() / 30.0
        val milestones = (GameConfig.MILESTONE_25_SACHETS + GameConfig.MILESTONE_50_SACHETS +
                GameConfig.MILESTONE_60_SACHETS) / 30.0
        val rewardedAd = expectedReward(GameDifficulty.Moderate) // 1 anúncio/dia dobrando uma partida
        val gross = games + daily + missions + streak + milestones + rewardedAd
        val sinks = 0.5 * GameConfig.LIFE_COST_SACHETS + 0.5 * GameConfig.HINT_COST_SACHETS
        val net = gross - sinks
        val days = GameConfig.THEME_PRICE_GATEIRO_SACHETS / net

        val template = "SIMULACAO por dia: partidas=%.1f desafio=%.1f missoes=%.1f sequencia=%.1f " +
                "marcos=%.1f rewarded=%.1f | bruto=%.1f gastos=%.1f liquido=%.1f | 7 dias=%.0f | " +
                "tema(%d) em %.1f dias"
        println(
            template.format(
                games, daily, missions, streak, milestones, rewardedAd, gross, sinks, net, net * 7,
                GameConfig.THEME_PRICE_GATEIRO_SACHETS, days
            )
        )
        assertTrue("dias para o tema: $days", days in 6.0..8.0)
    }
}
