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
    /** Positive = refund/credit received; negative = tax debt paid. */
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
    /** Null = auto-detect from NoiPA payslips / delegations. */
    val enrolled: Boolean? = null,
    /** Employee voluntary contribution in basis points (100 = 1%, 200 = 2%). */
    val employeePercentBps: Int = 100,
    val compartment: EsperoCompartment = EsperoCompartment.CRESCITA,
    val hiredAfter2019: Boolean = false,
    val yearsToRetirement: Int = 20,
)

@Serializable
data class FiscalDossier(
    val extraCus: List<ExtraCuRecord> = emptyList(),
    val filed730s: List<Filed730Record> = emptyList(),
    val isee: IseeProfile = IseeProfile(),
    val espero: EsperoProfile = EsperoProfile(),
    val rentType: RentContractType = RentContractType.FREE_MARKET,
)
