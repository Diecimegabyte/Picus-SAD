# ADR-011 — Confine del modulo reporting e ciclo trimestrale

**Stato:** Proposto, da validare con il gruppo.

**Data:** 23/11/2026.

**Ambito:** [EPIC-06/#29](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/29), US-15, US-16, US-17, US-18 e US-21. Le decisioni aperte sono tracciate nell'[issue #143](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/143).

## Contesto

Il Banco raccoglie le schede trimestrali degli operatori che retribuisce e i conteggi di Sezione 1 delle OPT, poi consolida i dati per compilare manualmente il portale ministeriale. Gli operatori interni ed esterni pagati dal Banco compilano la propria scheda. L'attività di personale e volontari delle OPT confluisce nei conteggi della rispettiva OPT. La settimana di preparazione e consegna deriva dal chiarimento registrato in [ADR-001](ADR-001-monolite-modulare.md#condizioni-e-candidato-ipotetico-per-lestrazione-futura), da confermare con il committente.

Il round riprende [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md) per la riservatezza, [QS-06](../quality-scenarios/QS-06-carico-trimestrale.md) per il picco di invii e [QS-07](../quality-scenarios/QS-07-disponibilita.md) per la disponibilità e il ripristino. Si applicano anche l'isolamento tra OPT di [QS-01](../quality-scenarios/QS-01-isolamento-dati.md) e il vincolo sui dati degli assistiti di [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md).

## Decisione proposta

### Confine e proprietà dei dati

| Proprietario | Dati e responsabilità |
| --- | --- |
| `reporting` | Schede trimestrali per operatore, conteggi di Sezione 1 per OPT, periodi, stati di consegna e regole di consolidamento. I dati personali e contrattuali richiesti nella scheda rientrano nei suoi controlli di accesso e conservazione. |
| `identity`, `organizations`, `catalog` | Account, ruoli e appartenenze, anagrafiche OPT e definizioni delle misure, rispettivamente. `reporting` usa le sole API pubbliche necessarie (`identity.api`, `organizations.api`, `catalog.api` per US-21). |
| `requests`, `providers` | Richieste, relativi esiti e offerta delle misure. Come ipotesi iniziale, la dichiarazione dei conteggi è manuale. Un esito di richiesta da solo non attesta l'erogazione e la scheda comprende anche gli accessi diretti. Una futura derivazione richiede la validazione di OQ-14 e un contratto pubblico. |
| `communications` | Avvisi, destinatari e conferme di lettura. `reporting` determina chi deve ancora consegnare una scheda e il Banco usa il canale di US-12 per il sollecito manuale. |

`reporting` entra come modulo dello stesso monolite con i livelli di [ADR-003](ADR-003-struttura-interna-dei-moduli.md) e persistenza secondo [ADR-004](ADR-004-strategia-di-persistenza.md). Possiede le proprie scritture e accede ai dati degli altri moduli tramite API, senza interrogare tabelle o repository altrui. L'introduzione del modulo aggiorna matrice delle dipendenze, contratti pubblici e test ArchUnit. Per US-18 si verifica prima il flusso manuale con i destinatari selezionabili nel Banco. Se serve passare automaticamente l'elenco dei mancanti, si concorda e si documenta il contratto prima di cambiare le dipendenze previste da [ADR-010](ADR-010-struttura-del-modulo-communications.md).

### Accesso, invio e consolidamento

- **Schede degli operatori.** Il proprietario compila e consulta la propria scheda. Il Banco consulta le schede inviate per il controllo e il consolidamento. Dati personali e contrattuali restano accessibili solo al titolare e al Banco. L'OPT, gli altri operatori e l'Amministratore Account non hanno accesso alle schede.
- **Sezione 1.** L'operatore OPT lavora sui conteggi della propria organizzazione per trimestre, misura e categoria. Il Banco consulta gli aggregati trimestrali. I conteggi ammettono categorie sovrapposte secondo US-15, quindi la somma delle categorie non rappresenta un totale di persone distinte. Nessun identificativo degli assistiti entra in schede, conteggi o export.
- **Autorizzazione.** I casi d'uso e le query ricavano ruolo, account e organizzazione dall'identità autenticata, secondo [ADR-005](ADR-005-approccio-di-autenticazione.md). Le letture OPT richiedono l'organizzazione e quelle dell'operatore il proprietario. Le query trasversali del Banco sono separate, autorizzate e circoscritte al caso d'uso. Si registra il tentativo di accesso negato senza copiare il contenuto della scheda.
- **Invio.** La scheda passa da bozza a inviata con una transazione che salva contenuto, autore, trimestre e istante d'invio. Un retry o due invii concorrenti non creano due consegne della stessa scheda. *Mancante* è l'assenza di una consegna attesa. La chiave logica proposta è operatore e trimestre per le schede e OPT e trimestre per la Sezione 1. Prima di fissare i vincoli vanno confermati titolari, perimetro di consegna, termini e rettifiche.
- **Consolidamento.** US-17 legge le schede inviate e i dati di Sezione 1 confermati per il trimestre scelto. Si valida con il Banco quali dati confluiscono nel riepilogo e come riprodurre quanto consegnato dopo una rettifica. Il portale resta compilato manualmente dal Banco.

## Decisioni ancora aperte

| Da decidere | Ipotesi di partenza e decisione attesa | Chi coinvolgere e quando |
| --- | --- | --- |
| **Scheda e firma (OQ-06)** | Partire dai campi dell'Appendice B del PDF 01. Confermare campi obbligatori, categorie e che cosa attesta la firma digitale dell'operatore. | Committente e Banco, prima di US-15/US-16. |
| **Periodo, titolari e rettifiche** | Confermare la settimana, le date effettive, chi è tenuto a inviare nel trimestre, se l'operatore consegna più schede per sedi o incarichi, chi può rettificare, quando si riapre e quali versioni conservare. | Committente e Banco, prima di fissare modello e vincoli d'invio. |
| **Origine e somma dei conteggi (OQ-14)** | Inserimento manuale come prima ipotesi. Chiarire frequenza, accessi diretti, unità di conteggio e regole per eventuali sovrapposizioni fra schede e Sezione 1. Se serve un totale di persone distinte, il committente deve indicare come ottenerlo con soli aggregati. | Committente, Banco e OPT, prima di US-21 e del calcolo dei totali in US-17. |
| **Formato e riproducibilità (OQ-15)** | Confermare campi e supporto al portale (vista, Excel o CSV). Scegliere tra ricalcolo dai dati correnti e consolidato versionato. Se il Banco deve riprodurre esattamente il consegnato dopo una rettifica, proporre un nuovo ADR per la versione congelata, il momento di chiusura e il trattamento delle rettifiche. | Committente per il formato, Banco e team per la riproducibilità, prima di US-17. |
| **Conservazione (OQ-16)** | Definire durata e cancellazione di bozze, schede, eventuali versioni ed export, backup e tracce di accesso. | Committente e responsabile privacy, prima di usare dati reali. |
| **Carico e operatività (OQ-20, AB-04/05/08)** | Confermare volumi, finestra critica e fermo tollerato. Per le misure partire dalle ipotesi di QS-06 (100 utenti contemporanei, P95 del salvataggio < 2 s ed errori server < 0,1%). Decidere ambiente persistente, monitoraggio, backup e ripristino prima del rilascio reale. | Committente per volumi e fermo, team per misure e piano operativo. |
| **Solleciti (OQ-13)** | Confermare come il Banco seleziona i mancanti per il sollecito manuale attraverso US-12. Lo stato di consegna e la conferma di lettura sono due evidenze distinte. | Banco e team, prima di US-18 se inclusa nell'iterazione. |

Fonte e stato delle ipotesi sono nel [registro delle questioni aperte](../requirements/06-open-questions-log.md). Registrare nell'issue #143 esito, data e riferimento di ogni conferma o rinvio.

## Alternative considerate

- **Dati in `requests` o in `identity`.** Riuserebbero parte dei dati operativi o anagrafici, ma le schede hanno ciclo di vita, autorizzazione e conservazione propri. US-15 include attività senza richiesta PICUS e US-21 aggiunge conteggi per OPT e misura.
- **Servizio separato.** Consentirebbe di dimensionare il carico trimestrale in modo indipendente. Aggiungerebbe un deployment e coordinamento sui dati. Si parte dal modulo nello stesso processo e si applicano le condizioni di estrazione misurabili di ADR-001.
- **Elaborazione in background.** Può ridurre la contesa su consolidamenti pesanti a costo di gestione dei lavori e dei retry. Si parte da elaborazione sincrona su query circoscritte al trimestre. Se le misure mostrano interferenze, si valuta il passaggio in background nel monolite.

## Conseguenze e verifiche previste

| Scenario | Evidenza da raccogliere |
| --- | --- |
| **QS-04, QS-01 e QS-03** | Matrice ruolo/funzione con proprietario, altro operatore, due OPT, Banco e Amministratore Account. Provare accessi diretti a dettaglio ed export e modifiche fuori perimetro. Verificare che schede, registri ed export non includano identificativi degli assistiti. |
| **Integrità di invii ed export** | Provare annullamento della transazione e invii concorrenti. Verificare selezione del trimestre, esclusione delle bozze, conteggi con categorie sovrapposte e comportamento dopo una rettifica secondo la decisione su US-17. |
| **QS-06** | Misurare salvataggi e invii concorrenti durante il consolidamento, rilevando anche l'impatto su richieste e comunicazioni. Registrare configurazione, carico, P95 ed errori e confrontarli con le soglie validate. |
| **QS-07** | Nell'ambiente persistente, misurare il tempo di ripresa dopo un guasto e verificare che tutte le schede e i conteggi già confermati siano recuperati. Pianificare gli interventi fuori dalla finestra critica una volta confermata. La demo H2 in memoria serve alle prove funzionali. |
| **QS-09, se si attiva US-18** | Verificare che il sollecito raggiunga il gruppo scelto tramite US-12 e che la conferma di lettura resti nel modulo `communications`. |

Partire da US-15 e US-16 insieme. US-21 fornisce la seconda fonte necessaria a US-17. Per US-18 verificare la disponibilità del canale di US-12. Le prove eseguite e le decisioni accettate vanno collegate alle rispettive storie.
