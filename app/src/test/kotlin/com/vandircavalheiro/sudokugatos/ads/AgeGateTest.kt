package com.vandircavalheiro.sudokugatos.ads

import org.junit.Assert.assertEquals
import org.junit.Test

class AgeGateTest {
    @Test
    fun `quem faz 13 no ano corrente fica na faixa protegida`() {
        assertEquals(AgeBracket.UNDER_13, AgeGate.bracketFor(birthYear = 2013, currentYear = 2026))
        assertEquals(AgeBracket.UNDER_13, AgeGate.bracketFor(birthYear = 2026, currentYear = 2026))
    }

    @Test
    fun `quem faz 14 ou mais no ano corrente nao e tratado como crianca`() {
        assertEquals(AgeBracket.AGE_13_OR_OVER, AgeGate.bracketFor(birthYear = 2012, currentYear = 2026))
        assertEquals(AgeBracket.AGE_13_OR_OVER, AgeGate.bracketFor(birthYear = 1950, currentYear = 2026))
    }
}
