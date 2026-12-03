package com.nunziotech.koradest.core.model

import kotlinx.serialization.Serializable

enum class NoipaRecordKind { IDENTITY, EMPLOYMENT, RESIDENCE, DOMICILE, CONTACTS, WITHHOLDINGS }

enum class NoipaFieldKey {
    FIRST_NAME,
    LAST_NAME,
    FISCAL_CODE,
    BIRTH_DATE,
    BIRTH_PLACE,
    BIRTH_PROVINCE,
    SEX,
    CITIZENSHIP,
    MARITAL_STATUS,
    OFFICE,
    QUALIFICATION,
    CONTRACT,
    SECTOR,
    RELATION_TYPE,
    SERVICE_TYPE,
    PENSION_SCHEME,
    START_DATE,
    END_DATE,
    AVERAGE_TAX_RATE,
    MAX_TAX_RATE,
    ADDRESS,
    STREET_NUMBER,
    CITY,
    PROVINCE,
    REGION,
    POSTCODE,
    EMAIL,
    PEC,
    MOBILE,
    PHONE,
    TAX,
    SOCIAL_SECURITY,
    SURTAXES,
    LOANS,
}

@Serializable
data class NoipaField(
    val key: NoipaFieldKey,
    val value: String = "",
    val amountCents: Long? = null,
)

@Serializable
data class NoipaRecord(
    val kind: NoipaRecordKind,
    val title: String,
    val fields: List<NoipaField>,
)
