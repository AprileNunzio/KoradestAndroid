package com.nunziotech.koradest.data.model

import java.util.UUID

enum class TipoMovimento {
    ENTRATA,
    USCITA
}

enum class CategoriaBilancio(val etichetta: String) {
    STIPENDIO_NOIPA("Stipendio NoiPA"),
    ENTRATA_EXTRA("Entrata Extra / Bonus"),
    CASA_UTENZE("Casa & Bollette"),
    ALIMENTARI("Spesa & Alimentari"),
    TRASPORTI("Auto & Trasporti"),
    FINANZIAMENTO_CESSIONE("Finanziamento / Cessione del Quinto"),
    SALUTE("Salute & Farmaci (Detraibile 19%)"),
    SVAGO("Tempo Libero & Famiglia"),
    ALTRO("Altro")
}

data class MovimentoBilancio(
    val id: String = UUID.randomUUID().toString(),
    val data: String = "",
    val descrizione: String = "",
    val importoCentesimi: Long = 0L,
    val tipo: TipoMovimento = TipoMovimento.USCITA,
    val categoria: CategoriaBilancio = CategoriaBilancio.ALTRO,
    val ricorrente: Boolean = false,
    val note: String = ""
) {
    fun getImportoEuro(): Double {
        return try {
            importoCentesimi / 100.0
        } catch (_: Exception) {
            0.0
        }
    }

    fun getImportoFormattato(): String {
        return try {
            val simbolo = if (tipo == TipoMovimento.ENTRATA) "+ " else "- "
            val valore = String.format(java.util.Locale.ITALIAN, "%.2f €", getImportoEuro())
            "$simbolo$valore"
        } catch (_: Exception) {
            "0,00 €"
        }
    }
}

data class ConfigurazioneStipendio(
    val stipendioLordoAnnuo: Long = 2400000L,
    val stipendioNettoStimato: Long = 152000L,
    val rataCessioneQuinto: Long = 0L,
    val tanPercentuale: Double = 0.0,
    val taegPercentuale: Double = 0.0,
    val giornoAccreditoMese: Int = 23
) {
    fun getNettoDisponibile(): Long {
        return try {
            val netto = stipendioNettoStimato - rataCessioneQuinto
            if (netto < 0L) 0L else netto
        } catch (_: Exception) {
            stipendioNettoStimato
        }
    }

    fun getNettoFormattato(): String {
        return try {
            String.format(java.util.Locale.ITALIAN, "%.2f €", getNettoDisponibile() / 100.0)
        } catch (_: Exception) {
            "0,00 €"
        }
    }
}
