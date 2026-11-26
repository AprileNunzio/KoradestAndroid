package com.nunziotech.koradest.feature.servizi

import com.nunziotech.koradest.core.model.Outcome
import com.nunziotech.koradest.module.schools.CatalogLoader
import com.nunziotech.koradest.module.schools.bundledOrEmpty
import com.nunziotech.koradest.module.scoring.AtaProfile
import com.nunziotech.koradest.module.scoring.CultureItem
import com.nunziotech.koradest.module.scoring.DefaultScoringApi
import com.nunziotech.koradest.module.scoring.GradeFraction
import com.nunziotech.koradest.module.scoring.ScoringProfile
import com.nunziotech.koradest.module.scoring.ScoringStore
import java.time.Clock
import java.time.LocalDate
import java.time.ZoneOffset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private class MemoryStore : ScoringStore {
    val state = MutableStateFlow<ScoringProfile?>(null)
    override fun observe(): Flow<ScoringProfile?> = state
    override suspend fun write(profile: ScoringProfile): Outcome<Unit> {
        state.value = profile
        return Outcome.Success(Unit)
    }
    override suspend fun erase(): Outcome<Unit> {
        state.value = null
        return Outcome.Success(Unit)
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class ServiziTest {
    private val clock = Clock.fixed(LocalDate.of(2027, 3, 1).atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC)

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel() = ServiziViewModel(DefaultScoringApi(MemoryStore(), clock), CatalogLoader.bundledOrEmpty(), clock)

    @Test
    fun gradeParserHandlesDecimalsAndRejectsGarbage() {
        assertEquals(GradeFraction(745, 1000), GradeParser.parse("7,45", 10))
        assertEquals(GradeFraction(8500, 10000), GradeParser.parse("85", 100))
        assertNull(GradeParser.parse("abc", 10))
        assertNull(GradeParser.parse("7,455", 10))
        assertEquals("7,45", GradeParser.format(GradeFraction(745, 1000), 10))
        assertEquals("", GradeParser.format(null, 10))
    }

    @Test
    fun pointsAreFormattedWithTwoDecimals() {
        assertEquals("6,00", PointsFormatter.format(6000))
        assertEquals("0,25", PointsFormatter.format(250))
        assertEquals("7,17", PointsFormatter.format(7170))
    }

    @Test
    fun cultureToggleUpdatesScore() {
        val vm = viewModel()
        vm.onEvent(ServiziEvent.CultureToggled(CultureItem.DIGITAL_CERTIFICATION))
        assertEquals(250, vm.state.value.result?.totalMilli)
        vm.onEvent(ServiziEvent.CultureToggled(CultureItem.DIGITAL_CERTIFICATION))
        assertEquals(0, vm.state.value.result?.totalMilli)
    }

    @Test
    fun invalidGradeIsFlaggedAndValidGradeIsSaved() {
        val vm = viewModel()
        vm.onEvent(ServiziEvent.GradeTextChanged("4"))
        vm.onEvent(ServiziEvent.SaveGrade)
        assertTrue(vm.state.value.gradeInvalid)
        vm.onEvent(ServiziEvent.GradeTextChanged("8"))
        vm.onEvent(ServiziEvent.SaveGrade)
        assertEquals(8000, vm.state.value.result?.totalMilli)
    }

    @Test
    fun targetChangeUpdatesApplicableCulture() {
        val vm = viewModel()
        vm.onEvent(ServiziEvent.TargetChanged(AtaProfile.ADMINISTRATIVE_ASSISTANT))
        assertTrue(CultureItem.DEGREE in vm.state.value.applicableCulture)
    }

    @Test
    fun whatIfProjectsAdditionalService() {
        val vm = viewModel()
        vm.onEvent(ServiziEvent.WhatIfMonthsChanged(6))
        assertEquals(3000, vm.state.value.whatIf?.deltaMilli)
        vm.onEvent(ServiziEvent.WhatIfMonthsChanged(0))
        assertNull(vm.state.value.whatIf)
    }

    @Test
    fun schoolSearchUsesBundledCatalog() {
        val vm = viewModel()
        assertNotNull(vm.state.value.catalog)
        vm.onEvent(ServiziEvent.SchoolQueryChanged("ab"))
        assertTrue(vm.state.value.schoolResults.isEmpty())
        vm.onEvent(ServiziEvent.SchoolQueryChanged("istituto comprensivo roma"))
        Thread.sleep(500)
        assertTrue(vm.state.value.schoolResults.isNotEmpty())
    }
}
