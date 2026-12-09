package com.nunziotech.koradest.module.scoring

import com.nunziotech.koradest.core.model.NoipaArchive
import com.nunziotech.koradest.core.model.NoipaField
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import com.nunziotech.koradest.core.model.PaymentDetail
import com.nunziotech.koradest.core.model.PaymentReference
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NoipaServiceClassifierTest {

    @Test
    fun recognisesFullNamesAbbreviationsAndCodes() {
        assertEquals(
            ClassifiedService(ServiceKind.PROFILE_SPECIFIC, AtaProfile.ADMINISTRATIVE_ASSISTANT),
            NoipaServiceClassifier.classifyText("ASS. AMM.VO AREA B"),
        )
        assertEquals(
            ClassifiedService(ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_COLLABORATOR),
            NoipaServiceClassifier.classifyText("COLL. SCOL. TEMPO DETERMINATO"),
        )
        assertEquals(
            ClassifiedService(ServiceKind.PROFILE_SPECIFIC, AtaProfile.TECHNICAL_ASSISTANT),
            NoipaServiceClassifier.classifyText("AT - Assistente laboratorio"),
        )
        assertEquals(
            ClassifiedService(ServiceKind.PROFILE_SPECIFIC, AtaProfile.SCHOOL_OPERATOR),
            NoipaServiceClassifier.classifyText("Profilo OS"),
        )
        assertEquals(
            ClassifiedService(ServiceKind.OTHER_SCHOOL, null),
            NoipaServiceClassifier.classifyText("DOCENTE SCUOLA SECONDARIA"),
        )
        assertNull(NoipaServiceClassifier.classifyText("Supplenza breve"))
    }

    @Test
    fun resolvesDifferentProfilesPerContractByDateOverlap() {
        val archive = NoipaArchive(
            records = listOf(
                NoipaRecord(
                    NoipaRecordKind.EMPLOYMENT,
                    "MIM",
                    listOf(
                        NoipaField(NoipaFieldKey.QUALIFICATION, "COLLABORATORE SCOLASTICO"),
                        NoipaField(NoipaFieldKey.START_DATE, "01/09/2023"),
                        NoipaField(NoipaFieldKey.END_DATE, "30/06/2024"),
                    ),
                ),
                NoipaRecord(
                    NoipaRecordKind.EMPLOYMENT,
                    "MIM",
                    listOf(
                        NoipaField(NoipaFieldKey.QUALIFICATION, "ASSISTENTE AMMINISTRATIVO"),
                        NoipaField(NoipaFieldKey.START_DATE, "01/09/2024"),
                        NoipaField(NoipaFieldKey.END_DATE, "31/08/2025"),
                    ),
                ),
            ),
        )
        val first = NoipaServiceClassifier.classifyContract(
            start = LocalDate.of(2023, 10, 1),
            end = LocalDate.of(2024, 6, 30),
            schoolCode = "ABCD000001",
            contractKind = "Supplenza fino al termine delle lezioni",
            archive = archive,
            profileQualification = "ASSISTENTE AMMINISTRATIVO",
            fallback = AtaProfile.ADMINISTRATIVE_ASSISTANT,
        )
        val second = NoipaServiceClassifier.classifyContract(
            start = LocalDate.of(2024, 9, 1),
            end = LocalDate.of(2025, 8, 31),
            schoolCode = "ABCD000002",
            contractKind = "Supplenza annuale",
            archive = archive,
            profileQualification = "ASSISTENTE AMMINISTRATIVO",
            fallback = AtaProfile.SCHOOL_COLLABORATOR,
        )
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, first.role)
        assertEquals(AtaProfile.ADMINISTRATIVE_ASSISTANT, second.role)
    }

    @Test
    fun fallsBackToPaymentContractsWhenEmploymentDatesAreMissing() {
        val archive = NoipaArchive(
            payments = listOf(
                PaymentDetail(
                    reference = PaymentReference("1", "202511", "0"),
                    netCents = 120_000L,
                    irpefCents = null,
                    payableOn = null,
                    collectedOn = null,
                    orderNumber = "",
                    officeCode = "",
                    method = "",
                    bank = "",
                    branch = "",
                    accountLastFour = "",
                    receipt = "",
                    contracts = listOf(listOf("ABCD00000E", "01/11/2025", "30/11/2025", "ASSISTENTE TECNICO")),
                ),
            ),
        )
        val resolved = NoipaServiceClassifier.classifyContract(
            start = LocalDate.of(2025, 11, 1),
            end = LocalDate.of(2025, 11, 30),
            schoolCode = "ABCD00000E",
            contractKind = "Supplenza breve",
            archive = archive,
            profileQualification = "",
            fallback = AtaProfile.SCHOOL_COLLABORATOR,
        )
        assertEquals(AtaProfile.TECHNICAL_ASSISTANT, resolved.role)
    }

    @Test
    fun classifyContractOrNullReturnsNullWhenUnknownAndRecognizesTeacherCodes() {
        val unknown = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2025, 10, 1),
            end = LocalDate.of(2025, 10, 31),
            schoolCode = "RMIC800001",
            contractKind = "N11 - Supplenza breve",
            archive = NoipaArchive(),
        )
        assertEquals(null, unknown)

        val teacher = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2025, 10, 1),
            end = LocalDate.of(2026, 6, 30),
            schoolCode = "RMIS001001",
            contractKind = "Contratto A046 Sostegno",
            archive = NoipaArchive(),
        )
        assertEquals(ServiceKind.OTHER_SCHOOL, teacher?.kind)
        assertEquals(null, teacher?.role)

        val unclassified = ServicePeriod(
            id = "u1",
            kind = ServiceKind.UNCLASSIFIED,
            role = null,
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
        )
        val result = CareerEngine.score(
            AtaProfile.SCHOOL_COLLABORATOR,
            ScoringProfile(services = listOf(unclassified)),
            LocalDate.of(2026, 6, 30),
            emptyList(),
        )
        assertEquals(0, result.totalMilli)
    }

    @Test
    fun recognizesSidiCodesRawCellsRpdPayslipsAndConsistentProfile() {
        assertEquals(
            AtaProfile.SCHOOL_COLLABORATOR,
            NoipaServiceClassifier.classifyText("KA01 AREA DEI COLLABORATORI")?.role,
        )
        assertEquals(
            AtaProfile.ADMINISTRATIVE_ASSISTANT,
            NoipaServiceClassifier.classifyText("KB01")?.role,
        )
        val fromCells = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            schoolCode = "RMIC800001",
            contractKind = "Supplenza breve",
            archive = NoipaArchive(),
            rawCells = listOf("N11", "KB02", "01/09/2025", "30/06/2026", "36:00"),
        )
        assertEquals(AtaProfile.TECHNICAL_ASSISTANT, fromCells?.role)

        val teacherClass = NoipaServiceClassifier.classifyText("Contratto AB24 Lingua Inglese")
        assertEquals(ServiceKind.OTHER_SCHOOL, teacherClass?.kind)
        assertEquals("AB24", teacherClass?.teachingClassCode)

        val rpdPayslip = com.nunziotech.koradest.core.model.Payslip(
            id = "p1",
            indexName = "p1",
            referenceMonth = java.time.YearMonth.of(2025, 11),
            netCents = 150_000L,
            grossCents = 190_000L,
            deductionsCents = 40_000L,
            issueType = "Ordinaria",
            administration = "MIM",
            producedOn = LocalDate.of(2025, 11, 15),
            payableOn = LocalDate.of(2025, 11, 23),
            earnings = listOf(com.nunziotech.koradest.core.model.PayslipLine("010", "Retribuzione Prof. Docenti RPD", 17_450L)),
            deductions = emptyList(),
            pdfStored = false,
        )
        val fromRpd = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2025, 10, 1),
            end = LocalDate.of(2025, 12, 20),
            schoolCode = "RMIS001001",
            contractKind = "Supplenza breve",
            archive = NoipaArchive(),
            payslips = listOf(rpdPayslip),
        )
        assertEquals(ServiceKind.OTHER_SCHOOL, fromRpd?.kind)

        val fromProfile = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2025, 10, 1),
            end = LocalDate.of(2025, 11, 30),
            schoolCode = "RMIC800001",
            contractKind = "Supplenza breve",
            archive = NoipaArchive(),
            profileQualification = "COLLABORATORE SCOLASTICO",
        )
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, fromProfile?.role)
    }

    @Test
    fun resolvesPerContractProfileFromSidiContractDetails() {
        val archive = NoipaArchive(
            contractDetails = listOf(
                com.nunziotech.koradest.core.model.ContractDetail(
                    contractId = "101",
                    contractCode = "C101",
                    sidiServiceCode = "KB01",
                    startDate = LocalDate.of(2024, 9, 1),
                    endDate = LocalDate.of(2025, 6, 30),
                ),
                com.nunziotech.koradest.core.model.ContractDetail(
                    contractId = "102",
                    contractCode = "C102",
                    sidiServiceCode = "KA01",
                    startDate = LocalDate.of(2025, 9, 1),
                    endDate = LocalDate.of(2026, 6, 30),
                ),
                com.nunziotech.koradest.core.model.ContractDetail(
                    contractId = "103",
                    contractCode = "C103",
                    sidiServiceCode = "A028",
                    supportFlag = "S",
                    ordinaryChairHours = "18:00",
                    startDate = LocalDate.of(2023, 9, 1),
                    endDate = LocalDate.of(2024, 6, 30),
                ),
            ),
        )
        val first = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2024, 9, 1),
            end = LocalDate.of(2025, 6, 30),
            schoolCode = "RMIC800001",
            contractKind = "Supplenza breve",
            archive = archive,
            detailId = "101",
        )
        val second = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2025, 9, 1),
            end = LocalDate.of(2026, 6, 30),
            schoolCode = "RMIC800002",
            contractKind = "Supplenza breve",
            archive = archive,
            detailId = "102",
        )
        val third = NoipaServiceClassifier.classifyContractOrNull(
            start = LocalDate.of(2023, 9, 1),
            end = LocalDate.of(2024, 6, 30),
            schoolCode = "RMIC800003",
            contractKind = "Supplenza annuale",
            archive = archive,
            detailId = "103",
        )
        assertEquals(AtaProfile.ADMINISTRATIVE_ASSISTANT, first?.role)
        assertEquals(AtaProfile.SCHOOL_COLLABORATOR, second?.role)
        assertEquals(ServiceKind.OTHER_SCHOOL, third?.kind)
        assertEquals("A028", third?.teachingClassCode)
    }
}
