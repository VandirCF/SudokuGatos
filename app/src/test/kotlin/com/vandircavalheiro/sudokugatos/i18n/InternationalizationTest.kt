package com.vandircavalheiro.sudokugatos.i18n

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Regra de internacionalização do projeto: todo texto visível ao usuário existe nos 3 idiomas
 * (pt-BR padrão em `values`, es em `values-es`, en em `values-en`) e nada fica fixo no código.
 */
class InternationalizationTest {
    private val resDir = File("src/main/res")
    private val sourceDir = File("src/main/java")

    private val entry = Regex(
        "<(string|plurals|string-array)\\s+name=\"([^\"]+)\"([^>]*)>(.*?)</\\1>",
        RegexOption.DOT_MATCHES_ALL
    )
    private val placeholder = Regex("%\\d+\\$[sd]")

    /** chave -> placeholders (%1$s, %2$d...) de todos os arquivos strings*.xml da pasta. */
    private fun load(folder: String): Map<String, Set<String>> {
        val result = mutableMapOf<String, Set<String>>()
        val files = File(resDir, folder).listFiles { f -> f.name.startsWith("strings") && f.extension == "xml" }
        checkNotNull(files) { "pasta ausente: $folder" }
        for (file in files) {
            for (m in entry.findAll(file.readText())) {
                if (m.groupValues[3].contains("translatable=\"false\"")) continue
                val body = m.groupValues[4]
                assertTrue("${m.groupValues[2]} vazio em $folder", body.replace(Regex("<[^>]+>"), "").isNotBlank())
                result[m.groupValues[2]] = placeholder.findAll(body).map { it.value }.toSet()
            }
        }
        return result
    }

    private val pt by lazy { load("values") }
    private val en by lazy { load("values-en") }
    private val es by lazy { load("values-es") }

    @Test
    fun everyKeyExistsInTheThreeLanguages() {
        assertEquals("faltando em en: ${pt.keys - en.keys}; sobrando em en: ${en.keys - pt.keys}", pt.keys, en.keys)
        assertEquals("faltando em es: ${pt.keys - es.keys}; sobrando em es: ${es.keys - pt.keys}", pt.keys, es.keys)
    }

    @Test
    fun placeholdersMatchAcrossLanguages() {
        for ((key, expected) in pt) {
            assertEquals("placeholders de $key em en", expected, en.getValue(key))
            assertEquals("placeholders de $key em es", expected, es.getValue(key))
        }
    }

    @Test
    fun onlyThreeLanguagesAreOffered() {
        val config = File(resDir, "xml/locales_config.xml").readText()
        val tags = Regex("android:name=\"([^\"]+)\"").findAll(config).map { it.groupValues[1] }.toList()
        assertEquals(listOf("pt-BR", "es", "en"), tags)
    }

    @Test
    fun appNameIsTranslatedPerLanguage() {
        assertTrue(pt.containsKey("app_name") && en.containsKey("app_name") && es.containsKey("app_name"))
    }

    @Test
    fun newUserFacingTextIsNeverHardcodedInCode() {
        val literal = Regex(
            "(?:Text\\(\\s*(?:text\\s*=\\s*)?|\\btext\\s*=\\s*|\\btitle\\s*=\\s*|\\bsubtitle\\s*=\\s*" +
                    "|\\bcontentDescription\\s*=\\s*|\\bplaceholder\\s*=\\s*|Toast\\.makeText\\([^,]+,\\s*)" +
                    "\"([^\"\\\\$]*[A-Za-z]{2,}[^\"\\\\$]*)\""
        )
        // Menu de debug (somente desenvolvimento) e pré-visualizações do Android Studio.
        val exemptFiles = setOf(
            "ui/components/Preferences.kt", "ui/components/HelpCard.kt"
        )
        val exemptLiterals = setOf("Debug", "Temas, figurinhas e data (apenas desenvolvimento)")
        val offenders = mutableListOf<String>()
        sourceDir.walkTopDown().filter { it.extension == "kt" }.forEach { file ->
            val relative = file.relativeTo(File(sourceDir, "com/vandircavalheiro/sudokugatos")).invariantSeparatorsPath
            if (relative.startsWith("ui/debug/") || relative in exemptFiles) return@forEach
            for (m in literal.findAll(file.readText())) {
                if (m.groupValues[1] in exemptLiterals) continue
                offenders += "$relative: \"${m.groupValues[1]}\""
            }
        }
        assertTrue("textos fixos no código: $offenders", offenders.isEmpty())
    }
}
