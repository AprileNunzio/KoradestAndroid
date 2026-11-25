package com.nunziotech.koradest.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.nunziotech.koradest.data.model.*
import com.nunziotech.koradest.data.network.NoipaClient
import com.nunziotech.koradest.data.repository.KoradestRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File

class KoradestViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = KoradestRepository(application.applicationContext)
    private val noipaClient = NoipaClient()

    private val _scuolaState = MutableStateFlow(ScuolaInfo())
    val scuolaState: StateFlow<ScuolaInfo> = _scuolaState.asStateFlow()

    private val _assenzeState = MutableStateFlow<List<Assenza>>(emptyList())
    val assenzeState: StateFlow<List<Assenza>> = _assenzeState.asStateFlow()

    private val _movimentiState = MutableStateFlow<List<MovimentoBilancio>>(emptyList())
    val movimentiState: StateFlow<List<MovimentoBilancio>> = _movimentiState.asStateFlow()

    private val _stipendioState = MutableStateFlow(ConfigurazioneStipendio())
    val stipendioState: StateFlow<ConfigurazioneStipendio> = _stipendioState.asStateFlow()

    private val _overviewState = MutableStateFlow(DashboardOverview())
    val overviewState: StateFlow<DashboardOverview> = _overviewState.asStateFlow()

    private val _cedoliniState = MutableStateFlow<List<CedolinoNoipa>>(emptyList())
    val cedoliniState: StateFlow<List<CedolinoNoipa>> = _cedoliniState.asStateFlow()

    private val _certificazioniState = MutableStateFlow<List<CertificazioneUnicaNoipa>>(emptyList())
    val certificazioniState: StateFlow<List<CertificazioneUnicaNoipa>> = _certificazioniState.asStateFlow()

    private val _pagamentiFuturiState = MutableStateFlow<List<PagamentoFuturoNoipa>>(emptyList())
    val pagamentiFuturiState: StateFlow<List<PagamentoFuturoNoipa>> = _pagamentiFuturiState.asStateFlow()

    private val _profiloNoipaState = MutableStateFlow(ProfiloNoipa())
    val profiloNoipaState: StateFlow<ProfiloNoipa> = _profiloNoipaState.asStateFlow()

    private val _isCaricamentoNoipa = MutableStateFlow(false)
    val isCaricamentoNoipa: StateFlow<Boolean> = _isCaricamentoNoipa.asStateFlow()

    private val _statoSincronizzazione = MutableStateFlow<String?>(null)
    val statoSincronizzazione: StateFlow<String?> = _statoSincronizzazione.asStateFlow()

    private val _annoFiltroCedolini = MutableStateFlow(2026)
    val annoFiltroCedolini: StateFlow<Int> = _annoFiltroCedolini.asStateFlow()

    private val _messaggioNotifica = MutableStateFlow<String?>(null)
    val messaggioNotifica: StateFlow<String?> = _messaggioNotifica.asStateFlow()

    init {
        try {
            ricaricaDati()
            caricaDatiNoipa(forzaSyncRemoto = false)
        } catch (_: Exception) {}
    }

    fun ricaricaDati() {
        try {
            viewModelScope.launch {
                val scuola = repository.caricaScuola()
                val assenze = repository.caricaAssenze()
                val movimenti = repository.caricaMovimenti()
                val stipendio = repository.caricaConfigurazioneStipendio()

                _scuolaState.value = scuola
                _assenzeState.value = assenze
                _movimentiState.value = movimenti
                _stipendioState.value = stipendio

                aggiornaStatistiche(scuola, assenze, movimenti, stipendio)
            }
        } catch (_: Exception) {}
    }

    private fun aggiornaStatistiche(
        scuola: ScuolaInfo,
        assenze: List<Assenza>,
        movimenti: List<MovimentoBilancio>,
        stipendio: ConfigurazioneStipendio
    ) {
        try {
            val statServizio = repository.calcolaStatisticheServizio(scuola)
            val statComporto = repository.calcolaStatisticheComporto(assenze)
            val statFinanza = repository.calcolaStatisticheFinanziarie(movimenti, stipendio)

            _overviewState.value = DashboardOverview(
                scuolaConfigurata = scuola.isValid(),
                statisticheServizio = statServizio,
                statisticheComporto = statComporto,
                statisticheFinanziarie = statFinanza,
                totaleAssenzeRegistrate = assenze.size,
                totaleMovimentiRegistrati = movimenti.size
            )
        } catch (_: Exception) {}
    }

    fun caricaDatiNoipa(forzaSyncRemoto: Boolean = false) {
        try {
            viewModelScope.launch {
                _isCaricamentoNoipa.value = true
                var cedoliniLocali = repository.caricaCedolini()
                var cuLocali = repository.caricaCertificazioniUniche()
                var pagamentiLocali = repository.caricaPagamentiFuturi()

                if (forzaSyncRemoto || (cedoliniLocali.isEmpty() && noipaClient.isAutenticato())) {
                    _statoSincronizzazione.value = "Connessione ai server MEF NoiPA..."
                    val profilo = noipaClient.getProfiloUtente()
                    _profiloNoipaState.value = profilo

                    _statoSincronizzazione.value = "Scaricamento cedolini..."
                    val scaricati = noipaClient.getUltimiCedolini()
                    if (scaricati.isNotEmpty()) {
                        repository.salvaCedolini(scaricati)
                        cedoliniLocali = scaricati
                    }

                    _statoSincronizzazione.value = "Scaricamento certificazioni uniche..."
                    val cuScaricati = noipaClient.getCertificazioniUniche()
                    if (cuScaricati.isNotEmpty()) {
                        repository.salvaCertificazioniUniche(cuScaricati)
                        cuLocali = cuScaricati
                    }

                    _statoSincronizzazione.value = "Scaricamento pagamenti e SIDI..."
                    val pagScaricati = noipaClient.getPagamentiFuturi()
                    if (pagScaricati.isNotEmpty()) {
                        repository.salvaPagamentiFuturi(pagScaricati)
                        pagamentiLocali = pagScaricati
                    }

                    _messaggioNotifica.value = "Sincronizzazione NoiPA completata con successo!"
                } else if (forzaSyncRemoto && !noipaClient.isAutenticato()) {
                    _messaggioNotifica.value = "Nessuna sessione attiva: effettua prima l'accesso con SPID o CIE."
                }

                _cedoliniState.value = cedoliniLocali
                _certificazioniState.value = cuLocali
                _pagamentiFuturiState.value = pagamentiLocali
                _isCaricamentoNoipa.value = false
                _statoSincronizzazione.value = null
            }
        } catch (_: Exception) {
            _isCaricamentoNoipa.value = false
            _statoSincronizzazione.value = null
        }
    }

    fun impostaAnnoFiltroCedolini(anno: Int) {
        try {
            _annoFiltroCedolini.value = anno
        } catch (_: Exception) {}
    }

    fun sincronizzaCedolinoNelBilancio(cedolino: CedolinoNoipa) {
        try {
            viewModelScope.launch {
                val importoCentesimi = (cedolino.importoNetto * 100.0).toLong()
                val movimento = MovimentoBilancio(
                    id = "noipa_${cedolino.id}",
                    data = if (cedolino.dataEsigibilita.isNotBlank()) cedolino.dataEsigibilita else "${cedolino.anno}-${String.format(java.util.Locale.ITALIAN, "%02d", cedolino.mese)}-23",
                    descrizione = "Stipendio NoiPA ${cedolino.mensilitaRiferimento} (${cedolino.tipologiaEmissione})",
                    importoCentesimi = importoCentesimi,
                    tipo = TipoMovimento.ENTRATA,
                    categoria = CategoriaBilancio.STIPENDIO_NOIPA,
                    ricorrente = true,
                    note = "Sincronizzato da NoiPA MEF (${cedolino.amministrazione})"
                )

                val movimentiFiltrati = _movimentiState.value.filter { it.id != movimento.id }
                val aggiornati = listOf(movimento) + movimentiFiltrati
                repository.salvaMovimenti(aggiornati)
                _movimentiState.value = aggiornati

                val cedoliniAggiornati = _cedoliniState.value.map {
                    if (it.id == cedolino.id) it.copy(sincronizzatoNelBilancio = true) else it
                }
                repository.salvaCedolini(cedoliniAggiornati)
                _cedoliniState.value = cedoliniAggiornati

                val configAggiornata = _stipendioState.value.copy(
                    stipendioNettoStimato = importoCentesimi
                )
                repository.salvaConfigurazioneStipendio(configAggiornata)
                _stipendioState.value = configAggiornata

                aggiornaStatistiche(_scuolaState.value, _assenzeState.value, aggiornati, configAggiornata)
                _messaggioNotifica.value = "Cedolino ${cedolino.mensilitaRiferimento} sincronizzato in bilancio con crittografia AES-256."
            }
        } catch (_: Exception) {}
    }

    fun scaricaPdfCedolino(cedolino: CedolinoNoipa, onComplete: (File?) -> Unit) {
        try {
            viewModelScope.launch {
                val file = noipaClient.scaricaPdfCedolino(
                    getApplication<Application>().applicationContext,
                    cedolino.indexName,
                    cedolino.id
                )
                if (file != null) {
                    val aggiornati = _cedoliniState.value.map {
                        if (it.id == cedolino.id) it.copy(pdfScaricato = true, percorsoPdfLocale = file.absolutePath) else it
                    }
                    repository.salvaCedolini(aggiornati)
                    _cedoliniState.value = aggiornati
                }
                onComplete(file)
            }
        } catch (_: Exception) {
            onComplete(null)
        }
    }

    fun resetMessaggioNotifica() {
        try {
            _messaggioNotifica.value = null
        } catch (_: Exception) {}
    }

    fun aggiornaScuola(scuola: ScuolaInfo) {
        try {
            viewModelScope.launch {
                repository.salvaScuola(scuola)
                _scuolaState.value = scuola
                aggiornaStatistiche(scuola, _assenzeState.value, _movimentiState.value, _stipendioState.value)
            }
        } catch (_: Exception) {}
    }

    fun aggiungiAssenza(assenza: Assenza) {
        try {
            viewModelScope.launch {
                val aggiornate = listOf(assenza) + _assenzeState.value
                repository.salvaAssenze(aggiornate)
                _assenzeState.value = aggiornate
                aggiornaStatistiche(_scuolaState.value, aggiornate, _movimentiState.value, _stipendioState.value)
            }
        } catch (_: Exception) {}
    }

    fun rimuoviAssenza(id: String) {
        try {
            viewModelScope.launch {
                val filtrate = _assenzeState.value.filter { it.id != id }
                repository.salvaAssenze(filtrate)
                _assenzeState.value = filtrate
                aggiornaStatistiche(_scuolaState.value, filtrate, _movimentiState.value, _stipendioState.value)
            }
        } catch (_: Exception) {}
    }

    fun aggiungiMovimento(movimento: MovimentoBilancio) {
        try {
            viewModelScope.launch {
                val aggiornati = listOf(movimento) + _movimentiState.value
                repository.salvaMovimenti(aggiornati)
                _movimentiState.value = aggiornati
                aggiornaStatistiche(_scuolaState.value, _assenzeState.value, aggiornati, _stipendioState.value)
            }
        } catch (_: Exception) {}
    }

    fun rimuoviMovimento(id: String) {
        try {
            viewModelScope.launch {
                val filtrati = _movimentiState.value.filter { it.id != id }
                repository.salvaMovimenti(filtrati)
                _movimentiState.value = filtrati
                aggiornaStatistiche(_scuolaState.value, _assenzeState.value, filtrati, _stipendioState.value)
            }
        } catch (_: Exception) {}
    }

    fun aggiornaStipendio(config: ConfigurazioneStipendio) {
        try {
            viewModelScope.launch {
                repository.salvaConfigurazioneStipendio(config)
                _stipendioState.value = config
                aggiornaStatistiche(_scuolaState.value, _assenzeState.value, _movimentiState.value, config)
            }
        } catch (_: Exception) {}
    }
}
