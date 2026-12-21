package com.nunziotech.koradest.module.schoollaws

import kotlinx.serialization.json.Json

/**
 * Automatic scanner & classifier: reads independent law JSON files and places each one
 * in the exact ternary tree branch (Macro-area -> Category -> Topic).
 */
object SchoolLawScanner {

    private val parser = Json { ignoreUnknownKeys = true }

    private val categoryRules: List<Pair<LawCategory, List<String>>> = listOf(
        LawCategory.LEGGE_104 to listOf("104", "disabilit", "caregiver", "handicap"),
        LawCategory.MATERNITA to listOf("maternit", "paternit", "parental", "gravidanz"),
        LawCategory.MALATTIA to listOf("malatti", "comporto", "visita fiscale", "infortun", "decurtaz"),
        LawCategory.FERIE to listOf("ferie", "festivit", "riposo annuale"),
        LawCategory.PERMESSI to listOf("permess", "lutto", "studio", "congedo"),
        LawCategory.STIPENDIO to listOf("stipendi", "retribuzion", "arretrat", "scatto", "tfr"),
        LawCategory.RECLUTAMENTO to listOf("supplenz", "gps", "graduatori", "incaric", "nomina"),
        LawCategory.CARRIERA to listOf("ricostruzione", "carriera", "anzianit", "ruolo", "anno di prova"),
        LawCategory.SICUREZZA to listOf("sicurezz", "d.lgs 81", "sorveglianza sanitaria", "tutela"),
    )

    fun parse(jsonText: String): SchoolLawDocument = parser.decodeFromString(jsonText)

    fun classify(document: SchoolLawDocument): ClassifiedLaw {
        val haystack = buildString {
            append(document.title).append(' ')
            append(document.source).append(' ')
            append(document.summary).append(' ')
            append(document.keywords.joinToString(" "))
        }.lowercase()

        val best = categoryRules
            .map { (cat, words) -> cat to words.count { haystack.contains(it) } }
            .maxByOrNull { it.second }

        val category = if (best != null && best.second > 0) best.first else LawCategory.PERMESSI
        val confidence = if (best != null && best.second > 0) (best.second * 35).coerceAtMost(100) else 25
        val topic = document.keywords.firstOrNull()?.replaceFirstChar { it.titlecase() }
            ?: category.label
        return ClassifiedLaw(
            document = document,
            path = TernaryLawPath(category.macro, category, topic),
            confidence = confidence,
        )
    }

    fun buildTernaryTree(documents: List<SchoolLawDocument>): List<SchoolLawTreeNode> {
        val classified = documents.map(::classify)
        return LawMacroArea.entries.mapNotNull { macro ->
            val inMacro = classified.filter { it.path.macro == macro }
            if (inMacro.isEmpty()) null else SchoolLawTreeNode(macro, inMacro.groupBy { it.path.category })
        }
    }

    /** Built-in catalog loaded from independent single-law JSON files under resources/laws/. */
    fun loadBuiltInCatalog(): List<SchoolLawDocument> {
        val files = listOf(
            "laws/ccnl_2019_2021_malattia.json",
            "laws/d_lgs_297_1994_ferie.json",
            "laws/ccnl_ata_ferie_recuperi.json",
            "laws/legge_104_1992_permessi.json",
            "laws/ccnl_permessi_retribuiti_docenti.json",
            "laws/ccnl_ata_permessi_retribuiti.json",
            "laws/d_lgs_151_2001_maternita_parentale.json",
            "laws/om_88_2024_supplenze_gps_sanzioni.json",
            "laws/ccnl_dsu_permessi_studio_150_ore.json",
            "laws/ccnl_permessi_brevi_recupero.json",
            "laws/ccnl_malattia_bambino.json",
            "laws/d_lgs_297_1994_ricostruzione_carriera.json",
            "laws/ccnl_2019_2021_scatti_rpd_cia.json",
            "laws/ccnl_infortunio_sul_lavoro.json",
            "laws/ccnl_aspettativa_famiglia_motivi.json",
            "laws/d_lgs_81_2008_sicurezza_scuola.json",
        )
        return files.mapNotNull { path ->
            SchoolLawScanner::class.java.classLoader?.getResourceAsStream(path)
                ?.bufferedReader()
                ?.use { parse(it.readText()) }
        }
    }
}
