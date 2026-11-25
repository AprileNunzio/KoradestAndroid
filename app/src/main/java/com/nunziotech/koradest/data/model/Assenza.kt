package com.nunziotech.koradest.data.model

import java.util.UUID

enum class CategoriaAssenza(val etichetta: String) {
    MALATTIA("Malattia Ordinaria"),
    VISITA_SPECIALISTICA("Visita Specialistica / Terapie"),
    FERIE("Ferie Annuali"),
    PERMESSO_RETRIBUITO("Permesso Motivi Personali/Familiari"),
    LEGGE_104("Permesso Legge 104/92"),
    CONGEDO_PARENTALE("Congedo Parentale"),
    FORMAZIONE("Aggiornamento / Formazione")
}

data class Assenza(
    val id: String = UUID.randomUUID().toString(),
    val categoria: CategoriaAssenza = CategoriaAssenza.MALATTIA,
    val dataInizio: String = "",
    val dataFine: String = "",
    val giorni: Int = 1,
    val protocolloCertificato: String = "",
    val retribuzionePercentuale: Int = 100,
    val fasciaOrariaVisitaFiscale: String = "09:00 - 13:00 / 15:00 - 18:00",
    val note: String = ""
) {
    fun getDescrizioneSintetica(): String {
        return try {
            "${categoria.etichetta} ($giorni gg) - dal $dataInizio al $dataFine"
        } catch (_: Exception) {
            categoria.etichetta
        }
    }
}
