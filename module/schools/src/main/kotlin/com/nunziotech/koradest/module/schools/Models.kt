package com.nunziotech.koradest.module.schools

import kotlinx.serialization.Serializable

enum class Management { STATE, PRIVATE_EQUALIZED }

@Serializable
data class School(
    val code: String,
    val name: String,
    val address: String,
    val postalCode: String,
    val municipality: String,
    val province: String,
    val region: String,
    val type: String,
    val referenceCode: String,
    val referenceName: String,
    val management: Management,
) {
    val provinceCode: String
        get() = code.take(2)

    val isMainOffice: Boolean
        get() = referenceCode.isEmpty() || referenceCode == code
}

@Serializable
data class CatalogInfo(
    val schoolYear: String,
    val publishedOn: String,
    val records: Int,
    val publisher: String,
    val portal: String,
    val license: String,
)

data class SchoolQuery(
    val text: String = "",
    val region: String? = null,
    val province: String? = null,
    val type: String? = null,
    val management: Management? = null,
    val limit: Int = DefaultLimit,
) {
    companion object {
        const val DefaultLimit = 50
        const val MaxLimit = 500
    }
}

data class CatalogStatistics(
    val total: Int,
    val state: Int,
    val privateEqualized: Int,
    val byRegion: Map<String, Int>,
    val byType: Map<String, Int>,
)
