package com.nunziotech.koradest.feature.bilancio

import com.nunziotech.koradest.core.domain.usecase.WalletItem
import com.nunziotech.koradest.core.model.FamilyPlan
import com.nunziotech.koradest.core.model.LeaseContractType
import com.nunziotech.koradest.core.model.LeaseDepositStatus
import com.nunziotech.koradest.core.model.LeasePaymentMethod
import com.nunziotech.koradest.core.model.LeaseRole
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
            .with(Field.DEPOSIT_STATUS, LeaseDepositStatus.RETURNED.name)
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

    @Test
    fun leaseWizardHasFiveStepsAndRoundTripsExtendedFields() {
        val form = blank()
            .with(Field.ADDRESS, "Via Roma 10")
            .with(Field.LEASE_ROLE, LeaseRole.LANDLORD.name)
            .with(Field.PAYMENT_METHOD, LeasePaymentMethod.DIRECT_DEBIT.name)
            .with(Field.EXPECTED_ADJUSTMENT, "240")
            .with(Field.DEPOSIT, "1000")
            .with(Field.DEPOSIT_STATUS, LeaseDepositStatus.DUE_BACK.name)
            .with(Field.DEPOSIT_DUE_ON, "2027-01-31")
            .with(Field.FLAT_TAX_RATE, "21")
            .with(Field.SHARED_WITH_MEMBERS, "true")
            .with(Field.REMINDER_DAYS, "7")
        assertEquals(5, form.leaseSteps.size)
        val lease = (form.toItem(FamilyPlan(), today) as WalletItem.OfLease).lease
        assertEquals("Via Roma 10", lease.address)
        assertEquals(LeaseRole.LANDLORD, lease.role)
        assertEquals(LeasePaymentMethod.DIRECT_DEBIT, lease.paymentMethod)
        assertEquals(24_000L, lease.expectedAdjustmentCents)
        assertEquals(LeaseDepositStatus.DUE_BACK, lease.effectiveDepositStatus)
        assertEquals(LocalDate.of(2027, 1, 31), lease.depositDueOn)
        assertEquals(2_100, lease.flatTaxBps)
        assertEquals(true, lease.sharedWithMembers)
        assertEquals(7, lease.reminderDaysBefore)

        val reopened = requireNotNull(WalletForm.of("l", FamilyPlan(leases = listOf(lease))))
        assertEquals("Via Roma 10", reopened[Field.ADDRESS])
        assertEquals(LeaseDepositStatus.DUE_BACK.name, reopened[Field.DEPOSIT_STATUS])
        assertEquals("21", reopened[Field.FLAT_TAX_RATE])
    }
}
