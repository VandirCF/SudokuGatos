package com.vandircavalheiro.sudokugatos.ui.util

import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.vandircavalheiro.sudokugatos.R

/** Idiomas suportados: português do Brasil (padrão), espanhol e inglês. */
enum class AppLanguage(
    val tag: String,
    val languageCode: String,
    @StringRes val nativeNameRes: Int,
    @DrawableRes val flagRes: Int
) {
    PT_BR("pt-BR", "pt", R.string.language_pt_br, R.drawable.flag_br),
    ES("es", "es", R.string.language_es, R.drawable.flag_es),
    EN("en", "en", R.string.language_en, R.drawable.flag_gb)
}

object LanguageManager {
    private const val PREFS = "i18n"
    private const val KEY_INITIAL_LOCALE_APPLIED = "initial_locale_applied"

    fun fromLanguageCode(code: String?): AppLanguage? = AppLanguage.entries.firstOrNull { it.languageCode == code }

    /** Idioma do sistema se for pt, es ou en; qualquer outro vira inglês. */
    fun systemLanguage(): AppLanguage =
        fromLanguageCode(Resources.getSystem().configuration.locales[0]?.language) ?: AppLanguage.EN

    /** Idioma em uso agora (o escolhido no app ou, se não houver escolha, o do sistema). */
    fun current(): AppLanguage {
        val locales = AppCompatDelegate.getApplicationLocales()
        val code = if (locales.isEmpty) null else locales[0]?.language
        return fromLanguageCode(code) ?: systemLanguage()
    }

    /**
     * Primeira abertura: fixa o idioma do sistema quando é pt, es ou en, ou o inglês nos demais casos.
     * Depois disso o idioma escolhido é restaurado pelo AppCompat (e pelo Android 13+).
     */
    fun ensureInitialLocale(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getBoolean(KEY_INITIAL_LOCALE_APPLIED, false)) return
        prefs.edit().putBoolean(KEY_INITIAL_LOCALE_APPLIED, true).apply()
        if (!AppCompatDelegate.getApplicationLocales().isEmpty) return
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(systemLanguage().tag))
    }

    /** Troca imediata, sem fechar o app; abaixo do Android 13 a atividade é recriada (a partida é salva). */
    fun set(language: AppLanguage, activity: Activity?) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(language.tag))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity?.recreate()
    }

    /** Somente debug: aplica qualquer tag, como o pseudo-locale `en-XA` de textos longos. */
    fun setRawTag(tag: String, activity: Activity?) {
        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) activity?.recreate()
    }
}

fun getCurrentLocaleString(context: Context): String =
    context.getString(LanguageManager.current().nativeNameRes)
