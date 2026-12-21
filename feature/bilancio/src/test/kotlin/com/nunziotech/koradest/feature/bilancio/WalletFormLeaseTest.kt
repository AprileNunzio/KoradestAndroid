package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.domain.usecase.WalletItem
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.LeaseContractType
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class WalletFormLeaseTest {

    private val today = LocalDate.of(2026, 12, 21)

    private fun blank() = WalletForm.blank("l", FormKind.LEASE, FamilyPlan(), today)
        .with(Field.NAME, "Casa")
        .with(Field.RENT, "500")

    @Test
    fun contractTypeAndStartFillTheEndDate() {
        val form = blank()
            .with(Field.START_ON, "2026-12-01")
            .with(Field.CONTRACT_TYPE, LeaseContractType.FOUR_PLUS_FOUR.name)
        assertEquals("2030-11-30", form[Field.ENDS_ON])
    }

    @Test
    fun savesContractDetailsOnTheLease() {
        val form = blank()
            .with(Field.START_ON, "2026-12-01")
            .with(Field.CONTRACT_TYPE, LeaseContractType.THREE_PLUS_TWO.name)
            .with(Field.NOTICE_MONTHS, "4")
            .with(Field.ANNUAL_INCREASE, "0,75")
            .with(Field.DEPOSIT, "1000")
            .with(Field.DEPOSIT_RETURNED, "true")
        val lease = (form.toItem(FamilyPlan(), today) as WalletItem.OfLease).lease
        assertEquals(LocalDate.of(2026, 12, 1), lease.startsOn)
        assertEquals(LeaseContractType.THREE_PLUS_TWO, lease.contractType)
        assertEquals(4, lease.noticeMonths)
        assertEquals(75, lease.annualIncreaseBps)
        assertEquals(true, lease.depositReturned)
        assertEquals(LocalDate.of(2029, 11, 30), lease.endsOn)
    }

    @Test
    fun editingRoundTripsTheNewFields() {
        val lease = (
            blank().with(Field.START_ON, "2026-12-01").with(Field.NOTICE_MONTHS, "3")
                .toItem(FamilyPlan(), today) as WalletItem.OfLease
            ).lease
        val reopened = requireNotNull(WalletForm.of("l", FamilyPlan(leases = listOf(lease))))
        assertEquals("2026-12-01", reopened[Field.START_ON])
        assertEquals("3", reopened[Field.NOTICE_MONTHS])
    }
}
