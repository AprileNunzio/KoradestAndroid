package com.nunziotech.koradest.core.network

import java.time.YearMonth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReferencePeriodTest {

    @Test
    fun referencePeriodAcceptsCompactNumericAndNamedForms() {
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("202603"))
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("03/2026"))
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("2026 - 3"))
        assertEquals(YearMonth.of(2026, 3), ReferencePeriod.parse("Marzo     2026"))
        assertNull(ReferencePeriod.parse("n/d"))
    }
}
