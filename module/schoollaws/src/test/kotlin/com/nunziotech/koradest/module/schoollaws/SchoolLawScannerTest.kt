package com.nunziotech.koradest.module.schoollaws

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SchoolLawScannerTest {

    @Test
    fun loadsAllIndependentLawFilesAndBuildsTernaryTree() {
        val docs = SchoolLawScanner.loadBuiltInCatalog()
        assertEquals(57, docs.size)
        val tree = SchoolLawScanner.buildTernaryTree(docs)
        assertEquals(3, tree.size)
        val malattia = SchoolLawScanner.classify(docs.first { it.id.contains("malattia") && !it.id.contains("bambino") })
        assertEquals(LawMacroArea.ASSENZE_E_CONGEDI, malattia.path.macro)
        assertEquals(LawCategory.MALATTIA, malattia.path.category)
        val l104 = SchoolLawScanner.classify(docs.first { it.id.contains("104") })
        assertEquals(LawMacroArea.DIRITTI_E_TUTELE, l104.path.macro)
        assertEquals(LawCategory.LEGGE_104, l104.path.category)
    }

    @Test
    fun bm25SearchRanksRelevantLawAndDetectsContractAmbiguity() {
        val classified = SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify)
        val engine = SchoolLawSearchEngine(classified)

        val ambiguous = engine.search("quanti giorni di malattia comporto ho")
        assertTrue(ambiguous.matches.isNotEmpty())
        assertEquals("ccnl_2019_2021_malattia", ambiguous.matches.first().law.document.id)
        assertTrue(ambiguous.needsClarification)
        assertNotNull(ambiguous.clarifyingQuestion)

        val specific = engine.search("malattia comporto", contractType = "SUPPLENZA_BREVE")
        assertFalse(specific.needsClarification)
        assertEquals("ccnl_2019_2021_malattia", specific.matches.first().law.document.id)
    }

    @Test
    fun filtersByRoleAtaProperly() {
        val classified = SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify)
        val engine = SchoolLawSearchEngine(classified)
        val result = engine.search("18 ore visite permessi", role = "ATA", contractType = "TI")
        assertTrue(result.matches.isNotEmpty())
        assertEquals("ccnl_ata_permessi_retribuiti", result.matches.first().law.document.id)
    }

    @Test
    fun findsNewHighDemandFaqLawsViaAutoIndex() {
        val engine = SchoolLawSearchEngine(SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify))
        assertEquals("visita_fiscale_fasce_orarie", engine.search("orari visita fiscale reperibilità").matches.first().law.document.id)
        assertEquals("naspi_scuola_precari", engine.search("domanda naspi 68 giorni").matches.first().law.document.id)
        assertEquals("carta_del_docente", engine.search("carta docente 500 euro").matches.first().law.document.id)
        assertEquals("congedo_biennale_straordinario", engine.search("congedo biennale straordinario").matches.first().law.document.id)
        assertEquals("mobilita_utilizzazioni_assegnazioni", engine.search("domanda mobilità trasferimento").matches.first().law.document.id)
        assertEquals("part_time_scuola", engine.search("part-time 15 marzo").matches.first().law.document.id)
        assertEquals("tfr_tfs_scuola", engine.search("tempi liquidazione tfr inps").matches.first().law.document.id)
        assertEquals("interpelli_mad_supplenze", engine.search("interpelli mad om 88").matches.first().law.document.id)
        assertEquals("pensioni_riscatto_laurea_scuola", engine.search("riscatto laurea pensione").matches.first().law.document.id)
        assertEquals("orario_ata_straordinario_36_35_ore", engine.search("35 ore turnazione ata").matches.first().law.document.id)
        assertEquals("assemblea_sindacale_10_ore", engine.search("assemblea sindacale 10 ore").matches.first().law.document.id)
        assertEquals("privacy_scuola_gdpr_fotografie", engine.search("gdpr foto social alunni").matches.first().law.document.id)
        assertEquals("donazione_sangue_midollo", engine.search("donazione sangue avis").matches.first().law.document.id)
        assertEquals("incompatibilita_libere_professioni", engine.search("incompatibilità seconda lavoro partita iva").matches.first().law.document.id)
        assertEquals("interdizione_gravidanza_a_rischio", engine.search("gravidanza a rischio interdizione anticipata").matches.first().law.document.id)
        assertEquals("precedenza_scelta_sede_trasferimento_104", engine.search("precedenza 104 scelta sede gps").matches.first().law.document.id)
    }

    @Test
    fun supportsSubRoleSearchAndNewGenitoriLaws() {
        val engine = SchoolLawSearchEngine(SchoolLawScanner.loadBuiltInCatalog().map(SchoolLawScanner::classify))
        val csResult = engine.search("mansioni protette portineria chimici cs", role = "ATA", subRole = "ATA_CS")
        assertTrue(csResult.matches.isNotEmpty())
        assertEquals("mansioni_protette_ata_docenti", csResult.matches.first().law.document.id)
        assertTrue(csResult.matches.first().law.document.rulesByRole.containsKey("ATA_CS"))
    }
}
