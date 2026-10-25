package com.vandircavalheiro.sudokugatos.ui.theme.cats

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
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

/**
 * Temas possuídos e tema ativo. Além dos permanentes há os **provisórios** (épicos do Premium antes do
 * 1º ciclo pago, B4): contam como possuídos, mas podem ser removidos pela reversão (B6). O Pretinho é
 * sempre derivado de ter os temas 1 a 8, e é provisório se algum deles for.
 */
@Singleton
class ThemeManager @Inject constructor(@ApplicationContext context: Context) {
    private val Context.catThemesStore: DataStore<Preferences> by preferencesDataStore(name = "cat_themes")
    private val dataStore = context.catThemesStore

    private val selectedKey = stringPreferencesKey("selected_theme_id")
    private val previousKey = stringPreferencesKey("previous_theme_id")
    private val unlockedKey = stringSetPreferencesKey("unlocked_theme_ids")
    private val provisionalKey = stringSetPreferencesKey("provisional_theme_ids")
    private val revealedKey = booleanPreferencesKey("pretinho_revealed")

    val ownedIds: Flow<Set<String>> = dataStore.data
        .map { computeOwned(it[unlockedKey].orEmpty(), it[provisionalKey].orEmpty()) }
        .distinctUntilChanged()

    /** Temas possuídos só de forma provisória (inclui o Pretinho quando depende de um provisório). */
    val provisionalIds: Flow<Set<String>> = dataStore.data
        .map { computeProvisional(it[unlockedKey].orEmpty(), it[provisionalKey].orEmpty()) }
        .distinctUntilChanged()

    /** Tema ativo; cai no último tema usado (ou no padrão) se o salvo não for mais possuído. */
    val activeTheme: Flow<ThemeDefinition> = combine(
        dataStore.data.map { it[selectedKey] to it[previousKey] },
        ownedIds
    ) { (selectedId, previousId), owned -> resolveActive(selectedId, owned, previousId) }.distinctUntilChanged()

    /** Verdadeiro quando o Pretinho foi liberado e a cerimônia de revelação ainda não foi vista. */
    val pretinhoCeremonyPending: Flow<Boolean> = combine(
        ownedIds, dataStore.data.map { it[revealedKey] ?: false }
    ) { owned, revealed -> ThemeCatalog.PRETINHO in owned && !revealed }.distinctUntilChanged()

    suspend fun markPretinhoRevealed() {
        dataStore.edit { it[revealedKey] = true }
    }

    suspend fun select(themeId: String) {
        val theme = ThemeCatalog.find(themeId) ?: return
        dataStore.edit { prefs ->
            val owned = computeOwned(prefs[unlockedKey].orEmpty(), prefs[provisionalKey].orEmpty())
            if (theme.id in owned) {
                val current = prefs[selectedKey]
                if (current != null && current != theme.id && current in owned) prefs[previousKey] = current
                prefs[selectedKey] = theme.id
            }
        }
    }

    suspend fun unlock(themeId: String) {
        if (ThemeCatalog.find(themeId) == null) return
        dataStore.edit {
            it[unlockedKey] = it[unlockedKey].orEmpty() + themeId
            it[provisionalKey] = it[provisionalKey].orEmpty() - themeId
        }
    }

    /** Libera os temas como provisórios (os que já são permanentes continuam permanentes). */
    suspend fun grantProvisional(themeIds: Collection<String>) {
        dataStore.edit { prefs ->
            val permanent = prefs[unlockedKey].orEmpty()
            val valid = themeIds.filter { ThemeCatalog.find(it) != null && it !in permanent }
            prefs[provisionalKey] = prefs[provisionalKey].orEmpty() + valid
        }
    }

    /** Todos os provisórios viram permanentes (1º ciclo pago confirmado). */
    suspend fun promoteProvisional() {
        dataStore.edit {
            it[unlockedKey] = it[unlockedKey].orEmpty() + it[provisionalKey].orEmpty()
            it.remove(provisionalKey)
        }
    }

    /**
     * Remove os temas provisórios (reversão, B6). Devolve os ids que deixaram de ser possuídos
     * (inclui o Pretinho quando ele dependia deles) para a mensagem ao jogador.
     */
    suspend fun revokeProvisional(): List<String> {
        var removed: List<String> = emptyList()
        dataStore.edit { prefs ->
            val permanent = prefs[unlockedKey].orEmpty()
            val before = computeOwned(permanent, prefs[provisionalKey].orEmpty())
            prefs.remove(provisionalKey)
            val after = computeOwned(permanent, emptySet())
            removed = ThemeCatalog.all.map { it.id }.filter { it in before && it !in after }
            if (ThemeCatalog.PRETINHO !in after) prefs.remove(revealedKey)
        }
        return removed
    }

    suspend fun removeUnlock(themeId: String) {
        dataStore.edit {
            it[unlockedKey] = it[unlockedKey].orEmpty() - themeId
            it[provisionalKey] = it[provisionalKey].orEmpty() - themeId
        }
    }

    suspend fun unlockAll() {
        dataStore.edit {
            it[unlockedKey] = ThemeCatalog.all.map { t -> t.id }.toSet()
            it.remove(provisionalKey)
        }
    }

    suspend fun resetUnlocks() {
        dataStore.edit {
            it.remove(unlockedKey)
            it.remove(provisionalKey)
            it.remove(selectedKey)
            it.remove(previousKey)
            it.remove(revealedKey)
        }
    }

    companion object {
        private val freeIds = ThemeCatalog.all.filter { it.unlock == ThemeUnlock.FREE }.map { it.id }.toSet()

        fun computeOwned(unlocked: Set<String>, provisional: Set<String> = emptySet()): Set<String> {
            val owned = freeIds + (unlocked + provisional).filter { ThemeCatalog.find(it) != null }
            val allCollected = ThemeCatalog.collectable.all { it.id in owned }
            return if (allCollected) owned + ThemeCatalog.PRETINHO else owned - ThemeCatalog.PRETINHO
        }

        fun computeProvisional(unlocked: Set<String>, provisional: Set<String>): Set<String> {
            val permanent = computeOwned(unlocked)
            val owned = computeOwned(unlocked, provisional)
            return owned - permanent
        }

        fun resolveActive(selectedId: String?, owned: Set<String>, previousId: String? = null): ThemeDefinition {
            val selected = ThemeCatalog.find(selectedId)
            if (selected != null && selected.id in owned) return selected
            val previous = ThemeCatalog.find(previousId)
            return if (previous != null && previous.id in owned) previous else ThemeCatalog.default
        }
    }
}
