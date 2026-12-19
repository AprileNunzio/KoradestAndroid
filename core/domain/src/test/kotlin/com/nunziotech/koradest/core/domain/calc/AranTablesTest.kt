package com.nunziotech.koradest.core.domain.calc

import org.junit.Assert.assertEquals
import org.junit.Test

class AranTablesTest {

    @Test
    fun baseMatchesOfficialAnnualTableDividedByTwelve() {
        assertEquals(145_472L, AranPayTableAuditor.expectedMonthlyBaseCents(AranRoleGroup.ATA_CS, 0))
        assertEquals(217_088L, AranPayTableAuditor.expectedMonthlyBaseCents(AranRoleGroup.ATA_AA_AT, 40))
        assertEquals(231_047L, AranPayTableAuditor.expectedMonthlyBaseCents(AranRoleGroup.DOCENTE_SECONDARIA_II, 10))
    }

    @Test
    fun allowancesFollowTheFromJanuary2025Values() {
        assertEquals("CIA" to 8_880L, AranPayTableAuditor.expectedMonthlyAllowanceCents(AranRoleGroup.ATA_CS, 0))
        assertEquals("RPD" to 32_030L, AranPayTableAuditor.expectedMonthlyAllowanceCents(AranRoleGroup.DOCENTE_SECONDARIA_I, 30))
    }
}
