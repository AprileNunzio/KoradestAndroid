package com.nunziotech.koradest.module.profile

import com.nunziotech.koradest.core.model.IssueCode
import java.time.LocalDate
import org.junit.Assert.assertTrue
import org.junit.Test

class ProfileComplianceCheckerTest {

    private val today = LocalDate.of(2026, 12, 1)

    @Test
    fun flagsMissingSexAndPastDueDateAndExpiredDocument() {
        val profile = PersonalProfile(
            identity = Identity(firstName = "Maria", lastName = "Rossi", sex = Sex.FEMALE),
            familyCare = FamilyCareStatus(isPregnant = true, expectedDueDate = LocalDate.of(2026, 10, 1)),
            documents = listOf(
                IdentityDocument(
                    id = "d1",
                    type = DocumentType.IDENTITY_CARD,
                    number = "CA12345AA",
                    issuer = "Comune",
                    issuedOn = LocalDate.of(2016, 1, 1),
                    expiresOn = LocalDate.of(2026, 1, 1),
                ),
            ),
        )
        val issues = ProfileComplianceChecker.check(profile, today)
        assertTrue(issues.any { it.code == IssueCode.PREGNANCY_DUE_DATE_PAST })
        assertTrue(issues.any { it.code == IssueCode.DOCUMENT_EXPIRED })

        val missingSex = ProfileComplianceChecker.check(
            PersonalProfile(identity = Identity(firstName = "Luca")),
            today,
        )
        assertTrue(missingSex.any { it.code == IssueCode.SEX_MISSING })
    }
}
