package com.nunziotech.koradest.feature.servizi

import com.nunziotech.koradest.feature.servizi.career.GradeParser
import com.nunziotech.koradest.feature.servizi.career.PointsFormatter
import com.nunziotech.koradest.feature.servizi.career.ServiceForm
import com.nunziotech.koradest.feature.servizi.career.ServiceNature
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.GradeFraction
import com.nunziotech.koradest.module.scoring.ServiceKind
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CareerFormTest {

    @Test
    fun gradeParserHandlesDecimalsAndRejectsGarbage() {
        assertEquals(GradeFraction(745, 1000), GradeParser.parse("7,45", 10))
        assertEquals(GradeFraction(8500, 10000), GradeParser.parse("85", 100))
        assertNull(GradeParser.parse("abc", 10))
        assertNull(GradeParser.parse("7,455", 10))
        assertEquals("7,45", GradeParser.format(GradeFraction(745, 1000), 10))
        assertEquals("1,25", PointsFormatter.format(1_245))
    }

    @Test
    fun serviceFormNeedsOrderedDatesAndKeepsTheRoleOnlyForAta() {
        val form = ServiceForm("a", true, role = AtaProfile.COOK)
        assertNull(form.toPeriod())
        val dated = form.copy(start = LocalDate.of(2026, 9, 1), end = LocalDate.of(2027, 8, 31))
        assertEquals(AtaProfile.COOK, dated.toPeriod()?.role)
        val school = dated.copy(nature = ServiceNature.SCHOOL).toPeriod()
        assertNull(school?.role)
        assertEquals(ServiceKind.OTHER_SCHOOL, school?.kind)
        assertNull(dated.copy(end = LocalDate.of(2026, 1, 1)).toPeriod())
    }
}
