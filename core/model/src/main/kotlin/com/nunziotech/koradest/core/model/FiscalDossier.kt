@file:UseSerializers(LocalDateSerializer::class)

package com.nunziotech.koradest.core.model

import java.time.LocalDate
import kotlinx.serialization.Serializable
import kotlinx.serialization.UseSerializers

@Serializable
enum class ExtraCuSource {
    INPS_NASPI,
    OTHER_EMPLOYMENT,
    SELF_EMPLOYMENT,
    PENSION,
    OTHER,
}

@Serializable
data class ExtraCuRecord(
    val id: String,
    val taxYear: Int,
    val issuerName: String,
    val sourceType: ExtraCuSource = ExtraCuSource.INPS_NASPI,
    val employmentIncomeCents: Long,
    val irpefWithheldCents: Long,
    val regionalSurtaxCents: Long = 0L,
    val municipalSurtaxCents: Long = 0L,
    val integrativeTreatmentCents: Long = 0L,
    val workDays: Int = 0,
)

@Serializable
data class Filed730Record(
    val taxYear: Int,
    val totalIncomeCents: Long,
    val totalDeductionsCents: Long = 0L,
    val outcomeCents: Long,
    val accontoPaidCents: Long = 0L,
    val notes: String = "",
)

@Serializable
data class IseeProfile(
    val valueCents: Long? = null,
    val year: Int? = null,
    val expiresOn: LocalDate? = null,
)

@Serializable
enum class EsperoCompartment {
    GARANZIA,
    CRESCITA,
    DINAMICO,
}

@Serializable
enum class RentContractType {
    FREE_MARKET,
    AGREED_CANON,
    TRANSFERRED_WORKER,
    UNDER_31,
}

@Serializable
data class EsperoProfile(
    val enrolled: Boolean? = null,
    val employeePercentBps: Int = 100,
    val compartment: EsperoCompartment = EsperoCompartment.CRESCITA,
    val hiredAfter2019: Boolean = false,
    val yearsToRetirement: Int = 20,
    val yearsAlreadyParticipated: Int = 0,
    val hiredBefore2001: Boolean = false,
)

@Serializable
enum class ContributionFund(val label: String) {
    PUBBLICO_INPDAP("Dipendenti Pubblici (ex-INPDAP)"),
    PRIVATO_FPLD("Privato Dipendente (FPLD)"),
    GESTIONE_SEPARATA("Gestione Separata INPS"),
    CASSA_PROFESSIONALE("Cassa Professionale (Avvocati, Ingegneri, ecc.)"),
    FIGURATIVI_NASPI("Figurativi (NASpI / Maternità)"),
    RISCATTO_LAUREA("Riscatto Laurea"),
}

@Serializable
data class ContributionPeriod(
    val id: String,
    val startDate: LocalDate,
    val endDate: LocalDate,
    val fund: ContributionFund,
    val weeks: Int,
    val annualGrossCents: Long = 0L,
    val label: String = "",
    val importedFromInpsPdf: Boolean = false,
)

@Serializable
enum class PensionGender {
    FEMALE,
    MALE,
}

@Serializable
data class PensionProfile(
    val gender: PensionGender = PensionGender.FEMALE,
    val startedBefore1996: Boolean = false,
    val manualAccruedMontanteCents: Long? = null,
    val extraPeriods: List<ContributionPeriod> = emptyList(),
    val degreeYearsToRedeem: Int = 0,
)

@Serializable
enum class TfrLiquidationStatus(val label: String) {
    MATURATO("Maturato"),
    IN_ATTESA_INPS("In attesa INPS"),
    LIQUIDATO("Liquidato"),
    IN_ESPERO("Versato in Espero"),
}

@Serializable
data class TfrContractTrack(
    val contractKey: String,
    val status: TfrLiquidationStatus = TfrLiquidationStatus.IN_ATTESA_INPS,
    val note: String = "",
)

@Serializable
enum class SideJobKind(val label: String) {
    NONE("Nessun secondo lavoro"),
    PRIVATE_LESSONS_15("Ripetizioni (Tassa piatta 15%)"),
    FORFETTARIO_PIVA("Libera professione / P.IVA Forfettaria"),
    OCCASIONAL_UNDER_5K("Prestazione occasionale (≤ 5.000 €)"),
    SECOND_EMPLOYMENT_CU("Secondo lavoro / Altra CU"),
}

@Serializable
data class SideIncomeProfile(
    val kind: SideJobKind = SideJobKind.NONE,
    val expectedAnnualGrossCents: Long = 0L,
    val profitabilityCoeffPct: Int = 78,
    val startupFivePercent: Boolean = false,
    val professionalFundRateBps: Int = 1500,
)

@Serializable
data class FiscalDossier(
    val extraCus: List<ExtraCuRecord> = emptyList(),
    val filed730s: List<Filed730Record> = emptyList(),
    val isee: IseeProfile = IseeProfile(),
    val espero: EsperoProfile = EsperoProfile(),
    val rentType: RentContractType = RentContractType.FREE_MARKET,
    val pension: PensionProfile = PensionProfile(),
    val tfrTracks: List<TfrContractTrack> = emptyList(),
    val sideIncome: SideIncomeProfile = SideIncomeProfile(),
)
