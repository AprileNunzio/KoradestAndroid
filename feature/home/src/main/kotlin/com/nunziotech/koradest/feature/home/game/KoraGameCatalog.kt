package com.nunziotech.koradest.feature.home.game

import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

object KoraGameCatalog {

    val levels: List<GameLevel> = listOf(
        GameLevel(
            number = 1,
            title = "Il Cedolino NoiPA",
            subtitle = "Scopri le voci base dello stipendio",
            difficultyLabel = "Apprendista",
            gridSize = 4,
            timeLimitSeconds = 120,
            minWordLength = 3,
            targetScore = 260,
            twoStarScore = 440,
            threeStarScore = 650,
            themeWords = listOf("NOIPA", "NETTO", "LORDO", "IRPEF", "PAGA"),
            lesson = SchoolLesson(
                title = "Come leggere il Cedolino NoiPA",
                lawReference = "D.P.R. 275/1999 · Portale NoiPA MEF",
                summary = "Ogni mese il cedolino distingue le competenze fisse (stipendio tabellare, IIS, RPD o CIA) dalle trattenute previdenziali (INPS ex INPDAP) e fiscali (IRPEF e addizionali).",
                keyPoints = listOf(
                    "L'imponibile fiscale è il lordo meno i contributi previdenziali (circa 9,15%–11,15%).",
                    "I docenti ricevono la RPD (Retribuzione Professionale Docenti) e il personale ATA la CIA.",
                    "L'emissione ordinaria avviene intorno al 23 del mese; eventuali arretrati arrivano con emissioni speciali.",
                ),
                proTip = "Controlla sempre la voce 'Detrazioni lavoro dipendente': se hai avuto più contratti nello stesso anno, verifica il conguaglio di fine anno.",
            ),
        ),
        GameLevel(
            number = 2,
            title = "Il Contratto CCNL",
            subtitle = "Diritti e doveri nel comparto scuola",
            difficultyLabel = "Apprendista",
            gridSize = 4,
            timeLimitSeconds = 115,
            minWordLength = 3,
            targetScore = 320,
            twoStarScore = 520,
            threeStarScore = 760,
            themeWords = listOf("CCNL", "RUOLO", "ORARIO", "CLASSE", "SCUOLA"),
            lesson = SchoolLesson(
                title = "Orario di servizio e CCNL Istruzione",
                lawReference = "CCNL Istruzione e Ricerca 2019–2021 (Art. 43–44)",
                summary = "Il Contratto Collettivo Nazionale definisce ore di insegnamento frontale, attività funzionali all'insegnamento (40+40 ore) e l'orario di 36 ore settimanali del personale ATA.",
                keyPoints = listOf(
                    "Docenti: 25 ore (infanzia), 22+2 (primaria), 18 ore (secondaria I e II grado).",
                    "Attività funzionali: fino a 40 ore per Collegio Docenti/programmazione + 40 ore per Consigli di Classe.",
                    "Personale ATA: 36 ore settimanali, riducibili a 35 ore in scuole strutturate con turnazioni/orario prolungato.",
                ),
                proTip = "Le ore eccedenti oltre l'orario obbligatorio o oltre le 40+40 vanno retribuite col Fondo d'Istituto (FIS) o recuperate.",
            ),
        ),
        GameLevel(
            number = 3,
            title = "GPS e Supplenze",
            subtitle = "Graduatorie, punteggi e incarichi",
            difficultyLabel = "Apprendista",
            gridSize = 4,
            timeLimitSeconds = 115,
            minWordLength = 3,
            targetScore = 380,
            twoStarScore = 600,
            threeStarScore = 860,
            themeWords = listOf("PUNTI", "BANDO", "TITOLI", "MERITO", "CLASSE"),
            lesson = SchoolLesson(
                title = "Come funzionano le GPS e i punteggi",
                lawReference = "O.M. 88/2024 · Graduatorie Provinciali Supplenze",
                summary = "Le GPS si aggiornano ogni biennio e si dividono in I fascia (abilitati/specializzati) e II fascia. Il servizio specifico vale fino a 12 punti per anno scolastico.",
                keyPoints = listOf(
                    "166 giorni di servizio (o servizio continuativo dal 1° febbraio agli scrutini) valgono l'intero anno: 12 punti.",
                    "Il servizio aspecifico (su altra classe di concorso) vale la metà: fino a 6 punti all'anno.",
                    "I titoli culturali (Master, Perfezionamento, CLIL, Certificazioni informatiche) si sommano ma hanno tetti massimi.",
                ),
                proTip = "Nella domanda di scelta delle 150 preferenze, l'ordine conta: se salti una sede o una tipologia di cattedra vieni considerato rinunciatario per quella preferenza.",
            ),
        ),
        GameLevel(
            number = 4,
            title = "Ferie e Festività",
            subtitle = "Giorni di riposo e monetizzazione",
            difficultyLabel = "Esperto",
            gridSize = 4,
            timeLimitSeconds = 110,
            minWordLength = 3,
            targetScore = 440,
            twoStarScore = 680,
            threeStarScore = 960,
            themeWords = listOf("FERIE", "GIORNI", "RIPOSO", "ESTATE", "PREMIO"),
            lesson = SchoolLesson(
                title = "Ferie, Festività Soppresse e Pagamento al 30 Giugno",
                lawReference = "CCNL Scuola Art. 13–14 · Corte di Cassazione ord. 16715/2024",
                summary = "Il personale scolastico matura 30 giorni di ferie (32 dopo 3 anni di servizio) più 4 giorni di festività soppresse all'anno.",
                keyPoints = listOf(
                    "I supplenti al 30 giugno NON possono vedersi sottratte automaticamente le ferie nei giorni di sospensione delle lezioni senza richiesta.",
                    "Secondo la Cassazione, il Dirigente deve invitare formalmente per iscritto a fruire delle ferie; altrimenti vanno monetizzate.",
                    "I 4 giorni di festività soppresse scadono a fine anno scolastico e non si riportano all'anno successivo.",
                ),
                proTip = "Conserva le comunicazioni della segreteria: se non hai ricevuto l'invito scritto formale, puoi richiedere l'indennità sostitutiva per ferie non godute.",
            ),
        ),
        GameLevel(
            number = 5,
            title = "Permessi e Legge 104",
            subtitle = "Tutele personali e familiari",
            difficultyLabel = "Esperto",
            gridSize = 4,
            timeLimitSeconds = 105,
            minWordLength = 3,
            targetScore = 500,
            twoStarScore = 760,
            threeStarScore = 1060,
            themeWords = listOf("LEGGE", "TUTELA", "CURA", "FAMIGLIA", "DIRITTI"),
            lesson = SchoolLesson(
                title = "Permessi retribuiti e Legge 104/1992",
                lawReference = "Legge 104/1992 Art. 33 · D.Lgs. 105/2022 · CCNL Art. 15",
                summary = "Oltre ai 3 giorni di permesso per motivi personali/familiari (anche per supplenti al 30/06 e 31/08 dal CCNL 2019–21!), la L.104 garantisce 3 giorni mensili retribuiti.",
                keyPoints = listOf(
                    "Dal CCNL 2019–21, i 3 giorni di permesso per motivi personali sono retribuiti anche per i contratti a tempo determinato annuali/fino al 30 giugno.",
                    "La L.104/92 concede 3 giorni al mese retribuiti e coperti da contribuzione figurativa, senza decurtazione di ferie o tredicesima.",
                    "Con il D.Lgs. 105/2022 è stato eliminato il 'referente unico': più familiari possono alternarsi nei 3 giorni mensili.",
                ),
                proTip = "I permessi per motivi personali (Art. 15) si documentano anche mediante autocertificazione, senza obbligo di giustificativi medici.",
            ),
        ),
        GameLevel(
            number = 6,
            title = "Modello 730 e Detrazioni",
            subtitle = "Recupera il 19% delle spese",
            difficultyLabel = "Esperto",
            gridSize = 4,
            timeLimitSeconds = 105,
            minWordLength = 3,
            targetScore = 560,
            twoStarScore = 840,
            threeStarScore = 1180,
            themeWords = listOf("FISCO", "SPESE", "MEDICO", "CREDITO", "BONUS"),
            lesson = SchoolLesson(
                title = "Detrazioni 730: spese mediche, sport e affitto",
                lawReference = "D.P.R. 917/1986 (TUIR Art. 15 e Art. 16)",
                summary = "Il Modello 730 permette di recuperare il 19% di moltissime spese pagate con strumenti tracciabili (carta, bancomat, bonifico) direttamente in busta paga NoiPA a luglio.",
                keyPoints = listOf(
                    "Spese mediche: franchigia di 129,11 €; sulla parte eccedente recuperi il 19% (farmaci e visite SSN detraibili anche in contanti).",
                    "Sport figli (5–18 anni): 19% fino a 210 € per figlio; asilo nido: 19% fino a 632 € per figlio.",
                    "Attenzione alle doppie CU (NoiPA + NASpI INPS): somma sempre i redditi per evitare sorprese di conguaglio!",
                ),
                proTip = "Usa la sezione Consulente Fiscale di Koradest per tenere d'occhio la franchigia dei 129,11 € durante tutto l'anno.",
            ),
        ),
        GameLevel(
            number = 7,
            title = "Fondo Espero e TFR",
            subtitle = "Previdenza complementare scuola",
            difficultyLabel = "Esperto",
            gridSize = 4,
            timeLimitSeconds = 100,
            minWordLength = 3,
            targetScore = 620,
            twoStarScore = 920,
            threeStarScore = 1280,
            themeWords = listOf("ESPERO", "FONDO", "QUOTA", "FUTURO", "RISPARMIO"),
            lesson = SchoolLesson(
                title = "Fondo Espero: contributo Stato e vantaggio fiscale",
                lawReference = "D.Lgs. 252/2005 · Accordo ARAN 16/11/2023 (Silenzio-Assenso)",
                summary = "Fondo Espero è il fondo pensione negoziale del personale scolastico. Aderendo ottieni un contributo gratuito dell'1% a carico dello Stato e una tassazione finale molto più bassa del TFR.",
                keyPoints = listOf(
                    "Versando almeno l'1% del tuo stipendio, lo Stato aggiunge un ulteriore 1% gratis ogni mese.",
                    "I contributi sono deducibili dall'IRPEF fino a 5.164,57 €/anno (risparmio fiscale immediato dal 23% al 43%).",
                    "Alla pensione, Espero è tassato dal 15% fino al 9% (dopo 35 anni), contro almeno il 23% del TFR statale.",
                ),
                proTip = "I neoassunti in ruolo hanno 9 mesi per esprimere la scelta su Espero prima dell'adesione automatica per silenzio-assenso.",
            ),
        ),
        GameLevel(
            number = 8,
            title = "Fasce ARAN e Carriera",
            subtitle = "Anzianità e ricostruzione",
            difficultyLabel = "Maestro",
            gridSize = 4,
            timeLimitSeconds = 100,
            minWordLength = 3,
            targetScore = 680,
            twoStarScore = 1000,
            threeStarScore = 1380,
            themeWords = listOf("FASCIA", "SCATTO", "RUOLO", "STORIA", "STIPENDIO"),
            lesson = SchoolLesson(
                title = "Ricostruzione di Carriera e Fasce Stipendiali ARAN",
                lawReference = "D.Lgs. 297/1994 Art. 485 · D.L. 69/2023 Art. 14",
                summary = "Lo stipendio scolastico cresce automaticamente al raggiungimento delle fasce di anzianità: 0, 9, 15, 21, 28 e 35 anni di servizio riconosciuto.",
                keyPoints = listOf(
                    "Dopo l'anno di prova, la domanda di ricostruzione di carriera si presenta tra il 1° settembre e il 31 dicembre.",
                    "Grazie al D.L. 69/2023 (per i nuovi immessi), il servizio preruolo viene valutato integralmente per intero senza la vecchia 'temporizzazione' ridotta.",
                    "Il diritto agli arretrati retributivi si prescrive in 5 anni: controlla la tua fascia nella scheda Carriera!",
                ),
                proTip = "Verifica nella sezione Consulente Fiscale -> Simulatore & ARAN se il tuo tabellare NoiPA coincide con la tua fascia di anzianità.",
            ),
        ),
        GameLevel(
            number = 9,
            title = "Carta del Docente",
            subtitle = "Formazione, libri e tecnologia",
            difficultyLabel = "Maestro",
            gridSize = 5,
            timeLimitSeconds = 110,
            minWordLength = 3,
            targetScore = 760,
            twoStarScore = 1120,
            threeStarScore = 1550,
            themeWords = listOf("CARTA", "LIBRI", "CORSI", "MUSEI", "TABLET", "BONUS"),
            lesson = SchoolLesson(
                title = "Carta del Docente: chi ne ha diritto e come si spende",
                lawReference = "Legge 107/2015 Art. 1 c. 121 · Sentenza CGUE C-450/21",
                summary = "Un contributo annuale per l'aggiornamento professionale dei docenti: libri, corsi accreditati, hardware, software, musei, cinema e teatro.",
                keyPoints = listOf(
                    "Spetta ai docenti di ruolo e, a seguito della giurisprudenza europea e italiana, anche ai supplenti con contratto annuale al 31 agosto (e su ricorso/estensione al 30 giugno).",
                    "I buoni non spesi nell'anno scolastico restano disponibili nell'anno successivo (validità biennale).",
                    "Puoi acquistare PC, tablet, e-reader, abbonamenti a riviste scientifiche e corsi di laurea/master.",
                ),
                proTip = "Tieni sempre traccia degli anni di supplenza svolti dal 2016 in poi: la prescrizione per richiedere le annualità pregresse è di 5 anni.",
            ),
        ),
        GameLevel(
            number = 10,
            title = "Malattia e Comporto",
            subtitle = "Visite fiscali e tutela della salute",
            difficultyLabel = "Maestro",
            gridSize = 5,
            timeLimitSeconds = 105,
            minWordLength = 3,
            targetScore = 840,
            twoStarScore = 1220,
            threeStarScore = 1680,
            themeWords = listOf("SALUTE", "VISITA", "MEDICO", "TERAPIA", "RIPOSO", "CERTIF"),
            lesson = SchoolLesson(
                title = "Assenza per Malattia, Fasce Orarie e Comporto",
                lawReference = "CCNL Scuola Art. 17 · Messaggio INPS 4640/2023",
                summary = "Il personale di ruolo ha diritto alla conservazione del posto fino a 18 mesi di malattia nell'ultimo triennio (prorogabili di altri 18 mesi non retribuiti in casi gravi).",
                keyPoints = listOf(
                    "Le fasce di reperibilità per la visita fiscale sono state uniformate: 10:00–12:00 e 17:00–19:00, tutti i giorni compresi festivi.",
                    "Le terapie salvavita (es. chemioterapia, emodialisi) e i relativi giorni di ricovero/effetti collaterali sono ESCLUSI dal calcolo del comporto e retribuiti al 100%.",
                    "Nei primi 10 giorni di ogni episodio di malattia si applica la trattenuta Brunetta (riduzione della sola quota accessoria RPD/CIA).",
                ),
                proTip = "I ricoveri ospedalieri, i day-hospital e le convalescenze post-ricovero sono esenti dalla trattenuta Brunetta!",
            ),
        ),
        GameLevel(
            number = 11,
            title = "PTOF e Organi Collegiali",
            subtitle = "Governance democratica della scuola",
            difficultyLabel = "Dirigente",
            gridSize = 5,
            timeLimitSeconds = 100,
            minWordLength = 4,
            targetScore = 920,
            twoStarScore = 1350,
            threeStarScore = 1850,
            themeWords = listOf("PTOF", "PIANO", "GIUNTA", "VERBAL", "COLLEGIO", "CONSIGLIO"),
            lesson = SchoolLesson(
                title = "PTOF, Collegio Docenti e Consiglio d'Istituto",
                lawReference = "D.Lgs. 297/1994 (Testo Unico) · Legge 107/2015",
                summary = "La scuola italiana è governata da organi collegiali con competenze distinte: didattiche al Collegio Docenti, amministrativo-organizzative al Consiglio d'Istituto.",
                keyPoints = listOf(
                    "Il PTOF (Piano Triennale dell'Offerta Formativa) è elaborato dal Collegio Docenti e approvato dal Consiglio d'Istituto.",
                    "Il Collegio Docenti delibera su programmazione, libri di testo, valutazione e piano annuale delle attività.",
                    "Il Consiglio d'Istituto approva il Programma Annuale (bilancio), il Regolamento d'Istituto e il calendario adattato.",
                ),
                proTip = "Ogni docente ha diritto di far mettere a verbale il proprio dissenso motivato durante il Collegio Docenti o lo scrutinio.",
            ),
        ),
        GameLevel(
            number = 12,
            title = "Mobilità e Vincoli",
            subtitle = "Trasferimenti e assegnazioni",
            difficultyLabel = "Dirigente",
            gridSize = 5,
            timeLimitSeconds = 100,
            minWordLength = 4,
            targetScore = 1020,
            twoStarScore = 1480,
            threeStarScore = 2000,
            themeWords = listOf("SEDE", "VINCOLO", "DEROGA", "DOMANDA", "PROVINCIA", "COMUNE"),
            lesson = SchoolLesson(
                title = "Mobilità Territoriale, Vincolo Triennale e Deroghe",
                lawReference = "CCNI Mobilità 2025–2028 · D.Lgs. 59/2017 Art. 13",
                summary = "I docenti neoassunti sono soggetti a un vincolo di permanenza triennale nella sede di titolarità, ma esistono deroghe fondamentali per tutela familiare.",
                keyPoints = listOf(
                    "Deroghe al vincolo: genitori con figli minori di 16 anni, caregiver L.104 (art. 33 c.3/5/6), personale con disabilità personale.",
                    "L'Assegnazione Provvisoria permette di avvicinarsi temporaneamente per un anno scolastico al coniuge, figli o genitori.",
                    "Il punteggio di continuità premia la permanenza nella stessa scuola dopo almeno 3 anni consecutivi.",
                ),
                proTip = "Controlla sempre la graduatoria interna d'istituto pubblicata in primavera per verificare il tuo punteggio di continuità e famiglia.",
            ),
        ),
        GameLevel(
            number = 13,
            title = "Maternità e Congedi",
            subtitle = "Tutela della genitorialità",
            difficultyLabel = "Dirigente",
            gridSize = 5,
            timeLimitSeconds = 95,
            minWordLength = 4,
            targetScore = 1120,
            twoStarScore = 1600,
            threeStarScore = 2150,
            themeWords = listOf("MADRE", "PADRE", "FIGLIO", "CONGEDO", "BIMBO", "TUTELA"),
            lesson = SchoolLesson(
                title = "Congedo di Maternità, Paternità e Parentale",
                lawReference = "D.Lgs. 151/2001 · Leggi di Bilancio 2024–2026",
                summary = "La genitorialità nella scuola è fortemente tutelata: congedo obbligatorio al 100%, paternità obbligatoria di 10 giorni e congedo parentale potenziato.",
                keyPoints = listOf(
                    "Congedo obbligatorio di maternità (5 mesi): retribuito al 100% e valido integralmente ai fini di ferie, tredicesima e punteggio.",
                    "Congedo parentale: primi 30 giorni retribuiti al 100% (CCNL scuola), più fino a 3 mesi all'80% entro i 6 anni del bambino.",
                    "Malattia del bambino fino a 3 anni: 30 giorni all'anno retribuiti al 100% (CCNL scuola)!",
                ),
                proTip = "Il congedo parentale si può fruire fino ai 12 anni del figlio; i primi 30 giorni al 100% sono un diritto specifico del contratto scuola.",
            ),
        ),
        GameLevel(
            number = 14,
            title = "Pensione e Riscatto",
            subtitle = "Contributi, laurea e previdenza",
            difficultyLabel = "Leggenda",
            gridSize = 5,
            timeLimitSeconds = 95,
            minWordLength = 4,
            targetScore = 1220,
            twoStarScore = 1750,
            threeStarScore = 2350,
            themeWords = listOf("LAUREA", "QUOTA", "RISCATTO", "ANNI", "PENSIONE", "INPS"),
            lesson = SchoolLesson(
                title = "Pensione Scuola e Riscatto della Laurea",
                lawReference = "Legge 214/2011 · D.L. 4/2019 (Riscatto Agevolato)",
                summary = "Nel comparto scuola si va in pensione con decorrenza unica dal 1° settembre di ogni anno, presentando domanda su Polis Istanze Online entro l'autunno precedente.",
                keyPoints = listOf(
                    "Pensione di vecchiaia: 67 anni con almeno 20 anni di contributi; anticipata: 42 anni e 10 mesi (uomini) o 41 anni e 10 mesi (donne).",
                    "Riscatto agevolato della laurea: costo forfettario fisso (circa 6.000 €/anno di corso) e deducibile integralmente dall'IRPEF.",
                    "Controlla sempre l'Estratto Conto Contributivo INPS (ex INPDAP) per verificare che tutte le supplenze brevi siano accreditate.",
                ),
                proTip = "Prima di riscattare la laurea, verifica se i periodi ricadono nel sistema contributivo (post-1996) e simula il risparmio IRPEF.",
            ),
        ),
        GameLevel(
            number = 15,
            title = "Diritti Sindacali e RSU",
            subtitle = "Assemblee, contrattazione e FIS",
            difficultyLabel = "Leggenda",
            gridSize = 5,
            timeLimitSeconds = 90,
            minWordLength = 4,
            targetScore = 1350,
            twoStarScore = 1920,
            threeStarScore = 2600,
            themeWords = listOf("SINDAC", "ASSEMB", "FIS", "PREMIO", "CONTRAT", "ACCORDO"),
            lesson = SchoolLesson(
                title = "RSU, Assemblee Sindacali e Contrattazione d'Istituto",
                lawReference = "CCNL Scuola Art. 30–31 · Statuto dei Lavoratori (L. 300/1970)",
                summary = "Ogni scuola ha una RSU (Rappresentanza Sindacale Unitaria) eletta dal personale ogni 3 anni, che contratta col Dirigente la ripartizione del Fondo d'Istituto (FIS).",
                keyPoints = listOf(
                    "Ogni lavoratore della scuola ha diritto a 10 ore annue di assemblea sindacale in orario di servizio, regolarmente retribuite.",
                    "La contrattazione integrativa d'istituto stabilisce i criteri per compensi accessori, incarichi, sicurezza e diritto alla disconnessione.",
                    "Il diritto alla disconnessione (CCNL 2019–21) tutela il personale da email e comunicazioni lavorative fuori orario.",
                ),
                proTip = "Chiedi alla RSU della tua scuola copia del Contratto Integrativo d'Istituto per conoscere i compensi previsti per progetti e incarichi!",
            ),
        ),
    )

    /**
     * Curated Italian word bank (uppercase, accent-free for tile matching) combining
     * school/legal/financial terminology and common Italian words (3-9 letters).
     */
    val validWords: Set<String> by lazy {
        buildSet {
            levels.forEach { level ->
                level.themeWords.forEach { add(it.uppercase()) }
            }
            WORD_BANK_CHUNKS.forEach { chunk ->
                addAll(chunk.split(' '))
            }
        }
    }

    private val WORD_BANK_CHUNKS: List<String> = listOf(
        "ALA ALE ALI AMO AMA AMI ANO APE API ARA ARE ARO ART ATA ATO BAR BEL BEN BIS BLU BOA BOX BUE BUS CANE CAS CHE CHI CIA CIO COL CON COR COS CUI CUN DAI DAL DAN DAR DEA DEI DEL DEO DIA DIO DIR DON DUE DUO ECO ERA ERI ERO ETA EUR FAI FAN FAR FAU FEI FIE FIN FIS FUI FUL GAS GEL GIA GIO GIU GLI GPS GRU HAI HAN IER IIS IRA IRE IVA LAI LEI LIR LOR LUI MAI MAL MAN MAR MEF MEL MIO MIA MIE MIS MIT MOI MOR NEI NEL NEO NOI NON NOR OCA ODA ODE ODI OFA OGI OHI OIM OLA OLE OLI OMO ORA ORE ORI ORO OSA OSI OSO OTA PAI PAL PAN PAR PAX PEI PEL PER PES PIA PIE PIO PIU POI POR PRO PUO PUR QUA QUI RAI RAM RAR RAS REA REI REM REO RES RHO RIA RIO RPD RSU SAI SAL SAN SAR SCI SEA SEI SEL SEN SEO SER SET SIA SIE SIL SIN SIO SIS SOL SON SOR SOS SUD SUI SUL SUO SUA SUE TAI TAL TAN TAR TEA TEI TEL TEN TEO TER TFR TIA TIC TIE TIL TIN TIO TIP TIR TIS TOP TOR TRA TRE TRI TUA TUE TUI TUO UBA UFO UGO UNA UNE UNI UNO URA URL USA USI USO UVA UVE VAI VAL VAN VAR VAS VEI VEL VEN VER VIA VIE VIM VIN VIO VIP VIS VOI VOL VOT ZIA ZIE ZII ZIO ZOO ACCO ACQU AGIO AGRO ALBA ALBO ALFA ALGA ALMA ALPE ALTA ALTE ALTI ALTO AMAI AMAR AMBO AMEN AMIA AMOR ANCA ANDA ANNI ANNO ANSA ANTE ANTI APRI ARAB ARAN ARCA ARCO ARDA AREA AREE ARGO ARIA ARIE ARMA ARME ARMI ARTE ARTI ARTO ASCE ASIA ASMA ASPA ASPO ASSE ASSI ASTA ASTE ATRI ATTI ATTO AULA AULE AURA AURE AUTO AVAL AVER AVIA AVIO AVRA AVRO BABA BABO BACA BACI BACO BADA BADI BADO BAFF BAGA BAIA BAIE BAIO BALA BALE BALI BALO BAMA BANA BANC BAND BANI BARA BARE BARI BARO BASA BASE BASI",
        "BASO BATA BATE BATI BATO BAUL BAVA BAVE BAZA BEAI BEAR BEBE BEBO BECA BECO BEDA BEFA BEGA BELA BELE BELI BELO BENE BENI BERE BERI BERO BETA BETE BEVA BEVE BEVI BEVO BICA BICI BICO BIDA BIDE BIEL BIFA BIGA BIGE BIGI BIGO BILA BILE BILI BILO BIMA BINA BINE BINI BINO BIOS BIRA BIRI BIRO BISA BISE BISI BISO BITA BITE BITI BITO BIVA BIVO BIZA BLOC BLOK BLUS BOBA BOBE BOBI BOBO BOCA BOCI BOCO BODA BODE BODI BODO BOER BOFA BOGA BOGE BOGI BOGO BOIA BOIE BOIO BOLA BOLE BOLI BOLO BOMA BOME BOMI BOMO BONA BONE BONI BONO BOOM BORA BORE BORI BORO BOSA BOSE BOSI BOSO BOTA BOTE BOTI BOTO BOVA BOVE BOVI BOVO BOZA BOZE BOZI BOZO BRAM BRAN BRAS BRIA BRIG BRIO BROS BRUA BRUE BRUI BRUO BUBA BUBE BUBI BUBO BUCA BUCE BUCI BUCO BUDA BUDE BUDI BUDO BUFA BUFE BUFI BUFO BUGA BUGE BUGI BUGO BUIA BUIE BUII BUIO BULA BULE BULI BULO BUMA BUNA BUNE BUNI BUNO BURA BURE BURI BURO BUSA BUSE BUSI BUSO BUTA BUTE BUTI BUTO BUVA BUVE BUVI BUVO BUZA BUZE BUZI BUZO CADA CADE CADI CADO CAFE CAIO CALA CALE CALI CALO CAMA CAME CAMI CAMO CANA CANI CANO CAPA CAPE CAPI CAPO CARA CARE CARI CARO CASA CASE CASI CASO CATA CATE CATI CATO CAVA CAVE CAVI CAVO CCNL CEDA CEDE CEDI CEDO CELA CELE CELI CELO CENA CENE CENI CENO CEPA CEPE CEPI CEPO CERA CERE CERI CERO CESA CESE CESI CESO CETA CETE CETI CETO CHEF CIBA CIBE CIBI CIBO CICA CICE CICI CICO CIMA CIME CIMI CIMO CINA CINE CINI CINO CITA CITE CITI CITO CIVA CIVE CIVI CIVO CLAN CLIP CLUB COBA COCA COCE COCI COCO CODA CODE CODI CODO COLA COLE COLI COLO COMA COME COMI COMO CONA CONE CONI CONO COPA COPE COPI COPO CORA CORE CORI CORO COSA COSE COSI COSO COTA COTE COTI COTO COVA COVE COVI COVO CRAC CRAN CREA CREE CREI CREO CRIA CRIE CRII CRIO CUBA CUBE CUBI CUBO CUCA CUCE CUCI CUCO CUDA CULA CULE CULI CULO CUMA CUNA CUNE CUNI",
        "CUNO CUPA CUPE CUPI CUPO CURA CURE CURI CURO CUSA CUSE CUSI CUSO CUTA CUTE CUTI CUTO DADA DADE DADI DADO DAIA DAMA DAME DAMI DAMO DANA DANE DANI DANO DARE DARI DARO DATA DATE DATI DATO DAVA DAVE DAVI DAVO DAZI DEBA DEBE DEBI DEBO DECA DECE DECI DECO DEDA DEDE DEDI DEDO DELA DELE DELI DELO DEMA DEME DEMI DEMO DENA DENE DENI DENO DEPA DEPE DEPI DEPO DERA DERE DERI DERO DESA DESE DESI DESO DETA DETE DETI DETO DEVA DEVE DEVI DEVO DICA DICE DICI DICO DIDA DIDE DIDI DIDO DIEB DIED DIEL DIEM DIEN DIER DIES DIET DIGA DIGE DIGI DIGO DILA DILE DILI DILO DIMA DIME DIMI DIMO DINA DINE DINI DINO DIOS DIPA DIPE DIPI DIPO DIRA DIRE DIRI DIRO DISA DISE DISI DISO DITA DITE DITI DITO DIVA DIVE DIVI DIVO DOBA DOBE DOBI DOBO DOCA DOCE DOCI DOCO DODA DODE DODI DODO DOGA DOGE DOGI DOGO DOLA DOLE DOLI DOLO DOMA DOME DOMI DOMO DONA DONE DONI DONO DOPA DOPE DOPI DOPO DORA DORE DORI DORO DOSA DOSE DOSI DOSO DOTA DOTE DOTI DOTO DOVA DOVE DOVI DOVO DRAG DRAM DROP DUAL DUBA DUCA DUCE DUCI DUCO DUDA DUDE DUDI DUDO DUEL DUET DUGA DUGE DUGI DUGO DULA DULE DULI DULO DUMA DUME DUMI DUMO DUNA DUNE DUNI DUNO DUOL DUOM DUPA DUPE DUPI DUPO DURA DURE DURI DURO DUSA DUSE DUSI DUSO DUTA DUTE DUTI DUTO EBBE EBBI EBRA EBRE EBRI EBRO ECCA ECCE ECCI ECCO ECOS EDDA EDEL EDEN EDIL EDIT EDRA EFOD EGIA EGIO EGIR EGUA EGUE EGUI EGUO EHM ELBA ELCE ELCI ELIA ELIO ELIS ELLA ELLE ELLI ELLO ELMA ELME ELMI ELMO ELSA ELSE ELSI ELSO ELUA ELUE ELUI ELUO EMIR EMMA EMPI EMUL ENEA ENEO ENNE ENNI ENNO ENTE ENTI ENTO EOLA EOLE EOLI EOLO EPOS EQUA EQUE EQUI EQUO ERBA ERBE ERBI ERBO ERGA ERGE ERGI ERGO ERIA ERIE ERII ERIO ERMA ERME ERMI ERMO EROS ERRA ERRE ERRI ERRO ERTA ERTE ERTI ERTO ESCA ESCE ESCI ESCO ESIL ESIT ESON ESOP ESPI ESPO ESSA ESSE ESSI ESSO ESTA ESTE ESTI ESTO ESUL ETAN",
        "ETER ETIC ETIL ETNA ETNI ETRA ETTA ETTE ETTI ETTO EURA EURE EURI EURO EVAS EVEN EVER EVIT EVOE EXEM EXIT EXPO FABA FABE FABI FABO FACA FACE FACI FACO FADA FADE FADI FADO FAGA FAGE FAGI FAGO FAIA FAIE FAII FAIO FALA FALE FALI FALO FAMA FAME FAMI FAMO FANA FANE FANI FANO FAPA FARA FARE FARI FARO FASA FASE FASI FASO FATA FATE FATI FATO FAVA FAVE FAVI FAVO FAZA FAZE FAZI FAZO FECE FECI FEDA FEDE FEDI FEDO FEGA FELA FELE FELI FELO FEMA FEME FEMI FEMO FENA FENE FENI FENO FERA FERE FERI FERO FESA FESE FESI FESO FETA FETE FETI FETO FEUD FIAT FIBA FICA FICE FICI FICO FIDA FIDE FIDI FIDO FIEA FIEE FIEI FIEO FIFA FIFE FIFI FIFO FIGA FIGE FIGI FIGO FILA FILE FILI FILO FILM FIMA FIME FIMI FIMO FINA FINE FINI FINO FION FIOR FIPA FIRA FIRE FIRI FIRO FISA FISE FISI FISO FITA FITE FITI FITO FIVA FIVE FIVI FIVO FLAN FLAT FLAX FLEA FLED FLEW FLEX FLIP FLIT FLOE FLOG FLOP FLOW FLUB FLUE FLUX FOCA FOCE FOCI FOCO FODA FODE FODI FODO FOGA FOGE FOGI FOGO FOLA FOLE FOLI FOLO FOLK FOMA FOME FOMI FOMO FONA FONE FONI FONO FONT FOPA FORA FORE FORI FORO FOSA FOSE FOSI FOSO FOTA FOTE FOTI FOTO FOVA FOVE FOVI FOVO FRAC FRAN FRAY FREE FRET FRIA FRIE FRII FRIO FROG FROM FROW FUBA FUBE FUBI FUBO FUCA FUCE FUCI FUCO FUDA FUGA FUGE FUGI FUGO FUIA FUIE FUII FUIO FULA FULE FULI FULO FUMA FUME FUMI FUMO FUNA FUNE FUNI FUNO FUPA FURA FURE FURI FURO FUSA FUSE FUSI FUSO FUTA FUTE FUTI FUTO GAGA GAGE GAGI GAGO GAIA GAIE GAII GAIO GALA GALE GALI GALO GAMA GAME GAMI GAMO GANA GANE GANI GANO GAPA GARA GARE GARI GARO GASA GASE GASI GASO GATA GATE GATI GATO GAVA GAVE GAVI GAVO GAZA GAZE GAZI GAZO GELA GELE GELI GELO GEMA GEME GEMI GEMO GENA GENE GENI GENO GERA GERE GERI GERO GESA GESE GESI GESO GETA GETE GETI GETO GIGA GIGE GIGI GIGO GILA GILE GILI GILO GIMA GIME GIMI",
        "GIMO GINA GINE GINI GINO GIPA GIRA GIRE GIRI GIRO GISA GISE GISI GISO GITA GITE GITI GITO GIVA GIVE GIVI GIVO GLIA GLIE GLII GLIO GLOM GLOP GLOW GLUE GLUG GLUM GLUT GNAR GNAT GNAW GNUS GOBA GOBE GOBI GOBO GOCA GOCE GOCI GOCO GODA GODE GODI GODO GOGA GOGE GOGI GOGO GOLA GOLE GOLI GOLO GOLF GOMA GOME GOMI GOMO GONA GONE GONI GONO GONG GOPA GORA GORE GORI GORO GOSA GOSE GOSI GOSO GOTA GOTE GOTI GOTO GOVA GOVE GOVI GOVO GOZA GOZE GOZI GOZO GRAB GRAD GRAM GRAN GRAY GREW GREY GRID GRIG GRIM GRIN GRIP GRIT GROG GROK GROW GRUB GRUE GRUM GUAI GUAN GUAR GUFA GUFE GUFI GUFO GUGA GUGE GUGI GUGO GULA GULE GULI GULO GUMA GUME GUMI GUMO GUNA GUNE GUNI GUNO GUPA GURA GURE GURI GURO GUSA GUSE GUSI GUSO GUTA GUTE GUTI GUTO HACK HADA HADE HADI HADO HAGA HAGE HAGI HAGO HAIA HAIE HAII HAIO HALA HALE HALI HALO HAMA HAME HAMI HAMO HANA HANE HANI HANO HAPA HARA HARE HARI HARO HASA HASE HASI HASO HATA HATE HATI HATO HAVA HAVE HAVI HAVO HAZA HAZE HAZI HAZO HERO HERT HIGH HILT HINT HIRE HIVE HOAX HOLD HOLE HOME HONE HOOD HOOF HOOK HOOP HOOT HOPE HORN HOSE HOST HOUR HOVE HOWL HUGE HULK HULL HUMP HUNG HUNK HUNT HURL HURT HUSH HUSK HYMN HYPE IATO IBIS ICON IDEA IDEE IDEI IDEO IDOL IDRA IDRE IDRI IDRO IENA IENE IENI IENO IERI IGLU IGNA IGNE IGNI IGNO ILCE ILIA ILIE ILII ILIO ILLA ILLE ILLI ILLO ILOT IMAM IMAN IMBI IMBO IMEN IMIA IMIE IMII IMIO IMMA IMME IMMI IMMO IMPA IMPE IMPI IMPO INCA INCE INCI INCO INDA INDE INDI INDO INFO INGA INGE INGI INGO INIA INIE INII INIO INNA INNE INNI INNO INPS INRA INRE INRI INRO INSA INSE INSI INSO INTA INTE INTI INTO INVA INVE INVI INVO IODA IODE IODI IODO IOLA IOLE IOLI IOLO IONA IONE IONI IONO IOTA IOTE IOTI IOTO IPER IPNO IPSA IPSE IPSI IPSO IRAI IRAN IRAR IRAT IRCA IRCE IRCI IRCO IRDA IRDE IRDI IRDO IREA IREE IREI",
        "IREO IRGA IRGE IRGI IRGO IRIA IRIE IRII IRIO IRMA IRME IRMI IRMO IRNA IRNE IRNI IRNO IRON IRPA IRPE IRPI IRPO IRRA IRRE IRRI IRRO IRSA IRSE IRSI IRSO IRTA IRTE IRTI IRTO ISBA ISBE ISBI ISBO ISCA ISCE ISCI ISCO ISEE ISIA ISIE ISII ISIO ISLA ISLE ISLI ISLO ISMA ISME ISMI ISMO ISNA ISNE ISNI ISNO ISOL ISPA ISPE ISPI ISPO ISSA ISSE ISSI ISSO ISTA ISTE ISTI ISTO ITAL ITEM ITER ITIS ITRA ITRE ITRI ITRO ITTA ITTE ITTI ITTO IUGA IUGE IUGI IUGO IULA IULE IULI IULO IURA IURE IURI IURO IUTA IUTE IUTI IUTO IVAI IVAR IVAT IVEA IVEE IVEI IVEO IVIA IVIE IVII IVIO IVRA IVRE IVRI IVRO JAZZ JEEP JELL JERK JEST JIBE JILT JINX JIVE JOBS JOCK JOEY JOIN JOKE JOLT JOSH JOTA JOYS JUDO JUGS JUJU JUKE JUMP JUNE JUNK JURA JURY JUST JUTE JUTS KAKI KALE KAMI KANA KANT KAPA KAPO KARA KART KATA KAVA KEEL KEEN KEEP KELP KELT KEMP KENT KEPT KERB KERF KERN KEYS KHAN KICK KIDS KILL KILN KILO KILT KIND KING KINK KINO KIPS KIRK KISS KITE KITH KITS KIWI KNAP KNEE KNEW KNIT KNOB KNOT KNOW KNUR KOAN KOEL KOHL KOJI KOLA KOLO KONK KOOK KOPH KOPS KORA KORE KORS KOTO KRIS KUDO KUDU KUES KURU KVAS KYAK KYAR KYAT KYES KYTE LABA LABE LABI LABO LACA LACE LACI LACO LADA LADE LADI LADO LAGA LAGE LAGI LAGO LAIA LAIE LAII LAIO LALA LALE LALI LALO LAMA LAME LAMI LAMO LANA LANE LANI LANO LAPA LAPE LAPI LAPO LARA LARE LARI LARO LASA LASE LASI LASO LATA LATE LATI LATO LAVA LAVE LAVI LAVO LAZA LAZE LAZI LAZO LEAL LEAN LEAP LEBA LEBE LEBI LEBO LECA LECE LECI LECO LEDA LEDE LEDI LEDO LEGA LEGE LEGI LEGO LEIA LEIE LEII LEIO LELA LELE LELI LELO LEMA LEME LEMI LEMO LENA LENE LENI LENO LEPA LEPE LEPI LEPO LERA LERE LERI LERO LESA LESE LESI LESO LETA LETE LETI LETO LEVA LEVE LEVI LEVO LEZA LEZE LEZI LEZO LIAN LIAR LIBA LIBE LIBI LIBO LICA LICE LICI LICO LIDA LIDE LIDI LIDO LIGA LIGE",
        "LIGI LIGO LILA LILE LILI LILO LIMA LIME LIMI LIMO LINA LINE LINI LINO LIPA LIPE LIPI LIPO LIRA LIRE LIRI LIRO LISA LISE LISI LISO LITA LITE LITI LITO LIVA LIVE LIVI LIVO LIZA LIZE LIZI LIZO LOAD LOAF LOAM LOAN LOBA LOBE LOBI LOBO LOCA LOCE LOCI LOCO LODA LODE LODI LODO LOGA LOGE LOGI LOGO LOIA LOIE LOII LOIO LOLA LOLE LOLI LOLO LOMA LOME LOMI LOMO LONA LONE LONI LONO LOOK LOOM LOON LOOP LOOT LOPA LOPE LOPI LOPO LORA LORE LORI LORO LOSA LOSE LOSI LOSO LOTA LOTE LOTI LOTO LOVA LOVE LOVI LOVO LOZA LOZE LOZI LOZO LUBA LUBE LUBI LUBO LUCA LUCE LUCI LUCO LUDA LUDE LUDI LUDO LUGA LUGE LUGI LUGO LUIA LUIE LUII LUIO LULA LULE LULI LULO LUMA LUME LUMI LUMO LUNA LUNE LUNI LUNO LUPA LUPE LUPI LUPO LURA LURE LURI LURO LUSA LUSE LUSI LUSO LUTA LUTE LUTI LUTO LUVA LUVE LUVI LUVO LUZA LUZE LUZI LUZO MABA MACA MACE MACI MACO MADA MADE MADI MADO MAGA MAGE MAGI MAGO MAIA MAIE MAII MAIO MALA MALE MALI MALO MAMA MAME MAMI MAMO MANA MANE MANI MANO MAPA MAPE MAPI MAPO MARA MARE MARI MARO MASA MASE MASI MASO MATA MATE MATI MATO MAVA MAVE MAVI MAVO MAZA MAZE MAZI MAZO MEBA MEBE MEBI MEBO MECA MECE MECI MECO MEDA MEDE MEDI MEDO MEGA MEGE MEGI MEGO MEIA MEIE MEII MEIO MELA MELE MELI MELO MEMA MEME MEMI MEMO MENA MENE MENI MENO MEPA MEPE MEPI MEPO MERA MERE MERI MERO MESA MESE MESI MESO META METE METI METO MEVA MEVE MEVI MEVO MEZA MEZE MEZI MEZO MIBA MIBE MIBI MIBO MICA MICE MICI MICO MIDA MIDE MIDI MIDO MIGA MIGE MIGI MIGO MILA MILE MILI MILO MIMA MIME MIMI MIMO MINA MINE MINI MINO MIPA MIPE MIPI MIPO MIRA MIRE MIRI MIRO MISA MISE MISI MISO MITA MITE MITI MITO MIVA MIVE MIVI MIVO MIZA MIZE MIZI MIZO MOBA MOBE MOBI MOBO MOCA MOCE MOCI MOCO MODA MODE MODI MODO MOGA MOGE MOGI MOGO MOIA MOIE MOII MOIO MOLA MOLE MOLI MOLO MOMA MOME MOMI MOMO MONA MONE",
        "MONI MONO MOPA MOPE MOPI MOPO MORA MORE MORI MORO MOSA MOSE MOSI MOSO MOTA MOTE MOTI MOTO MOVA MOVE MOVI MOVO MOZA MOZE MOZI MOZO MUBA MUBE MUBI MUBO MUCA MUCE MUCI MUCO MUDA MUDE MUDI MUDO MUGA MUGE MUGI MUGO MUIA MUIE MUII MUIO MULA MULE MULI MULO MUMA MUME MUMI MUMO MUNA MUNE MUNI MUNO MUPA MUPE MUPI MUPO MURA MURE MURI MURO MUSA MUSE MUSI MUSO MUTA MUTE MUTI MUTO MUVA MUVE MUVI MUVO MUZA MUZE MUZI MUZO NABA NACA NACE NACI NACO NADA NADE NADI NADO NAGA NAGE NAGI NAGO NAIA NAIE NAII NAIO NALA NALE NALI NALO NAMA NAME NAMI NAMO NANA NANE NANI NANO NAPA NAPE NAPI NAPO NARA NARE NARI NARO NASA NASE NASI NASO NATA NATE NATI NATO NAVA NAVE NAVI NAVO NAZA NAZE NAZI NAZO NEBA NECA NECE NECI NECO NEDA NEDE NEDI NEDO NEGA NEGE NEGI NEGO NEIA NEIE NEII NEIO NELA NELE NELI NELO NEMA NEME NEMI NEMO NENA NENE NENI NENO NEPA NEPE NEPI NEPO NERA NERE NERI NERO NESA NESE NESI NESO NETA NETE NETI NETO NEVA NEVE NEVI NEVO NEZA NEZE NEZI NEZO NIBA NICA NICE NICI NICO NIDA NIDE NIDI NIDO NIGA NIGE NIGI NIGO NILA NILE NILI NILO NIMA NIME NIMI NIMO NINA NINE NINI NINO NIPA NIPE NIPI NIPO NIRA NIRE NIRI NIRO NISA NISE NISI NISO NITA NITE NITI NITO NIVA NIVE NIVI NIVO NIZA NIZE NIZI NIZO NOBA NOCA NOCE NOCI NOCO NODA NODE NODI NODO NOGA NOGE NOGI NOGO NOIA NOIE NOII NOIO NOLA NOLE NOLI NOLO NOMA NOME NOMI NOMO NONA NONE NONI NONO NOPA NOPE NOPI NOPO NORA NORE NORI NORO NOSA NOSE NOSI NOSO NOTA NOTE NOTI NOTO NOVA NOVE NOVI NOVO NOZA NOZE NOZI NOZO NUBA NUBE NUBI NUBO NUCA NUCE NUCI NUCO NUDA NUDE NUDI NUDO NUGA NUGE NUGI NUGO NUIA NUIE NUII NUIO NULA NULE NULI NULO NUMA NUME NUMI NUMO NUNA NUNE NUNI NUNO NUPA NUPE NUPI NUPO NURA NURE NURI NURO NUSA NUSE NUSI NUSO NUTA NUTE NUTI NUTO NUVA NUVE NUVI NUVO NUZA NUZE NUZI NUZO OASI OBOA OBOE OBOI",
        "OBOO OCAI OCAR OCAT OCRA OCRE OCRI OCRO ODIA ODIE ODII ODIO ODOR OFAI OGGI OGNI OHIM OIBO OLIA OLIE OLII OLIO OLMA OLME OLMI OLMO OLTR OMAR OMBA OMBE OMBI OMBO OMEN OMIA OMIE OMII OMIO OMMA OMME OMMI OMMO ONDA ONDE ONDI ONDO ONER ONIA ONIE ONII ONIO ONOR ONTA ONTE ONTI ONTO OPAL OPAR OPAT OPEN OPER OPIA OPIE OPII OPIO OPPA OPPE OPPI OPPO OPRA OPRE OPRI OPRO OPTA OPTE OPTI OPTO OPUS ORAI ORAL ORAR ORAT ORBA ORBE ORBI ORBO ORCA ORCE ORCI ORCO ORDA ORDE ORDI ORDO OREA OREE OREI OREO ORFA ORFE ORFI ORFO ORGA ORGE ORGI ORGO ORIA ORIE ORII ORIO ORLA ORLE ORLI ORLO ORMA ORME ORMI ORMO ORNA ORNE ORNI ORNO ORPA ORPE ORPI ORPO ORRA ORRE ORRI ORRO ORSA ORSE ORSI ORSO ORTA ORTE ORTI ORTO ORZA ORZE ORZI ORZO OSAI OSAR OSAT OSCA OSCE OSCI OSCO OSIA OSIE OSII OSIO OSMA OSME OSMI OSMO OSSA OSSE OSSI OSSO OSTA OSTE OSTI OSTO OTAR OTIA OTIE OTII OTIO OTRA OTRE OTRI OTRO OTTA OTTE OTTI OTTO OVAL OVAR OVAT OVEN OVER OVIA OVIE OVII OVIO OVRA OVRE OVRI OVRO OVUM OZIA OZIE OZII OZIO OZON PACA PACE PACI PACO PADA PADE PADI PADO PAGA PAGE PAGI PAGO PAIA PAIE PAII PAIO PALA PALE PALI PALO PAMA PAME PAMI PAMO PANA PANE PANI PANO PAPA PAPE PAPI PAPO PARA PARE PARI PARO PASA PASE PASI PASO PATA PATE PATI PATO PAVA PAVE PAVI PAVO PAZA PAZE PAZI PAZO PECA PECE PECI PECO PEDA PEDE PEDI PEDO PEGA PEGE PEGI PEGO PEIA PEIE PEII PEIO PELA PELE PELI PELO PEMA PEME PEMI PEMO PENA PENE PENI PENO PEPA PEPE PEPI PEPO PERA PERE PERI PERO PESA PESE PESI PESO PETA PETE PETI PETO PEVA PEVE PEVI PEVO PEZA PEZE PEZI PEZO PIAN PIBA PICA PICE PICI PICO PIDA PIDE PIDI PIDO PIED PIER PIGA PIGE PIGI PIGO PILA PILE PILI PILO PIMA PIME PIMI PIMO PINA PINE PINI PINO PIPA PIPE PIPI PIPO PIRA PIRE PIRI PIRO PISA PISE PISI PISO PITA PITE PITI PITO PIVA PIVE PIVI PIVO PIZA PIZE",
        "PIZI PIZO PLAN PLAY PLEA PLOD PLOP PLOT PLOW PLOY PLUG PLUM PLUS POCA POCE POCI POCO PODA PODE PODI PODO POGA POGE POGI POGO POIA POIE POII POIO POLA POLE POLI POLO POMA POME POMI POMO PONA PONE PONI PONO POPA POPE POPI POPO PORA PORE PORI PORO POSA POSE POSI POSO POTA POTE POTI POTO POVA POVE POVI POVO POZA POZE POZI POZO PRAM PRAO PRAT PRAY PREP PREY PRIG PRIM PROA PROD PROF PROG PROM PROP PROS PROW PTOF PUBA PUBE PUBI PUBO PUCA PUCE PUCI PUCO PUDA PUDE PUDI PUDO PUGA PUGE PUGI PUGO PUIA PUIE PUII PUIO PULA PULE PULI PULO PUMA PUME PUMI PUMO PUNA PUNE PUNI PUNO PUPA PUPE PUPI PUPO PURA PURE PURI PURO PUSA PUSE PUSI PUSO PUTA PUTE PUTI PUTO PUVA PUVE PUVI PUVO PUZA PUZE PUZI PUZO QUAI QUAL QUAN QUAR QUAS QUAT QUAY QUEI QUEL QUEN QUER QUES QUET QUIA QUID QUIE QUII QUIL QUIN QUIP QUIR QUIS QUIT QUIZ QUOA QUOD QUOI QUOT RABA RACA RACE RACI RACO RADA RADE RADI RADO RAGA RAGE RAGI RAGO RAIA RAIE RAII RAIO RALA RALE RALI RALO RAMA RAME RAMI RAMO RANA RANE RANI RANO RAPA RAPE RAPI RAPO RARA RARE RARI RARO RASA RASE RASI RASO RATA RATE RATI RATO RAVA RAVE RAVI RAVO RAZA RAZE RAZI RAZO REAL REAM REAP REAR REBA RECA RECE RECI RECO REDA REDE REDI REDO REGA REGE REGI REGO REIA REIE REII REIO RELA RELE RELI RELO REMA REME REMI REMO RENA RENE RENI RENO REPA REPE REPI REPO RERA RERE RERI RERO RESA RESE RESI RESO RETA RETE RETI RETO REVA REVE REVI REVO REZA REZE REZI REZO RIBA RICA RICE RICI RICO RIDA RIDE RIDI RIDO RIGA RIGE RIGI RIGO RILA RILE RILI RILO RIMA RIME RIMI RIMO RINA RINE RINI RINO RIPA RIPE RIPI RIPO RIRA RIRE RIRI RIRO RISA RISE RISI RISO RITA RITE RITI RITO RIVA RIVE RIVI RIVO RIZA RIZE RIZI RIZO ROBA ROBE ROBI ROBO ROCA ROCE ROCI ROCO RODA RODE RODI RODO ROGA ROGE ROGI ROGO ROIA ROIE ROII ROIO ROLA ROLE ROLI ROLO ROMA",
        "ROME ROMI ROMO RONA RONE RONI RONO ROPA ROPE ROPI ROPO RORA RORE RORI RORO ROSA ROSE ROSI ROSO ROTA ROTE ROTI ROTO ROVA ROVE ROVI ROVO ROZA ROZE ROZI ROZO RUBA RUBE RUBI RUBO RUCA RUCE RUCI RUCO RUDA RUDE RUDI RUDO RUGA RUGE RUGI RUGO RUIA RUIE RUII RUIO RULA RULE RULI RULO RUMA RUME RUMI RUMO RUNA RUNE RUNI RUNO RUPA RUPE RUPI RUPO RURA RURE RURI RURO RUSA RUSE RUSI RUSO RUTA RUTE RUTI RUTO RUVA RUVE RUVI RUVO RUZA RUZE RUZI RUZO SABA SACA SACE SACI SACO SADA SADE SADI SADO SAGA SAGE SAGI SAGO SAIA SAIE SAII SAIO SALA SALE SALI SALO SAMA SAME SAMI SAMO SANA SANE SANI SANO SAPA SAPE SAPI SAPO SARA SARE SARI SARO SASA SASE SASI SASO SATA SATE SATI SATO SAVA SAVE SAVI SAVO SAZA SAZE SAZI SAZO SCIA SCIE SCII SCIO SEBA SECA SECE SECI SECO SEDA SEDE SEDI SEDO SEGA SEGE SEGI SEGO SEIA SEIE SEII SEIO SELA SELE SELI SELO SEMA SEME SEMI SEMO SENA SENE SENI SENO SEPA SEPE SEPI SEPO SERA SERE SERI SERO SESA SESE SESI SESO SETA SETE SETI SETO SEVA SEVE SEVI SEVO SEZA SEZE SEZI SEZO SIBA SICA SICE SICI SICO SIDA SIDE SIDI SIDO SIGA SIGE SIGI SIGO SILA SILE SILI SILO SIMA SIME SIMI SIMO SINA SINE SINI SINO SIPA SIPE SIPI SIPO SIRA SIRE SIRI SIRO SISA SISE SISI SISO SITA SITE SITI SITO SIVA SIVE SIVI SIVO SIZA SIZE SIZI SIZO SOBA SOCA SOCE SOCI SOCO SODA SODE SODI SODO SOGA SOGE SOGI SOGO SOIA SOIE SOII SOIO SOLA SOLE SOLI SOLO SOMA SOME SOMI SOMO SONA SONE SONI SONO SOPA SOPE SOPI SOPO SORA SORE SORI SORO SOSA SOSE SOSI SOSO SOTA SOTE SOTI SOTO SOVA SOVE SOVI SOVO SOZA SOZE SOZI SOZO SPAM SPAN SPAR SPAS SPAT SPAY SPEC SPED SPEW SPIC SPIN SPIT SPIV SPOT SPRY SPUD SPUE SPUN SPUR STAB STAG STAR STAT STAW STAY STEM STEP STEW STEY STIR STOA STOB STOP STOT STOW STUB STUD STUM STUN STYE SUBA SUBE SUBI SUBO SUCA SUCE SUCI SUCO SUDA SUDE SUDI",
        "SUDO SUGA SUGE SUGI SUGO SUIA SUIE SUII SUIO SULA SULE SULI SULO SUMA SUME SUMI SUMO SUNA SUNE SUNI SUNO SUPA SUPE SUPI SUPO SURA SURE SURI SURO SUSA SUSE SUSI SUSO SUTA SUTE SUTI SUTO SUVA SUVE SUVI SUVO SUZA SUZE SUZI SUZO TABA TACA TACE TACI TACO TADA TADE TADI TADO TAGA TAGE TAGI TAGO TAIA TAIE TAII TAIO TALA TALE TALI TALO TAMA TAME TAMI TAMO TANA TANE TANI TANO TAPA TAPE TAPI TAPO TARA TARE TARI TARO TASA TASE TASI TASO TATA TATE TATI TATO TAVA TAVE TAVI TAVO TAZA TAZE TAZI TAZO TEBA TECA TECE TECI TECO TEDA TEDE TEDI TEDO TEGA TEGE TEGI TEGO TEIA TEIE TEII TEIO TELA TELE TELI TELO TEMA TEME TEMI TEMO TENA TENE TENI TENO TEPA TEPE TEPI TEPO TERA TERE TERI TERO TESA TESE TESI TESO TETA TETE TETI TETO TEVA TEVE TEVI TEVO TEZA TEZE TEZI TEZO TIBA TICA TICE TICI TICO TIDA TIDE TIDI TIDO TIGA TIGE TIGI TIGO TILA TILE TILI TILO TIMA TIME TIMI TIMO TINA TINE TINI TINO TIPA TIPE TIPI TIPO TIRA TIRE TIRI TIRO TISA TISE TISI TISO TITA TITE TITI TITO TIVA TIVE TIVI TIVO TIZA TIZE TIZI TIZO TOBA TOCA TOCE TOCI TOCO TODA TODE TODI TODO TOGA TOGE TOGI TOGO TOIA TOIE TOII TOIO TOLA TOLE TOLI TOLO TOMA TOME TOMI TOMO TONA TONE TONI TONO TOPA TOPE TOPI TOPO TORA TORE TORI TORO TOSA TOSE TOSI TOSO TOTA TOTE TOTI TOTO TOVA TOVE TOVI TOVO TOZA TOZE TOZI TOZO TRAM TRAP TRAY TREE TREF TREK TRES TRET TREY TRIG TRIM TRIO TRIP TROD TROG TROP TROT TROW TROY TRUE TRUG TUBA TUBE TUBI TUBO TUCA TUCE TUCI TUCO TUDA TUDE TUDI TUDO TUFA TUFE TUFI TUFO TUGA TUGE TUGI TUGO TUIA TUIE TUII TUIO TUIR TULA TULE TULI TULO TUMA TUME TUMI TUMO TUNA TUNE TUNI TUNO TUPA TUPE TUPI TUPO TURA TURE TURI TURO TUSA TUSE TUSI TUSO TUTA TUTE TUTI TUTO TUVA TUVE TUVI TUVO TUZA TUZE TUZI TUZO UBBA UBIA UBIE UBII UBIO UCCA UCCE UCCI UCCO UDAI UDAR UDAT UDIA UDIE UDII",
        "UDIO UDRA UDRE UDRI UDRO UFAI UFAR UFAT UGIA UGIE UGII UGIO UGNA UGNE UGNI UGNO ULCA ULCE ULCI ULCO ULIA ULIE ULII ULIO ULLA ULLE ULLI ULLO ULMA ULME ULMI ULMO ULNA ULNE ULNI ULNO ULVA ULVE ULVI ULVO UMAN UMBA UMBE UMBI UMBO UMIA UMIE UMII UMIO UMMA UMME UMMI UMMO UNCA UNCE UNCI UNCO UNDA UNDE UNDI UNDO UNGA UNGE UNGI UNGO UNIA UNIE UNII UNIO UNIT UNNA UNNE UNNI UNNO UNSA UNSE UNSI UNSO UNTA UNTE UNTI UNTO UOVA UOVE UOVI UOVO UPAS UPPA UPPE UPPI UPPO URAI URAR URAT URBA URBE URBI URBO URCA URCE URCI URCO URDA URDE URDI URDO UREA UREE UREI UREO URGA URGE URGI URGO URIA URIE URII URIO URLA URLE URLI URLO URMA URME URMI URMO URNA URNE URNI URNO URPA URPE URPI URPO URRA URRE URRI URRO URSA URSE URSI URSO URTA URTE URTI URTO USAI USAR USAT USCA USCE USCI USCO USER USIA USIE USII USIO USMA USME USMI USMO USSA USSE USSI USSO USTA USTE USTI USTO UTER UTIA UTIE UTII UTIO UTIL UTRA UTRE UTRI UTRO UVAI UVAR UVAT UVEA UVEE UVEI UVEO UVIA UVIE UVII UVIO VABA VACA VACE VACI VACO VADA VADE VADI VADO VAGA VAGE VAGI VAGO VAIA VAIE VAII VAIO VALA VALE VALI VALO VAMA VAME VAMI VAMO VANA VANE VANI VANO VAPA VAPE VAPI VAPO VARA VARE VARI VARO VASA VASE VASI VASO VATA VATE VATI VATO VAVA VAVE VAVI VAVO VAZA VAZE VAZI VAZO VEBA VECA VECE VECI VECO VEDA VEDE VEDI VEDO VEGA VEGE VEGI VEGO VEIA VEIE VEII VEIO VELA VELE VELI VELO VEMA VEME VEMI VEMO VENA VENE VENI VENO VEPA VEPE VEPI VEPO VERA VERE VERI VERO VESA VESE VESI VESO VETA VETE VETI VETO VEVA VEVE VEVI VEVO VEZA VEZE VEZI VEZO VIBA VICA VICE VICI VICO VIDA VIDE VIDI VIDO VIGA VIGE VIGI VIGO VILA VILE VILI VILO VIMA VIME VIMI VIMO VINA VINE VINI VINO VIPA VIPE VIPI VIPO VIRA VIRE VIRI VIRO VISA VISE VISI VISO VITA VITE VITI VITO VIVA VIVE VIVI VIVO VIZA VIZE VIZI VIZO VOBA VOCA VOCE VOCI",
        "VOCO VODA VODE VODI VODO VOGA VOGE VOGI VOGO VOIA VOIE VOII VOIO VOLA VOLE VOLI VOLO VOMA VOME VOMI VOMO VONA VONE VONI VONO VOPA VOPE VOPI VOPO VORA VORE VORI VORO VOSA VOSE VOSI VOSO VOTA VOTE VOTI VOTO VOVA VOVE VOVI VOVO VOZA VOZE VOZI VOZO VUBA VUCA VUCE VUCI VUCO VUDA VUDE VUDI VUDO VUGA VUGE VUGI VUGO VUIA VUIE VUII VUIO VULA VULE VULI VULO VUMA VUME VUMI VUMO VUNA VUNE VUNI VUNO VUPA VUPE VUPI VUPO VURA VURE VURI VURO VUSA VUSE VUSI VUSO VUTA VUTE VUTI VUTO ZABA ZACA ZACE ZACI ZACO ZADA ZADE ZADI ZADO ZAGA ZAGE ZAGI ZAGO ZAIA ZAIE ZAII ZAIO ZALA ZALE ZALI ZALO ZAMA ZAME ZAMI ZAMO ZANA ZANE ZANI ZANO ZAPA ZAPE ZAPI ZAPO ZARA ZARE ZARI ZARO ZASA ZASE ZASI ZASO ZATA ZATE ZATI ZATO ZAVA ZAVE ZAVI ZAVO ZAZA ZAZE ZAZI ZAZO ZEBRA ZELA ZELE ZELI ZELO ZENA ZENE ZENI ZENO ZERO ZETA ZETE ZETI ZETO ZIAI ZIAR ZIAT ZIBA ZICA ZICE ZICI ZICO ZIDA ZIDE ZIDI ZIDO ZIGA ZIGE ZIGI ZIGO ZILA ZILE ZILI ZILO ZIMA ZIME ZIMI ZIMO ZINA ZINE ZINI ZINO ZIPA ZIPE ZIPI ZIPO ZIRA ZIRE ZIRI ZIRO ZISA ZISE ZISI ZISO ZITA ZITE ZITI ZITO ZIVA ZIVE ZIVI ZIVO ZIZA ZIZE ZIZI ZIZO ZOBA ZOCA ZOCE ZOCI ZOCO ZODA ZODE ZODI ZODO ZOGA ZOGE ZOGI ZOGO ZOIA ZOIE ZOII ZOIO ZOLA ZOLE ZOLI ZOLO ZOMA ZOME ZOMI ZOMO ZONA ZONE ZONI ZONO ZOPA ZOPE ZOPI ZOPO ZORA ZORE ZORI ZORO ZOSA ZOSE ZOSI ZOSO ZOTA ZOTE ZOTI ZOTO ZOVA ZOVE ZOVI ZOVO ZOZA ZOZE ZOZI ZOZO ZUBA ZUCA ZUCE ZUCI ZUCO ZUDA ZUDE ZUDI ZUDO ZUGA ZUGE ZUGI ZUGO ZUIA ZUIE ZUII ZUIO ZULA ZULE ZULI ZULO ZUMA ZUME ZUMI ZUMO ZUNA ZUNE ZUNI ZUNO ZUPA ZUPE ZUPI ZUPO ZURA ZURE ZURI ZURO ZUSA ZUSE ZUSI ZUSO ZUTA ZUTE ZUTI ZUTO ABITO ACQUA AEREO AIUTO ALBERO ALUNNI ALUNNO AMARE AMICA AMICI AMICO AMORE ANDARE ANIMA ANIMO ANNOI APRIRE ARENA ARGON AROMA ASILO ASSEGNO ASSENZA ATRIO ATTESA ATTIVO AVERE AVVISO AZIONE BAGNO BALLO BANCA BANCO BANDA BANDO BARCA BASSO BASTA BELLO",
        "BIANCHI BIANCO BIBBIA BILANCIO BIMBA BIMBI BIMBO BOCCA BOLLA BOLLO BONUS BORSA BOSCO BOTTE BRACCIO BRAVO BREVE BRINA BRUNO BUONO BUSTA CALCA CALCE CALCI CALDO CALMA CALMO CALZA CALZO CAMPO CANALE CANTO CAPACE CAPRA CARNE CARRIERA CARTA CARTE CASCO CASSA CAUSA CEDOLINO CENTO CENTRO CERCA CERCO CERTO CESTA CHIAVE CHIEDI CHIESA CHILO CHIUDI CIELO CIFRA CIGNO CINEMA CINQUE CINTA CIRCA CIRCO CITTA CIVILE CLASSE CLASSI CLIMA CODICE COGLI COLLA COLLE COLLEGIO COLLO COLMA COLMO COLPA COLPO COLTO COMUNE COMUNI CONCA CONDE CONGEDO CONIGLIO CONSIGLIO CONTA CONTE CONTI CONTO CONTRATTO COPIA COPPA COPPIA CORDA CORNO CORPO CORRE CORSA CORSI CORSO CORTE CORTO COSTA COSTI COSTO COTTO CREDA CREDE CREDI CREDITO CREDO CREMA CREPA CRISI CROCE CRUDO CUORE CURVA CURVO DANNA DANNO DANZA DEBITO DECISO DECORO DECRETO DELEGA DENTE DENTI DENTRO DEROGA DESCO DESTRA DESTRO DETRAZIONE DETTA DETTO DIARIO DIECI DIETA DIFESA DIGNO DIMORA DINAMO DIPLOMA DIRETTA DIRETTO DIRIGENTE DIRITTI DIRITTO DISCO DISGELO DISTA DITTA DITTE DIVANO DIVISO DOCENTE DOCENTI DOLCE DOLCI DOLORE DOMANDA DOMANI DONNA DONNE DOPPIO DORME DORMI DORMO DORSO DOSSIER DOTATO DOVERE DOVERI DRAGO DRITTO DUBBIO DUOMO DURATA DUREVOLE EBANO EDERA EDILE EDITO EFFETTO ELENCO ELICA ELITE ELMETTO EMANA EMERGE EMESSO EMISSIONE ENIGMA ENTRA ENTRI ENTRO EPICA EPICO EPOCA EQUITA EREDE EREDI EREMO ERETTO EROE EROICO ERRARE ERRORE ESAME ESAMI ESATTO ESCLUDE ESEMPIO ESENTE ESITO ESODO ESPERO ESPERTO ESPOSTO ESSERE ESTATE ESTERO ESTESO ESTIMO ESULE ETERO ETICA ETICO ETNIA EUROPA EVENTO EVITA EVITI EVITO FABBRO FACCIA FACILE FAGIO FALCE FALCO FALLO FALSO FAMIGLIA FAMOSO FANGO FANTE FARINA FARLO FARMACO FARSA FASCIA FASCE FASTO FATALE FATICA FATTA FATTE FATTI FATTO FAUNA FAVOLA FAVORE FEBBRE FECONDO FEDELE FELCE FELICE FELPA FERIE FERITA FERMA FERME FERMI FERMO FERRO FESTA FESTE FETTA FIABA FIALA FIAMMA FIANCO FIATO FIBRA FICCA FICCO FIDATO FIDUCIA FIENO FIERA FIERO FIGLI FIGLIA FIGLIE FIGLIO FIGURA FILARE FILETTO FILIALE FILONE FILTRO FINALE FINANZA FINCHE FINESTRA FINGE FINIRE FINITO FINTA FINTO FIORE FIORI FIRMA FIRME FIRMI FIRMO FISCALE FISCO FISICA FISICO FISSA FISSE FISSI FISSO FITTA FITTO FIUME FIUMI FLORA FLOTTA FLUIDO FLUSSO FOCALE FODERA FOGLIA FOGLIE FOGLIO FOGNA FOLLA FOLLE FOLTO FONDA FONDE FONDI FONDO FONICA FONTE FONTI FORCA",
        "FORESTA FORGIA FORMA FORMALE FORME FORMI FORMO FORNO FORSE FORTE FORTI FORUM FORZA FORZE FOSSA FOSSO FRANA FRANCO FRASE FRASI FRATE FREDDO FREGIO FRENA FRENI FRENO FRESCO FRETTA FRIGGE FRITTO FRONDA FRONTE FRUTTA FRUTTI FRUTTO FUCINA FUGACE FUGGE FUGGI FULCRO FULMINE FUMARE FUNGO FUNZIONE FUOCO FUORI FURBA FURBO FURIA FURORE FURTO FUSIONE FUSTO FUTILE FUTURA FUTURE FUTURI FUTURO GABBIA GALERA GALLA GALLO GAMBA GAMBE GAMMA GANCIO GARAGE GARBO GARZA GASATO GATTA GATTE GATTI GATTO GAUDIO GAZZA GELARE GELATO GELIDO GELOSO GEMELLO GEMMA GEMME GENERE GENERI GENIO GENNAIO GENTE GENTI GENTILE GERGO GERME GESSO GESTI GESTO GETTA GETTI GETTO GHIAIA GHIOTTO GIACCA GIACE GIADA GIALLO GIAMMAI GIGANTE GIGLIO GINEPRO GINNAST GIOCA GIOCHI GIOCO GIOIA GIOIE GIOIRE GIORNI GIORNO GIOSTRA GIOVA GIOVANE GIOVE GIRARE GIRATA GIRATO GIRONE GIUBBA GIUDICE GIUGNO GIUNCO GIUNGE GIUNTA GIUNTO GIURA GIURI GIURO GIUSTA GIUSTE GIUSTI GIUSTO GLACIAL GLADIO GLEBA GLOBO GLORIA GLOSSA GNOMO GOBBA GOBBO GOCCIA GODERE GODUTO GOFFO GOLFO GOLOSO GOMITO GOMMA GOMME GONFIA GONFIO GONNA GONNE GORGO GOTICO GOVERNO GRACILE GRADA GRADI GRADO GRAFFIO GRAMMO GRANA GRANAIO GRANDE GRANDI GRANO GRASSO GRATA GRATI GRATIS GRATO GRAVA GRAVE GRAVI GRAVO GRAZIA GRAZIE GRECO GREGGE GREMBO GREZZO GRIDA GRIDI GRIDO GRIFO GRIGIA GRIGIO GRIGLIA GRILLO GRINTA GRIS GROPPA GROSSO GROTTA GRUPPI GRUPPO GUADO GUAIO GUANCIA GUANTO GUARDA GUARDI GUARDO GUARIRE GUASTO GUERRA GUIDA GUIDE GUIDI GUIDO GUSCIO GUSTA GUSTI GUSTO HABITAT HOTEL IBRIDO ICONA ICONE IDEALE IDEALI IDEARE IDEATO IDEM IDILLIO IDIOMA IDOLO IDONEO IDRICO IGIENE IGNAVO IGNARO IGNEO IGNOTO IGNUDO ILARE ILLECITO ILLESO ILLUDE ILLUSO IMAGO IMBUTO IMITA IMITI IMITO IMMENSO IMMERSO IMMOBILE IMMUNE IMPALA IMPARA IMPARI IMPARO IMPATTO IMPEGNO IMPERA IMPERO IMPETO IMPIEGO IMPONI IMPORTA IMPORTO IMPOSTA IMPOSTE IMPRESA IMPUTA INATTO INCANTO INCARICO INCASSO INCENDIO INCERTE INCERTO INCIDE INCISO INCITA INCLINA INCLUDE INCLUSO INCOLLA INCONTRO INCUBO INCUDE INDAGA INDAGINE INDICE INDICI INDICO INDIGNO INDIZIO INDOLE INDOMITO INDOTTO INDUCE INDUGIO INDULGE INDURRE INEBRIA INEDITO INERME INERTE INERZIA INESATTO INFAME INFANTE INFARTO INFATTI INFELICE INFERNO INFESTA INFETTA INFETTO INFIDO INFIGGE INFILA INFIMO INFINITO INFLIGGE INFLUSSO INFONDE INFORMA INFRANGE INFUSO INGANNO INGEGNO INGENTE INGENUO INGERIRE INGESSO INGIUSTO INGLESE INGOMBRO INGORGO INGRATA INGRATO INGRESSO INIBIRE INIZIA INIZIALE INIZIO INNATO",
        "INNESCO INNESTO INNOVA INOLTRA INOLTRE INONDA INOPIA INQUINA INSANO INSAPUTA INSEGNA INSEGNI INSEGNO INSEGUE INSERIRE INSERITO INSETTO INSIDIA INSIEME INSIGNE INSINUA INSISTE INSOLITO INSORGE INSTAURA INSULTO INTACCA INTAGLIO INTANTO INTATTO INTEGRA INTEGRO INTENDE INTENSO INTENTA INTENTO INTERA INTERE INTERI INTERNO INTERO INTESA INTESO INTIMA INTIMO INTINGE INTONA INTORNO INTRIGA INTRIGO INTRISO INTRO INTRUSO INTUITO INUTILE INVADE INVALIDO INVANO INVASO INVECE INVENTA INVENTO INVERNO INVERSO INVESTE INVIA INVIARE INVIATO INVIDIA INVIO INVITA INVITI INVITO INVOCA INVOLA IRIDE IRONIA IRONICO IRPEF IRRADIA IRREALE IRRIDE IRRIGA IRRITA IRROMPE IRRUENTO ISCRITTO ISCRIVE ISOLA ISOLANO ISOLARE ISOLATO ISOLE ISPIRA ISPIRI ISPIRO ISSARE ISTANTE ISTANZA ISTIGA ISTINTO ISTITUTO ISTRUITO ITALIA ITALICO ITINER LABBRO LABILE LABIRINT LACCIO LACERA LACERO LACRIMA LACUNA LADRO LAGNA LAGUNA LAICO LAMENTA LAMENTO LAMIERA LAMINA LAMPA LAMPADA LAMPO LANCIA LANCIO LANDA LANTERNA LAPIDE LAPIS LAPSUS LARDO LARGA LARGE LARGO LARICE LARINGE LARVA LARVE LASAGNA LASCIA LASCIO LASCITO LASER LASSO LASTRA LASTRE LATENTE LATERALE LATINO LATRINA LATTA LATTE LAUDA LAUDE LAUREA LAUREE LAURO LAUTO LAVABO LAVAGNA LAVANDA LAVARE LAVATO LAVICO LAVORO LAVORI LAZIO LEALE LEALTA LEBBRA LECCA LECCO LECITO LEGALE LEGALI LEGAME LEGAMI LEGARE LEGATO LEGGE LEGGERE LEGGERO LEGGI LEGGO LEGIONE LEGNA LEGNO LEMBO LEMMA LENIRE LENSO LENTA LENTE LENTI LENTO LENZA LEONE LEONI LEOPARDO LEPRE LERCE LERCIO LESINA LESIONE LESSARE LESSICO LESSO LESTA LESTO LETALE LETAME LETARGO LETTERA LETTERE LETTO LETTORE LETTURA LEVANTE LEVARE LEVATO LEVIGA LEZIONE LEZIONI LEZIOSO LIAMA LIANA LIBERO LIBERA LIBERE LIBERI LIBERTA LIBIDO LIBRA LIBRAIO LIBRARE LIBRI LIBRO LICENZA LICEO LICEI LICIO LIETA LIETE LIETI LIETO LIEVE LIEVI LIEVITO LIGIO LIGURE LILLA LIMARE LIMBO LIMITE LIMITI LIMONE LIMPIDO LINCE LINDA LINDO LINEA LINEARE LINEE LINFA LINGOTTO LINGUA LINGUE LIQUIDO LIQUORE LIRICA LIRICO LISCIA LISCIO LISTA LISTE LISTINO LISTONE LITIGA LITIGIO LITIO LITORALE LITRO LITRI LIUTO LIVELLO LIVELLI LIVIDO LIVORE LIVREA LOCALE LOCALI LOCANDA LOCARE LOCATO LOCULO LOCUSTA LODARE LODATO LOGGIA LOGICA LOGICO LOGORA LOGORO LOLLIA LOMBO LONGEVO LONTANO LONTRA LOQUACE LORDO LORDA LORDI LORICA LOSCA LOSCO LOTTA LOTTE LOTTI LOTTO LOZIONE LUCCICA LUCCIO LUCIDA LUCIDO LUCORE LUCRO LUDICO LUGLIO LUGUBRE LUMACA LUMINO LUNARE LUNARIO LUNEDI LUNGA LUNGO LUNGHI LUOGO LUOGHI LUPINO LURIDO LUSINGA LUSSO LUSTRA LUSTRO LUTTO LUTTI MACABRO",
        "MACCHIA MACELLO MACERO MACIGNO MACINA MACRO MADIA MADONNA MADRE MADRI MAESTRA MAESTRI MAESTRO MAFIA MAGARI MAGGIO MAGIA MAGICA MAGICO MAGIONE MAGLIA MAGLIE MAGMA MAGNATE MAGNETE MAGNO MAGRA MAGRE MAGRI MAGRO MAIALE MAIS MALANNO MALARIA MALATO MALATTIA MALIA MALIGNO MALIZIA MALTA MALTO MALVA MAMMA MAMME MANATA MANCA MANCANO MANCARE MANCATO MANCIA MANCINO MANCO MANDA MANDARE MANDATO MANDI MANDO MANDRIA MANEGGI MANGA MANGIA MANGIO MANGO MANIA MANIACO MANICA MANICO MANIERA MANNA MANNAIA MANOPLA MANOVRA MANSIONE MANSO MANTA MANTECA MANTELLO MANTI MANTO MANUALE MANZO MAPPA MAPPE MARCA MARCE MARCIA MARCIO MARCO MAREA MAREE MAREMMA MARGINE MARINA MARINO MARITO MARMO MARNA MARRONE MARTE MARTEDI MARTIRE MARZA MARZO MASCHIO MASSA MASSAIO MASSE MASSIMA MASSIMO MASSO MASTER MASTICA MASTINO MASTIO MATERIA MATERNO MATITA MATITE MATRICE MATTA MATTE MATTI MATTO MATTONE MATURA MATURO MAZZA MAZZO MEANDRO MECCAN MEDAGLIA MEDIA MEDIANA MEDIANO MEDIARE MEDICA MEDICI MEDICO MEDIO MEDITA MEDUSA MEGLIO MELAN MELMA MELODIA MELONE MEMBRO MEMORIA MENARE MENDACE MENSA MENSE MENSILE MENTA MENTALE MENTE MENTI MENTIRE MENTO MENTORE MENTRE MENU MERCE MERCI MERCATO MERCUR MERENDA MERIDIA MERITA MERITI MERITO MERLO MESCERE MESCOLA MESSA MESSE MESSIA MESSO MESTA MESTIERE MESTO METALLO METANO METEO METEORA METODO METRI METRICA METRO METTA METTE METTI METTO MEZZA MEZZE MEZZI MEZZO MIAGOLA MICCIA MICENE MICRO MIDOLLO MIELE MIETE MIGLIA MIGLIO MIGLIOR MIGRA MILIARD MILITE MILLE MILZA MIMARE MIMICA MIMICO MIMOSA MINARE MINERA MINIMA MINIMO MINIO MINORE MINORI MINUTA MINUTI MINUTO MIOPE MIRABILE MIRACOLO MIRARE MIRATO MIRINO MIRRA MIRTO MISCELA MISCHIA MISERA MISERO MISSILE MISTA MISTE MISTERO MISTI MISTICO MISTO MISURA MISURE MITICO MITIGA MITRA MOBILE MOBILI MOBILITA MOCCIO MODALE MODELLA MODELLO MODERA MODERNO MODESTO MODICA MODICO MODULA MODULO MOGANO MOGIO MOGLIE MOGLI MOLARE MOLESTA MOLESTO MOLLA MOLLE MOLLI MOLLO MOLTA MOLTE MOLTI MOLTO MOMENTO MONACA MONACO MONARCA MONCA MONCO MONDA MONDI MONDO MONETA MONETE MONILE MONITO MONTA MONTE MONTI MONTO MORALE MORBIDO MORBO MORDA MORDE MORDI MORDO MORENA MORIA MORIRE MORSA MORSO MORTA MORTALE MORTE MORTI MORTO MOSAICO MOSCA MOSCHE MOSCIO MOSSA MOSSE MOSSI MOSSO MOSTO MOSTRA MOSTRI MOSTRO MOTIVO MOTIVI MOTORE MOTORI MOTTA MOTTO MOVENTE MOVOLA MOZZA MOZZO MUCCHIO MUCCA MUCCHE MUFFA MUGGIA MUGGITO MUGNAIO MULINO MULTA MULTE MULTI MUMMIA MUNGE MUNIRE MUNITO",
        "MUORE MUOVA MUOVE MUOVI MUOVO MURALE MURARE MURATO MURETTO MUSEI MUSEO MUSICA MUSICI MUSICO MUSCOLO MUSSOLA MUTANDA MUTARE MUTATO MUTILO MUTUA MUTUO NAFTA NANNA NAPOLI NAPPA NARCISO NARICE NARRA NARRI NARRO NASALE NASCA NASCE NASCI NASCO NASPI NASSA NASTRO NASTRI NATALE NATIA NATIO NATIVO NATURA NAUSEA NAUTA NAUTICO NAVALE NAVIGA NAZIONE NEBBIA NECESS NEFASTA NEFASTO NEGARE NEGATO NEGOZIO NELLA NELLE NELLO NEMBO NEMICA NEMICI NEMICO NEMMENO NENIA NEON NEONATO NEPPURE NERVO NERVI NERVOSO NESPOLA NESSO NESSUNO NETTA NETTE NETTI NETTO NEURO NEUTRO NEVAI NEVICA NEVOSO NIBBIO NICCHIA NICHEL NIENTE NINFA NINNA NIPOTE NIPOTI NITIDO NITRITO NITRO NOBILE NOBILI NOCIVO NODOSO NOIOSO NOIPA NOLEGGIO NOMADE NOMINA NOMINE NONNA NONNE NONNI NONNO NORD NORDICO NORMA NORMALE NORME NOSTRA NOSTRE NOSTRI NOSTRO NOTABILE NOTAIO NOTARE NOTATO NOTEVOL NOTIZIA NOTIZIE NOTTA NOTTE NOTTI NOVANTA NOVELLA NOVELLO NOVENA NOVITA NOZIONE NOZZE NUBILE NUCLEO NULLA NULLO NUMERO NUMERI NUNZIO NUOCE NUORA NUOTA NUOTI NUOTO NUOVA NUOVE NUOVI NUOVO NUTRE NUTRI NUTRIRE NUVOLA NUVOLE NUVOLO OBBEDI OBELISCO OBESO OBICE OBLIO OBLIQUO OBOLO OCHE OCCHIO OCCHI OCCIDE OCCORRE OCCULTA OCCULTO OCCUPA OCEANO OCULARE OCULATO ODIARE ODIATO ODIERNO ODIOSO ODORA ODORE ODORI OFFENDE OFFERTA OFFERTE OFFERTO OFFESA OFFESO OFFRE OFFRIRE OFFUSCA OGGETTO OGIVA OGNUNO OLANDA OLEOSO OLEZZO OLFATTO OLIARE OLIATO OLIVA OLIVE OLIVO OLOCAUS OLTRA OLTRE OMAGGIO OMBRA OMBRE OMBROSO OMEGA OMELIA OMERO OMESSO OMETTE OMICIDA OMINO OMNIBUS OMONIMO ONAGRO ONDARE ONDATA ONDOSO ONERE ONERI ONEROSO ONESTA ONESTI ONESTO ONICE ONORE ONORI ONORARE ONORATO ONUSTO OPACA OPACO OPALE OPERA OPERAIO OPERARE OPERATO OPERE OPEROSO OPINARE OPPIO OPPONE OPPORRE OPPOSTO OPPRIME OPPUGNA OPPURE OPTARE OPZIONE ORACOLO ORAFO ORALE ORALI ORAMAI ORARIO ORARI ORATORE ORAZION ORBITA ORCHID ORCIO ORDIGNO ORDINA ORDINE ORDINI ORDIRE ORDITO ORECCHI OREFICE ORGANI ORGANO ORGOGLI ORIENTE ORIGANO ORIGINE ORIGLIA ORINA ORIZZON ORLARE ORMAI ORNARE ORNATO OROLOGI ORRENDO ORRIDO ORRORE ORTICA ORZATA OSANNA OSARE OSATO OSCENO OSCILLA OSCURA OSCURO OSMOSI OSPITA OSPITE OSPITI OSSEO OSSERVA OSSUTO OSTACOL OSTAGGI OSTELLO OSTENTA OSTERIA OSTIA OSTILE OSTILI OSTINA OSTRICA OTITE OTTANTA OTTAVA OTTAVO OTTEMPE OTTENEB OTTENE OTTICA OTTICO OTTIMA OTTIME OTTIMI OTTIMO OTTOBRE OTTONE OTTUSO OVALE OVALI OVAIA OVATTA OVAZIONE OVEST OVILE OVINO OVIPARO OVOLO OVUNQUE OVVERO OVVIA OVVIO OZIARE OZIOSO",
        "OZONO PACATA PACATO PACCA PACCO PACCHI PAGAIA PAGANO PAGARE PAGATO PAGELLA PAGINA PAGINE PAGLIA PAGODA PAESE PAESI PALATO PALAZZO PALCO PALEO PALESE PALESA PALIO PALLA PALLE PALLIDO PALLONE PALMA PALME PALMO PALPARE PALPITA PALPITO PALUDE PAMPA PANCA PANCHE PANCIA PANDA PANICO PANIERE PANNA PANNO PANNI PANTERA PAPALE PAPATO PAPERA PAPERO PAPIRO PAPPA PARABOL PARADA PARADO PARARE PARATA PARATO PARCO PARCHI PAREGGI PARENTE PARERE PARERI PARETE PARETI PARIA PARITA PARLA PARLARE PARLATO PARLI PARLO PARMA PARODIA PAROLA PAROLE PARROCO PARSO PARTE PARTI PARTIRE PARTITA PARTITO PARTO PARZIAL PASCE PASCOLO PASQUA PASSA PASSARE PASSATO PASSERO PASSI PASSIVO PASSO PASTA PASTE PASTICC PASTO PASTI PASTORE PATATA PATATE PATENTE PATERNO PATETICO PATINA PATIRE PATITO PATRIA PATRIZIO PATRONO PATTA PATTO PATTI PAURA PAURE PAUROSO PAUSA PAUSE PAVENTA PAVIDO PAVONE PAZIEN PAZZA PAZZE PAZZI PAZZIA PAZZO PECCA PECCARE PECCATO PECORA PECORE PEDAGGI PEDALE PEDANA PEDANTE PEDATA PEDINA PEDONE PEGGIO PEGGIORE PEGNO PEGNI PELAGO PELARE PELATO PELLE PELLI PELOSO PELTRO PENALE PENALI PENARE PENATI PENDERE PENDICE PENDIO PENDOLA PENDOLO PENETRA PENISOL PENNA PENNE PENNUTO PENOMBR PENOSO PENSA PENSARE PENSATO PENSI PENSILI PENSIONE PENSO PENTIRE PENTITO PENTOLA PENURIA PEONIA PEPINO PEPITA PERCHE PERCIO PERCOTE PERDA PERDE PERDERE PERDI PERDITA PERDO PERDONO PERDURA PERENNE PERFETTO PERFIDO PERFINO PERFORA PERGOLA PERICO PERIGEO PERIODO PERIRE PERITO PERIZIA PERLA PERLE PERMANA PERMANE PERMEA PERMESS PERMETT PERNO PERONE PERPETU PERRUCA PERSA PERSE PERSI PERSIA PERSICO PERSINO PERSO PERSONA PERSONE PERTICA PERTO PERU PERVADE PERVIEN PESANTE PESARE PESATO PESCA PESCARE PESCATO PESCE PESCI PESCO PESSIMO PESTA PESTARE PESTE PESTO PETALO PETALI PETARDO PETIT PETRA PETTO PETTI PEZZA PEZZE PEZZI PEZZO PIACERE PIACE PIAGA PIAGHE PIALLA PIANA PIANE PIANGE PIANI PIANO PIANTA PIANTE PIANTO PIANURA PIASTRA PIATTA PIATTI PIATTO PIAZZA PIAZZE PIAZZO PICCA PICCHIA PICCHIO PICCO PICCOLO PICCOLA PICCONE PICEO PIDOCCH PIEDE PIEDI PIEGA PIEGARE PIEGHE PIENA PIENE PIENI PIENO PIETA PIETOSO PIETRA PIETRE PIEVE PIGIA PIGIAMA PIGIO PIGLIA PIGLIO PIGMEO PIGNO PIGNOLO PIGRA PIGRE PIGRI PIGRO PILONE PILOTA PILOTI PILLOLA PINETA PINGUE PINNA PINNE PINOCCH PINTA PINZA PINZE PIOGGIA PIOMBA PIOMBO PIONIERE PIOPPA PIOPPO PIOVANO PIOVE PIOVERE PIOVRA PIPPO PIRATA PIRATI PIROGA PISCINA PISELLO PISOLO PISTA PISTE PISTOLA PISTONE PITONE PITTORE PITTURA PIUMA PIUME",
        "PIZZA PIZZE PIZZICO PIZZO PLACA PLACARE PLACATO PLACCA PLACIDO PLAGIA PLAGIO PLANA PLANARE PLANCIA PLANETA PLASMA PLAST PLATANO PLATEA PLATINO PLAUSO PLEBE PLEBEO PLENUM PLESSO PLEURA PLICO PLINTO PLURALE PLURIMO PLUTONE PLUVIAL POCHE POCHI PODERE PODESTA PODIO POEMA POEMI POESIA POESIE POETA POETI POETICO POGGIA POGGIO POICHE POLACCA POLARE POLEMIC POLENTA POLIPO POLIS POLIZIA POLIZZA POLLA POLLAIO POLLE POLLICE POLLINE POLLO POLLI POLMONE POLPA POLPO POLSO POLSI POLT POLTRO POLVERE POMATA POMICE POMPA POMPE POMPIER POMPOSO PONCE PONDERA PONENTE PONGO PONTARE PONTE PONTI PONTILE PONZARE POPOLO POPOLI POPPA POPPONE PORCA PORCO PORFIDO PORGE PORGERE POROSO PORPORA PORRE PORRO PORTA PORTALE PORTARE PORTATA PORTATO PORTE PORTI PORTICO PORTO POSARE POSATA POSATO POSIZ POSSA POSSONO POSTA POSTALE POSTE POSTI POSTO POSTUMO POTABILE POTARE POTATO POTENTE POTENZA POTERE POTERI POVERA POVERE POVERI POVERO POZZA POZZO POZZI PRANZO PRANZI PRASSI PRATICA PRATICO PRATO PRATI PRAVO PREAVV PREBEND PRECA PRECAR PRECE PRECEDE PRECETT PRECIP PRECISA PRECISO PRECOCE PREDA PREDARE PREDE PREDICA PREDIRE PREFAZ PREFERI PREFETT PREFISS PREGA PREGARE PREGATO PREGHE PREGI PREGIO PREGNO PRELATO PRELEVA PRELIEV PRELUDE PRELUDI PREME PREMERE PREMESS PREMIA PREMIE PREMIO PREMI PREMURA PRENDA PRENDE PRENDI PRENDO PRENOTA PREPARA PREPON PRESA PRESAGI PRESCR PRESE PRESEPE PRESENT PRESI PRESIDE PRESO PRESSA PRESSO PRESTA PRESTAR PRESTIT PRESTO PRESUME PRESUNT PRETE PRETESA PRETESO PRETEST PRETI PRETORE PREVALE PREVEDE PREVENI PREVIO PREZIOS PREZZI PREZZO PRIA PRIGION PRIMA PRIMARI PRIMATO PRIME PRIMI PRIMO PRINCIP PRIORA PRIORE PRIORIT PRISMA PRIVARE PRIVATA PRIVATO PRIVO PROBA PROBAB PROBITA PROBLEM PROBO PROCEDE PROCESS PROCLAM PROCO PROCURA PRODA PRODE PRODIG PRODOT PRODUCE PROEMIO PROFANO PROFESS PROFETA PROFILO PROFITT PROFOND PROFUGO PROFUMO PROGETT PROGRE PROIBIR PROIETT PROLE PROLUNG PROMESS PROMETT PROMOSS PROMUOV PRONOME PRONTA PRONTE PRONTI PRONTO PRONUNC PROPAGA PROPEN PROPIN PROPONE PROPOR PROPOST PROPRIA PROPRIE PROPRII PROPRIO PRORA PROROGA PROSA PROSAIC PROSEG PROSPER PROSPET PROSSIM PROTEST PROTESI PROTO PROVA PROVARE PROVATO PROVE PROVENI PROVERB PROVI PROVID PROVINC PROVO PROVOCA PROVV PRUA PRUDENT PRUGNA PRUGNE PRUNA PRURITO PSICHE PSICO PUBBLIC PUBERTA PUDICO PUDORE PUERILE PUGILE PUGNA PUGNALE PUGNO PUGNI PULCE PULCI PULCINO PULEDRO PULEGG PULIRE PULITA PULITE PULITI PULITO PULIZIA PULLMAN PULLULA PULPITO PULSA PULSARE PUNGA PUNGE PUNGERE PUNIRE PUNITO PUNTA PUNTALE PUNTARE",
        "PUNTATA PUNTATO PUNTE PUNTI PUNTO PUNTUAL PUPAZZO PUPILLA PUREZZA PURGA PURGARE PURITA PURTROP PUS PUTRE PUTTINO PUZZA PUZZARE PUZZO QUADRA QUADRAT QUADRI QUADRO QUAGLIA QUAGGIU QUALE QUALI QUALITA QUALORA QUALUNQ QUANDO QUANTA QUANTE QUANTI QUANTIT QUANTO QUARANT QUARTA QUARTE QUARTI QUARTO QUARZO QUASI QUATTRO QUELLA QUELLE QUELLI QUELLO QUERCIA QUERELA QUESITO QUESTA QUESTE QUESTI QUESTO QUIETA QUIETE QUIETO QUINDI QUINDIC QUINTA QUINTE QUINTI QUINTO QUIVI QUOTA QUOTARE QUOTATO QUOTE QUOTO RABBIA RABBINO RACCOLT RACCONT RACCORD RADAR RADERE RADIA RADIALE RADIARE RADICA RADICAL RADICE RADICI RADIO RADUNA RADUNO RADURA RAFANO RAFFICA RAFFINA RAGAZZA RAGAZZE RAGAZZI RAGAZZO RAGGIO RAGGI RAGIONE RAGIONI RAGNO RAGNI RAGU RAID RALLENT RAMARRO RAMENGO RAMPA RAMPARE RAMPE RAMPONE RANCIDO RANCORE RANDAGI RANGO RANZINO RAPACE RAPIDA RAPIDE RAPIDI RAPIDO RAPINA RAPINAR RAPIRE RAPITO RAPPA RAPPOR RARITA RASARE RASATO RASCHIA RASENTE RASOIO RASPA RASSEG RASTRE RATEALE RATEO RATIFIC RATTA RATTO RAUCA RAUCO RAVIOLO RAVVIA RAVVIVA RAZZA RAZZE RAZZIA RAZZO RAZZI REAGIRE REALE REALI REALTA REAME REATO REATI REBUS RECARE RECATO RECEDE RECENTE RECESSO RECINTO RECITA RECITAR RECLAMA RECLAMO RECLUTA RECORD RECTO RECUPER REDAZ REDDITO REDDITI REDENTA REDENTO REDIGE REDIME REDINE REDINI REDUCE REDUCI REFE REFERTO REFLUO REFLUSS REFUSO REGALA REGALE REGALI REGALO REGATA REGGA REGGE REGGERE REGGIA REGIA REGIME REGINA REGINE REGIO REGIONE REGISTR REGNA REGNARE REGNI REGNO REGOLA REGOLAR REGOLE REIETTO REITA RELAZ RELEGA RELIGIO RELIQUI RELITTO REMARE REMATO REMORA REMOTO RENALE RENDA RENDE RENDERE RENDI RENDITA RENDO RENNA REPARTO REPERIR REPERTO REPLICA REPORTE REPRESS REPRIMA REPRIME REPROBO REPTILE REPUBBL REPUTA REQUIA REQUIE REQUISI RESIDEN RESIDUO RESINA RESISTE RESPIRA RESPIRO RESTA RESTARE RESTATO RESTI RESTIO RESTITU RESTO RETAGGI RETICO RETINA RETORE RETORIC RETRO RETTA RETTE RETTI RETTILE RETTO RETTORE REUMA REVENIR REVER REVISOR REVOCA REVOCAR RIAPRE RIAPRI RIARSO RIASSUM RIAVERE RIBADIS RIBALTA RIBASSO RIBATTE RIBELLE RIBES RIBOLLA RIBUTTA RICADE RICADUT RICAMA RICAMO RICAMBI RICAPIT RICARIC RICAVA RICAVAR RICAVO RICCA RICCHE RICCHI RICCIA RICCIO RICCO RICERCA RICETTA RICETTE RICEVE RICEVER RICEVUT RICHIAM RICHIED RICIN RICOGLI RICOLMA RICOLMO RICOMPA RICONOS RICOPRE RICORDA RICORDI RICORDO RICORRE RICORSO RICOTTA RICREA RICRESC RICUCE RICUSA RIDARE RIDERE RIDOND RIDOTTO RIDUCE RIDURRE RIEMPIE RIENTRA RIENTRO RIESCE RIESCI RIESCO RIFA RIFARE RIFATTO RIFERIR RIFF RIFILA RIFINIR RIFIUTA",
        "RIFIUTO RIFLESS RIFLETT RIFLUIR RIFONDA RIFORMA RIFORME RIFORNI RIFUGIA RIFUGIO RIGARE RIGATO RIGHE RIGIDA RIGIDE RIGIDI RIGIDO RIGIRA RIGORE RIGORI RIGUARD RILANCI RILASCI RILASSA RILEGA RILEGGE RILEVA RILEVAR RILIEVO RIMANDA RIMANE RIMANER RIMARCA RIMARRE RIMASTO RIMEDIA RIMEDIO RIMENAR RIMESSA RIMESSO RIMETTE RIMIRA RIMONTA RIMORCH RIMORSO RIMOSSO RIMUOVE RINASCE RINCASA RINCHIU RINCORA RINCORR RINCORS RINFACC RINFOCA RINFORZ RINFRES RING RINGHIA RINGHIO RINGRAZ RINNOVA RINNOVO RINOMAT RINSAVI RINTANA RINTOCC RINTRAC RINVENE RINVENI RINVIA RINVIAR RINVIO RIONE RIONI RIPAGA RIPARA RIPARAR RIPARO RIPARTE RIPARTI RIPASSA RIPENSA RIPERCU RIPESCA RIPETE RIPETER RIPETUT RIPIANA RIPIANO RIPIEGA RIPIENO RIPIGLI RIPONE RIPORRE RIPORTA RIPOSA RIPOSAR RIPOSI RIPOSO RIPOSTO RIPREND RIPRESA RIPRESO RIPRODU RIPROVA RIPUDIA RIPUDIO RIPUGNA RIPULIR RISALE RISALI RISALTA RISALTO RISANA RISARCI RISATA RISATE RISCALD RISCATT RISCHIA RISCHIO RISCONT RISCOSS RISCRIV RISCUOT RISENT RISERBA RISERVA RISERVE RISERVO RISICA RISICO RISIEDE RISMA RISOLTO RISOLUT RISOLVE RISONAR RISORGE RISORSA RISORSE RISORTO RISPARM RISPEDI RISPETT RISPOND RISPOST RISSA RISSE RISTAGN RISTAMP RISTORA RISTORO RISTRET RISULTA RISULTO RISUONA RISVEGL RITAGLI RITARDA RITARDO RITEGNO RITIENE RITIRA RITIRAR RITIRO RITMO RITMI RITOCCA RITOCCO RITORCE RITORNA RITORNO RITORTA RITORTO RITRAE RITRARR RITRATT RITROSO RITROVA RITROVO RITTO RITUALE RIUNIRE RIUNITO RIUSCIR RIVALE RIVALI RIVALSA RIVALUT RIVEDE RIVEDER RIVELA RIVELAR RIVENDE RIVERA RIVESTE RIVIERA RIVINCE RIVISTA RIVISTE RIVIVE RIVOCA RIVOLGE RIVOLTA RIVOLTO ROBINIA ROBOT ROBUSTO ROCCA ROCCE ROCCIA ROCCIO ROCCO RODARE RODATO RODERE ROGITO ROGNA ROGHI ROLLIO ROMANO ROMANZO ROMBA ROMBO ROMICE ROMPA ROMPE ROMPERE ROMPI ROMPO RONCA RONCOLA RONDA RONDINE RONDINO RONDO RONZA RONZARE RONZIO ROSACEO ROSARIO ROSATO ROSEO ROSETO ROSICA ROSMARI ROSOLIA ROSP ROSPO ROSSA ROSSE ROSSI ROSSO ROSTA ROSTRO ROTAIA ROTAIE ROTANTE ROTARE ROTEARE ROTELLA ROTOLA ROTOLO ROTONDA ROTONDO ROTTA ROTTE ROTTI ROTTO ROTTURA ROVAIO ROVELLO ROVERE ROVESC ROVINA ROVINAR ROVINE ROZZA ROZZE ROZZI ROZZO RUBARE RUBATO RUBINO RUBRICA RUCOLA RUDERE RUDERI RUFFIAN RUGGINE RUGGIRE RUGGITO RUGHE RUGIADA RUGOSO RUINA RULLA RULLARE RULLIO RULLO RUM RUMINAR RUMORE RUMORI RUOLO RUOLI RUOTA RUOTARE RUOTE RURALE RURALI RUSCELL RUSPA RUSSA RUSSARE RUSSO RUSTICO RUTILAN RUTTA RUTTO RUVIDA RUVIDO RUZZOLA SABATO SABBIA SABBIE SABINA SABOTA SACCA SACCHE SACCHI SACCO SACRA SACRE SACRI SACRO SADICO SAFARI SAGACE SAGGE SAGGI SAGGIA SAGGIO SAGOMA SAGRA SAGRE SALAME SALARE",
        "SALARIO SALATO SALDA SALDARE SALDI SALDO SALICE SALIERA SALINA SALINE SALINO SALIRE SALITA SALITE SALITO SALIVA SALMA SALME SALMO SALMI SALMONE SALONE SALOTTO SALPA SALPARE SALSA SALSE SALSICC SALSO SALTA SALTARE SALTI SALTO SALUBRE SALUME SALUMI SALUTA SALUTAR SALUTE SALUTI SALUTO SALVA SALVARE SALVATO SALVE SALVIA SALVO SAMBA SANARE SANATO SANCIR SANDALO SANGUE SANITA SANNA SANSA SANTA SANTE SANTI SANTO SAPERE SAPERI SAPIENT SAPONE SAPORE SAPORI SAPUTA SAPUTO SARABAN SARACEN SARCASM SARDA SARDE SARDINA SARDO SARTA SARTI SARTO SASSI SASSO SASSOSO SATANA SATELL SATIRA SATIRO SATOLLO SATRAPO SATURA SATURO SAUNA SAURO SAVANA SAVIA SAVIO SAZIA SAZIARE SAZIO SBADAT SBADIGL SBAGLIA SBAGLIO SBALZA SBALZO SBANCA SBARBA SBARCA SBARCO SBARRA SBARRE SBATTE SBAVA SBEFFA SBENDA SBERSAG SBIADIT SBIANCA SBIECA SBIECO SBIGOTT SBILANC SBIRCI SBIRRO SBLOCCA SBOCCA SBOCCO SBOGLIA SBOLOGN SBOLZ SBOMBA SBORDA SBORSA SBORSO SBOTTA SBRAITA SBRANA SBRIGA SBRINA SBROGLI SBRONZA SBRONZO SBRUCIA SBUCA SBUCCIA SBUFFO SCABRO SCACCA SCACCHI SCACCO SCADE SCADERE SCADUTO SCAFO SCAGLIA SCAGLIO SCALA SCALARE SCALATA SCALDA SCALDI SCALDO SCALE SCALINO SCALMO SCALO SCALI SCALPA SCALPO SCALTRA SCALTRO SCALZA SCALZO SCAMBIA SCAMBIO SCAMPA SCAMPO SCANA SCANDAL SCANDIR SCANNED SCANNO SCANSA SCANSO SCANT SCAPOLA SCAPPA SCAPPI SCAPPO SCARAB SCARICA SCARICO SCARNO SCARPA SCARPE SCARSA SCARSE SCARSI SCARSO SCARTA SCARTI SCARTO SCASSA SCASSO SCATOLA SCATTA SCATTI SCATTO SCAVA SCAVARE SCAVATO SCAVI SCAVO SCEGLIE SCELGA SCELGO SCELTA SCELTE SCELTI SCELTO SCEMA SCEMARE SCEMO SCENA SCENARI SCENE SCENICO SCENDA SCENDE SCENDI SCENDO SCESA SCESE SCESI SCESO SCETTRO SCHEDA SCHEDE SCHEGG SCHELET SCHEMA SCHEMI SCHERMA SCHERMO SCHERNO SCHERZA SCHERZO SCHIAFF SCHIANT SCHIARI SCHIAVO SCHIENA SCHIERA SCHIFO SCHIODA SCHIOCC SCHIUMA SCHIVA SCHIVO SCHIZZO SCIABOL SCIACAL SCIACQU SCIAGUR SCIALBO SCIALLE SCIALUP SCIAME SCIARE SCIATTO SCIENZA SCIENZE SCIMMIA SCINDE SCINTIL SCIOCC SCIOGLI SCIOLTA SCIOLTO SCIOPER SCIORIN SCIPPA SCIPPO SCIR SCIROCC SCIROPP SCISMA SCISSO SCIVOLA SCIVOLO SCLERA SCLERO SCOCCA SCOCCIA SCODEL SCOGLIO SCOLARE SCOLARO SCOLATO SCOLO SCOLPA SCOLPIR SCOLTO SCOMBUS SCOMMES SCOMMET SCOMODA SCOMODO SCOMPAR SCOMPEN SCOMPIG SCOMPON SCONCER SCONFIN SCONFIT SCONFOR SCONGIU SCONNES SCONOSC SCONTA SCONTAR SCONTI SCONTO SCONTRO SCONVOL SCOPA SCOPARE SCOPE SCOPERT SCOPI SCOPO SCOPPIA SCOPPIO SCOPRE SCOPRIR SCORAGG SCORCIA SCORDA SCORDAR SCORDO SCORGE SCORIA SCORIE SCORNA SCORNO SCORPA SCORRE SCORSA SCORSO SCORTA SCORTE SCORTO",
        "SCORZA SCOSCES SCOSSA SCOSSE SCOSSI SCOSSO SCOSTA SCOTENN SCOTERE SCOTTA SCOTTO SCOVA SCOVARE SCOZIA SCOZZA SCRANNO SCREZIA SCREZIO SCRIBA SCRIGNO SCRITTA SCRITTE SCRITTI SCRITTO SCRIVA SCRIVE SCRIVER SCRIVI SCRIVO SCROCCO SCROFA SCROLLA SCROLLO SCROSC SCROSTA SCRUPOL SCRUTA SCRUTIN SCUCIRE SCUDIER SCUDO SCUDI SCUFFIA SCUOLA SCUOLE SCUOTA SCUOTE SCUOTI SCUOTO SCURA SCURE SCURI SCURIR SCURO SCUSA SCUSARE SCUSATO SCUSE SCUSI SCUSO SDATO SDEGNA SDEGNO SDENTAT SDOGANA SDOPPIA SDRAIA SDRAIO SDRUCCI SEBBENE SEBO SECCA SECCARE SECCATO SECCHE SECCHI SECCHIA SECCHIO SECCO SECERNE SECOLO SECOLI SECONDA SECONDE SECONDI SECONDO SECRETA SECRETO SEDANO SEDARE SEDATO SEDERE SEDIA SEDIE SEDILE SEDILI SEDIME SEDIO SEDIZ SEDOTTO SEDUCE SEDURRE SEDUTA SEDUTE SEDUTI SEDUTO SEGALE SEGARE SEGATO SEGHE SEGGIO SEGGIA SEGNA SEGNALA SEGNALE SEGNARE SEGNATO SEGNI SEGNO SEGREGA SEGRETA SEGRETI SEGRETO SEGUA SEGUACE SEGUE SEGUI SEGUIRE SEGUITO SEGUO SEICENT SELCE SELEZIO SELLA SELLARE SELLE SELLO SELVA SELVAGG SELVE SEMAFOR SEMBRA SEMBRAR SEMBRI SEMBRO SEMINA SEMINAR SEMOLA SEMPRE SENAPA SENAPE SENATO SENATORE SENILE SENNO SENSO SENSI SENSIB SENSOR SENTA SENTE SENTEN SENTI SENTIER SENTIRE SENTITO SENTO SENZA SEPARA SEPARAR SEPARAT SEPOLCR SEPOLTO SEPPE SEPPELL SEPPI SEPPIA SEPPURE SEQUELA SEQUENZ SERAFIN SERALE SERATA SERATE SERBA SERBARE SERBATO SERBO SERENA SERENE SERENI SERENO SERGENT SERIA SERIE SERIETA SERIO SERMONE SERPE SERPI SERPENT SERRA SERRARE SERRATO SERRE SERRO SERTA SERTO SERVA SERVE SERVI SERVILE SERVIRE SERVITO SERVIZI SERVO SESAMO SESSANT SESSO SESTA SESTE SESTI SESTINA SESTO SETOLA SETOSO SETTA SETTANT SETTE SETTEM SETTICO SETTIMA SETTIMO SETTORE SEVERA SEVERE SEVERI SEVERO SEVIZIA SEZIONE SFACCIA SFALDA SFAMA SFARZO SFASCIA SFATA SFATARE SFATTO SFAVILA SFAVORE SFERA SFERE SFERICO SFERRA SFERZA SFIBRA SFIDA SFIDARE SFIDATO SFIDE SFIDI SFIDO SFIDUCI SFIGA SFIGURA SFILA SFILARE SFILATA SFILZA SFINIRE SFINITO SFINGE SFIORA SFIORAR SFIORIR SFIZIO SFOCA SFOCIA SFODERA SFOGA SFOGARE SFOGGIA SFOGGIO SFOGLIA SFOGLIO SFOGO SFOLGOR SFOLTIR SFONDA SFONDO SFORB SFORMA SFORNA SFORZA SFORZI SFORZO SFOTTE SFRATTA SFRATTO SFRECC SFREGA SFREGIA SFREGIO SFRENA SFRIGOL SFRONDA SFRUTTA SFUGGE SFUGGIR SFUMA SFUMARE SFURIAT SGABELL SGAMBA SGANCIA SGARBA SGARBO SGARRA SGELA SGELO SGHEMB SGHIACC SGHIGNA SGOBBA SGOCCIA SGOLA SGOMBER SGOMBRA SGOMBRO SGOMENT SGOMINA SGONFIA SGONFIO SGORBIA SGORGA SGORGO SGOZZA SGRADIT SGRAFFI SGRAMMA SGRANA SGRASSA SGRAVA SGRAVIO SGRETOL SGRIDA SGRIDO SGROPPA SGROSSA SGUAIAT",
        "SGUARDA SGUARDO SGUAZZA SGUSCIA SHAMPOO SIAMO SIANO SIATE SIBILA SIBILO SIBILLA SICARIO SICCHE SICCOME SICILIA SICURA SICURE SICURI SICURO SIDERO SIDRO SIEDA SIEDE SIEDI SIEDO SIENA SIEPE SIEPI SIERO SIESTA SIFONE SIGARO SIGARI SIGILLA SIGILLO SIGLA SIGLARE SIGLE SIGNORA SIGNORE SIGNORI SILENTE SILENZ SILICE SILICIO SILOS SILURO SILVANO SIMBOLO SIMILE SIMILI SIMMETR SIMPAT SIMPOS SIMULA SIMULAR SINCERA SINCERO SINCOPE SINDACA SINDACO SINDROM SINFONI SINGHIO SINGOLA SINGOLO SINISTR SINODO SINONIM SINOSSI SINTASS SINTESI SINTOMO SINTONI SION SIPARIO SIRENA SIRENE SIRIA SIRINGA SISMA SISMICO SISTEMA SISTEMI SISTOLA SITUA SITUARE SITUATO SLALOM SLANCIA SLANCIO SLARGA SLAVA SLAVATO SLAVINA SLAVO SLEALE SLEGA SLEGARE SLITTA SLITTAR SLOGAN SLOGARE SLOGGIA SMACCHI SMAGLIA SMAGRA SMAGRI SMALTA SMALTO SMANIA SMANIOS SMANTEL SMARCA SMARRI SMASCHE SMATTON SMEMBRA SMEMORA SMENTIR SMERALD SMERCIA SMERCIO SMESSA SMESSO SMETTE SMETTER SMEZZA SMIDOLL SMILZO SMINUIR SMINUZZ SMISURA SMOBIL SMODATO SMOG SMONTA SMONTAR SMORFIA SMORTO SMORZA SMORZAR SMOSSA SMOSSO SMOTTA SMUOVE SMUOVER SMUSSA SMUSSO SNATURA SNEBBIA SNELLA SNELLE SNELLI SNELLO SNERVA SNIDA SNIDARE SNOB SNOBBA SNOCCI SNODA SNODARE SNODO SNUDA SOAVE SOAVI SOBBALZ SOBBARC SOBBOLL SOBILLA SOBRIA SOBRIO SOCCORR SOCCORS SOCIA SOCIALE SOCIALI SOCIETA SOCIO SODALE SODDA SODDISF SODIO SOFA SOFFERM SOFFERT SOFFIA SOFFIAR SOFFICE SOFFIO SOFFITT SOFFOCA SOFFRE SOFFRIR SOFISMA SOGGETT SOGGHIG SOGGIAC SOGGIOR SOGGIUN SOGLIA SOGLIE SOGLIO SOGNA SOGNARE SOGNATO SOGNI SOGNO SOGNOLA SOLAIO SOLARE SOLARI SOLCA SOLCARE SOLCHI SOLCO SOLDATO SOLDI SOLDO SOLEGGI SOLENNE SOLERE SOLFA SOLFO SOLIDA SOLIDE SOLIDI SOLIDO SOLINGA SOLINGO SOLISTA SOLITA SOLITE SOLITI SOLITO SOLSTIZ SOLTANT SOLUBIL SOLUZIO SOLVE SOMARO SOMMA SOMMARE SOMME SOMMO SOMMERS SOMMESS SOMMINI SOMMOSS SONANTE SONAR SONARE SONATA SONDA SONDAGG SONDARE SONETTO SONNO SONORA SONORO SONTUOS SOPIRA SOPIRE SOPITO SOPORE SOPPALC SOPPERI SOPPESA SOPPIAN SOPPORT SOPPRES SOPPRIM SOPRA SOPRANO SORBA SORBETT SORBIRE SORBO SORCIO SORDA SORDE SORDI SORDIDO SORDINA SORDO SORELLA SORELLE SORGA SORGE SORGENT SORGERE SORGI SORGO SORMONT SORPASS SORPREN SORPRES SORREGG SORRIDE SORRISO SORSA SORSE SORSI SORSO SORTA SORTE SORTI SORTILE SORTIRE SORTO SORVEGL SORVOLA SOSIA SOSPESA SOSPESO SOSPETT SOSPIRA SOSPIRO SOSTA SOSTANZ SOSTARE SOSTEG SOSTENE SOSTITU SOSTO SOTTO SOTTANO SOTTILE SOTTILI SOTTRAE SOVENTE SOVERCH SOVRA SOVRANO SOVRAPP SOVRAST SOVVENI SOVVERS SOVVERT SOZZO SPACCA SPACCAR SPACCIO SPACCO SPADA SPADE SPADONE SPAGHET SPAGNA",
        "SPAGO SPALANC SPALLA SPALLE SPALLIN SPALMA SPALTO SPAMPAN SPANDA SPANDE SPANDI SPANDO SPANNA SPANNAR SPAPPOL SPARA SPARARE SPARATO SPAREC SPARGE SPARI SPARIRE SPARITO SPARO SPARSA SPARSE SPARSI SPARSO SPARTA SPARTIR SPARTIT SPASIMA SPASIMO SPASMO SPASSA SPASSO SPATA SPATOLA SPATRIA SPAVALD SPAVENT SPAZIA SPAZIAL SPAZIO SPAZI SPAZZ SPAZZA SPAZZOL SPECCHI SPECI SPECIALE SPECIE SPECIFI SPECO SPECULA SPEDALE SPEDIRE SPEDITO SPEGNE SPEGNER SPELARE SPELONC SPELTA SPEM SPENDA SPENDE SPENDER SPENDI SPENDO SPENE SPENTA SPENTE SPENTI SPENTO SPENZO SPERA SPERANZ SPERARE SPERATO SPERDE SPERG SPERI SPERIM SPERMA SPERO SPESA SPESARE SPESE SPESI SPESO SPESSA SPESSE SPESSI SPESSO SPESSORE SPETTA SPETTAR SPETTRO SPEZIA SPEZIE SPEZZ SPEZZA SPIA SPIACEN SPIACERE SPIAGGI SPIANA SPIANAT SPIANO SPIANTA SPIARE SPIATO SPIAZZA SPIAZZO SPICCA SPICCAR SPICCHI SPICCI SPICCO SPIE SPIEDA SPIEDO SPIEGA SPIEGAR SPIETA SPIGA SPIGHE SPIGOLA SPIGOLO SPILLA SPILLAT SPILLE SPILLO SPINA SPINACI SPINALE SPINE SPINETA SPINGA SPINGE SPINGER SPINGI SPINGO SPINO SPINOSO SPINTA SPINTE SPINTI SPINTO SPIONA SPIONE SPIRA SPIRAGL SPIRALE SPIRARE SPIRITO SPIRITI SPIRO SPLENDE SPOCCHI SPOGLIA SPOGLIO SPOLA SPOLE SPONDA SPONDE SPONSOR SPONTAN SPOPOLA SPORA SPORCA SPORCAR SPORCO SPORGE SPORGER SPORSE SPORSO SPORT SPORTA SPORTE SPORTIV SPOSA SPOSARE SPOSATO SPOSE SPOSI SPOSO SPOSTA SPOSTAR SPOSTO SPRANGA SPRECA SPRECAR SPRECO SPREGIA SPREGIO SPREME SPREMER SPREZZA SPREZZO SPRIGIO SPRINT SPRIZZA SPROFON SPRONA SPRONE SPROPOS SPROVV SPRUZZA SPRUZZO SPUGNA SPUGNE SPUMA SPUMANT SPUMARE SPUME SPUNTA SPUNTAR SPUNTIN SPUNTO SPURGA SPURGO SPURIO SPUTA SPUTARE SPUTO SQUADRA SQUADRE SQUAGLI SQUALID SQUALO SQUAMA SQUAME SQUARC SQUARTA SQUASSA SQUASSO SQUILIB SQUILLA SQUILLO SQUISIT SQUITT SRADICA SREGOLA STA STABILE STABILI STABULA STACCA STACCAR STACCO STADERA STADIO STADI STAFFA STAFFE STAFIL STAGION STAGNA STAGNAR STAGNO STAI STAIO STALLA STALLE STALLO STAMANE STAMBE STAMINA STAMPA STAMPAR STAMPE STAMPO STANA STANARE STANCA STANCAR STANCHE STANCHI STANCO STAND STANGA STANGHE STANNO STANTE STANZA STANZE STANZIA STARE STARNA STARNUT STASERA STASI STATA STATALE STATE STATI STATICA STATICO STATO STATUA STATUE STATURA STATUTO STAVA STAVI STAVO STAZION STAZZA STECCA STECCHE STECCHI STECCO STELA STELE STELLA STELLAR STELLE STELO STEMMA STEMMI STEMPER STENDA STENDE STENDER STENDI STENDO STENEB STENTA STENTAR STENTO STEPPA STERCO STEREO STERILE STERILI STERMIN STERNO STERO STERPA STERPO STERRA STERRAT STERZA STERZO STESA STESE STESI STESO STESSA",
        "STESSE STESSI STESSO STESURA STIA STIGMA STILA STILARE STILE STILI STILLA STILLAR STILO STIMA STIMARE STIMATO STIME STIMI STIMO STIMOLA STIMOLO STINCO STINGE STIPA STIPARE STIPEND STIPITE STIPULA STIRA STIRARE STIRATO STIRPE STIRPI STIVA STIVALE STIVARE STIZZA STIZZIR STO STOCCA STOCCO STOFFA STOFFE STOICO STOLA STOLTO STOMACO STONARE STONATO STOPPA STOPPIA STOPPIN STORCE STORCER STORDI STORIA STORICA STORICI STORICO STORIE STORIO STORMO STORNA STORNO STORPIA STORPIO STORTA STORTE STORTI STORTO STOVIGL STRABIC STRACCA STRACCI STRACCO STRADA STRADAL STRADE STRAFAL STRAFAR STRAGE STRAGI STRALCI STRALE STRAMBA STRAMBO STRAME STRANA STRANE STRANI STRANIR STRANO STRAPAZ STRAPPA STRAPPO STRARIP STRASC STRATA STRATEG STRATI STRATO STRAVAG STRAVIN STRAVOL STRAZIA STRAZIO STREGA STREGAR STREGHE STREGUA STREMA STREMO STRENNA STRENUO STREPIT STRESS STRETTA STRETTE STRETTI STRETTO STRIA STRIATO STRIDE STRIDER STRIDO STRIDOR STRIGA STRIGE STRIGLI STRILLA STRILLO STRIMPE STRINGA STRINGE STRINGH STRISC STRITOL STRIZZA STROFA STROFE STROFIN STROMBA STRONCA STRONZO STROPIA STROZZA STRUGGE STRUMEN STRUTTO STRUTTU STRUZZO STUCCO STUDIA STUDIAR STUDIO STUDI STUFA STUFARE STUFATO STUFE STUFO STUOIA STUPEND STUPIDA STUPIDO STUPIRE STUPITO STUPORE STUPRA STUPRO STURA STURARE STURBO STUZZA STUZZIC SUB SUBACQU SUBBISS SUBDOLO SUBENTR SUBIRE SUBITO SUBLIME SUBODOR SUBORD SUBURBI SUCCEDE SUCCED SUCCESS SUCCHIA SUCCHIO SUCCINT SUCCO SUCCHI SUCCOSO SUCCUBE SUCCURS SUDARE SUDARIO SUDATO SUDDITO SUDDIVI SUDICIO SUDORE SUDORI SUFFICI SUFFISS SUFFRAG SUGARE SUGGELL SUGGERI SUGGEST SUGHERO SUGNA SUGHI SUGOSO SUICIDA SUINO SULLA SULLE SULLO SULTANO SUMMA SUNTO SUOCERA SUOCERO SUOLA SUOLE SUOLO SUOLI SUONA SUONARE SUONATA SUONATO SUONI SUONO SUORA SUORE SUPER SUPERA SUPERAR SUPERBA SUPERBO SUPERI SUPINO SUPPA SUPPLEN SUPPLIC SUPPLIR SUPPLIZ SUPPONE SUPPORR SUPPORT SUPPOST SUPREMA SUPREMO SURGEL SURPLUS SURREAL SURROGA SUSCITA SUSINA SUSINE SUSSEGU SUSSIDI SUSSIST SUSSULT SUSSURR SUSTA SUTURA SVAGA SVAGARE SVAGATO SVAGO SVALIGI SVALUTA SVAMPA SVANIRE SVANITO SVANTAG SVAPORA SVARIA SVARIAT SVASARE SVECCHI SVEDESE SVEGLIA SVEGLIO SVELA SVELARE SVELATO SVELENI SVELLE SVELTA SVELTE SVELTI SVELTO SVENA SVENIRE SVENUTO SVENTA SVENTAG SVENTAR SVENTOL SVENTRA SVENTUR SVERGIN SVERNA SVERNIC SVERSA SVESTA SVESTE SVESTIR SVETTA SVEZIA SVIA SVIARE SVIATO SVIGNA SVILIRE SVILUPP SVINA SVINCOL SVISA SVISCER SVISTA SVITA SVITARE SVITATO SVIZZER SVOGLIA SVOLA SVOLAZZ SVOLGE SVOLGER SVOLTA SVOLTAR SVOLTO SVUOTA SVUOTAR TABACCO TABELLA TABELLE TABLOID TABU TACCA TACCHE TACCHI TACCHIN TACCIA",
        "TACCO TACERE TACITA TACITO TACIUTO TAFANO TAFFETA TAGLIA TAGLIAR TAGLIE TAGLIO TAGLI TAIGA TALCO TALEA TALENTO TALLIO TALLONE TALMUD TALORA TALPA TALPE TALUNO TALVOLT TAMBURO TAMPONA TAMPONE TANFO TANGENT TANGERE TANGO TANICA TANTA TANTE TANTI TANTO TAPPA TAPPARE TAPPATO TAPPE TAPPETO TAPPO TAPPI TARANTO TARARE TARATO TARDA TARDARE TARDE TARDI TARDIVO TARDO TARGA TARGHE TARIFFA TARIFFE TARLA TARLO TARMA TAROCCO TARPARE TARSIA TARSO TARTANA TARTARO TARTUFO TASCA TASCHE TASSA TASSARE TASSATO TASSE TASSELL TASSI TASSO TASTA TASTARE TASTI TASTIER TASTO TATTICA TATTICO TATTILE TATTO TATUA TATUAGG TAURO TAVERNA TAVOLA TAVOLE TAVOLI TAVOLO TAZZA TAZZE TAZZINA TEATRO TEATRI TECHE TECNICA TECNICI TECNICO TEDESCO TEDIA TEDIO TEDIOSO TEGAME TEGLIA TEGOLA TEGOLE TEIERA TELAIO TELECOM TELEFON TELEGR TELESCO TELEVIS TELONE TEMERE TEMIBILE TEMPA TEMPERA TEMPEST TEMPI TEMPIO TEMPO TEMPORA TEMPRAR TEMUTO TENACE TENACI TENAGLI TENDA TENDE TENDENZ TENDERE TENDINA TENDINE TENDONE TENEBRA TENEBRE TENENTE TENERA TENERE TENEREZ TENERI TENERO TENGA TENGO TENIA TENNIS TENORE TENSIONE TENTA TENTACO TENTARE TENTATO TENTI TENTO TENUE TENUI TENUTA TENUTE TENUTI TENUTO TEOLOGO TEOREMA TEORIA TEORIE TEORICO TEPORE TEPPA TERAPIA TERAPIE TERGA TERGE TERGERE TERGO TERME TERMICA TERMICO TERMINA TERMINE TERMINI TERMO TERNA TERNO TERRA TERRAPI TERRAZ TERRE TERRENO TERREO TERRORE TERROSO TERSA TERSO TERZA TERZE TERZI TERZINA TERZO TESCHI TESCHIO TESORO TESORI TESSERA TESSERE TESSILE TESSUTO TESSUTI TESTA TESTARD TESTARE TESTATA TESTE TESTI TESTIMO TESTO TESTUAL TETANO TETRA TETRO TETTA TETTO TETTI TETTOIA TIARA TIBIA TICCHIO TIEPIDO TIENE TIENI TIFO TIFONE TIFOSO TIGLIO TIGNA TIGRE TIGRI TILDE TIMBALL TIMBRA TIMBRO TIMIDA TIMIDE TIMIDI TIMIDO TIMONE TIMONI TIMORE TIMORI TIMPANO TINAIA TINELLO TINGE TINGERE TINOZZA TINTA TINTE TINTI TINTO TINTURA TIPICA TIPICI TIPICO TIRAGGI TIRANNO TIRANTE TIRARE TIRATA TIRATO TIRATUR TIROCIN TISANA TITANO TITILLA TITOLA TITOLAR TITOLI TITOLO TITUBA TIZIA TIZIO TIZZONE TOCCA TOCCARE TOCCATA TOCCATO TOCCHI TOCCO TOGHE TOGLIE TOGLIER TOLETTA TOLGA TOLGO TOLLERA TOLTA TOLTE TOLTI TOLTO TOMBA TOMBE TOMBOLA TOMBOLO TONACA TONALE TONDA TONDE TONDI TONDO TONFO TONICA TONICO TONNARA TONNO TONSILL TONSURA TONTO TOPAZIO TOPICA TOPICO TOPPA TOPPE TORACE TORBA TORBIDA TORBIDO TORCE TORCERE TORCHIO TORCIA TORDO TORERO TORIO TORMENT TORNA TORNARE TORNATA TORNATO TORNEO TORNEI TORNI TORNIRE TORNIO TORNO TORPED TORPIDA TORPIDO TORPORE",
        "TORRE TORRI TORRENT TORRIDO TORRONE TORSION TORSO TORSOLO TORTA TORTE TORTI TORTO TORTORA TORTURA TORVA TORVO TOSARE TOSATO TOSCANA TOSCANO TOSSE TOSSICO TOSSINA TOSSIRE TOSTA TOSTARE TOSTATO TOSTO TOTALE TOTALI TOTEM TOVAGLI TOZZO TRABALL TRABOCC TRACCA TRACCIA TRACCE TRACCI TRACHEA TRACIMA TRACOLL TRACOT TRADI TRADIRE TRADITO TRADURR TRADUZI TRAE TRAENTE TRAFFI TRAFIGG TRAFILA TRAFORA TRAFORO TRAGED TRAGHET TRAGICO TRAGUAR TRAINA TRAINO TRAIETT TRALASC TRALCIO TRALIC TRALUC TRAMA TRAMAND TRAMARE TRAME TRAMEST TRAMEZZ TRAMITE TRAMONT TRAMORT TRAMUTA TRANCE TRANCIA TRANELL TRANGUG TRANNE TRANQUI TRANSAZ TRANSI TRANSIT TRANSV TRAPANA TRAPANO TRAPASS TRAPELA TRAPIAN TRAPPOL TRARRE TRASAL TRASCEN TRASCIN TRASCOR TRASCRI TRASCUR TRASFER TRASFIG TRASFON TRASFOR TRASFUS TRASGRE TRASLA TRASLOC TRASMET TRASMIG TRASPAR TRASPIR TRASPON TRASPOR TRASSI TRATTA TRATTAR TRATTAT TRATTE TRATTEN TRATTI TRATTO TRAUMA TRAUMI TRAVAGL TRAVASA TRAVASO TRAVE TRAVI TRAVERS TRAVEST TRAVIA TRAVIAT TRAVOLG TRAZION TREBBIA TRECCIA TRECCE TRECENT TREDICI TREGUA TREMA TREMARE TREMEND TREMILA TREMITO TREMOLA TREMORE TRENO TRENI TRENTA TREPIDA TREPIDO TRESCA TRESPOL TRIADE TRIANG TRIBO TRIBU TRIBULA TRIBUNA TRIBUNO TRIBUTO TRICHE TRICICL TRICOL TRIDENT TRIENNA TRIFOG TRIGLIA TRILLA TRILLO TRILOGI TRIMEST TRINCA TRINCEA TRINCIA TRINITA TRINO TRIONFA TRIONFO TRIPLA TRIPLIC TRIPLO TRIPPA TRIPUDE TRIREME TRIS TRISTA TRISTE TRISTEZ TRISTI TRISTO TRITA TRITARE TRITATO TRITO TRITOLO TRITONE TRITTO TRITURA TRIVIAL TRIVIO TROFEO TROFEI TROIA TROMBA TROMBE TROMBON TRONCA TRONCAR TRONCHI TRONCO TRONFIO TRONO TRONI TROPICO TROPPA TROPPE TROPPI TROPPO TROTA TROTE TROTTA TROTTAR TROTTO TROTTOL TROVA TROVARE TROVATA TROVATO TROVI TROVO TRUCC TRUCCA TRUCCAR TRUCCO TRUCE TRUCIDA TRUCIDO TRUFFA TRUFFAR TRUFFAT TRUPPA TRUPPE TRUST TUBARE TUBOL TUFF TUFFA TUFFARE TUFFO TUGURIO TULIPAN TULLE TUMIDO TUMORE TUMULO TUMULTO TUNDRA TUNICA TUNNEL TUOI TUONA TUONARE TUONO TUONI TUORLO TURACCI TURARE TURBA TURBANT TURBARE TURBATO TURBINA TURBINE TURBO TURCA TURCO TURGIDO TURISMO TURISTA TURMA TURNO TURNI TURPE TUTELA TUTELAR TUTORE TUTORI TUTTA TUTTE TUTTI TUTTO TUTTORA UBBIDIR UBI UBICARE UBICATO UBIQUIT UBRIACA UBRIACO UCCELLO UCCELLI UCCIDA UCCIDE UCCIDER UCCIDI UCCIDO UCCISO UDIBILE UDIENZA UDIRE UDITO UDITORE UDITORI UFFA UFFICI UFFICIO UGGIA UGGIOSO UGOLA UGUALE UGUALI ULCERA ULIVA ULIVO ULTERIO ULTIMA ULTIMAR ULTIME ULTIMI ULTIMO ULTRA ULULA ULULARE ULULATO UMANA UMANE UMANI UMANITA UMANO UMBRIA UMIDA UMIDE UMIDI UMIDITA UMIDO UMILE UMILI UMILIA",
        "UMILTA UMORE UMORI UNCINO UNDECIM UNDICI UNGERE UNGHIA UNGHIE UNGUENT UNICA UNICHE UNICI UNICO UNIFICA UNIFORM UNIONE UNIONI UNIRE UNISONO UNITA UNITAR UNITE UNITI UNITO UNIVERS UNTUOSO UOMO UOMINI UOPO UPUPA URAGANO URANIO URANO URBANA URBANE URBANI URBANO URGENTE URGENZA URGERE URINA URLARE URLATO URTARE URTATO USANZA USANZE USARE USATO USBERGO USCIO USCIERE USCIRE USCITA USCITE USCITO USIGNOL USTIONA USTIONE USUALE USUALI USUFRUI USURA USURAIO USURPA UTENTE UTENTI UTENZA UTERO UTILE UTILI UTILITA UTILIZZ UTOPIA UTOPICO UVETTA VACANTE VACANZA VACANZE VACCA VACCHE VACCINO VACILLA VACUA VACUO VAGABON VAGARE VAGHE VAGHI VAGINA VAGIRE VAGITO VAGLIA VAGLIO VAGONE VAGONI VAIOLO VALANGA VALENTE VALENZA VALERE VALEVOL VALGA VALGO VALICA VALICO VALIDA VALIDE VALIDI VALIDO VALIGIA VALIGIE VALLATA VALLE VALLI VALLO VALLONE VALORE VALORI VALSA VALSE VALSER VALSO VALUTA VALUTAR VALUTE VALVA VALVOLA VAMPA VAMPE VAMPIRO VANAGLO VANDALO VANEGGI VANGA VANGELO VANIGLI VANIRE VANITA VANITOS VANNO VANTA VANTAGG VANTARE VANTO VAPORE VAPORI VARARE VARATO VARCA VARCARE VARCO VARIA VARIAR VARIE VARIETA VARIO VASCA VASCHE VASCEL VASSALL VASSOIO VASTA VASTE VASTI VASTITA VASTO VATICAN VATICIN VECCHIA VECCHIE VECCHI VECCHIO VEDERE VEDETTA VEDOVA VEDOVO VEDUTA VEDUTE VEDUTO VEEMEN VEGETA VEGETAL VEGGENT VEGLIA VEGLIAR VEGLION VEICOLO VELARE VELATO VELEGGI VELENO VELIERO VELINA VELINE VELIVOL VELLO VELLUTO VELOCE VELOCI VELOCIT VENALE VENATO VENDEMM VENDERE VENDETT VENDITA VENDUTO VENERA VENERDI VENERE VENETO VENGA VENGO VENIA VENIALE VENIRE VENOSO VENTA VENTAGL VENTI VENTILA VENTINA VENTO VENTRE VENTURA VENTURO VENUTA VENUTO VEPRO VERACE VERANDA VERBA VERBALE VERBALI VERBO VERBI VERDE VERDI VERDURA VERDURE VERGA VERGINE VERGOGN VERIFIC VERITA VERME VERMI VERMUT VERNICE VERNO VERONE VERRO VERSA VERSANT VERSARE VERSATO VERSI VERSION VERSO VERTA VERTE VERTEBR VERTERE VERTICE VERTICI VERTIG VERZA VESCICA VESCOVO VESPA VESPAIO VESPE VESPRO VESSA VESSARE VESSILL VESTA VESTALE VESTE VESTI VESTIRE VESTITO VESTITI VESUVIO VETERAN VETRAIO VETRATA VETRINA VETRO VETRI VETTA VETTE VETTORE VETTURA VETUSTO VEZZO VEZZOSO VIABIL VIADOTT VIAGGI VIAGGIO VIALE VIALI VIANDAN VIATICO VIBRA VIBRARE VIBRATO VICARIO VICENDA VICENDE VICINA VICINE VICINI VICINO VICOLO VICOLI VIDEO VIENE VIENI VIETA VIETARE VIETATO VIETO VIGENTE VIGERE VIGILA VIGILE VIGILI VIGILIA VIGNA VIGNE VIGNETO VIGNETT VIGORE VIGOROS VILIPEN VILLA VILLE VILLEGG VILLICO VILLOSO VILTA VIMINE VINACC VINAIO VINCA VINCE",
        "VINCERE VINCI VINCITA VINCO VINCOLA VINCOLO VINEA VINTA VINTE VINTI VINTO VIOLA VIOLACE VIOLARE VIOLATO VIOLE VIOLENT VIOLENZ VIOLETT VIOLINO VIOLON VIOTTOL VIPERA VIPERE VIRAGGI VIRALE VIRARE VIRGOLA VIRILE VIRILIT VIRTU VIRTUAL VIRTUOS VIRUS VISCERA VISCERE VISCHIO VISCIDO VISCOSO VISIERA VISIONE VISITA VISITAR VISITE VISIVO VISPA VISPO VISSUTA VISSUTO VISTA VISTARE VISTE VISTI VISTO VISTOSO VISUALE VITALE VITALI VITALIZ VITAMIN VITELLA VITELLO VITIGNO VITREO VITTIMA VITTIME VITTO VITTORI VIVACE VIVACI VIVAIO VIVANDA VIVENTE VIVERE VIVERI VIVIDO VIVIFIC VIZIA VIZIARE VIZIATO VIZIO VIZIOSO VIZZO VOCABOL VOCALE VOCALI VOCAZIO VOCIARE VOCIO VODKA VOGARE VOGLIA VOGLIE VOGLIO VOLANO VOLANTE VOLARE VOLATA VOLATIL VOLATO VOLENT VOLERE VOLGARE VOLGE VOLGERE VOLGO VOLIERA VOLONTA VOLPE VOLPI VOLPINO VOLTA VOLTARE VOLTATO VOLTE VOLTI VOLTO VOLUBIL VOLUME VOLUMI VOLUTA VOLUTO VOLUTTA VOMERE VOMITA VOMITO VORACE VORAGIN VORTICE VOSTRA VOSTRE VOSTRI VOSTRO VOTANTE VOTARE VOTATO VOTAZIO VOTIVO VULCANO VULGATA VULNERA VUOI VUOLE VUOTA VUOTARE VUOTE VUOTI VUOTO WAFER WATT WEB WHISKY XENO XILOFON YACHT YOGA YOGURT ZABAGLI ZAFFERA ZAFFIRO ZAGAIA ZAINO ZAINI ZAMPA ZAMPE ZAMPIL ZAMPIN ZAMPOGN ZANELLA ZANNA ZANNE ZANZARA ZAPPA ZAPPARE ZAPPE ZAR ZARINA ZATTERA ZAVORRA ZEBRE ZECCA ZECCHE ZECCHIN ZEFIRO ZELANTE ZEN ZENIT ZENZERO ZEPPA ZEPPO ZERI ZIBELLI ZIBIBBO ZIGOMO ZIGZAG ZILLO ZIMBELL ZINCO ZINGARA ZINGARO ZIP ZIRCONE ZITELLA ZITTA ZITTE ZITTI ZITTO ZIZZANI ZOCCOLO ZODIACO ZOLFO ZOLLA ZOLLE ZOLLET ZOMBI ZOOLOGO ZOPPA ZOPPE ZOPPI ZOPPIC ZOPPO ZOTICO ZUAVA ZUCCA ZUCCHE ZUCCHER ZUCCHIN ZUFFA ZUFFE ZUFOLO ZULU ZUPPA ZUPPE ZUPPO",
    )

    private val letterPoints: Map<Char, Int> = mapOf(
        'A' to 10, 'E' to 10, 'I' to 10, 'O' to 10,
        'R' to 12, 'S' to 12, 'T' to 12, 'N' to 12, 'L' to 12,
        'C' to 15, 'D' to 15, 'M' to 15, 'P' to 15, 'U' to 15,
        'B' to 20, 'F' to 20, 'G' to 20, 'V' to 20,
        'H' to 28, 'Q' to 32, 'Z' to 30, 'J' to 35, 'K' to 35, 'W' to 35, 'X' to 35, 'Y' to 35,
    )

    // Weighted Italian alphabet for filler tiles so every board has plenty of real words
    private const val ITALIAN_FILLER_POOL =
        "AAAAAAAAEEEEEEEEIIIIIIIIOOOOOOOUUURRRRRRSSSSSSTTTTTTNNNNNNLLLLLLCCCCDDDMMPPPBBFFGGVVZ"

    fun letterScore(letter: Char): Int = letterPoints[letter.uppercaseChar()] ?: 15

    fun isAdjacent(a: GameTile, b: GameTile): Boolean {
        if (a.index == b.index) return false
        return abs(a.row - b.row) <= 1 && abs(a.col - b.col) <= 1
    }

    fun isValidWord(word: String, level: GameLevel): Boolean {
        val clean = word.uppercase()
        if (clean.length < level.minWordLength) return false
        return clean in validWords
    }

    fun computeWordPoints(
        tiles: List<GameTile>,
        isThemeWord: Boolean,
        comboMultiplier: Float,
    ): Int {
        var base = 0
        var wordMult = 1
        tiles.forEach { tile ->
            base += letterScore(tile.letter) * tile.bonus.letterMultiplier
            wordMult *= tile.bonus.wordMultiplier
        }
        val lengthBonus = when {
            tiles.size >= 8 -> 200
            tiles.size == 7 -> 140
            tiles.size == 6 -> 90
            tiles.size == 5 -> 50
            tiles.size == 4 -> 20
            else -> 0
        }
        val themeMult = if (isThemeWord) 2.0f else 1.0f
        return ((base * wordMult + lengthBonus) * themeMult * comboMultiplier).roundToInt()
    }

    /**
     * Generates a playable board for [level] with all unfound [priorityWords] embedded along
     * valid 8-directional adjacent paths (reusing intersecting letters where possible).
     */
    fun generateBoard(
        level: GameLevel,
        seed: Int,
        priorityWords: List<String> = level.themeWords,
    ): Pair<List<GameTile>, Map<String, List<Int>>> {
        val size = level.gridSize
        val total = size * size
        val rng = Random(level.number * 1009 + seed * 7919)
        val grid = CharArray(total) { '\u0000' }
        val embeddedPaths = LinkedHashMap<String, List<Int>>()

        val wordsToPlace = priorityWords
            .map { it.uppercase() }
            .distinct()
            .sortedByDescending { it.length }

        for (word in wordsToPlace) {
            val path = tryPlaceWord(grid, size, word, rng)
            if (path != null) {
                word.forEachIndexed { i, ch -> grid[path[i]] = ch }
                embeddedPaths[word] = path
            }
        }

        // Fill remaining empty cells with Italian-weighted letters
        for (i in 0 until total) {
            if (grid[i] == '\u0000') {
                grid[i] = ITALIAN_FILLER_POOL[rng.nextInt(ITALIAN_FILLER_POOL.length)]
            }
        }

        // Assign strategic bonus tiles (more bonuses on higher levels for big combos)
        val bonusMap = assignBonuses(size, level.number, rng)
        val tiles = List(total) { index ->
            GameTile(
                index = index,
                row = index / size,
                col = index % size,
                letter = grid[index],
                bonus = bonusMap[index] ?: TileBonus.NONE,
            )
        }
        return tiles to embeddedPaths
    }

    private fun tryPlaceWord(
        grid: CharArray,
        size: Int,
        word: String,
        rng: Random,
    ): List<Int>? {
        val total = size * size
        val startOrder = (0 until total).shuffled(rng)
        // Prefer starting cells that already match word[0] to maximize intersections
        val sortedStarts = startOrder.sortedByDescending { idx ->
            when (grid[idx]) {
                word[0] -> 2
                '\u0000' -> 1
                else -> 0
            }
        }
        val used = BooleanArray(total)
        val path = IntArray(word.length)

        fun dfs(pos: Int, cell: Int): Boolean {
            val existing = grid[cell]
            if (existing != '\u0000' && existing != word[pos]) return false
            used[cell] = true
            path[pos] = cell
            if (pos == word.lastIndex) return true

            val r = cell / size
            val c = cell % size
            val neighbors = ArrayList<Int>(8)
            for (dr in -1..1) {
                for (dc in -1..1) {
                    if (dr == 0 && dc == 0) continue
                    val nr = r + dr
                    val nc = c + dc
                    if (nr in 0 until size && nc in 0 until size) {
                        val nIdx = nr * size + nc
                        if (!used[nIdx]) {
                            val ch = grid[nIdx]
                            if (ch == '\u0000' || ch == word[pos + 1]) {
                                neighbors.add(nIdx)
                            }
                        }
                    }
                }
            }
            neighbors.shuffle(rng)
            // Prefer intersecting existing matching letters
            neighbors.sortByDescending { if (grid[it] == word[pos + 1]) 1 else 0 }
            for (next in neighbors) {
                if (dfs(pos + 1, next)) return true
            }
            used[cell] = false
            return false
        }

        for (start in sortedStarts) {
            if (grid[start] == '\u0000' || grid[start] == word[0]) {
                used.fill(false)
                if (dfs(0, start)) {
                    return path.toList()
                }
            }
        }
        return null
    }

    private fun assignBonuses(size: Int, levelNumber: Int, rng: Random): Map<Int, TileBonus> {
        val total = size * size
        val indices = (0 until total).shuffled(rng)
        val result = HashMap<Int, TileBonus>()
        var cursor = 0
        fun put(bonus: TileBonus, count: Int) {
            repeat(count) {
                if (cursor < indices.size) {
                    result[indices[cursor++]] = bonus
                }
            }
        }
        put(TileBonus.DOUBLE_LETTER, if (size == 4) 2 else 3)
        put(TileBonus.DOUBLE_WORD, if (size == 4) 1 else 2)
        if (levelNumber >= 3) put(TileBonus.TRIPLE_LETTER, 1)
        if (levelNumber >= 6) put(TileBonus.TRIPLE_WORD, 1)
        return result
    }
}
