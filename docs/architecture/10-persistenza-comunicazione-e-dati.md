# S2-11 — Persistenza, comunicazione e proprietà dei dati

**Proposta del 15/11/2026**, a supporto della [issue #40](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/40). Questa scheda collega i quattro deliverable alle ADR, alle evidenze disponibili e alla validazione ancora da svolgere. Non è un verbale di approvazione e non implementa le storie future di comunicazioni/reporting.

## 1. Che cosa completa questa attività

La [PR #71](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/71) contribuisce **solo** la notifica dell'esito US-11: proprietà in requests, atomicità con l'esito e stato personale vista. La PR #71 è integrata in main dal 15/11; ADR-006 resta proposta e non viene duplicata o spostata qui.

La PR dedicata a S2-11 parte da main e prepara gli altri deliverable architetturali: completa [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) su schema/transazioni/migrazioni e aggiunge [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) su canali, ricevute e scambi di dati. Può essere revisionata senza altri passaggi di integrazione: il codice della #71 è già su main dal 15/11 e i suoi contributi sono citati come tali.

| Deliverable dell'issue #40 | Dove è trattato | Condizione di accettazione |
| --- | --- | --- |
| ADR sulla persistenza: database, schema per modulo, migrazioni | ADR-004: schema logico e tabelle possedute, transazioni/K6, create-drop della demo, percorso Flyway al primo deploy reale | Review di proprietà/transazioni e strategia; evidenze dello spike #43 senza confondere H2 e PostgreSQL |
| ADR sulla comunicazione interna/esterna e tracciamento della lettura | ADR-007: API locali, K9/eccezione SMTP, import/export, destinatari/versioni, apertura distinta dalla conferma e ricevute | Validazione di K9 e ipotesi; matrice di prove del futuro US-14, distinta dal visto personale della #71 |
| Gestione dati operatori e assenza di dati identificativi assistiti | Tabella seguente, ADR-004/ADR-007 e QS-01/QS-03/QS-04 | Confini dei dati e permessi espliciti; review del gruppo e verifiche nelle storie corrispondenti |
| Ipotesi di lavoro esplicite per le OQ aperte | Matrice OQ sotto, con ipotesi e momento della decisione | Conferma o correzione dagli interlocutori previsti; nessuna risposta inventata o durata di conservazione arbitraria |

Preparare tutti i documenti non equivale a chiudere l'issue: il suo approccio di validazione richiede esiti di #43 e walking skeleton #45; restano i prerequisiti S2-06/#35, S2-09/#38 e S2-10/#39. Nessuna casella dell'issue viene marcata automaticamente come validata.

## 2. Proprietà, dati ammessi e autorizzazioni

| Insieme di dati | Proprietario e scopo | Accesso e minimizzazione |
| --- | --- | --- |
| Account, username/email, ruolo, hash password, appartenenza OPT e token di reset | `identity`, accesso/credenziali; già su main | API di identità e casi d'uso autorizzati; nessuna copia di credenziali in richieste, erogatori, comunicazioni o log di processo. I token nel database sono hash, secondo ADR-005 |
| Anagrafica Banco/OPT | `organizations`, identità dell'organizzazione | Riferimenti UUID e API, non join delle tabelle altrui. Non contiene la nota dell'assistito o la scheda contrattuale |
| Profilo/offerta operativa erogatore | `providers`, tipologia/comune/misure offerte | Integrata in main il 15/11 con la PR #69; gli identificativi di erogatore, account e OPT non sono presunti intercambiabili. Il profilo operativo non autorizza a leggere pratiche globali o schede di colleghi |
| Pratica, nota e proposte | `requests`, gestione del bisogno | Organizzazione corrente obbligatoria nelle letture OPT; accessi Banco espliciti. Nessun campo strutturato per nome, cognome, codice fiscale o indirizzo dell'assistito. Il controllo del codice fiscale è limitato al formato riconoscibile; nomi/indirizzi nel testo libero non sono riconosciuti in modo affidabile |
| Esito/notifica US-11 e vista personale | `requests`, PR #71, integrata in main il 15/11 | Snapshot minimo: pratica, OPT, esito, data e motivazione finale. Nessuna nota o tentativo intermedio copiato; motivazione sintetica e avviso al Banco. L'OPT non vede candidati o rifiuti intermedi |
| Comunicazione istituzionale, destinatari e ricevute | Futuro ambito comunicazioni | Destinatari pubblicati, account che apre/conferma e date necessarie alla prova. Non copiare note o dati degli assistiti. Ricevute non modificabili dagli utenti, conservazione OQ-16 |
| Dati personali/contrattuali della scheda trimestrale | Futuro reporting, US-15/US-16 | Solo operatore proprietario e Banco secondo QS-04; altra OPT/altro operatore non autorizzati. Campi Appendice B da validare con OQ-06. Nessun modulo o tabella di schede aggiunto ora |
| Conteggi aggregati assistiti/Sezione 1 | Futuro reporting, US-21/US-17 | Aggregati per categorie concordate, senza elenco di assistiti. Origine manuale/derivata OQ-14; export Banco limitato ai dati necessari, formato OQ-15 |

Il modello con UUID non è una garanzia di anonimato: identità e ricevute rimangono riferibili ai rispettivi account. Conservazione e dati dei report vanno definiti con committente/responsabile privacy (interlocutore di OQ-16, non un quinto ruolo dell'app). Non si inventano scadenze di audit, cinque anni o politiche di cancellazione automatica.

## 3. OQ e ipotesi di lavoro

Le ipotesi provengono dal [log delle domande](../requirements/06-open-questions-log.md) e da K5–K9. I dettagli aggiuntivi delle ADR sono proposte del 15/11, non decisioni già approvate dal committente.

| OQ / decisione | Ipotesi e limite | Quando / chi deve confermare |
| --- | --- | --- |
| OQ-04 / K9 | Processo solo nella Web App; area, nuovi/non letti e prova interna. Chi non entra non viene raggiunto. Eccezione email per il reset credenziali secondo ADR-005 | Committente e gruppo con S2-06; confermare il rischio sulle scadenze |
| OQ-01 | Soggetti senza account contattati tramite OPT; Banco registra la risposta alla proposta. Un contatto esterno non diventa una ricevuta nell'app | Committente, prima di una risposta diretta dell'erogatore |
| OQ-05 | CSV caricato dall'Amministratore, validazione struttura/riepilogo, account gestiti da identity; niente sincronizzazione SAP o consegna automatica credenziali | Prima di US-19: formato, colonne, duplicati, associazione a OPT e gestione di righe valide/scartate |
| OQ-06 / K8 | Dati operatori solo nel reporting; campi della scheda da Appendice B, categorie degli assistiti aggregate | Prima di US-15/US-16: committente; nessuna scheda personale introdotta nell'MVP |
| OQ-11 | Rifiuto finale con motivo sintetico visibile all'OPT, obbligatorio nell'ipotesi MVP corrente | Committente/gruppo; la #71 implementa l'ipotesi, non la ratifica |
| OQ-12 | Gruppi salvati con filtri/manuali; si propone di conservare i destinatari effettivi della singola pubblicazione | Prima di US-12/US-24: regole di gruppi/esclusioni e possibilità di modificare una pubblicazione |
| OQ-13 / QS-09 | Conferma esplicita distinta dall'apertura, elenco non confermati; ipotesi una ricevuta per OPT destinataria o singolo account operatore, con account confermante tracciato. Sollecito manuale come nel log | Prima di US-14: granularità e semantica da validare col gruppo/committente; le soglie del QS sono obiettivi di prova |
| OQ-14 | Sezione 1 inserita manualmente nell'ipotesi corrente, non derivata automaticamente dalle pratiche | Prima di US-21: committente, origine e categorie degli aggregati |
| OQ-15 | Riepilogo per compilazione manuale del portale, vista/export nel formato concordato | Prima di US-17: campi, autorizzazioni e formato; nessuna API o upload al portale introdotti |
| OQ-16 | Nessuna durata inventata. Mantenere esplicita la necessità di conservare prove e schede e il conflitto con revoca/cancellazione dei dati | Prima di dati reali: committente e responsabile privacy, con regole approvate su conservazione e cancellazione |
| OQ-17/OQ-19 | Niente calendario nella proposta MVP; quattro stati correnti da validare contro C7/C8 | Committente/gruppo prima di cambiare modello/stati; non risolvere aggiungendo informazioni alla notifica |
| OQ-20 / K7 | Demo H2 locale, produzione/backup/disponibilità da verificare nell'ambiente scelto | AB-04/#43 prima del rilascio reale; nessuna percentuale o tempo di ripristino arbitrario |

## 4. Verifiche: evidenze disponibili e prove future

| Verifica | Evidenza disponibile / test previsto | Stato |
| --- | --- | --- |
| Configurazione JPA/H2 e sicurezza di base | Main `619cf11`, `PersistenceConfigurationTests`, test di login/reset; configurazione create-drop, console disattivata e open-in-view false | Codice già integrato; controlli della nuova PR documentale in CI |
| Proprietà e confini dei moduli | `ProductionArchitectureTests`, `ApiContractsTests`, revisione di mapping/repository. ArchUnit non prova la correttezza di tutte le query o dei permessi SQL | Test presenti; validazione delle decisioni ancora richiesta |
| Isolamento pratiche tra OPT e privacy della nota | PR #67: `RequestFlowTests`, matrice ruoli, `RequestNoteTests`; nessun dato personale reale nelle fixture | Evidenze della PR #67, integrata in main il 15/11 |
| Atomicità esito/notifica, risposte obsolete e concorrenza | PR #68/#71: storico, `OutcomeNotificationAtomicityTests`, `OutcomeSeenConcurrencyTests`, percorsi con due OPT | Evidenze delle PR #68/#71, integrate in main il 15/11; non sono una prova di US-14 o della produzione |
| Compatibilità del modello H2/PostgreSQL | #43/[PR #74](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/74): schema di otto tabelle, UUID/collezioni, commit/rilettura con nuova sessione, rollback, conflitto ottimistico. Java 21, H2 2.3.232, PostgreSQL 18.7; 243 test complessivi | Eseguita il 15/11 in locale e in CI sul ramo #74, integrata in main il 15/11; non è una migrazione o un deployment reale |
| FIFO e conflitti Banco | [PR #75](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/75): medesime prove di ordine/UUID, attesa, doppia presa e rollback su H2/PostgreSQL; 257 test complessivi | Locale e CI verdi su `bda1890`; integrata in main il 15/11, review ancora richiesta |
| Flusso MVP nel browser su ambiente pulito | #45/[PR #76](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/76): avvio nuovo H2, Alpha/Beta/Banco, FIFO, A rifiuta → B accetta, rifiuto finale, stato personale e isolamento | Eseguito il 15/11 su `bda1890`, su main tramite #75; immagini e limiti registrati, presentazione al gruppo ancora da svolgere |
| Migrazioni da dati esistenti | Futura attivazione Flyway: installazione vuota da script versionati e aggiornamento da baseline controllata | Da eseguire prima dei dati reali; create-drop dello spike non prova questo passaggio |
| Backup/ripristino e durabilità | AB-04/AB-08 e QS-07, prova con dati persistenti confermati | Da eseguire prima dei dati reali; H2 in memoria non basta |
| Ricevute US-14 | Test futuri: due destinatari, accesso estraneo negato, apertura distinta da conferma, prima ricevuta idempotente e concorrente, versione contenuto stabile, riavvio e revoca account senza perdita delle ricevute | Progetto ADR-007; nessuna implementazione dichiarata |
| Non lettori e soglie QS-09 | Futuro test: ogni conferma persistita con account/destinatario/data, elenco Banco derivato dall'insieme pubblicato, aggiornamento entro un minuto | Obiettivi da verificare, non misure già osservate |
| Privacy schede QS-04 | Futuro test ruoli: proprietario/Banco consentiti, altro operatore/OPT negati; anche export rispettoso degli stessi permessi | Fuori dall'MVP; nessuna autorizzazione estesa agli account esistenti |
| Import/export | Futuri test su file/schema concordato, righe scartate/mapping account, autorizzazioni e aggregati del trimestre | Dopo OQ-05/OQ-06/OQ-14/OQ-15, nelle rispettive storie |

Le evidenze #74/#75/#76 sono integrate in main il 15/11 (la #76 tramite #75) e riproducibili su main; restano separate da questa PR documentale. La verifica sulla versione integrata e l'approvazione di #35/#38/#39 restano parti della chiusura di S2-11. Questa PR può completare la preparazione documentale e rendere le scelte revisionabili senza anticipare quelle attività.

## 5. Revisione richiesta e condizioni di chiusura

- [ ] Gruppo: rivedere tutti e quattro i deliverable e confermare/correggere ADR-004/ADR-007, lasciando traccia delle decisioni.
- [ ] Gruppo: verificare coerenza con stile/confini #38/#39 e con ADR-006, proposta e integrata con la #71 il 15/11, senza aggiungere implicitamente un nuovo modulo o cambiare API.
- [ ] PO: registrare risposte/ipotesi di S2-06/#35, in particolare granularità della conferma e conservazione.
- [x] Collegare gli esiti tecnici reali #43/#45 tramite #74/#75/#76, distinguendo migrazioni e produzione ancora da verificare.
- [ ] Gruppo: rivedere tali evidenze e confermarle sulla versione integrata.
- [ ] Dopo review e integrazione della PR, aggiornare issue/Project e architecture backlog secondo gli esiti effettivi. Le storie future US-12/US-14/reporting mantengono i propri criteri.

La validazione può correggere le proposte: la mera presenza delle ADR non le rende Accettate. Nessuna stima, scadenza, durata di conservazione o approvazione viene introdotta da questa scheda.
