package com.vandircavalheiro.sudokugatos.cats

import com.vandircavalheiro.sudokugatos.FakeTimeSource
import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.core.time.TrustedTimeSync
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class TrustedTimeSyncTest {
    private fun epoch(day: LocalDate) = day.atTime(12, 0).toInstant(ZoneOffset.UTC).toEpochMilli()

    private val realDay = LocalDate.of(2026, 11, 15)

    @Test
    fun networkTimeFixesADateChangedWhileTheAppWasClosed() {
        // o aparelho abre o app já com a data adiantada: o relógio monotônico sozinho não percebe
        val clock = FakeTimeSource(wall = epoch(realDay.plusDays(5)))
        val guard = TimeGuard(clock)
        assertEquals(realDay.plusDays(5), guard.today())
        assertFalse(guard.isClockSuspicious())

        val sync = TrustedTimeSync(guard, { epoch(realDay) }, { clock.elapsed })
        assertTrue(runBlocking { sync.sync() })

        assertEquals(realDay, guard.today())
        assertTrue(guard.isTrusted)
        // com hora confiável o jogador não é punido: a data do jogo já é a real
        assertFalse(guard.isClockSuspicious())
    }

    @Test
    fun withoutNetworkNothingChanges() {
        val clock = FakeTimeSource(wall = epoch(realDay))
        val guard = TimeGuard(clock)
        val sync = TrustedTimeSync(guard, { null }, { clock.elapsed })

        assertFalse(runBlocking { sync.sync() })
        assertFalse(guard.isTrusted)
        assertEquals(realDay, guard.today())

        // sem âncora confiável a detecção antiga continua valendo
        clock.wall += TimeGuard.DAY_MILLIS
        assertTrue(guard.isClockSuspicious())
    }

    @Test
    fun implausibleAnswersAreDiscarded() {
        val clock = FakeTimeSource(wall = epoch(realDay))
        val guard = TimeGuard(clock)
        val sync = TrustedTimeSync(guard, { 1_000L }, { clock.elapsed })

        assertFalse(runBlocking { sync.sync() })
        assertFalse(guard.isTrusted)
        assertEquals(realDay, guard.today())
    }

    @Test
    fun repeatedSyncsAreThrottled() {
        val clock = FakeTimeSource(wall = epoch(realDay))
        val guard = TimeGuard(clock)
        var calls = 0
        val sync = TrustedTimeSync(guard, { calls++; epoch(realDay) + clock.elapsed }, { clock.elapsed })

        assertTrue(runBlocking { sync.sync() })
        clock.elapsed += 60_000
        assertFalse(runBlocking { sync.sync() })
        assertEquals(1, calls)

        clock.elapsed += TrustedTimeSync.MIN_INTERVAL_MILLIS
        assertTrue(runBlocking { sync.sync() })
        assertEquals(2, calls)
    }

    @Test
    fun aFailedSyncDoesNotBlockTheNextAttempt() {
        val clock = FakeTimeSource(wall = epoch(realDay.plusDays(2)))
        val guard = TimeGuard(clock)
        var online = false
        val sync = TrustedTimeSync(guard, { if (online) epoch(realDay) else null }, { clock.elapsed })

        assertFalse(runBlocking { sync.sync() })
        online = true
        assertTrue(runBlocking { sync.sync() })
        assertEquals(realDay, guard.today())
    }
}
