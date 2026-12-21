package com.nunziotech.koradest.core.network

import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ParseDateTest {

    private val expected = LocalDate.of(2026, 12, 3)

    @Test
    fun acceptsEveryFormatSeenFromNoipa() {
        listOf("03/12/2026", "3/12/2026", "03-12-2026", "03.12.2026", "2026-12-03", "2026-12-03T00:00:00", "20261203", " 03/12/2026 ")
            .forEach { assertEquals(expected, parseDate(it), it) }
    }

    @Test
    fun rejectsInvalidOrAmbiguousValues() {
        listOf("", "  ", "12/2026", "31/02/2026", "2026-13-01", "abc").forEach { assertNull(parseDate(it), it) }
    }
}
