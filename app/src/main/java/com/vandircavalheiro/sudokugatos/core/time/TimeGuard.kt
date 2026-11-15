package com.vandircavalheiro.sudokugatos.core.time

import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flow
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

interface TimeSource {
    fun wallMillis(): Long
    fun elapsedMillis(): Long
    fun zone(): ZoneId
}

object SystemTimeSource : TimeSource {
    override fun wallMillis() = System.currentTimeMillis()
    override fun elapsedMillis() = SystemClock.elapsedRealtime()
    override fun zone(): ZoneId = ZoneId.systemDefault()
}

/**
 * Única fonte de data do jogo. Ancora o relógio de parede a um relógio monotônico no início do
 * processo; mudanças posteriores no relógio do aparelho não afetam [now] e são sinalizadas por
 * [isClockSuspicious]. A âncora pode ser corrigida com hora de rede via [anchorTo] (Fases 6/7).
 */
@Singleton
class TimeGuard(private val source: TimeSource) {
    @Inject
    constructor() : this(SystemTimeSource)

    private var anchorWall = source.wallMillis()
    private var anchorElapsed = source.elapsedMillis()

    /** Deslocamento em dias, usado só pelo menu de debug (avançar/voltar data). */
    @Volatile
    var debugOffsetDays: Long = 0

    /** Verdadeiro depois de [anchorTo]: a data do jogo vem de uma hora confiável, não do relógio do aparelho. */
    @Volatile
    var isTrusted: Boolean = false
        private set

    fun anchorTo(trustedEpochMillis: Long) {
        anchorWall = trustedEpochMillis
        anchorElapsed = source.elapsedMillis()
        isTrusted = true
    }

    fun nowMillis(): Long =
        anchorWall + (source.elapsedMillis() - anchorElapsed) + debugOffsetDays * DAY_MILLIS

    fun now(): ZonedDateTime = Instant.ofEpochMilli(nowMillis()).atZone(source.zone())

    fun today(): LocalDate = now().toLocalDate()

    fun currentMonth(): YearMonth = YearMonth.from(now())

    /** Diferença entre o relógio do aparelho e o relógio ancorado (sem o deslocamento de debug). */
    fun driftMillis(): Long =
        source.wallMillis() - (anchorWall + (source.elapsedMillis() - anchorElapsed))

    /**
     * Com âncora confiável nunca é suspeito: [now] já ignora o relógio do aparelho, e um aparelho
     * com a hora apenas errada não deve perder patinhas.
     */
    fun isClockSuspicious(toleranceMillis: Long = DEFAULT_TOLERANCE_MILLIS): Boolean =
        !isTrusted && abs(driftMillis()) > toleranceMillis

    fun millisUntilNextMidnight(): Long {
        val now = now()
        val next = now.toLocalDate().plusDays(1).atStartOfDay(now.zone)
        return next.toInstant().toEpochMilli() - now.toInstant().toEpochMilli()
    }

    /** Emite a data atual e novamente a cada virada de dia (meia-noite local). */
    fun todayFlow(): Flow<LocalDate> = flow {
        while (true) {
            emit(today())
            delay(millisUntilNextMidnight() + 1_000)
        }
    }.distinctUntilChanged()

    companion object {
        const val DAY_MILLIS = 86_400_000L
        const val DEFAULT_TOLERANCE_MILLIS = 120_000L
    }
}
