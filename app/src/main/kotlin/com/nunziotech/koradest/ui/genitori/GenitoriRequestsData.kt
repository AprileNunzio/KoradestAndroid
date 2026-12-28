package com.nunziotech.koradest.ui.genitori

object GenitoriRequestsData {

    fun renderBody(template: RequestTemplate, state: GenitoriProfileState): String {
        val name = state.applicantFullName.ifBlank { "[NOME E COGNOME]" }
        val school = state.schoolName.ifBlank { "[ISTITUTO SCOLASTICO]" }
        val dateRef = state.birthDateIso ?: state.dueDateIso ?: "[DATA PRESUNTA PARTO / NASCITA]"
        return template.bodyTemplate
            .replace("{{NOME}}", name)
            .replace("{{SCUOLA}}", school)
            .replace("{{PROFILO}}", state.staffRole.label)
            .replace("{{CONTRATTO}}", state.contractKind.label)
            .replace("{{DATA_RIF}}", dateRef)
            .replace("{{FORMULA}}", state.maternityFormula.label)
    }

    val templates: List<RequestTemplate> = listOf(
        RequestTemplate(
            id = "req_mansioni_protette",
            title = "Richiesta Mansioni Protette / Alleggerite (CS, AT, AA, Docenti)",
            recipient = "Al Dirigente Scolastico (e p.c. RSPP / Medico Competente)",
            targetParent = ParentRole.MOTHER,
            legalBasis = "Art. 7 D.Lgs. 151/2001 · D.Lgs. 81/2008",
            subject = "Comunicazione stato di gravidanza / puerperio e richiesta assegnazione a mansioni compatibili (Art. 7 D.Lgs. 151/2001)",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

La sottoscritta {{NOME}}, in servizio presso codesto Istituto in qualità di {{PROFILO}} con contratto {{CONTRATTO}},

COMUNICA
il proprio stato di gravidanza (data presunta parto / nascita: {{DATA_RIF}}), come da certificazione allegata,

CHIEDE
ai sensi dell'art. 7 del D.Lgs. 151/2001 e del D.Lgs. 81/2008, l'immediata valutazione del rischio della propria postazione e l'assegnazione a mansioni compatibili e non pregiudizievoli (con esonero da sollevamento pesi, uso di scale, esposizione a sostanze chimiche/biologiche, assistenza igienica alunni e turni serali) fino a 7 mesi dopo il parto.

Qualora non risulti possibile la ricollocazione a mansioni compatibili, chiede l'attivazione della procedura presso l'Ispettorato Territoriale del Lavoro (ITL) per l'interdizione anticipata/post-parto ai sensi dell'art. 17 D.Lgs. 151/2001.

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf("Certificato medico di gravidanza (o di nascita per estensione post-parto)"),
        ),
        RequestTemplate(
            id = "req_maternita_obbligatoria",
            title = "Domanda Congedo di Maternità Obbligatorio (5 mesi)",
            recipient = "Al Dirigente Scolastico / Segreteria Personale",
            targetParent = ParentRole.MOTHER,
            legalBasis = "Art. 16 & 20 D.Lgs. 151/2001 · CCNL Scuola",
            subject = "Domanda di congedo di maternità obbligatorio – Formula {{FORMULA}}",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

La sottoscritta {{NOME}}, in servizio come {{PROFILO}} ({{CONTRATTO}}),

CHIEDE
di poter fruire del congedo di maternità obbligatorio ai sensi degli artt. 16 e 20 del D.Lgs. 151/2001 secondo la formula {{FORMULA}}, con data presunta del parto fissata al {{DATA_RIF}}.

Si allegano il certificato telematico di gravidanza e (ove prevista flessibilità 1+4 o 0+5) la relativa attestazione sanitaria di idoneità al lavoro fino al termine dell'8° mese.

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf(
                "Certificato telematico di gravidanza con DPP",
                "Attestazione medica di idoneità (solo per formula 1+4 o 0+5)",
            ),
        ),
        RequestTemplate(
            id = "req_paternita_10gg",
            title = "Domanda Congedo di Paternità Obbligatorio (10 gg al 100%)",
            recipient = "Al Dirigente Scolastico (preavviso min. 5 giorni)",
            targetParent = ParentRole.FATHER,
            legalBasis = "Art. 27-bis D.Lgs. 151/2001 (D.Lgs. 105/2022)",
            subject = "Richiesta congedo di paternità obbligatorio (10 giorni lavorativi retribuiti al 100%)",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

Il sottoscritto {{NOME}}, in servizio presso codesto Istituto in qualità di {{PROFILO}} ({{CONTRATTO}}), in qualità di padre del minore (DPP / data di nascita: {{DATA_RIF}}),

CHIEDE
di fruire del congedo di paternità obbligatorio retribuito al 100% ai sensi dell'art. 27-bis del D.Lgs. 151/2001 per i seguenti giorni lavorativi: [INSERIRE DATE, max 10 giorni o 20 per parto plurimo].

Si impegna a trasmettere il certificato di nascita / autocertificazione nei termini di legge.

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf("Certificato/autocertificazione di nascita (o attestazione DPP se prima del parto)"),
        ),
        RequestTemplate(
            id = "req_allattamento",
            title = "Richiesta Riposi Giornalieri per Allattamento (Mamma o Papà)",
            recipient = "Al Dirigente Scolastico / Segreteria",
            targetParent = ParentRole.BOTH,
            legalBasis = "Art. 39–40 D.Lgs. 151/2001 · Orientamenti ARAN",
            subject = "Richiesta riposi giornalieri per allattamento fino al 1° anno di vita del figlio",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

Il/La sottoscritto/a {{NOME}}, in servizio come {{PROFILO}} ({{CONTRATTO}}), genitore del bambino nato il {{DATA_RIF}},

CHIEDE
ai sensi degli artt. 39 e 40 del D.Lgs. 151/2001, di poter usufruire dei riposi giornalieri retribuiti al 100% (2 ore giornaliere / riduzione oraria proporzionale per docenti; 1 ora se orario < 6h) dal [DATA INIZIO] fino al compimento del 1° anno di vita del figlio.

[Se richiesto dal Papà: dichiara che l'altro genitore è lavoratrice autonoma / non lavoratrice / ha formalmente rinunciato ai riposi per lo stesso periodo].

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf(
                "Autocertificazione nascita del bambino",
                "Solo per il papà: dichiarazione stato lavorativo/rinuncia della madre",
            ),
        ),
        RequestTemplate(
            id = "req_congedo_parentale",
            title = "Domanda Congedo Parentale (100% CCNL / 80% / 30%)",
            recipient = "Al Dirigente Scolastico (preavviso min. 5 giorni)",
            targetParent = ParentRole.BOTH,
            legalBasis = "Art. 32–34 D.Lgs. 151/2001 · CCNL Scuola · ARAN",
            subject = "Domanda di congedo parentale per figlio fino a 12 anni",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

Il/La sottoscritto/a {{NOME}}, in servizio come {{PROFILO}} ({{CONTRATTO}}), genitore del minore nato il {{DATA_RIF}},

CHIEDE
di fruire del congedo parentale ai sensi dell'art. 32 del D.Lgs. 151/2001 e del CCNL Scuola dal [DATA INIZIO] al [DATA FINE] (totale giorni: [N]).

Dichiara sotto la propria responsabilità che i periodi di congedo parentale già fruiti complessivamente dall'altro genitore ammontano a [N] giorni, ai fini del computo dei primi 30 giorni al 100% e delle mensilità indennizzate all'80%/30%.

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf("Autocertificazione nascita + dichiarazione giorni già fruiti dall'altro genitore"),
        ),
        RequestTemplate(
            id = "req_malattia_bambino",
            title = "Comunicazione Congedo Malattia del Bambino (Art. 47)",
            recipient = "Al Dirigente Scolastico / Segreteria",
            targetParent = ParentRole.BOTH,
            legalBasis = "Art. 47 D.Lgs. 151/2001 · CCNL Scuola",
            subject = "Comunicazione assenza per malattia del figlio (Art. 47 D.Lgs. 151/2001)",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

Il/La sottoscritto/a {{NOME}}, in servizio come {{PROFILO}} ({{CONTRATTO}}),

COMUNICA
di assentarsi dal servizio dal [DATA INIZIO] al [DATA FINE] per malattia del proprio figlio (nato il {{DATA_RIF}}), ai sensi dell'art. 47 del D.Lgs. 151/2001 e del CCNL Scuola.

Dichiara sotto la propria responsabilità che per i medesimi giorni l'altro genitore non è in congedo per lo stesso motivo. Il certificato pediatrico verrà trasmesso tramite numero di protocollo PUC/INPS.

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf("Numero protocollo certificato telematico del pediatra SSN"),
        ),
        RequestTemplate(
            id = "req_esonero_notturno_gite",
            title = "Istanza Esonero Turni Serali / Viaggi con Pernottamento",
            recipient = "Al Dirigente Scolastico",
            targetParent = ParentRole.BOTH,
            legalBasis = "Art. 53 D.Lgs. 151/2001",
            subject = "Richiesta esonero da lavoro notturno / uscite con pernottamento (Art. 53 D.Lgs. 151/2001)",
            bodyTemplate = """Al Dirigente Scolastico di {{SCUOLA}}

Il/La sottoscritto/a {{NOME}}, in servizio come {{PROFILO}} ({{CONTRATTO}}), genitore di figlio di età inferiore a 3 anni (nato il {{DATA_RIF}}),

CHIEDE
ai sensi dell'art. 53 del D.Lgs. 151/2001, di essere esonerato/a dallo svolgimento di turni serali/notturni e dalla partecipazione a viaggi d'istruzione con pernottamento.

[Se richiesto dal Papà: dichiara che l'altro genitore non usufruisce contemporaneamente del medesimo esonero].

Distinti saluti,
{{NOME}}""",
            requiredAttachments = listOf("Autocertificazione stato di famiglia / nascita del figlio"),
        ),
    )
}
