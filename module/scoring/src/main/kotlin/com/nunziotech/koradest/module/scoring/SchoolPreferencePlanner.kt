package com.nunziotech.koradest.module.scoring

import kotlinx.serialization.Serializable

enum class PreferenceContractKind {
    ANNUAL_31_AUG,
    TERM_30_JUNE,
    COI,
    COE,
    SPEZZONE,
}

@Serializable
data class SchoolPreference(
    val schoolCode: String,
    val schoolName: String,
    val municipality: String = "",
    val contractKind: PreferenceContractKind = PreferenceContractKind.ANNUAL_31_AUG,
    val notes: String = "",
)

object SchoolPreferencePlanner {

    const val MaxGpsPreferences = 150
    const val MaxGiPreferences = 20

    fun add(
        current: List<SchoolPreference>,
        preference: SchoolPreference,
        maxSize: Int = MaxGpsPreferences,
    ): List<SchoolPreference> {
        val normalizedCode = preference.schoolCode.trim().uppercase()
        if (normalizedCode.isEmpty() || current.size >= maxSize) return current
        val candidate = preference.copy(schoolCode = normalizedCode)
        val duplicate = current.any {
            it.schoolCode == candidate.schoolCode && it.contractKind == candidate.contractKind
        }
        if (duplicate) return current
        return current + candidate
    }

    fun move(current: List<SchoolPreference>, fromIndex: Int, toIndex: Int): List<SchoolPreference> {
        if (fromIndex !in current.indices || toIndex !in current.indices || fromIndex == toIndex) return current
        val mutable = current.toMutableList()
        val item = mutable.removeAt(fromIndex)
        mutable.add(toIndex, item)
        return mutable
    }

    fun removeAt(current: List<SchoolPreference>, index: Int): List<SchoolPreference> {
        if (index !in current.indices) return current
        return current.filterIndexed { i, _ -> i != index }
    }

    fun exportCsv(preferences: List<SchoolPreference>): String {
        val sb = StringBuilder("Ordine;Codice;Scuola;Comune;Tipologia;Note\n")
        preferences.forEachIndexed { idx, pref ->
            sb.append(idx + 1).append(';')
                .append(cleanCsv(pref.schoolCode)).append(';')
                .append(cleanCsv(pref.schoolName)).append(';')
                .append(cleanCsv(pref.municipality)).append(';')
                .append(pref.contractKind.name).append(';')
                .append(cleanCsv(pref.notes)).append('\n')
        }
        return sb.toString()
    }

    private fun cleanCsv(raw: String): String = raw.replace(';', ',').replace('\n', ' ').trim()
}
