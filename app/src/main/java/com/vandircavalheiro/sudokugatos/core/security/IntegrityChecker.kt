package com.vandircavalheiro.sudokugatos.core.security

import java.security.MessageDigest

/**
 * Proteção mínima contra edição simples dos dados locais: assina os campos de cada registro com
 * SHA-256 + um segredo embutido. Não impede um atacante determinado; a validação forte de compras
 * (Fase 5) depende do Google Play Billing/backend.
 */
object IntegrityChecker {
    private const val SECRET = "sudoku-gatos/v1/6b1f0c2e"

    fun sign(vararg parts: Any?): String {
        val data = parts.joinToString(separator = "\u001f") { it?.toString().orEmpty() } + "\u001e" + SECRET
        return MessageDigest.getInstance("SHA-256").digest(data.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    }

    fun verify(signature: String, vararg parts: Any?): Boolean = signature == sign(*parts)
}
