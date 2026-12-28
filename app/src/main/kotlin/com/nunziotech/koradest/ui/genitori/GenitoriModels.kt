package com.nunziotech.koradest.ui.genitori

import kotlinx.serialization.Serializable

enum class ParentRole(val label: String) {
    MOTHER("Mamma"),
    FATHER("Papà"),
    BOTH("Entrambi"),
}

enum class SchoolStaffRole(val label: String, val shortLabel: String) {
    ATA_CS("Collaboratore Scolastico (CS)", "CS (ATA)"),
    ATA_AA("Assistente Amministrativo (AA)", "AA (ATA)"),
    ATA_AT("Assistente Tecnico (AT)", "AT (ATA)"),
    DOCENTE_INFANZIA_PRIMARIA("Docente Infanzia / Primaria", "Doc. Infanzia/Primaria"),
    DOCENTE_SOSTEGNO("Docente di Sostegno", "Doc. Sostegno"),
    DOCENTE_SECONDARIA("Docente Secondaria", "Doc. Secondaria"),
}

enum class SchoolContractKind(val code: String, val label: String) {
    TI("TI", "Tempo Indeterminato"),
    TD_31_08("TD_31_08", "Sup. annuale 31/08"),
    TD_30_06("TD_30_06", "Sup. termine attività 30/06"),
    SUPPLENZA_BREVE("SUPPLENZA_BREVE", "Supplenza breve / saltuaria"),
}

enum class JourneyMode(val label: String) {
    PREGNANCY("In attesa (Gravidanza)"),
    POST_BIRTH("Bimbo già nato"),
}

enum class MaternityFormula(val label: String, val beforeMonths: Int, val afterMonths: Int, val note: String) {
    TWO_PLUS_THREE("2 + 3 (Standard)", 2, 3, "2 mesi prima della DPP + 3 mesi dopo il parto"),
    ONE_PLUS_FOUR("1 + 4 (Flessibile)", 1, 4, "1 mese prima + 4 mesi dopo (richiede certificato medico al 7° mese)"),
    ZERO_PLUS_FIVE("0 + 5 (Tutto dopo)", 0, 5, "5 mesi dopo il parto (richiede attestazione medica fino all'8° mese)"),
}

@Serializable
data class GenitoriNote(
    val id: String,
    val dateIso: String,
    val title: String,
    val body: String,
    val tag: String = "",
)

@Serializable
data class ChildRecord(
    val id: String,
    val name: String,
    val birthDateIso: String? = null,
    val isExpecting: Boolean = false,
    val hasDisability: Boolean = false,
    val attendsNursery: Boolean = false,
)

@Serializable
enum class CoupleLeaveKind(val label: String) {
    MATERNITA_OBBLIGATORIA("Maternità Obbligatoria (5 mesi)"),
    PATERNITA_OBBLIGATORIA("Paternità Obbligatoria (10 gg 100%)"),
    CONGEDO_PARENTALE("Congedo Parentale (100%/80%/30%)"),
    MALATTIA_BAMBINO_0_3("Malattia Bambino 0–3 anni (30 gg 100%)"),
    MALATTIA_BAMBINO_3_8("Malattia Bambino 3–8 anni (5 gg/anno)"),
}

@Serializable
data class CoupleLeaveEntry(
    val id: String,
    val parent: ParentRole,
    val kind: CoupleLeaveKind,
    val startDateIso: String,
    val endDateIso: String,
    val days: Int,
    val notes: String = "",
    val syncedAbsenceId: String? = null,
)

@Serializable
data class GenitoriProfileState(
    val journeyMode: JourneyMode = JourneyMode.PREGNANCY,
    val dueDateIso: String? = null,
    val birthDateIso: String? = null,
    val childName: String = "",
    val applicantFullName: String = "",
    val schoolName: String = "",
    val parentRole: ParentRole = ParentRole.BOTH,
    val staffRole: SchoolStaffRole = SchoolStaffRole.ATA_CS,
    val contractKind: SchoolContractKind = SchoolContractKind.TI,
    val maternityFormula: MaternityFormula = MaternityFormula.TWO_PLUS_THREE,
    val highRiskPregnancy: Boolean = false,
    val useAutoProfile: Boolean = true,
    val isOutOfRegion: Boolean = false,
    val regionName: String = "Italia (Generale)",
    val children: List<ChildRecord> = emptyList(),
    val coupleLeaves: List<CoupleLeaveEntry> = emptyList(),
    val completedChecklistIds: Set<String> = emptySet(),
    val kickCountToday: Int = 0,
    val kickDateIso: String? = null,
    val usedFullPayParentalDaysMom: Int = 0,
    val usedFullPayParentalDaysDad: Int = 0,
    val used80ParentalDays: Int = 0,
    val usedPaternityDays: Int = 0,
    val usedChildSickDays100: Int = 0,
    val autoSyncEnabled: Boolean = true,
    val notes: List<GenitoriNote> = emptyList(),
)

data class PregnancyWeekInfo(
    val week: Int,
    val trimester: Int,
    val sizeComparison: String,
    val lengthLabel: String,
    val weightLabel: String,
    val babyDevelopment: String,
    val motherChanges: String,
    val fatherTips: String,
    val medicalHint: String,
)

data class BabyGrowthStage(
    val id: String,
    val ageRange: String,
    val title: String,
    val growthHighlights: String,
    val rightsHighlights: String,
    val pediatricAndInps: String,
)

enum class RightCategory(val label: String) {
    MATERNITA("Maternità"),
    PATERNITA("Paternità"),
    CONGEDO_PARENTALE("Congedo Parentale"),
    ALLATTAMENTO("Allattamento"),
    MALATTIA_FIGLIO("Malattia Figlio"),
    ECONOMIA_INPS("Bonus & INPS"),
    SCUOLA_CARRIERA("Scuola & Mobilità"),
}

data class ParentalRightItem(
    val id: String,
    val title: String,
    val category: RightCategory,
    val targetParent: ParentRole,
    val sourceTag: String,
    val payBadge: String,
    val summary: String,
    val contractRules: Map<SchoolContractKind, String>,
    val aranInpsUpdates: String,
    val practicalSteps: List<String>,
    val koraPrompt: String,
)

data class WorkProtectionRule(
    val profile: SchoolStaffRole,
    val headline: String,
    val forbiddenTasks: List<String>,
    val adaptedTasks: List<String>,
    val activeRights: List<String>,
    val postPartumExtensionNote: String,
    val legalReference: String,
)

data class ParentComparisonRow(
    val topic: String,
    val motherRule: String,
    val fatherRule: String,
    val sharedNote: String,
    val legalRef: String,
)

data class RequestTemplate(
    val id: String,
    val title: String,
    val recipient: String,
    val targetParent: ParentRole,
    val legalBasis: String,
    val subject: String,
    val bodyTemplate: String,
    val requiredAttachments: List<String>,
)

enum class ChecklistPhase(val label: String) {
    TRIMESTER_1("1° Trimestre (1–13 sett.)"),
    TRIMESTER_2("2° Trimestre (14–27 sett.)"),
    TRIMESTER_3("3° Trimestre (28–40 sett.)"),
    BIRTH("Nascita & Primi giorni"),
    FIRST_YEAR("Primo Anno & Rientro a Scuola"),
}

data class ChecklistStep(
    val id: String,
    val phase: ChecklistPhase,
    val title: String,
    val subtitle: String,
    val who: ParentRole,
    val deadlineHint: String,
)
