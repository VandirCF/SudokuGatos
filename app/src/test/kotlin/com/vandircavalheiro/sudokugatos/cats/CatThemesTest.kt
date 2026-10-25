package com.vandircavalheiro.sudokugatos.cats

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeCatalog
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeManager
import com.vandircavalheiro.sudokugatos.ui.theme.cats.ThemeUnlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatThemesTest {
    private fun contrast(a: Color, b: Color): Double {
        val l1 = a.luminance().toDouble()
        val l2 = b.luminance().toDouble()
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    @Test
    fun catalogHasNineUniqueThemes() {
        assertEquals(9, ThemeCatalog.all.size)
        assertEquals(9, ThemeCatalog.all.map { it.id }.toSet().size)
    }

    @Test
    fun numbersAndTextAreLegibleInEveryThemeAndMode() {
        for (theme in ThemeCatalog.all) {
            for (dark in listOf(false, true)) {
                val p = theme.palette(dark)
                val tag = "${theme.id} dark=$dark"
                for (bg in listOf(p.background, p.surface)) {
                    assertTrue("$tag text", contrast(p.text, bg) >= 4.5)
                    assertTrue("$tag textSecondary", contrast(p.textSecondary, bg) >= 4.5)
                    assertTrue("$tag fixed number", contrast(p.boardNumberFixed, bg) >= 4.5)
                    assertTrue("$tag user number", contrast(p.boardNumberUser, bg) >= 4.5)
                    assertTrue("$tag notes", contrast(p.boardNotes, bg) >= 3.0)
                    assertTrue("$tag error", contrast(p.error, bg) >= 3.0)
                }
                assertTrue("$tag onPrimary", contrast(p.onPrimary, p.primary) >= 4.5)
            }
        }
    }

    @Test
    fun freeThemesAreOwnedFromStart() {
        val owned = ThemeManager.computeOwned(emptySet())
        assertEquals(setOf(ThemeCatalog.ORANGE, ThemeCatalog.GRAY), owned)
    }

    @Test
    fun pretinhoUnlocksOnlyWithThemesOneToEight() {
        val partial = ThemeCatalog.collectable.filter { it.id != ThemeCatalog.WHITE }.map { it.id }.toSet()
        assertFalse(ThemeCatalog.PRETINHO in ThemeManager.computeOwned(partial))
        val all = ThemeCatalog.collectable.map { it.id }.toSet()
        assertTrue(ThemeCatalog.PRETINHO in ThemeManager.computeOwned(all))
        assertEquals(ThemeUnlock.COLLECTION, ThemeCatalog.find(ThemeCatalog.PRETINHO)?.unlock)
    }

    @Test
    fun activeThemeFallsBackWhenMissingOrNotOwned() {
        val owned = ThemeManager.computeOwned(emptySet())
        assertEquals(ThemeCatalog.ORANGE, ThemeManager.resolveActive(null, owned).id)
        assertEquals(ThemeCatalog.ORANGE, ThemeManager.resolveActive("inexistente", owned).id)
        assertEquals(ThemeCatalog.ORANGE, ThemeManager.resolveActive(ThemeCatalog.BENGAL, owned).id)
        assertEquals(ThemeCatalog.GRAY, ThemeManager.resolveActive(ThemeCatalog.GRAY, owned).id)
    }
}
