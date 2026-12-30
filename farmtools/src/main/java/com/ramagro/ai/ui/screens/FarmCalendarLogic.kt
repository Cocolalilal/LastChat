package com.ramagro.ai.ui.screens

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.ChronoUnit

internal fun savedSowingDate(raw: String): LocalDate? =
    listOf(DateTimeFormatter.ISO_LOCAL_DATE,
        DateTimeFormatter.ofPattern("d/M/uuuu").withResolverStyle(ResolverStyle.STRICT))
        .firstNotNullOfOrNull { format -> runCatching { LocalDate.parse(raw.trim(), format) }.getOrNull() }

internal fun cropAge(sown: LocalDate, today: LocalDate): Long? =
    ChronoUnit.DAYS.between(sown, today).takeIf { it >= 0 }

/** Monday-first calendar: empty leading/trailing cells are deliberately not dates. */
internal fun monthGrid(month: YearMonth): List<LocalDate?> {
    val offset = month.atDay(1).dayOfWeek.value - 1
    val size = ((offset + month.lengthOfMonth() + 6) / 7) * 7
    return List(size) { index ->
        (index - offset + 1).takeIf { it in 1..month.lengthOfMonth() }?.let(month::atDay)
    }
}
