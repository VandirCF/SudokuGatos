package com.vandircavalheiro.sudokugatos

import com.vandircavalheiro.sudokugatos.core.time.TimeGuard
import com.vandircavalheiro.sudokugatos.core.time.TimeSource
import java.time.ZoneOffset

/** Fonte de tempo fixa para testes JVM (SystemClock não existe fora do Android). */
class FakeTimeSource(var wall: Long = 1_700_000_000_000L, var elapsed: Long = 0L) : TimeSource {
    override fun wallMillis() = wall
    override fun elapsedMillis() = elapsed
    override fun zone() = ZoneOffset.UTC
}

fun fakeTimeGuard(source: FakeTimeSource = FakeTimeSource()) = TimeGuard(source)
