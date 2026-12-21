package com.nunziotech.koradest.core.network

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ParseDateTest {

    private val expected = LocalDate.of(2026, 12, 3)

    @Test
    fun acceptsEveryFormatSeenFromNoipa() {
        listOf("03/12/2026", "3/12/2026", "03-12-2026", "03.12.2026", "2026-12-03", "2026-12-03T00:00:00", "20261203", " 03/12/2026 ")
            .forEach { assertEquals(it, expected, parseDate(it)) }
    }

    @Test
    fun rejectsInvalidOrAmbiguousValues() {
        listOf("", "  ", "12/2026", "31/02/2026", "2026-13-01", "abc").forEach { assertNull(it, parseDate(it)) }
    }
}
