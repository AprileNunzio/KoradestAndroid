package com.nunziotech.koradest.data.model

data class ScuolaInfo(
    val nomeIstituto: String = "",
    val codiceMeccanografico: String = "",
    val citta: String = "",
    val provincia: String = "",
    val tipologiaProfilo: String = "Personale ATA",
    val profiloSpecifico: String = "Collaboratore Scolastico",
    val tipologiaContratto: String = "Tempo Determinato (30 Giugno)",
    val dataPresaServizio: String = "",
    val dataFineContratto: String = "",
    val oreSettimanali: Int = 36,
    val sedePlesso: String = "",
    val protocolloPresaServizio: String = "",
    val note: String = ""
) {
    fun isValid(): Boolean {
        return try {
            nomeIstituto.isNotBlank() && codiceMeccanografico.isNotBlank()
        } catch (_: Exception) {
            false
        }
    }
}
