package com.vandircavalheiro.sudokugatos.cats

import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.core.time.TimeSource
import com.vandircavalheiro.sudokugatos.stickers.StickerCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset

class StickersAndTimeGuardTest {
    private class FakeSource(var wall: Long, var elapsed: Long = 0) : TimeSource {
        override fun wallMillis() = wall
        override fun elapsedMillis() = elapsed
        override fun zone() = ZoneOffset.UTC
    }

    private fun epoch(date: LocalDate, hour: Int = 12) =
        date.atTime(hour, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    @Test
    fun collectionOneCoversNov2026ToOct2027() {
        val stickers = StickerCatalog.collection1.stickers
        assertEquals(12, stickers.size)
        assertEquals(YearMonth.of(2026, 11), StickerCatalog.collection1.first)
        assertEquals(YearMonth.of(2027, 10), StickerCatalog.collection1.last)
        assertEquals(12, stickers.map { it.yearMonth }.toSet().size)
        assertNull(StickerCatalog.forMonth(YearMonth.of(2027, 11)))
    }

    @Test
    fun everyStickerHasNormalAndShinyAsset() {
        for (s in StickerCatalog.collection1.stickers) {
            for (name in listOf(s.assetNormal, s.assetShiny)) {
                assertTrue("asset ausente: $name", File("src/main/res/drawable/$name.xml").exists())
            }
            assertTrue(s.assetNormal != s.assetShiny)
        }
    }

    @Test
    fun timeGuardReportsMonthAndMidnight() {
        val guard = TimeGuard(FakeSource(epoch(LocalDate.of(2026, 11, 30), 23)))
        assertEquals(YearMonth.of(2026, 11), guard.currentMonth())
        assertEquals(3_600_000L, guard.millisUntilNextMidnight())
        guard.debugOffsetDays = 1
        assertEquals(YearMonth.of(2026, 12), guard.currentMonth())
    }

    @Test
    fun timeGuardIgnoresDeviceClockChangesAndFlagsThem() {
        val source = FakeSource(epoch(LocalDate.of(2026, 11, 10)))
        val guard = TimeGuard(source)
        assertFalse(guard.isClockSuspicious())

        source.elapsed += 60_000
        source.wall += 60_000
        assertFalse(guard.isClockSuspicious())

        source.wall += 5 * TimeGuard.DAY_MILLIS
        assertTrue(guard.isClockSuspicious())
        assertEquals(LocalDate.of(2026, 11, 10), guard.today())
    }

    @Test
    fun timeGuardCanBeAnchoredToTrustedTime() {
        val source = FakeSource(epoch(LocalDate.of(2026, 1, 1)))
        val guard = TimeGuard(source)
        guard.anchorTo(epoch(LocalDate.of(2026, 11, 1)))
        assertEquals(LocalDate.of(2026, 11, 1), guard.today())
    }
}
