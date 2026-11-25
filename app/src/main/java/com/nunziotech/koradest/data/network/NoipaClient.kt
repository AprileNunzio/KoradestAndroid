package com.nunziotech.koradest.data.network

import android.content.Context
import android.webkit.CookieManager
import com.nunziotech.koradest.data.model.*
import com.nunziotech.koradest.data.security.CryptoManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

class NoipaClient {

    private val cryptoManager = CryptoManager()

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .build()

    private val userAgent = "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36 NoiPlus/16.1"

    fun getSessionCookies(): String {
        return try {
            val cm = CookieManager.getInstance()
            cm.getCookie("https://noipa.mef.gov.it") ?: cm.getCookie("https://accessnoipa.mef.gov.it") ?: ""
        } catch (_: Exception) {
            ""
        }
    }

    fun isAutenticato(): Boolean {
        val cookies = getSessionCookies()
        return cookies.contains("JSESSIONID") || cookies.contains("OAMRequestContext") || cookies.contains("LtpaToken2")
    }

    suspend fun getProfiloUtente(): ProfiloNoipa = withContext(Dispatchers.IO) {
        try {
            val cookies = getSessionCookies()
            if (cookies.isBlank()) return@withContext ProfiloNoipa(autenticato = false)

            val req = Request.Builder()
                .url("https://noipa.mef.gov.it/spa/services/getProfiloUtente")
                .header("User-Agent", userAgent)
                .header("Cookie", cookies)
                .header("Accept", "application/json")
                .build()

            val resp = httpClient.newCall(req).execute()
            if (resp.isSuccessful) {
                val body = resp.body?.string() ?: ""
                val json = JSONObject(body)
                val data = json.optJSONObject("data") ?: json
                return@withContext ProfiloNoipa(
                    codiceFiscale = data.optString("codiceFiscale", ""),
                    nominativo = data.optString("nome", "") + " " + data.optString("cognome", ""),
                    qualifica = data.optString("qualificaDescrizione", "Personale Scolastico"),
                    fasciaStipendiale = data.optString("classeStipendiale", "0-8 anni"),
                    modalitaPagamento = data.optString("modalitaPagamentoDescrizione", "Accredito Bancario/Postale"),
                    ibanMascherato = data.optString("iban", ""),
                    autenticato = true
                )
            }
        } catch (_: Exception) {}
        ProfiloNoipa(autenticato = isAutenticato())
    }

    suspend fun getUltimiCedolini(): List<CedolinoNoipa> = withContext(Dispatchers.IO) {
        val lista = mutableListOf<CedolinoNoipa>()
        try {
            val cookies = getSessionCookies()
            if (cookies.isNotBlank()) {
                val req = Request.Builder()
                    .url("https://noipa.mef.gov.it/spa/services/getUltimiCedolini?numeroCedolini=36")
                    .header("User-Agent", userAgent)
                    .header("Cookie", cookies)
                    .header("Accept", "application/json, text/plain, */*")
                    .header("X-Requested-With", "XMLHttpRequest")
                    .build()

                val resp = httpClient.newCall(req).execute()
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: ""
                    val json = JSONObject(body)
                    val array = json.optJSONArray("list") ?: json.optJSONArray("data") ?: JSONArray()
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        lista.add(parseCedolino(item))
                    }
                }
            }
        } catch (_: Exception) {}
        lista
    }

    suspend fun getCertificazioniUniche(): List<CertificazioneUnicaNoipa> = withContext(Dispatchers.IO) {
        val lista = mutableListOf<CertificazioneUnicaNoipa>()
        try {
            val cookies = getSessionCookies()
            if (cookies.isNotBlank()) {
                val payload = "{\"list\":[],\"currentPage\":1,\"elementForPage\":20,\"maxElements\":0,\"searchFilters\":{\"listaCu\":[]}}"
                val req = Request.Builder()
                    .url("https://noipa.mef.gov.it/spa/services/searchCuByFilters")
                    .header("User-Agent", userAgent)
                    .header("Cookie", cookies)
                    .header("Content-Type", "application/json")
                    .header("Accept", "application/json")
                    .post(payload.toRequestBody("application/json".toMediaType()))
                    .build()

                val resp = httpClient.newCall(req).execute()
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: ""
                    val json = JSONObject(body)
                    val array = json.optJSONArray("list") ?: json.optJSONArray("data") ?: JSONArray()
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        lista.add(parseCu(item))
                    }
                }
            }
        } catch (_: Exception) {}
        lista
    }

    suspend fun getPagamentiFuturi(): List<PagamentoFuturoNoipa> = withContext(Dispatchers.IO) {
        val lista = mutableListOf<PagamentoFuturoNoipa>()
        try {
            val cookies = getSessionCookies()
            if (cookies.isNotBlank()) {
                val req = Request.Builder()
                    .url("https://noipa.mef.gov.it/spa/services/getRiepilogoPagamentiAnnoInCorso")
                    .header("User-Agent", userAgent)
                    .header("Cookie", cookies)
                    .header("Accept", "application/json")
                    .build()

                val resp = httpClient.newCall(req).execute()
                if (resp.isSuccessful) {
                    val body = resp.body?.string() ?: ""
                    val json = JSONObject(body)
                    val array = json.optJSONArray("data") ?: json.optJSONArray("list") ?: JSONArray()
                    for (i in 0 until array.length()) {
                        val item = array.getJSONObject(i)
                        val netto = item.optDouble("impNetto", item.optDouble("importoNetto", 0.0))
                        val rata = item.optString("rata", "")
                        if (netto > 0.0 || rata.isNotBlank()) {
                            lista.add(
                                PagamentoFuturoNoipa(
                                    rata = rata,
                                    periodo = parsePeriodoDaRata(rata),
                                    importoNetto = netto,
                                    ritenutaIrpef = item.optDouble("totaleIrpefNetta", 0.0),
                                    dataEsigibilita = item.optString("dataEsigibilita", ""),
                                    ordinePagamento = item.optString("numOrdinePagam", item.optString("ordinePagamento", "")),
                                    codiceSidi = item.optString("codSimpi", item.optString("codiceSidi", "")),
                                    stato = item.optString("codStatoAssegno", item.optString("stato", "Autorizzato Pagamento"))
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {}
        lista
    }

    suspend fun scaricaPdfCedolino(context: Context, indexName: String, idCedolino: String): File? = withContext(Dispatchers.IO) {
        try {
            val secureDir = File(context.filesDir, "secure_cedolini").apply { if (!exists()) mkdirs() }
            val encFile = File(secureDir, "cedolino_${indexName}_${idCedolino}.enc")
            val decFile = File(secureDir, "cedolino_${indexName}_${idCedolino}.pdf")

            if (encFile.exists() && encFile.length() > 500) {
                cryptoManager.decryptFile(encFile, decFile)
                return@withContext decFile
            }

            val cookies = getSessionCookies()
            if (cookies.isNotBlank()) {
                val url = "https://noipa.mef.gov.it/spa/services/downloadPDFCedolino?indexName=${java.net.URLEncoder.encode(indexName, "UTF-8")}&idCedolino=${java.net.URLEncoder.encode(idCedolino, "UTF-8")}"
                val req = Request.Builder()
                    .url(url)
                    .header("User-Agent", userAgent)
                    .header("Cookie", cookies)
                    .build()

                val resp = httpClient.newCall(req).execute()
                if (resp.isSuccessful) {
                    val bytes = resp.body?.bytes()
                    if (bytes != null && bytes.isNotEmpty()) {
                        val encryptedBytes = cryptoManager.encrypt(bytes)
                        FileOutputStream(encFile).use { it.write(encryptedBytes) }
                        FileOutputStream(decFile).use { it.write(bytes) }
                        return@withContext decFile
                    }
                }
            }
        } catch (_: Exception) {}
        null
    }

    private fun parseCedolino(item: JSONObject): CedolinoNoipa {
        return try {
            val mensilita = item.optString("mensilitaRiferimento", item.optString("descrRata", ""))
            val id = item.optString("id", item.optString("idCedolino", ""))
            val indexName = item.optString("indexName", "")
            val netto = item.optDouble("importoNetto", item.optDouble("netto", 0.0))
            val competenze = item.optDouble("totaleCompetenze", item.optDouble("lordo", netto))
            val ritenute = item.optDouble("totaleRitenute", (competenze - netto).coerceAtLeast(0.0))
            val tipo = item.optString("tipologiaEmissione", item.optString("tipoEmissione", "Ordinaria"))
            val dataProd = item.optString("dataProduzione", "")
            val dataEsig = item.optString("dataEsigibilita", "")
            val amm = item.optString("amministrazione", "Ministero dell'Istruzione e del Merito")

            val vociCompList = mutableListOf<VoceCedolino>()
            val arrayComp = item.optJSONArray("competenze") ?: item.optJSONArray("vociCompetenze")
            if (arrayComp != null) {
                for (j in 0 until arrayComp.length()) {
                    val v = arrayComp.getJSONObject(j)
                    vociCompList.add(
                        VoceCedolino(
                            codice = v.optString("codice", ""),
                            descrizione = v.optString("descrizione", v.optString("descrVoce", "")),
                            importoEuro = v.optDouble("importo", v.optDouble("importoEuro", 0.0)),
                            isRitenuta = false
                        )
                    )
                }
            }

            val vociRitList = mutableListOf<VoceCedolino>()
            val arrayRit = item.optJSONArray("ritenute") ?: item.optJSONArray("vociRitenute")
            if (arrayRit != null) {
                for (k in 0 until arrayRit.length()) {
                    val v = arrayRit.getJSONObject(k)
                    vociRitList.add(
                        VoceCedolino(
                            codice = v.optString("codice", ""),
                            descrizione = v.optString("descrizione", v.optString("descrVoce", "")),
                            importoEuro = v.optDouble("importo", v.optDouble("importoEuro", 0.0)),
                            isRitenuta = true
                        )
                    )
                }
            }

            val anno = item.optInt("anno", item.optInt("annoRif", 2026))
            val mese = item.optInt("mese", item.optInt("meseRif", 11))

            CedolinoNoipa(
                id = id,
                indexName = indexName,
                mensilitaRiferimento = mensilita,
                anno = anno,
                mese = mese,
                importoNetto = netto,
                totaleCompetenze = competenze,
                totaleRitenute = ritenute,
                tipologiaEmissione = tipo,
                amministrazione = amm,
                dataProduzione = dataProd,
                dataEsigibilita = dataEsig,
                vociCompetenze = vociCompList,
                vociRitenute = vociRitList
            )
        } catch (_: Exception) {
            CedolinoNoipa()
        }
    }

    private fun parseCu(item: JSONObject): CertificazioneUnicaNoipa {
        return try {
            CertificazioneUnicaNoipa(
                id = item.optString("id", item.optString("idCu", "")),
                annoFiscale = item.optInt("annoRif", item.optInt("annoFiscale", 2025)),
                annoCertificazione = item.optInt("annoCertificazione", item.optInt("annoRif", 2025) + 1),
                redditoLavoroDipendente = item.optDouble("redditoLavoroDipendente", item.optDouble("redditoLavoroDip", 0.0)),
                ritenuteIrpef = item.optDouble("ritenuteIrpef", item.optDouble("totaleIrpefNetta", 0.0)),
                addizionaleRegionale = item.optDouble("addizionaleRegionale", item.optDouble("addizionaleReg", 0.0)),
                addizionaleComunale = item.optDouble("addizionaleComunale", item.optDouble("addizionaleCom", 0.0)),
                trattamentoIntegrativo = item.optDouble("trattamentoIntegrativo", 0.0),
                tfrMaturato = item.optDouble("tfrMaturato", item.optDouble("tfr", 0.0))
            )
        } catch (_: Exception) {
            CertificazioneUnicaNoipa()
        }
    }

    private fun parsePeriodoDaRata(rata: String): String {
        return try {
            if (rata.length == 6) {
                val anno = rata.substring(0, 4)
                val meseNum = rata.substring(4, 6).toIntOrNull() ?: 1
                val mesi = listOf("Gennaio", "Febbraio", "Marzo", "Aprile", "Maggio", "Giugno", "Luglio", "Agosto", "Settembre", "Ottobre", "Novembre", "Dicembre")
                val nomeMese = if (meseNum in 1..12) mesi[meseNum - 1] else "Mese $meseNum"
                "$nomeMese $anno"
            } else {
                rata
            }
        } catch (_: Exception) {
            rata
        }
    }
}
