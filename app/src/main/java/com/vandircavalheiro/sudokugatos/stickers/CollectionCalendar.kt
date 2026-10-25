package com.vandircavalheiro.sudokugatos.stickers

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/**
 * Alerta de calendário (7.2): lembra de cadastrar a próxima coleção de figurinhas com antecedência.
 * Dispara quando faltam 60 dias ou menos para o fim da última coleção cadastrada (embutida ou por
 * configuração); depois do fim sem nova coleção o alerta continua valendo.
 */
object CollectionCalendar {
    const val ALERT_DAYS = 60L

    fun lastMonth(collections: List<StickerCollection>): YearMonth? = collections.maxOfOrNull { it.last }

    /** Dias até o último dia da última coleção (negativo se já acabou); nulo se não há coleções. */
    fun daysLeft(today: LocalDate, collections: List<StickerCollection>): Long? =
        lastMonth(collections)?.let { ChronoUnit.DAYS.between(today, it.atEndOfMonth()) }

    fun alertDue(today: LocalDate, collections: List<StickerCollection>): Boolean =
        daysLeft(today, collections)?.let { it <= ALERT_DAYS } ?: false
}
