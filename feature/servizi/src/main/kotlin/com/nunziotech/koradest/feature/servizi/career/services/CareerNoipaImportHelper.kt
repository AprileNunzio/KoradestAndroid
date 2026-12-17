package com.nunziotech.koradest.feature.servizi.career.services

import com.nunziotech.koradest.core.domain.calc.SchoolContract
import com.nunziotech.koradest.core.domain.calc.SchoolRecords
import com.nunziotech.koradest.core.domain.repository.NoipaRepository
import com.nunziotech.koradest.core.model.ContractDetail
import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.Payslip
import com.nunziotech.koradest.module.schools.Management
import com.nunziotech.koradest.module.schools.School
import com.nunziotech.koradest.module.schools.SchoolCatalog
import com.nunziotech.koradest.module.scoring.NoipaServiceClassifier
import com.nunziotech.koradest.module.scoring.SchoolSector
import com.nunziotech.koradest.module.scoring.ServiceKind
import com.nunziotech.koradest.module.scoring.ServicePeriod
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withTimeoutOrNull

internal object CareerNoipaImportHelper {

    private const val DetailConcurrency = 3
    private const val PerContractTimeoutMillis = 10_000L
    private const val MaxDetailFetch = 25

    suspend fun enrichArchiveForContracts(
        contracts: List<SchoolContract>,
        currentArchive: NoipaArchive,
        noipa: NoipaRepository,
    ): NoipaArchive {
        val knownIds = currentArchive.contractDetails.map { it.contractId }.toSet()
        val missingIds = contracts
            .map { it.detailId }
            .filter { it.isNotBlank() && it !in knownIds }
            .distinct()
            .take(MaxDetailFetch)
        if (missingIds.isEmpty()) return currentArchive
        val semaphore = Semaphore(DetailConcurrency)
        coroutineScope {
            missingIds.map { contractId ->
                async {
                    semaphore.withPermit {
                        withTimeoutOrNull(PerContractTimeoutMillis) {
                            noipa.contractDetail(contractId)
                        }
                    }
                }
            }.awaitAll()
        }
        return withTimeoutOrNull(2_000L) { noipa.observeArchive().first() } ?: currentArchive
    }

    fun buildImportedPeriods(
        contracts: List<SchoolContract>,
        archive: NoipaArchive,
        profileQualification: String,
        payslips: List<Payslip>,
        catalog: SchoolCatalog,
    ): List<ServicePeriod> {
        val detailsById = archive.contractDetails.associateBy { it.contractId }
        return contracts.map { contract ->
            val detail = detailsById[contract.detailId]
            val school: School? = catalog.byCode(contract.schoolCode)
            val hours = parseHours(detail?.actualHours.orEmpty(), contract.weeklyHours)
                ?.takeIf { it in 1..ServicePeriod.FullTimeHours } ?: ServicePeriod.FullTimeHours
            val fullHours = parseHours(detail?.ordinaryChairHours.orEmpty(), "")
                ?.takeIf { it in hours..48 } ?: ServicePeriod.FullTimeHours
            val classified = NoipaServiceClassifier.classifyContractOrNull(
                start = contract.start,
                end = contract.end,
                schoolCode = contract.schoolCode,
                contractKind = contract.kind,
                archive = archive,
                rawCells = contract.rawCells,
                profileQualification = profileQualification,
                payslips = payslips,
                detailId = contract.detailId,
            )
            ServicePeriod(
                id = "noipa:${contract.start}:${contract.end}",
                kind = classified?.kind ?: ServiceKind.UNCLASSIFIED,
                role = classified?.role,
                sector = if (school?.management == Management.PRIVATE_EQUALIZED) {
                    SchoolSector.NON_STATE
                } else {
                    SchoolSector.STATE
                },
                start = contract.start,
                end = contract.end,
                schoolCode = school?.code.orEmpty(),
                schoolName = school?.name ?: contract.schoolCode,
                contract = NoipaServiceClassifier.contractType(contract.kind, contract.end),
                weeklyHours = hours,
                fullHours = fullHours,
                protocol = detail?.protocolNumber.orEmpty(),
                signedOn = detail?.contractDate,
                notes = contract.kind.take(200),
                teachingClassCode = classified?.teachingClassCode.orEmpty(),
            )
        }
    }

    suspend fun reclassifyUnclassified(
        services: List<ServicePeriod>,
        currentArchive: NoipaArchive,
        profileQualification: String,
        payslips: List<Payslip>,
        noipa: NoipaRepository,
    ): List<ServicePeriod> {
        val unclassified = services.filter { !it.isClassified }
        if (unclassified.isEmpty()) return emptyList()
        val allContracts = SchoolRecords.contracts(currentArchive.school)
        val matchingContracts = unclassified.mapNotNull { period ->
            allContracts.firstOrNull { it.start == period.start && it.end == period.end }
        }
        val enrichedArchive = enrichArchiveForContracts(matchingContracts, currentArchive, noipa)
        val detailsById = enrichedArchive.contractDetails.associateBy { it.contractId }
        return unclassified.mapNotNull { period ->
            val matched = allContracts.firstOrNull { it.start == period.start && it.end == period.end }
            val detail: ContractDetail? = matched?.detailId?.let(detailsById::get)
            val classified = NoipaServiceClassifier.classifyContractOrNull(
                start = period.start,
                end = period.end,
                schoolCode = period.schoolCode.ifBlank { matched?.schoolCode.orEmpty() },
                contractKind = matched?.kind ?: period.notes,
                archive = enrichedArchive,
                rawCells = matched?.rawCells.orEmpty(),
                profileQualification = profileQualification,
                payslips = payslips,
                detailId = matched?.detailId.orEmpty(),
            ) ?: return@mapNotNull null
            period.copy(
                kind = classified.kind,
                role = classified.role,
                teachingClassCode = classified.teachingClassCode.ifBlank { period.teachingClassCode },
                protocol = period.protocol.ifBlank { detail?.protocolNumber.orEmpty() },
                signedOn = period.signedOn ?: detail?.contractDate,
            )
        }
    }

    private fun parseHours(primary: String, fallback: String): Int? =
        primary.substringBefore(':').trim().toIntOrNull()
            ?: fallback.substringBefore(':').trim().toIntOrNull()
}
