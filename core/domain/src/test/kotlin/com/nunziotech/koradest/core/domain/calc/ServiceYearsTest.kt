package com.nunziotech.koradest.core.domain.calc

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ServiceYearsTest {

    private fun contract(start: LocalDate, end: LocalDate) =
        SchoolContract("", start, end, "", "", "")

    @Test
    fun longContractIsNotTruncated() {
        val years = NoipaInsights.serviceYears(
            listOf(contract(LocalDate.of(2018, 9, 1), LocalDate.of(2026, 8, 31))),
            LocalDate.of(2026, 12, 1),
        )
        assertEquals(8, years.size)
        assertEquals(365, years.first { it.firstYear == 2018 }.days)
        assertEquals(366, years.first { it.firstYear == 2019 }.days)
    }

    @Test
    fun overlappingContractsCountOnce() {
        val years = NoipaInsights.serviceYears(
            listOf(
                contract(LocalDate.of(2025, 9, 1), LocalDate.of(2026, 6, 30)),
                contract(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 3, 31)),
            ),
            LocalDate.of(2026, 12, 1),
        )
        assertEquals(303, years.single().days)
    }
}
