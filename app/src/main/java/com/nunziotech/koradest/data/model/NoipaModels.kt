package com.nunziotech.koradest.data.model

data class VoceCedolino(
    val codice: String = "",
    val descrizione: String = "",
    val importoEuro: Double = 0.0,
    val isRitenuta: Boolean = false
) {
    fun getImportoFormattato(): String {
        return try {
            val prefisso = if (isRitenuta) "- " else "+ "
            prefisso + String.format(java.util.Locale.ITALIAN, "%.2f €", importoEuro)
        } catch (_: Exception) {
            "0,00 €"
        }
    }
}

data class CedolinoNoipa(
    val id: String = "",
    val indexName: String = "",
    val mensilitaRiferimento: String = "",
    val anno: Int = 2026,
    val mese: Int = 11,
    val importoNetto: Double = 0.0,
    val totaleCompetenze: Double = 0.0,
    val totaleRitenute: Double = 0.0,
    val tipologiaEmissione: String = "Ordinaria",
    val amministrazione: String = "Ministero dell'Istruzione e del Merito",
    val dataProduzione: String = "",
    val dataEsigibilita: String = "",
    val pdfScaricato: Boolean = false,
    val percorsoPdfLocale: String = "",
    val vociCompetenze: List<VoceCedolino> = emptyList(),
    val vociRitenute: List<VoceCedolino> = emptyList(),
    val sincronizzatoNelBilancio: Boolean = false
) {
    fun getNettoFormattato(): String {
        return try {
            String.format(java.util.Locale.ITALIAN, "%.2f €", importoNetto)
        } catch (_: Exception) {
            "0,00 €"
        }
    }
}

data class CertificazioneUnicaNoipa(
    val id: String = "",
    val annoFiscale: Int = 2025,
    val annoCertificazione: Int = 2026,
    val redditoLavoroDipendente: Double = 0.0,
    val ritenuteIrpef: Double = 0.0,
    val addizionaleRegionale: Double = 0.0,
    val addizionaleComunale: Double = 0.0,
    val accontoComunale: Double = 0.0,
    val trattamentoIntegrativo: Double = 0.0,
    val tfrMaturato: Double = 0.0,
    val pdfScaricato: Boolean = false,
    val percorsoPdfLocale: String = ""
)

data class PagamentoFuturoNoipa(
    val rata: String = "",
    val periodo: String = "",
    val importoNetto: Double = 0.0,
    val ritenutaIrpef: Double = 0.0,
    val dataEsigibilita: String = "",
    val ordinePagamento: String = "",
    val codiceSidi: String = "",
    val stato: String = "Autorizzato Pagamento"
) {
    fun getNettoFormattato(): String {
        return try {
            String.format(java.util.Locale.ITALIAN, "%.2f €", importoNetto)
        } catch (_: Exception) {
            "0,00 €"
        }
    }
}

data class ProfiloNoipa(
    val codiceFiscale: String = "",
    val nominativo: String = "",
    val qualifica: String = "",
    val fasciaStipendiale: String = "0-8 anni",
    val modalitaPagamento: String = "Accredito su c/c bancario/postale",
    val ibanMascherato: String = "",
    val autenticato: Boolean = false
)

data class RipartizioneRetribuzione(
    val totaleLordoEuro: Double = 0.0,
    val totaleNettoEuro: Double = 0.0,
    val totaleRitenutePrevidenzialiEuro: Double = 0.0,
    val totaleRitenuteFiscaliEuro: Double = 0.0
)
