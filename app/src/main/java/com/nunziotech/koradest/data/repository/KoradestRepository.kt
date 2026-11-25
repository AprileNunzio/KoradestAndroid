package com.nunziotech.koradest.data.repository

import android.content.Context
import android.content.SharedPreferences
import com.nunziotech.koradest.data.model.*
import com.nunziotech.koradest.data.security.CryptoManager
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.*

class KoradestRepository(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences("koradest_storage_sec", Context.MODE_PRIVATE)
    private val cryptoManager = CryptoManager()
    private val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.ITALIAN)

    fun salvaScuola(scuola: ScuolaInfo): Boolean {
        return try {
            val json = JSONObject().apply {
                put("nomeIstituto", scuola.nomeIstituto)
                put("codiceMeccanografico", scuola.codiceMeccanografico)
                put("citta", scuola.citta)
                put("provincia", scuola.provincia)
                put("tipologiaProfilo", scuola.tipologiaProfilo)
                put("profiloSpecifico", scuola.profiloSpecifico)
                put("tipologiaContratto", scuola.tipologiaContratto)
                put("dataPresaServizio", scuola.dataPresaServizio)
                put("dataFineContratto", scuola.dataFineContratto)
                put("oreSettimanali", scuola.oreSettimanali)
                put("sedePlesso", scuola.sedePlesso)
                put("protocolloPresaServizio", scuola.protocolloPresaServizio)
                put("note", scuola.note)
            }
            val encrypted = cryptoManager.encryptString(json.toString())
            prefs.edit().putString("scuola_info_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaScuola(): ScuolaInfo {
        return try {
            val raw = prefs.getString("scuola_info_enc", null) ?: return ScuolaInfo()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return ScuolaInfo()
            val json = JSONObject(decrypted)
            ScuolaInfo(
                nomeIstituto = json.optString("nomeIstituto", ""),
                codiceMeccanografico = json.optString("codiceMeccanografico", ""),
                citta = json.optString("citta", ""),
                provincia = json.optString("provincia", ""),
                tipologiaProfilo = json.optString("tipologiaProfilo", ""),
                profiloSpecifico = json.optString("profiloSpecifico", ""),
                tipologiaContratto = json.optString("tipologiaContratto", ""),
                dataPresaServizio = json.optString("dataPresaServizio", ""),
                dataFineContratto = json.optString("dataFineContratto", ""),
                oreSettimanali = json.optInt("oreSettimanali", 36),
                sedePlesso = json.optString("sedePlesso", ""),
                protocolloPresaServizio = json.optString("protocolloPresaServizio", ""),
                note = json.optString("note", "")
            )
        } catch (_: Exception) {
            ScuolaInfo()
        }
    }

    fun salvaAssenze(lista: List<Assenza>): Boolean {
        return try {
            val array = JSONArray()
            for (a in lista) {
                val obj = JSONObject().apply {
                    put("id", a.id)
                    put("categoria", a.categoria.name)
                    put("dataInizio", a.dataInizio)
                    put("dataFine", a.dataFine)
                    put("giorni", a.giorni)
                    put("protocolloCertificato", a.protocolloCertificato)
                    put("retribuzionePercentuale", a.retribuzionePercentuale)
                    put("fasciaOrariaVisitaFiscale", a.fasciaOrariaVisitaFiscale)
                    put("note", a.note)
                }
                array.put(obj)
            }
            val encrypted = cryptoManager.encryptString(array.toString())
            prefs.edit().putString("assenze_list_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaAssenze(): List<Assenza> {
        return try {
            val raw = prefs.getString("assenze_list_enc", null) ?: return emptyList()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return emptyList()
            val array = JSONArray(decrypted)
            val risultato = mutableListOf<Assenza>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val catName = obj.optString("categoria", CategoriaAssenza.MALATTIA.name)
                val cat = try { CategoriaAssenza.valueOf(catName) } catch (_: Exception) { CategoriaAssenza.MALATTIA }
                risultato.add(
                    Assenza(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        categoria = cat,
                        dataInizio = obj.optString("dataInizio", ""),
                        dataFine = obj.optString("dataFine", ""),
                        giorni = obj.optInt("giorni", 1),
                        protocolloCertificato = obj.optString("protocolloCertificato", ""),
                        retribuzionePercentuale = obj.optInt("retribuzionePercentuale", 100),
                        fasciaOrariaVisitaFiscale = obj.optString("fasciaOrariaVisitaFiscale", "09:00 - 13:00 / 15:00 - 18:00"),
                        note = obj.optString("note", "")
                    )
                )
            }
            risultato
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun salvaMovimenti(lista: List<MovimentoBilancio>): Boolean {
        return try {
            val array = JSONArray()
            for (m in lista) {
                val obj = JSONObject().apply {
                    put("id", m.id)
                    put("data", m.data)
                    put("descrizione", m.descrizione)
                    put("importoCentesimi", m.importoCentesimi)
                    put("tipo", m.tipo.name)
                    put("categoria", m.categoria.name)
                    put("ricorrente", m.ricorrente)
                    put("note", m.note)
                }
                array.put(obj)
            }
            val encrypted = cryptoManager.encryptString(array.toString())
            prefs.edit().putString("movimenti_list_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaMovimenti(): List<MovimentoBilancio> {
        return try {
            val raw = prefs.getString("movimenti_list_enc", null) ?: return emptyList()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return emptyList()
            val array = JSONArray(decrypted)
            val risultato = mutableListOf<MovimentoBilancio>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val tName = obj.optString("tipo", TipoMovimento.USCITA.name)
                val tipo = try { TipoMovimento.valueOf(tName) } catch (_: Exception) { TipoMovimento.USCITA }
                val cName = obj.optString("categoria", CategoriaBilancio.ALTRO.name)
                val cat = try { CategoriaBilancio.valueOf(cName) } catch (_: Exception) { CategoriaBilancio.ALTRO }
                risultato.add(
                    MovimentoBilancio(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        data = obj.optString("data", ""),
                        descrizione = obj.optString("descrizione", ""),
                        importoCentesimi = obj.optLong("importoCentesimi", 0L),
                        tipo = tipo,
                        categoria = cat,
                        ricorrente = obj.optBoolean("ricorrente", false),
                        note = obj.optString("note", "")
                    )
                )
            }
            risultato
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun salvaConfigurazioneStipendio(config: ConfigurazioneStipendio): Boolean {
        return try {
            val json = JSONObject().apply {
                put("stipendioLordoAnnuo", config.stipendioLordoAnnuo)
                put("stipendioNettoStimato", config.stipendioNettoStimato)
                put("rataCessioneQuinto", config.rataCessioneQuinto)
                put("tanPercentuale", config.tanPercentuale)
                put("taegPercentuale", config.taegPercentuale)
                put("giornoAccreditoMese", config.giornoAccreditoMese)
            }
            val encrypted = cryptoManager.encryptString(json.toString())
            prefs.edit().putString("stipendio_config_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaConfigurazioneStipendio(): ConfigurazioneStipendio {
        return try {
            val raw = prefs.getString("stipendio_config_enc", null) ?: return ConfigurazioneStipendio()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return ConfigurazioneStipendio()
            val json = JSONObject(decrypted)
            ConfigurazioneStipendio(
                stipendioLordoAnnuo = json.optLong("stipendioLordoAnnuo", 0L),
                stipendioNettoStimato = json.optLong("stipendioNettoStimato", 0L),
                rataCessioneQuinto = json.optLong("rataCessioneQuinto", 0L),
                tanPercentuale = json.optDouble("tanPercentuale", 0.0),
                taegPercentuale = json.optDouble("taegPercentuale", 0.0),
                giornoAccreditoMese = json.optInt("giornoAccreditoMese", 23)
            )
        } catch (_: Exception) {
            ConfigurazioneStipendio()
        }
    }

    fun salvaCedolini(lista: List<CedolinoNoipa>): Boolean {
        return try {
            val array = JSONArray()
            for (c in lista) {
                val obj = JSONObject().apply {
                    put("id", c.id)
                    put("indexName", c.indexName)
                    put("mensilitaRiferimento", c.mensilitaRiferimento)
                    put("anno", c.anno)
                    put("mese", c.mese)
                    put("importoNetto", c.importoNetto)
                    put("totaleCompetenze", c.totaleCompetenze)
                    put("totaleRitenute", c.totaleRitenute)
                    put("tipologiaEmissione", c.tipologiaEmissione)
                    put("amministrazione", c.amministrazione)
                    put("dataProduzione", c.dataProduzione)
                    put("dataEsigibilita", c.dataEsigibilita)
                    put("pdfScaricato", c.pdfScaricato)
                    put("percorsoPdfLocale", c.percorsoPdfLocale)
                    put("sincronizzatoNelBilancio", c.sincronizzatoNelBilancio)
                }
                array.put(obj)
            }
            val encrypted = cryptoManager.encryptString(array.toString())
            prefs.edit().putString("cedolini_noipa_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaCedolini(): List<CedolinoNoipa> {
        return try {
            val raw = prefs.getString("cedolini_noipa_enc", null) ?: return emptyList()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return emptyList()
            val array = JSONArray(decrypted)
            val res = mutableListOf<CedolinoNoipa>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                res.add(
                    CedolinoNoipa(
                        id = obj.optString("id", ""),
                        indexName = obj.optString("indexName", ""),
                        mensilitaRiferimento = obj.optString("mensilitaRiferimento", ""),
                        anno = obj.optInt("anno", 2026),
                        mese = obj.optInt("mese", 11),
                        importoNetto = obj.optDouble("importoNetto", 0.0),
                        totaleCompetenze = obj.optDouble("totaleCompetenze", 0.0),
                        totaleRitenute = obj.optDouble("totaleRitenute", 0.0),
                        tipologiaEmissione = obj.optString("tipologiaEmissione", "Ordinaria"),
                        amministrazione = obj.optString("amministrazione", "MIUR"),
                        dataProduzione = obj.optString("dataProduzione", ""),
                        dataEsigibilita = obj.optString("dataEsigibilita", ""),
                        pdfScaricato = obj.optBoolean("pdfScaricato", false),
                        percorsoPdfLocale = obj.optString("percorsoPdfLocale", ""),
                        sincronizzatoNelBilancio = obj.optBoolean("sincronizzatoNelBilancio", false)
                    )
                )
            }
            res
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun salvaCertificazioniUniche(lista: List<CertificazioneUnicaNoipa>): Boolean {
        return try {
            val array = JSONArray()
            for (cu in lista) {
                val obj = JSONObject().apply {
                    put("id", cu.id)
                    put("annoFiscale", cu.annoFiscale)
                    put("annoCertificazione", cu.annoCertificazione)
                    put("redditoLavoroDipendente", cu.redditoLavoroDipendente)
                    put("ritenuteIrpef", cu.ritenuteIrpef)
                    put("addizionaleRegionale", cu.addizionaleRegionale)
                    put("addizionaleComunale", cu.addizionaleComunale)
                    put("trattamentoIntegrativo", cu.trattamentoIntegrativo)
                    put("tfrMaturato", cu.tfrMaturato)
                }
                array.put(obj)
            }
            val encrypted = cryptoManager.encryptString(array.toString())
            prefs.edit().putString("cu_noipa_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaCertificazioniUniche(): List<CertificazioneUnicaNoipa> {
        return try {
            val raw = prefs.getString("cu_noipa_enc", null) ?: return emptyList()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return emptyList()
            val array = JSONArray(decrypted)
            val res = mutableListOf<CertificazioneUnicaNoipa>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                res.add(
                    CertificazioneUnicaNoipa(
                        id = obj.optString("id", ""),
                        annoFiscale = obj.optInt("annoFiscale", 2025),
                        annoCertificazione = obj.optInt("annoCertificazione", 2026),
                        redditoLavoroDipendente = obj.optDouble("redditoLavoroDipendente", 0.0),
                        ritenuteIrpef = obj.optDouble("ritenuteIrpef", 0.0),
                        addizionaleRegionale = obj.optDouble("addizionaleRegionale", 0.0),
                        addizionaleComunale = obj.optDouble("addizionaleComunale", 0.0),
                        trattamentoIntegrativo = obj.optDouble("trattamentoIntegrativo", 0.0),
                        tfrMaturato = obj.optDouble("tfrMaturato", 0.0)
                    )
                )
            }
            res
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun salvaPagamentiFuturi(lista: List<PagamentoFuturoNoipa>): Boolean {
        return try {
            val array = JSONArray()
            for (p in lista) {
                val obj = JSONObject().apply {
                    put("rata", p.rata)
                    put("periodo", p.periodo)
                    put("importoNetto", p.importoNetto)
                    put("ritenutaIrpef", p.ritenutaIrpef)
                    put("dataEsigibilita", p.dataEsigibilita)
                    put("ordinePagamento", p.ordinePagamento)
                    put("codiceSidi", p.codiceSidi)
                    put("stato", p.stato)
                }
                array.put(obj)
            }
            val encrypted = cryptoManager.encryptString(array.toString())
            prefs.edit().putString("pagamenti_futuri_enc", encrypted).apply()
            true
        } catch (_: Exception) {
            false
        }
    }

    fun caricaPagamentiFuturi(): List<PagamentoFuturoNoipa> {
        return try {
            val raw = prefs.getString("pagamenti_futuri_enc", null) ?: return emptyList()
            val decrypted = cryptoManager.decryptString(raw)
            if (decrypted.isBlank()) return emptyList()
            val array = JSONArray(decrypted)
            val res = mutableListOf<PagamentoFuturoNoipa>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                res.add(
                    PagamentoFuturoNoipa(
                        rata = obj.optString("rata", ""),
                        periodo = obj.optString("periodo", ""),
                        importoNetto = obj.optDouble("importoNetto", 0.0),
                        ritenutaIrpef = obj.optDouble("ritenutaIrpef", 0.0),
                        dataEsigibilita = obj.optString("dataEsigibilita", ""),
                        ordinePagamento = obj.optString("ordinePagamento", ""),
                        codiceSidi = obj.optString("codiceSidi", ""),
                        stato = obj.optString("stato", "")
                    )
                )
            }
            res
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun calcolaStatisticheServizio(scuola: ScuolaInfo): StatisticheServizio {
        return try {
            if (scuola.dataPresaServizio.isBlank()) return StatisticheServizio()
            val inizio = dateFormat.parse(scuola.dataPresaServizio) ?: return StatisticheServizio()
            val fine = if (scuola.dataFineContratto.isNotBlank()) {
                dateFormat.parse(scuola.dataFineContratto) ?: Date()
            } else {
                Date()
            }
            val oggi = Date()
            val riferimentoFine = if (fine.before(oggi)) fine else oggi
            val diffMs = riferimentoFine.time - inizio.time
            val giorni = if (diffMs > 0) ((diffMs / (1000 * 60 * 60 * 24)) + 1).toInt() else 0
            val perc = ((giorni.toFloat() / 180f) * 100f).coerceIn(0f, 100f)
            StatisticheServizio(
                giorniServizioEffettuati = giorni,
                giorniRichiestiAnnoValido = 180,
                percentualeAvanzamentoAnno = perc,
                annoRiconosciutoPieno = giorni >= 180
            )
        } catch (_: Exception) {
            StatisticheServizio()
        }
    }

    fun calcolaStatisticheComporto(assenze: List<Assenza>): StatisticheComporto {
        return try {
            val soloMalattia = assenze.filter { it.categoria == CategoriaAssenza.MALATTIA || it.categoria == CategoriaAssenza.VISITA_SPECIALISTICA }
            val totaleGiorni = soloMalattia.sumOf { it.giorni }
            val primi9Mesi = totaleGiorni.coerceAtMost(270)
            val successivi3Mesi = (totaleGiorni - 270).coerceIn(0, 90)
            val restanti6Mesi = (totaleGiorni - 360).coerceIn(0, 180)
            val rimanenti = (540 - totaleGiorni).coerceAtLeast(0)
            val perc = ((totaleGiorni.toFloat() / 540f) * 100f).coerceIn(0f, 100f)
            StatisticheComporto(
                giorniTotaliFruiti = totaleGiorni,
                giorniAlCentoPerCento = primi9Mesi,
                giorniAlNovantaPerCento = successivi3Mesi,
                giorniAlCinquantaPerCento = restanti6Mesi,
                giorniRimanentiComporto = rimanenti,
                percentualeComportoUsata = perc
            )
        } catch (_: Exception) {
            StatisticheComporto()
        }
    }

    fun calcolaStatisticheFinanziarie(movimenti: List<MovimentoBilancio>, config: ConfigurazioneStipendio): StatisticheFinanziarie {
        return try {
            val stipendioNetto = config.getNettoDisponibile() / 100.0
            val altreEntrate = movimenti.filter { it.tipo == TipoMovimento.ENTRATA }.sumOf { it.getImportoEuro() }
            val totEntrate = stipendioNetto + altreEntrate
            val totUscite = movimenti.filter { it.tipo == TipoMovimento.USCITA }.sumOf { it.getImportoEuro() }
            val saldo = totEntrate - totUscite
            val tassoRisparmio = if (totEntrate > 0) ((saldo / totEntrate) * 100.0).coerceIn(-100.0, 100.0) else 0.0
            StatisticheFinanziarie(
                totaleEntrateEuro = totEntrate,
                totaleUsciteEuro = totUscite,
                saldoCassaEuro = saldo,
                tassoRisparmioPercentuale = tassoRisparmio
            )
        } catch (_: Exception) {
            StatisticheFinanziarie()
        }
    }
}
