# Catalogo degli Scenari di Qualità (Attività 7)

> **Versione 0.3 dell'11/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3, PDF 01 delle richieste informali.

> **Revisione dell'11 novembre 2026 (v0.3):** corrette le righe «Stato delle soglie» e «Metodo di verifica» finite nello scenario sbagliato (QS-01 a QS-04). Fonti di QS-04 e QS-07 aggiornate con il PDF 01. Il numero di OPT (circa 450 contro circa 200) resta aperto, C1. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

Gli scenari di qualità definiscono i requisiti non funzionali di PICUS in modo formale, misurabile e verificabile. Ogni scenario ha sei elementi: **Sorgente**, **Stimolo**, **Ambiente**, **Artefatto**, **Risposta**, **Misura della risposta**.

> **Revisione del 3 novembre 2026:**
> * Riallineati i volumi (circa **450 OPT**, non 200) e i ruoli (operatori pagati dal Banco, Amministratore Account).
> * Tolti i riferimenti a scelte di implementazione (nomi di ruoli nel codice, bilanciatore, regex): le scelte architetturali vengono dopo i requisiti.
> * **Tutte le soglie numeriche sono ipotesi di lavoro.** Il committente non ci ha dato dati su carico, orari o tempi: vanno validate con lui e con il docente (OQ-20). Le soglie che non reggono un test oggettivo sono state riformulate.
> * Aggiunto QS-09 (tracciabilità della lettura), derivato dall'importanza "vitale" della conferma di lettura per le scadenze ministeriali.
> * Per ogni scenario è indicata la storia collegata. Gli scenari sono requisiti: non anticipano scelte architetturali.

## Indice

| Scenario | Titolo | Area |
| :--- | :--- | :--- |
| [QS-01](QS-01-isolamento-dati.md) | Isolamento dei dati tra OPT | Security |
| [QS-02](QS-02-gestione-account.md) | Gestione degli account da parte del solo Amministratore Account *(proposto)* | Security |
| [QS-03](QS-03-assenza-dati-assistiti.md) | Nessun dato identificativo degli assistiti | Privacy |
| [QS-04](QS-04-protezione-dati-operatori.md) | Protezione dei dati personali e contrattuali degli operatori nella scheda | Privacy |
| [QS-05](QS-05-usabilita-mobile.md) | Uso da smartphone per l'inserimento di una richiesta | Usability |
| [QS-06](QS-06-carico-trimestrale.md) | Carico alla scadenza trimestrale | Performance |
| [QS-07](QS-07-disponibilita.md) | Disponibilità in orario di lavoro | Availability |
| [QS-08](QS-08-catalogo-misure.md) | Aggiornamento del catalogo misure senza sviluppatori | Modifiability |
| [QS-09](QS-09-prova-di-lettura.md) | Prova di lettura delle comunicazioni *(proposto)* | Auditability |

## Tabella Riassuntiva delle Misure

| ID | Area | Esigenza PICUS | Misura (soglie = ipotesi) |
| :--- | :--- | :--- | :--- |
| **QS-01** | Security | Isolamento dati tra circa 450 OPT | 0 accessi inter-OPT nella suite di test |
| **QS-02** | Security | Account gestiti solo dall'Amministratore | 0 operazioni riuscite con altri ruoli. Tracciamento completo |
| **QS-03** | Privacy | Nessun dato identificativo degli assistiti | 0 campi identificativi. 100% dei codici fiscali di test bloccati |
| **QS-04** | Privacy | Protezione dati operatore nella scheda | 0 accessi non autorizzati nella suite di test |
| **QS-05** | Usability | Uso da smartphone | Meno di 90 s e al massimo 6 interazioni, test con 5 utenti |
| **QS-06** | Performance | Carico alla scadenza trimestrale | P95 < 2 s con 100 utenti contemporanei. Errori < 0,1% |
| **QS-07** | Availability | Continuità in orario di lavoro; fermo tollerato di alcune ore (C9) | Nessun fermo pianificato nella finestra trimestrale. Nessun dato confermato perso. Valori numerici in OQ-20 |
| **QS-08** | Modifiability | Catalogo senza sviluppatori | < 3 min, 0 deployment |
| **QS-09** | Auditability | Prova di lettura delle comunicazioni | 100% delle letture registrate. Registro non modificabile |

## Selezione architetturale S2-07 (#36)

Per il round MVP sono selezionati **QS-01, QS-03, QS-05 e QS-08**. La [tabella dei driver (§5)](../architecture/01-driver-architetturali.md#5-scenari-architetturalmente-significativi-s2-07) collega ogni scenario alla motivazione e agli ADR; documenta anche gli altri cinque scenari, le ragioni del rinvio e le condizioni di riesame. Le schede di questo catalogo restano la fonte dei sei elementi e delle misure.

Il completamento documentale del 18/11/2026 è **in attesa della revisione di Suman e Matteo** (§5.3 dei driver). La selezione non certifica l'esecuzione dei test di qualità né approva le soglie ancora ipotetiche. In particolare, QS-06 e QS-07 restano driver futuri per il reporting e il rilascio reale, coerentemente con ADR-001.
