package com.nunziotech.koradest.ui.genitori

object GenitoriWorkProtectionData {

    fun forProfile(profile: SchoolStaffRole): WorkProtectionRule =
        workProtections.first { it.profile == profile }

    val workProtections: List<WorkProtectionRule> = listOf(
        WorkProtectionRule(
            profile = SchoolStaffRole.ATA_CS,
            headline = "Collaboratore Scolastico (CS): mansioni protette, alleggerite o interdizione ITL al 100%",
            forbiddenTasks = listOf(
                "Sollevamento, trasporto o spinta di pesi (banchi, sedie, risme, sacchi rifiuti > 3–5 kg).",
                "Lavori su scale, sgabelli o pulizia vetri/tapparelle in altezza.",
                "Uso o esposizione a prodotti chimici irritanti/tossici (candeggina, ammoniaca, acidi, solventi, spray).",
                "Assistenza igienico-personale e movimentazione di alunni con disabilità o bambini dell'infanzia (rischio biologico e sforzi).",
                "Stazionamento prolungato in piedi per oltre metà turno e turni serali/notturni (CPIA/serali/convitti).",
            ),
            adaptedTasks = listOf(
                "Servizio fisso di portineria, centralino e accoglienza con seduta ergonomica.",
                "Smistamento posta interna, fotocopie leggere e piccola gestione documentale.",
                "Vigilanza corridoi/ingressi in posizione mista senza pulizie chimiche né carichi.",
            ),
            activeRights = listOf(
                "Stipendio al 100% invariato anche con mansioni ridotte/alleggerite (nessuna perdita economica o di punteggio).",
                "Al rientro fino a 1 anno del bambino: 2 ore/giorno di allattamento (su turno di 6h+ lavori 4h pagate al 100%!).",
                "Esonero da turni serali fino a 1 anno (obbligo) e fino a 3 anni (su richiesta).",
            ),
            postPartumExtensionNote = "Se la scuola NON può assegnarti mansioni compatibili (solo portineria/ufficio senza chimici né pesi), hai diritto all'Interdizione per mansione a rischio tramite Ispettorato del Lavoro (ITL) dall'inizio gravidanza fino a 7 mesi DOPO il parto al 100%!",
            legalReference = "Art. 7 & Allegati A-B D.Lgs. 151/2001 · D.Lgs. 81/2008 (DVR)",
        ),
        WorkProtectionRule(
            profile = SchoolStaffRole.ATA_AA,
            headline = "Assistente Amministrativo (AA): ergonomia VDT, zero carichi archivio & flessibilità",
            forbiddenTasks = listOf(
                "Movimentazione manuale di faldoni pesanti, scatoloni o archivi cartacei.",
                "Uso di scale o sgabelli per raggiungere scaffali alti in archivio.",
                "Turno serale o attività notturne in gravidanza e fino a 1 anno del figlio.",
            ),
            adaptedTasks = listOf(
                "Postazione videoterminale ergonomica con pause obbligatorie di 15 minuti ogni 2 ore (D.Lgs. 81/08).",
                "Attività di sportello/segreteria seduta senza spostamento carichi.",
                "Eventuale lavoro agile/flessibilità oraria se prevista dal contratto integrativo d'istituto.",
            ),
            activeRights = listOf(
                "Permessi retribuiti al 100% per visite prenatali (Art. 14).",
                "Al rientro fino a 1 anno del figlio: 2 ore/giorno di riposo allattamento (1h se orario < 6h) al 100%.",
            ),
            postPartumExtensionNote = "In assenza di rischi chimici o biologici l'interdizione post-parto ITL scatta solo in presenza di specifiche mansioni incompatibili certificate nel DVR.",
            legalReference = "Art. 7, 14, 39 D.Lgs. 151/2001 · Titolo VII D.Lgs. 81/2008",
        ),
        WorkProtectionRule(
            profile = SchoolStaffRole.ATA_AT,
            headline = "Assistente Tecnico (AT): stop a laboratori chimici/fisici/meccanici/cucina",
            forbiddenTasks = listOf(
                "Esposizione ad agenti chimici, solventi, fumi, radiazioni ionizzanti o agenti biologici (lab. chimica, biologia, agraria, alberghiero).",
                "Uso di macchinari vibranti, taglio, saldatura o sollevamento attrezzature pesanti.",
                "Pulizia o manutenzione su scale e impianti in quota.",
            ),
            adaptedTasks = listOf(
                "Spostamento temporaneo a laboratori informatici/multimediali privi di rischi fisici o chimici.",
                "Supporto tecnico-amministrativo d'ufficio senza movimentazione carichi.",
            ),
            activeRights = listOf(
                "Conservazione integrale di stipendio e punteggio in caso di cambio mansione.",
                "2 ore/giorno di riposo allattamento fino a 1 anno del bambino al 100%.",
            ),
            postPartumExtensionNote = "Se non è possibile spostarti in un laboratorio sicuro/ufficio, scatta l'interdizione ITL al 100% fino a 7 mesi dopo il parto (soprattutto per laboratori chimici/biologici).",
            legalReference = "Art. 7 & Allegati A-B-C D.Lgs. 151/2001 · D.Lgs. 81/2008",
        ),
        WorkProtectionRule(
            profile = SchoolStaffRole.DOCENTE_INFANZIA_PRIMARIA,
            headline = "Docente Infanzia / Primaria: tutela rischio biologico & posturale",
            forbiddenTasks = listOf(
                "Esposizione a malattie esantematiche/biologiche ad alto rischio fetale (Citomegalovirus, Rosolia, Varicella, Parvovirus B19) in assenza di immunità.",
                "Sollevamento, cambio o contenimento fisico di bambini piccoli (soprattutto Scuola dell'Infanzia).",
                "Attività motorie/uscite didattiche con sforzi o viaggi con pernottamento.",
            ),
            adaptedTasks = listOf(
                "Utilizzo in attività di potenziamento, supporto organizzativo o classi prive di rischio biologico accertato dal Medico Competente.",
            ),
            activeRights = listOf(
                "Interdizione anticipata ITL al 100% se il DVR rileva rischio biologico/posturale non eliminabile.",
                "Riduzione proporzionale delle ore settimanali di lezione frontale per allattamento fino a 1 anno del figlio.",
                "Esonero da gite con pernottamento fino a 3 anni del bambino.",
            ),
            postPartumExtensionNote = "Nella Scuola dell'Infanzia, se il DVR attesta rischio biologico o movimentazione bimbi incompatibile con l'allattamento, l'ITL può concedere la proroga fino a 7 mesi post-parto.",
            legalReference = "Art. 7, 17, 39, 53 D.Lgs. 151/2001 · Linee Guida DVR Scuole",
        ),
        WorkProtectionRule(
            profile = SchoolStaffRole.DOCENTE_SOSTEGNO,
            headline = "Docente di Sostegno: tutela da rischi fisici, comportamentali e biologici",
            forbiddenTasks = listOf(
                "Assistenza fisica diretta, sollevamento o contenimento di alunni con disabilità motoria o crisi comportamentali/aggressive.",
                "Esposizione a rischio biologico diretto in presenza di alunni non autosufficienti.",
            ),
            adaptedTasks = listOf(
                "Attività didattica di progettazione PEI, supporto in compresenza protetta o potenziamento senza rischio fisico.",
            ),
            activeRights = listOf(
                "Interdizione immediata ITL al 100% se l'alunno assegnato comporta rischio fisico/biologico non gestibile in sicurezza.",
                "Al rientro: riduzione ore cattedra per allattamento fino a 1 anno + precedenza mobilità/assegnazione provvisoria per figlio < 1 anno.",
            ),
            postPartumExtensionNote = "La presenza di rischio di traumi addominali o biologici consente spesso l'interdizione ITL dall'inizio gravidanza fino a 7 mesi dopo il parto al 100%.",
            legalReference = "Art. 7 & 17 D.Lgs. 151/2001 · D.Lgs. 81/2008",
        ),
        WorkProtectionRule(
            profile = SchoolStaffRole.DOCENTE_SECONDARIA,
            headline = "Docente Secondaria: riduzione oraria allattamento, esonero gite & laboratori",
            forbiddenTasks = listOf(
                "Esercitazioni pratiche in laboratori chimici/tecnici o dimostrazioni fisiche intense (Scienze Motorie).",
                "Viaggi d'istruzione con pernottamento e insegnamento nei corsi serali (lavoro notturno).",
            ),
            adaptedTasks = listOf(
                "Lezioni teoriche in aula con possibilità di postazione seduta e pause regolari.",
                "Per Scienze Motorie/Lab: supporto teorico o programmazione senza dimostrazioni a rischio.",
            ),
            activeRights = listOf(
                "Al rientro fino a 1 anno del figlio: riduzione proporzionale delle 18h settimanali (circa 3–4h in meno a seconda dei giorni di servizio) al 100%.",
                "Esonero da gite con pernottamento fino a 3 anni del bambino (o 12 anni se genitore unico).",
                "Permessi prenatali retribuiti al 100% senza recupero.",
            ),
            postPartumExtensionNote = "Per docenti di laboratori chimici/biologici o scienze motorie con mansioni incompatibili resta attiva la tutela ITL fino a 7 mesi post-parto.",
            legalReference = "Art. 7, 14, 39, 53 D.Lgs. 151/2001 · Orientamenti ARAN",
        ),
    )

    val momVsDadComparisons: List<ParentComparisonRow> = listOf(
        ParentComparisonRow(
            topic = "Congedo obbligatorio",
            motherRule = "5 mesi (2+3, 1+4, 0+5) al 100% in servizio (80% INPS fuori nomina).",
            fatherRule = "10 giorni lavorativi (20 gg gemelli) al 100% da -2m a +5m dalla nascita (+ Alternativo se madre grave/assente).",
            sharedNote = "I 10 gg del papà si aggiungono ai 5 mesi della mamma e non li riducono.",
            legalRef = "Art. 16, 27-bis, 28 D.Lgs. 151/01",
        ),
        ParentComparisonRow(
            topic = "Interdizione anticipata & Mansioni ridotte",
            motherRule = "Sì: interdizione ASL/ITL al 100% + divieto pesi/chimici/scale fino a 7 mesi post-parto.",
            fatherRule = "Non prevista per il padre.",
            sharedNote = "Vale per CS, AT, AA e Docenti fin dal test positivo.",
            legalRef = "Art. 7 & 17 D.Lgs. 151/01",
        ),
        ParentComparisonRow(
            topic = "Congedo Parentale (10/11 mesi)",
            motherRule = "Max 6 mesi individuali (7 se genitore unico).",
            fatherRule = "Max 6 mesi individuali, che salgono a 7 se ne prende almeno 3 (+1 mese bonus alla coppia -> 11 mesi!).",
            sharedNote = "Primi 30 gg al 100% (CCNL) e fino a 3 mesi all'80% (Bilancio) sono tetti condivisi tra i due genitori.",
            legalRef = "Art. 32-34 D.Lgs. 151/01 · CCNL",
        ),
        ParentComparisonRow(
            topic = "Allattamento (2h/giorno fino a 1 anno)",
            motherRule = "Diritto pieno automatico al rientro (100% stipendio).",
            fatherRule = "Spetta al papà solo se madre autonoma/casalinga/rinuncia o affidamento esclusivo.",
            sharedNote = "Non fruibili da entrambi nello stesso giorno; raddoppiano per gemelli.",
            legalRef = "Art. 39-40 D.Lgs. 151/01",
        ),
        ParentComparisonRow(
            topic = "Malattia del Bambino",
            motherRule = "Alternativa al padre. Zero visite fiscali.",
            fatherRule = "Alternativo alla madre. Zero visite fiscali.",
            sharedNote = "0–3 anni: 30 gg/anno al 100% condivisi nella scuola. 3–8 anni: 5 gg/anno ciascuno (non retribuiti).",
            legalRef = "Art. 47 D.Lgs. 151/01 · CCNL",
        ),
        ParentComparisonRow(
            topic = "Visite prenatali & Esami",
            motherRule = "Permessi retribuiti al 100% senza recupero (Art. 14).",
            fatherRule = "Può usare i 3 gg motivi personali/familiari CCNL (TI) o permessi brevi.",
            sharedNote = "Nessuna visita fiscale.",
            legalRef = "Art. 14 D.Lgs. 151/01 · CCNL",
        ),
        ParentComparisonRow(
            topic = "Gite con pernottamento & Turni serali",
            motherRule = "Divieto assoluto fino a 1 anno; esonero facoltativo fino a 3 anni.",
            fatherRule = "Esonero facoltativo fino a 3 anni (in alternativa alla madre) o 12 anni se genitore unico.",
            sharedNote = "Basta richiesta scritta al Dirigente Scolastico.",
            legalRef = "Art. 53 D.Lgs. 151/01",
        ),
    )
}
