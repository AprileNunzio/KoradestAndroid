package com.nunziotech.koradest.core.domain.calc

import com.nunziotech.koradest.core.model.ContractType
import com.nunziotech.koradest.core.model.TfrContractTrack
import com.nunziotech.koradest.core.model.TfrLiquidationStatus
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TfrContractEngineTest {

    @Test
    fun endedTdContractDefaultsToInAttesaInpsAndFlagsOverdueAfter15Months() {
        val today = LocalDate.of(2026, 12, 24)
        val report = TfrContractEngine.analyze(
            contracts = listOf(
                TfrServiceContractInput(
                    contractKey = "old_td",
                    label = "Supplenza fino al 30 giugno",
                    contractType = ContractType.FIXED_TERM_UNTIL_30_JUNE,
                    startDate = LocalDate.of(2024, 9, 1),
                    endDate = LocalDate.of(2025, 6, 30),
                    annualGrossCents = 2_400_000L,
                ),
            ),
            tracks = emptyList(),
            enrolledInEspero = false,
            hiredBefore2001 = false,
            yearsToRetirement = 20,
            today = today,
        )

        assertEquals(1, report.items.size)
        val item = report.items.first()
        assertEquals(TfrLiquidationStatus.IN_ATTESA_INPS, item.status)
        assertTrue(item.isOverdue)
        assertEquals(1, report.overdueCount)
        assertTrue(report.totalPendingTdNetCents > 0L)
    }

    @Test
    fun liquidatedTrackClearsOverdueAndUpdatesLiquidatedTotal() {
        val today = LocalDate.of(2026, 12, 24)
        val report = TfrContractEngine.analyze(
            contracts = listOf(
                TfrServiceContractInput(
                    contractKey = "old_td",
                    label = "Supplenza breve",
                    contractType = ContractType.SHORT_SUBSTITUTION,
                    startDate = LocalDate.of(2024, 10, 1),
                    endDate = LocalDate.of(2025, 5, 31),
                    annualGrossCents = 2_400_000L,
                ),
            ),
            tracks = listOf(TfrContractTrack(contractKey = "old_td", status = TfrLiquidationStatus.LIQUIDATO)),
            enrolledInEspero = false,
            hiredBefore2001 = false,
            yearsToRetirement = 20,
            today = today,
        )

        assertFalse(report.items.first().isOverdue)
        assertEquals(0, report.overdueCount)
        assertEquals(0L, report.totalPendingTdNetCents)
        assertTrue(report.totalLiquidatedNetCents > 0L)
    }

    @Test
    fun permanentContractGeneratesInpsInstallmentProjection() {
        val today = LocalDate.of(2026, 12, 24)
        val report = TfrContractEngine.analyze(
            contracts = listOf(
                TfrServiceContractInput(
                    contractKey = "perm_1",
                    label = "Ruolo Docente",
                    contractType = ContractType.PERMANENT,
                    startDate = LocalDate.of(2018, 9, 1),
                    endDate = null,
                    annualGrossCents = 3_000_000L,
                ),
            ),
            tracks = emptyList(),
            enrolledInEspero = false,
            hiredBefore2001 = false,
            yearsToRetirement = 22,
            today = today,
        )

        val proj = report.permanentProjection
        assertNotNull(proj)
        assertTrue(proj!!.projectedGrossAtRetirementCents > 5_000_000L)
        assertTrue(proj.inpsInstallmentsCount >= 2)
    }
}
