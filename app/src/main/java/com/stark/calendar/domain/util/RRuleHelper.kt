package com.stark.calendar.domain.util

import kotlinx.datetime.LocalDate

object RRuleHelper {
    private const val UNTIL = "UNTIL="
    private const val ORIGINAL_DATE = "X-ORIGINAL-DATE="

    fun withUntil(rule: String?, date: LocalDate): String? {
        if (rule == null) return null
        val parts = rule.split(';')
            .filterNot { it.keyEquals(UNTIL) || it.keyEquals(ORIGINAL_DATE) }
            .toMutableList()
        parts += UNTIL + date.toString().replace("-", "") + "T235959Z"
        return parts.joinToString(";")
    }

    fun withOriginalOccurrenceDate(rule: String?, date: LocalDate): String {
        val base = rule.orEmpty().split(';')
            .filter { it.isNotBlank() && !it.keyEquals(ORIGINAL_DATE) }
        return (base + (ORIGINAL_DATE + date.toString().replace("-", ""))).joinToString(";")
    }

    fun originalOccurrenceDate(rule: String?): LocalDate? {
        val value = rule.orEmpty().split(';')
            .firstOrNull { it.keyEquals(ORIGINAL_DATE) }
            ?.substringAfter('=') ?: return null
        return runCatching {
            LocalDate(value.substring(0, 4).toInt(), value.substring(4, 6).toInt(), value.substring(6, 8).toInt())
        }.getOrNull()
    }

    private fun String.keyEquals(key: String): Boolean =
        substringBefore('=').equals(key.substringBefore('='), ignoreCase = true)
}
