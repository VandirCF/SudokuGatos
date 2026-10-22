package com.kaajjo.libresudoku.ui.theme.cats

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/** Temas possuídos e tema ativo. Compras e liberações reais chegam nas Fases 4 e 5. */
@Singleton
class ThemeManager @Inject constructor(@ApplicationContext context: Context) {
    private val Context.catThemesStore: DataStore<Preferences> by preferencesDataStore(name = "cat_themes")
    private val dataStore = context.catThemesStore

    private val selectedKey = stringPreferencesKey("selected_theme_id")
    private val unlockedKey = stringSetPreferencesKey("unlocked_theme_ids")

    val ownedIds: Flow<Set<String>> = dataStore.data
        .map { computeOwned(it[unlockedKey].orEmpty()) }
        .distinctUntilChanged()

    /** Tema ativo; cai no tema padrão se o salvo não existir mais ou não for mais possuído. */
    val activeTheme: Flow<ThemeDefinition> = combine(
        dataStore.data.map { it[selectedKey] },
        ownedIds
    ) { selectedId, owned -> resolveActive(selectedId, owned) }.distinctUntilChanged()

    suspend fun select(themeId: String) {
        val theme = ThemeCatalog.find(themeId) ?: return
        dataStore.edit { prefs ->
            if (theme.id in computeOwned(prefs[unlockedKey].orEmpty())) prefs[selectedKey] = theme.id
        }
    }

    suspend fun unlock(themeId: String) {
        if (ThemeCatalog.find(themeId) == null) return
        dataStore.edit { it[unlockedKey] = it[unlockedKey].orEmpty() + themeId }
    }

    suspend fun removeUnlock(themeId: String) {
        dataStore.edit { it[unlockedKey] = it[unlockedKey].orEmpty() - themeId }
    }

    suspend fun unlockAll() {
        dataStore.edit { it[unlockedKey] = ThemeCatalog.all.map { t -> t.id }.toSet() }
    }

    suspend fun resetUnlocks() {
        dataStore.edit {
            it.remove(unlockedKey)
            it.remove(selectedKey)
        }
    }

    companion object {
        private val freeIds = ThemeCatalog.all.filter { it.unlock == ThemeUnlock.FREE }.map { it.id }.toSet()

        fun computeOwned(unlocked: Set<String>): Set<String> {
            val owned = freeIds + unlocked.filter { ThemeCatalog.find(it) != null }
            val allCollected = ThemeCatalog.collectable.all { it.id in owned }
            return if (allCollected) owned + ThemeCatalog.PRETINHO else owned - ThemeCatalog.PRETINHO
        }

        fun resolveActive(selectedId: String?, owned: Set<String>): ThemeDefinition {
            val selected = ThemeCatalog.find(selectedId)
            return if (selected != null && selected.id in owned) selected else ThemeCatalog.default
        }
    }
}
