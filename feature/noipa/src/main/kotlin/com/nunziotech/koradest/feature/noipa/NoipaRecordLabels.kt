package com.nunziotech.koradest.feature.noipa

import androidx.annotation.StringRes
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecordKind

@StringRes
internal fun NoipaRecordKind.label(): Int = when (this) {
    NoipaRecordKind.EMPLOYMENT -> R.string.noipa_record_employment
    NoipaRecordKind.RESIDENCE -> R.string.noipa_record_residence
    NoipaRecordKind.DOMICILE -> R.string.noipa_record_domicile
    NoipaRecordKind.CONTACTS -> R.string.noipa_record_contacts
    NoipaRecordKind.WITHHOLDINGS -> R.string.noipa_record_withholdings
}

@StringRes
internal fun NoipaFieldKey.label(): Int = when (this) {
    NoipaFieldKey.OFFICE -> R.string.noipa_field_office
    NoipaFieldKey.QUALIFICATION -> R.string.noipa_field_qualification
    NoipaFieldKey.CONTRACT -> R.string.noipa_field_contract
    NoipaFieldKey.SECTOR -> R.string.noipa_field_sector
    NoipaFieldKey.RELATION_TYPE -> R.string.noipa_field_relation
    NoipaFieldKey.SERVICE_TYPE -> R.string.noipa_field_service
    NoipaFieldKey.PENSION_SCHEME -> R.string.noipa_field_pension
    NoipaFieldKey.START_DATE -> R.string.noipa_field_start
    NoipaFieldKey.END_DATE -> R.string.noipa_field_end
    NoipaFieldKey.AVERAGE_TAX_RATE -> R.string.noipa_field_average_rate
    NoipaFieldKey.MAX_TAX_RATE -> R.string.noipa_field_max_rate
    NoipaFieldKey.ADDRESS -> R.string.noipa_field_address
    NoipaFieldKey.CITY -> R.string.noipa_field_city
    NoipaFieldKey.PROVINCE -> R.string.noipa_field_province
    NoipaFieldKey.REGION -> R.string.noipa_field_region
    NoipaFieldKey.POSTCODE -> R.string.noipa_field_postcode
    NoipaFieldKey.EMAIL -> R.string.noipa_field_email
    NoipaFieldKey.PHONE -> R.string.noipa_field_phone
    NoipaFieldKey.TAX -> R.string.noipa_field_tax
    NoipaFieldKey.SOCIAL_SECURITY -> R.string.noipa_field_social
    NoipaFieldKey.SURTAXES -> R.string.noipa_field_surtaxes
    NoipaFieldKey.LOANS -> R.string.noipa_field_loans
}
