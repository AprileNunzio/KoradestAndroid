package com.nunziotech.koradest.data.model

data class StatisticheComporto(
    val giorniTotaliFruiti: Int = 0,
    val giorniAlCentoPerCento: Int = 0,
    val giorniAlNovantaPerCento: Int = 0,
    val giorniAlCinquantaPerCento: Int = 0,
    val giorniRimanentiComporto: Int = 540,
    val percentualeComportoUsata: Float = 0f
)

data class StatisticheServizio(
    val giorniServizioEffettuati: Int = 0,
    val giorniRichiestiAnnoValido: Int = 180,
    val percentualeAvanzamentoAnno: Float = 0f,
    val annoRiconosciutoPieno: Boolean = false
)

data class StatisticheFinanziarie(
    val totaleEntrateEuro: Double = 0.0,
    val totaleUsciteEuro: Double = 0.0,
    val saldoCassaEuro: Double = 0.0,
    val tassoRisparmioPercentuale: Double = 0.0
)

data class DashboardOverview(
    val scuolaConfigurata: Boolean = false,
    val statisticheServizio: StatisticheServizio = StatisticheServizio(),
    val statisticheComporto: StatisticheComporto = StatisticheComporto(),
    val statisticheFinanziarie: StatisticheFinanziarie = StatisticheFinanziarie(),
    val totaleAssenzeRegistrate: Int = 0,
    val totaleMovimentiRegistrati: Int = 0
)
