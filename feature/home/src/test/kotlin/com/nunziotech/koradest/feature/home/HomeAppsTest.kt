package com.nunziotech.koradest.feature.home

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeAppsTest {

    @Test
    fun italianLabelsAreSortedAlphabetically() {
        val labels = listOf("Profilo Personale", "Servizi", "Assenze", "Bilancio familiare", "3a Fascia", "1a Fascia", "NoiPA")
        val sorted = labels.sortedByLabel(Locale.ITALIAN) { it }
        assertEquals(
            listOf("1a Fascia", "3a Fascia", "Assenze", "Bilancio familiare", "NoiPA", "Profilo Personale", "Servizi"),
            sorted,
        )
    }

    @Test
    fun englishLabelsAreSortedAlphabetically() {
        val labels = listOf("Personal Profile", "Services", "Absences", "Family budget", "3rd Band", "1st Band", "NoiPA")
        val sorted = labels.sortedByLabel(Locale.ENGLISH) { it }
        assertEquals(
            listOf("1st Band", "3rd Band", "Absences", "Family budget", "NoiPA", "Personal Profile", "Services"),
            sorted,
        )
    }

    @Test
    fun everyShortcutAppHasUniqueShortcut() {
        assertEquals(HomeApps.all.size, HomeApps.all.map { it.shortcut }.toSet().size)
    }
}
