package com.nunziotech.koradest.module.scoring

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PolisPdfParserTest {

    @Test
    fun extractsServicesWithPerSectionAndInlineProfilesPlusTitles() {
        val text = """
            DOMANDA DI INSERIMENTO GRADUATORIA ATA
            Profilo: Collaboratore Scolastico
            Servizio presso NAIC8AB001 I.C. Garibaldi Dal 01/09/2022 al 30/06/2023 Scuola statale
            Profilo: Assistente Amministrativo
            Dal 01/09/2023 al 31/08/2024 RMIS01200E IIS Da Vinci - Scuola statale
            Supplenza paritaria 10/10/2021 20/12/2021 MIPC00100X Liceo Paritario - Assistente Tecnico
            Titoli culturali dichiarati:
            Certificazione internazionale di alfabetizzazione digitale CIAD conseguita il 15/05/2024
            Corso di Dattilografia 200 ore 10/03/2023
        """.trimIndent()

        val result = PolisPdfParser.parse(text, AtaProfile.SCHOOL_COLLABORATOR, LocalDate.of(2026, 1, 1))
        assertEquals(3, result.services.size)
        val byCode = result.services.associateBy { it.schoolCode }
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, byCode["NAIC8AB001"]?.role)
        assertEquals(SchoolSector.STATE, byCode["NAIC8AB001"]?.sector)
        assertEquals(AtaProfile.ADMINISTRATIVE_ASSISTANT, byCode["RMIS01200E"]?.role)
        assertEquals(AtaProfile.TECHNICAL_ASSISTANT, byCode["MIPC00100X"]?.role)
        assertEquals(SchoolSector.NON_STATE, byCode["MIPC00100X"]?.sector)

        val titleKinds = result.titles.map { it.kind }.toSet()
        assertTrue(TitleKind.DIGITAL_LITERACY in titleKinds)
        assertTrue(TitleKind.TYPING in titleKinds)
    }
}
