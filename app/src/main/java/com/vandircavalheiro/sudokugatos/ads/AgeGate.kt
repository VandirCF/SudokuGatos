package com.vandircavalheiro.sudokugatos.ads

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Faixa etária informada na pergunta neutra de idade do primeiro acesso. Só a faixa é guardada (nunca o ano),
 * e somente no aparelho. Serve para tratar os anúncios de quem tem menos de 13 anos como direcionados a
 * crianças (sem personalização), conforme o parecer jurídico (ECA, LGPD art. 14) e a Política de Famílias do Google Play.
 */
enum class AgeBracket { UNDER_13, AGE_13_OR_OVER }

object AgeGate {
    /** Anos oferecidos na pergunta, do mais recente ao mais antigo. */
    const val YEARS_OFFERED = 100

    /**
     * Só com o ano não dá para saber se o aniversário já passou; na dúvida, trata como menor de 13
     * (quem faz 13 anos no ano corrente fica na faixa protegida).
     */
    fun bracketFor(birthYear: Int, currentYear: Int): AgeBracket =
        if (currentYear - birthYear <= 13) AgeBracket.UNDER_13 else AgeBracket.AGE_13_OR_OVER
}

/** Fonte do público dos anúncios; o [AdManager] espera a resposta antes de iniciar o SDK. */
fun interface AdAudience {
    /** Suspende até a faixa etária ser conhecida; verdadeiro quando os anúncios devem ser tratados como infantis. */
    suspend fun awaitChildDirected(): Boolean

    companion object {
        /** Usado nos testes: público sem restrição, resposta imediata. */
        val Unrestricted = AdAudience { false }
    }
}

@Singleton
class AgeGateStore @Inject constructor(@ApplicationContext context: Context) : AdAudience {
    private val Context.ageStore: DataStore<Preferences> by preferencesDataStore(name = "age_gate")
    private val store = context.ageStore
    private val bracketKey = stringPreferencesKey("age_bracket")

    /** Nulo enquanto a pergunta não foi respondida. */
    val bracket: Flow<AgeBracket?> = store.data.map { prefs ->
        prefs[bracketKey]?.let { saved -> AgeBracket.entries.firstOrNull { it.name == saved } }
    }

    suspend fun answer(birthYear: Int, currentYear: Int) {
        val bracket = AgeGate.bracketFor(birthYear, currentYear)
        store.edit { it[bracketKey] = bracket.name }
    }

    override suspend fun awaitChildDirected(): Boolean =
        bracket.filterNotNull().first() == AgeBracket.UNDER_13

    /** Somente debug: volta a fazer a pergunta no próximo início. */
    suspend fun debugReset() {
        store.edit { it.remove(bracketKey) }
    }
}
