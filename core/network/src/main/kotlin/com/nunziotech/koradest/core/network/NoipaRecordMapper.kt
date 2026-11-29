package com.nunziotech.koradest.core.network

import com.nunziotech.koradest.core.model.NoipaField
import com.nunziotech.koradest.core.model.NoipaFieldKey
import com.nunziotech.koradest.core.model.NoipaRecord
import com.nunziotech.koradest.core.model.NoipaRecordKind
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

internal object NoipaRecordMapper {

    private const val MaxRecords = 50
    private const val MaxValueLength = 200

    fun employment(payload: JsonElement): List<NoipaRecord> = objects(payload).mapNotNull { item ->
        record(
            NoipaRecordKind.EMPLOYMENT,
            item.text("amministrazione").orEmpty(),
            listOf(
                text(NoipaFieldKey.OFFICE, item.text("descrizioneUO")),
                text(NoipaFieldKey.QUALIFICATION, item.text("qualificaContrattuale", "QualificaContrattuale")),
                text(NoipaFieldKey.CONTRACT, item.text("contratto")),
                text(NoipaFieldKey.SECTOR, item.text("comparto")),
                text(NoipaFieldKey.RELATION_TYPE, item.text("tipoRapporto")),
                text(NoipaFieldKey.SERVICE_TYPE, item.text("tipoServizio")),
                text(NoipaFieldKey.PENSION_SCHEME, item.text("codiceRegimePensionistico", "CodiceRegimePensionistico")),
                text(NoipaFieldKey.START_DATE, item.text("decorrenza")),
                text(NoipaFieldKey.END_DATE, item.text("scadenza")),
                text(NoipaFieldKey.AVERAGE_TAX_RATE, item.text("aliquotaMed")),
                text(NoipaFieldKey.MAX_TAX_RATE, item.text("aliquotaMax")),
            ),
        )
    }

    fun addresses(payload: JsonElement): List<NoipaRecord> {
        val root = payload as? JsonObject ?: return emptyList()
        return listOfNotNull(
            root.obj("residenza")?.let { address(NoipaRecordKind.RESIDENCE, it) },
            root.obj("domicilio")?.let { address(NoipaRecordKind.DOMICILE, it) },
        )
    }

    private fun address(kind: NoipaRecordKind, item: JsonObject): NoipaRecord? = record(
        kind,
        "",
        listOf(
            text(NoipaFieldKey.ADDRESS, listOfNotNull(item.text("indirizzo"), item.text("numCivico")).joinToString(" ")),
            text(NoipaFieldKey.CITY, item.text("descrizioneComune")),
            text(NoipaFieldKey.PROVINCE, item.text("descrizioneProvincia")),
            text(NoipaFieldKey.REGION, item.text("descrizioneRegione")),
            text(NoipaFieldKey.POSTCODE, item.text("cap")),
            text(NoipaFieldKey.START_DATE, item.text("inizio")),
        ),
    )

    fun contacts(payload: JsonElement): List<NoipaRecord> {
        val person = (payload as? JsonObject)?.obj("datiPersona") ?: return emptyList()
        return listOfNotNull(
            record(
                NoipaRecordKind.CONTACTS,
                "",
                listOf(
                    text(NoipaFieldKey.EMAIL, person.text("email")),
                    text(NoipaFieldKey.PHONE, person.text("telefono")),
                ),
            ),
        )
    }

    fun withholdings(payload: JsonElement): List<NoipaRecord> = objects(payload)
        .sortedByDescending { it.text("anno").orEmpty() }
        .mapNotNull { item ->
            record(
                NoipaRecordKind.WITHHOLDINGS,
                item.text("anno").orEmpty(),
                listOf(
                    amount(NoipaFieldKey.TAX, item.cents("ritenuteFiscali")),
                    amount(NoipaFieldKey.SOCIAL_SECURITY, item.cents("ritenutePrevidenziali")),
                    amount(NoipaFieldKey.SURTAXES, item.cents("ritenuteAddizionali")),
                    amount(NoipaFieldKey.LOANS, item.cents("ritenutePrestiti")),
                ),
            )
        }

    private fun objects(payload: JsonElement): List<JsonObject> =
        (payload as? JsonArray).orEmpty().take(MaxRecords).mapNotNull { it.asObject }

    private fun text(key: NoipaFieldKey, value: String?): NoipaField? =
        value?.trim()?.takeIf { it.isNotEmpty() }?.let { NoipaField(key, it.take(MaxValueLength)) }

    private fun amount(key: NoipaFieldKey, cents: Long?): NoipaField? = cents?.let { NoipaField(key, amountCents = it) }

    private fun record(kind: NoipaRecordKind, title: String, fields: List<NoipaField?>): NoipaRecord? =
        fields.filterNotNull().takeIf { it.isNotEmpty() }?.let { NoipaRecord(kind, title.take(MaxValueLength), it) }
}
