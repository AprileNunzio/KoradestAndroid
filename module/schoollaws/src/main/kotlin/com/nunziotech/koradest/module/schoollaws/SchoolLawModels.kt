package com.nunziotech.koradest.module.schoollaws

import kotlinx.serialization.Serializable

/** Level 1 of the ternary tree: Macro-area normativa. */
@Serializable
enum class LawMacroArea(val label: String) {
    ASSENZE_E_CONGEDI("Assenze e congedi"),
    CONTRATTO_E_RETRIBUZIONE("Contratto e retribuzione"),
    DIRITTI_E_TUTELE("Diritti e tutele"),
}

/** Level 2 of the ternary tree: Categoria specifica. */
@Serializable
enum class LawCategory(val label: String, val macro: LawMacroArea) {
    MALATTIA("Malattia e comporto", LawMacroArea.ASSENZE_E_CONGEDI),
    FERIE("Ferie e festività", LawMacroArea.ASSENZE_E_CONGEDI),
    PERMESSI("Permessi e congedi", LawMacroArea.ASSENZE_E_CONGEDI),
    STIPENDIO("Stipendio e arretrati", LawMacroArea.CONTRATTO_E_RETRIBUZIONE),
    RECLUTAMENTO("Reclutamento e supplenze", LawMacroArea.CONTRATTO_E_RETRIBUZIONE),
    CARRIERA("Carriera e ricostruzione", LawMacroArea.CONTRATTO_E_RETRIBUZIONE),
    LEGGE_104("Legge 104 e disabilità", LawMacroArea.DIRITTI_E_TUTELE),
    MATERNITA("Maternità e genitorialità", LawMacroArea.DIRITTI_E_TUTELE),
    SICUREZZA("Sicurezza e tutele", LawMacroArea.DIRITTI_E_TUTELE),
}

enum class SchoolSubRole(
    val code: String,
    val label: String,
    val macroRole: String,
) {
    DOCENTE_INFANZIA_PRIMARIA("DOCENTE_INFANZIA_PRIMARIA", "Doc. Infanzia/Primaria", "DOCENTE"),
    DOCENTE_SOSTEGNO("DOCENTE_SOSTEGNO", "Doc. Sostegno", "DOCENTE"),
    DOCENTE_SECONDARIA("DOCENTE_SECONDARIA", "Doc. Secondaria", "DOCENTE"),
    ATA_CS("ATA_CS", "Collaboratore Scolastico (CS)", "ATA"),
    ATA_AA("ATA_AA", "Assistente Amministrativo (AA)", "ATA"),
    ATA_AT("ATA_AT", "Assistente Tecnico (AT)", "ATA"),
    DSGA("DSGA", "DSGA / EQ", "ATA"),
}

/** Structured Q&A embedded inside each independent law file for instant grounded retrieval. */
@Serializable
data class LawQaItem(
    val question: String,
    val answer: String,
    val appliesToContract: String = "",
)

/** Ternary path locating every independent law file precisely inside the catalog. */
@Serializable
data class TernaryLawPath(
    val macro: LawMacroArea,
    val category: LawCategory,
    val topic: String,
)

/** Independent, self-contained schema: 1 JSON file = 1 law/article with full CCNL/ARAN details. */
@Serializable
data class SchoolLawDocument(
    val id: String,
    val title: String,
    val source: String,
    val article: String = "",
    val aranReference: String = "",
    val year: Int,
    val lastVerifiedYear: Int = 2026,
    val summary: String,
    val formula: String = "",
    val appliesTo: List<String> = listOf("DOCENTE", "ATA"),
    val contractTypes: List<String> = listOf("TI", "TD_30_06", "TD_31_08", "SUPPLENZA_BREVE"),
    val rulesByContract: Map<String, String> = emptyMap(),
    val rulesByRole: Map<String, String> = emptyMap(),
    val clarifyingQuestion: String = "",
    val practicalAdvice: List<String> = emptyList(),
    val procedureSteps: List<String> = emptyList(),
    val sanctionsOrDeadlines: String = "",
    val qa: List<LawQaItem> = emptyList(),
    val keywords: List<String> = emptyList(),
    val effective: Boolean = true,
)

/** Result of scanning an independent law file and assigning its ternary tree position. */
data class ClassifiedLaw(
    val document: SchoolLawDocument,
    val path: TernaryLawPath,
    val confidence: Int,
)

data class RankedLawMatch(
    val law: ClassifiedLaw,
    val score: Double,
    val matchedQa: LawQaItem? = null,
)

data class SchoolLawSearchResult(
    val matches: List<RankedLawMatch>,
    val needsClarification: Boolean,
    val clarifyingQuestion: String?,
)

data class SchoolLawTreeNode(
    val macro: LawMacroArea,
    val categories: Map<LawCategory, List<ClassifiedLaw>>,
)
