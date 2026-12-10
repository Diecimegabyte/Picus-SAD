# Protezione dei dati in PICUS

**Opzione A proposta al Product Owner · 6 dicembre 2026**

Al PO si chiede di confermare l'opzione A come modello da approfondire con il Banco e di individuare il referente che raccoglierà le risposte. L'opzione A concentra presso il Banco la responsabilità per i flussi di cui il Banco determina finalità e mezzi essenziali. Il team può censire i flussi, preparare il registro, proporre la procedura per le violazioni e svolgere una prima valutazione dei rischi. Il Banco e gli altri enti coinvolti devono confermare, per i rispettivi trattamenti, ruoli, basi giuridiche, fornitori, tempi di conservazione e responsabilità. Il titolare decide sulla DPIA e chiede il parere del DPO durante la valutazione, se è stato designato. [Issue #171](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/171) · [Open Questions Log, C10 e OQ-16](../requirements/06-open-questions-log.md)

Per la demo d'esame si propone di mantenere il perimetro con dati sintetici e casella SMTP locale. Un eventuale collaudo con indirizzi reali va concordato separatamente nella #169. Per un avvio con dati reali servono le decisioni e le evidenze elencate in fondo al documento. [Piano S3](../reviews/S3-piano-finale.md) · [Issue #169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169)

## Punto di partenza

Situazione verificata sul commit `c11dd93` di `main`. [Commit di riferimento](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/commit/c11dd9397fcdbf65aa2cf4df42613ad3b9034319)

- Il Banco amministra gli account, coordina richieste e proposte, pubblica comunicazioni e prepara la rendicontazione. Le OPT operano con permessi per organizzazione. Nella demo l'app usa H2 in memoria e il profilo `demo` offre una casella SMTP locale per il reset della password e gli avvisi di nuove proposte e comunicazioni (US-30). La persistenza e l'HTTPS per il rilascio sono tracciati nelle #158 e #157. [Vista di deployment](05-deployment-view.md) · [Matrice ruolo-funzione](../sviluppo/05-matrice-ruolo-funzione.md) · [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158) · [#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157)
- Il Banco compila il portale ministeriale a partire dal riepilogo di PICUS. Il CSV degli operatori esclude codice fiscale, data e luogo di nascita: si aggiungeranno solo quando il committente avrà confermato il tracciato del portale (OQ-06, OQ-15). Dalla #174 la scheda chiede solo il codice fiscale e data e luogo di nascita si ricavano da lì. Conteggi piccoli e granularità degli export: decisione nella sezione «Minimizzazione dei dati». [Guida US-17](../sviluppo/24-us-17-export-portale.md) · [OQ-15](../requirements/06-open-questions-log.md) · [Issue #174](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/174)
- La #225 prepara `/privacy` con segnaposto per le decisioni della #171 e per le durate della #173. La #228 propone avvisi email su nuove proposte e comunicazioni. Per il registro vanno verificati destinatari, oggetto, testo dell'avviso, link e metadati che il relay riceve. Il testo completo delle comunicazioni e gli allegati restano nella piattaforma secondo il perimetro della #228. [PR #225](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/225) · [PR #228](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/228) · [Issue #173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173)

## Modello proposto e alternative considerate

La qualifica privacy si ricava da chi decide finalità e mezzi essenziali di ogni trattamento. La stessa organizzazione può avere ruoli diversi in flussi diversi. I sistemi citati mostrano prassi in uso per organizzare flussi, istruzioni e responsabilità. Per PICUS la verifica parte dai processi e dagli accordi effettivi. [Linee guida EDPB 07/2020](https://www.edpb.europa.eu/documents/guideline/guidelines-072020-on-the-concepts-of-controller-and-processor-in-the-gdpr_en)

| Proposta | Quando è adatta | Conseguenza operativa |
| --- | --- | --- |
| **A. Banco titolare per il flusso accentrato · proposta** | Il Banco determina finalità e mezzi essenziali del flusso PICUS e le OPT coinvolte in quel flusso agiscono per suo conto e su istruzioni documentate. | Un solo titolare gestisce informativa, diritti e violazioni per il flusso. Il Banco deve poter impartire e verificare le istruzioni ex art. 28. |
| **B. Banco e OPT titolari autonomi per le rispettive attività** | Il Banco decide come coordinare e rendicontare il programma e le OPT decidono autonomamente finalità e mezzi essenziali delle proprie attività. | Ogni titolare cura informativa, istanze e incidenti di propria competenza. Gli scambi richiedono un perimetro documentato per finalità, destinatario e dati necessari. |
| **C. Contitolarità limitata a un flusso condiviso** | Banco e una o più OPT determinano insieme finalità e mezzi essenziali di un flusso identificabile, per esempio una presa in carico realmente decisa e gestita insieme. | L'accordo ex art. 26 richiede una ripartizione coordinata di informativa, diritti, sicurezza e violazioni. Gli interessati possono esercitare i propri diritti presso ciascun contitolare. |

### A. Gestione accentrata presso il Banco

Il Banco approverebbe istruzioni su accessi, dati ammessi, destinatari e conservazione per ogni operazione affidata alle OPT. Un canale del Banco riceverebbe istanze e segnalazioni e garantirebbe una gestione uniforme. I trattamenti che un'OPT svolge per proprie finalità richiedono una valutazione separata. Il SIUSS dell'INPS è un riferimento per i **flussi centralizzati e tracciati** dagli enti erogatori, mentre per PICUS i ruoli vanno ricostruiti a partire dal mandato del Banco. [INPS, SIUSS](https://www.inps.it/it/it/dettaglio-scheda.it.schede-servizio-strumento.schede-servizi.siuss-casellario-dell-assistenza.html) · [GDPR, art. 28](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it)

**Da chiedere al PO.** Il Banco può indicare, per ogni operazione affidata, quali istruzioni vincolano le OPT e chi gestisce oggi accessi, correzioni e richieste delle persone?

**Verifica proposta.** Ripercorrere con il Banco e una OPT una richiesta con proposta e una rendicontazione trimestrale. Per ciascun passaggio registrare chi decide scopo, dati e accessi, chi esegue l'operazione e per conto di chi. Dove l'OPT opera per conto del Banco, il team può preparare una scheda con oggetto, durata, istruzioni su accesso e conservazione, gestione di istanze e incidenti e restituzione o cancellazione dei dati. Il Banco può usarla per predisporre l'atto ex art. 28. Le operazioni che l'OPT decide autonomamente, o che gli enti decidono insieme, vanno qualificate per il loro perimetro. [GDPR, artt. 26 e 28](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it)

### B. Titolari autonomi per le rispettive attività

Il Banco gestirebbe le proprie finalità di amministrazione degli account, coordinamento e rendicontazione, nei limiti del mandato da confermare. Ogni OPT gestirebbe le attività che decide autonomamente. Serve una scheda per ogni passaggio tra enti che stabilisca il dato minimo, chi lo riceve, perché, con quale base giuridica e per quanto lo conserva. Se il gestore tecnico opera per conto di altri titolari su un flusso distinto, il relativo perimetro e le istruzioni vanno formalizzati. GePI è un riferimento concreto per la distinzione tra titolarità autonoma dei Comuni e servizio di piattaforma regolato da una convenzione per le operazioni indicate. [Ministero del Lavoro, convenzione GePI](https://www.lavoro.gov.it/adi/gepi/convenzione-gepi) · [Decreto interministeriale, art. 6, comma 9](https://www.lavoro.gov.it/documenti-e-norme/normativa/di-08082023.pdf-0#page=20)

**Da chiedere al PO.** Quali dati decidono autonomamente di raccogliere le OPT per i propri servizi? Quali dati passano al Banco per coordinamento o rendicontazione, e con quale atto?

### C. Contitolarità limitata a un flusso condiviso

Per il solo flusso deciso insieme, l'accordo definirebbe chi rende l'informativa, come si gestiscono le istanze, chi istruisce i fornitori, chi coordina gli incidenti e come si approvano conservazione e accessi. Gli elementi essenziali dell'accordo sarebbero messi a disposizione degli interessati. Il CTIS dell'EMA è un esempio di piattaforma con un accordo pubblicato che attribuisce compiti e misure alle parti, compresa la gestione delle violazioni. [EMA, accordo CTIS](https://www.ema.europa.eu/en/human-regulatory-overview/research-development/clinical-trials-human-medicines/clinical-trials-information-system-ctis) · [GDPR, art. 26](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it)

**Da chiedere al PO.** In quale flusso Banco e OPT deliberano insieme lo scopo, i dati da raccogliere, chi vi accede e con quali regole? Quale accordo o procedura lo dimostra?

## Bozza del registro delle attività

Si usano le righe come inventario iniziale. Il titolare completa per ciascuna finalità il referente operativo, la base approvata con la fonte, le categorie dei destinatari, i fornitori e gli eventuali trasferimenti. La #173 completa i termini o criteri di cancellazione per categoria. I tempi tecnici della demo e le impostazioni di rotazione attuali sono informazioni di configurazione. La politica per l'esercizio si decide in OQ-16. [Garante, registro dei trattamenti](https://www.garanteprivacy.it/home/faq/registro-delle-attivita-di-trattamento) · [Issue #173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173)

| Finalità | Interessati e dati | Destinatari, accessi e misure da verificare | Base e durata da confermare |
| --- | --- | --- | --- |
| **Account, import e reset** | Utenti e referenti OPT. Username, email, ruolo, organizzazione, hash delle password e dati temporanei del reset. Origine manuale o CSV, con fonte a monte da accertare. | Amministrazione account per le operazioni autorizzate, hosting e relay se previsti. Verificare revoca, scadenza del reset e assenza di credenziali e token dai log. | Art. 6 per creazione, gestione e reset. Definire durata di import, account attivi o revocati e dati temporanei. |
| **Richieste e proposte** | Operatori e referenti. Organizzazione, misura, comune, stato, esiti e note operative. Il testo libero richiede attenzione per eventuali dati identificativi degli assistiti. | Banco, OPT e candidati autorizzati secondo fase e ruolo. Verificare separazione per organizzazione e destinatari effettivi delle proposte. | Art. 6 per coordinamento ed erogazione, con mandato o rapporto pertinente. Definire durata di richieste chiuse, ritirate, esiti e note. |
| **Comunicazioni, allegati e prove di lettura** | Account destinatari e autori. Titoli, contenuti, allegati, account e date di conferma. | Destinatari selezionati e Banco per la prova di consegna. Per gli avvisi email della #228 verificare mittente, destinatari, contenuto minimo, link all'area autenticata e metadati del relay. | Distinguere pubblicazione, prova di consegna e avviso email. Definire durata di versioni, allegati, ricevute e tracce del relay. |
| **Scheda trimestrale e Sezione 1** | Operatori e referenti OPT. Schede con anagrafica, dati contrattuali, ore, firma, note e conteggi. La Sezione 1 contiene aggregati e dati di consegna. | Operatore per la propria scheda, OPT per la propria Sezione 1 e Banco nei casi previsti. Confermare campo per campo necessità, obbligatorietà e accessi. | Art. 6 per raccolta e verifica. Distinguere bozze, invii, dati di firma e aggregati. |
| **Rendicontazione al Ministero** | Operatori, OPT e conteggi per categoria. Distinguere schede di origine, CSV di lavoro e valori effettivamente trasmessi. | Banco per l'elaborazione e Ministero per i valori richiesti dal portale. Verificare i campi autorizzati, la granularità e il rischio di identificazione da celle piccole. | Acquisire la fonte dell'obbligo o del mandato e documentare il set minimo. Distinguere conservazione degli export di lavoro e delle consegne. |
| **Sicurezza, log e ripristino** | Account coinvolti in eventi di sicurezza e identificativi tecnici. I backup, se attivati, possono riprodurre le categorie dei flussi di origine. | Solo persone incaricate della sicurezza o del ripristino e fornitori autorizzati. Verificare minimizzazione dei log, accesso circoscritto, cifratura e prove di ripristino nel rilascio previsto. | Art. 6 per l'uso dei dati a fini di sicurezza. Definire durata per tipo di log e backup, rotazione e modalità di cancellazione. |

Per l'art. 6, lett. **b**, va verificato che il trattamento sia necessario a un contratto di cui l'interessato è parte o a misure precontrattuali richieste dall'interessato. Per le lett. **c** ed **e** va indicata la disposizione applicabile. Se si propone la lett. **f** per la sicurezza, occorre documentare interesse, necessità e bilanciamento, verificando l'applicabilità al soggetto e al contesto. Per i dati degli operatori si mantiene il perimetro della #171, che esclude il consenso. [GDPR, art. 6](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it) · [Issue #171](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/171)

## Informativa e fornitori

- **Art. 13.** Per la scheda raccolta dall'operatore, rendere disponibile l'informativa al momento della raccolta. Chiedere al Banco quali campi sono obbligatori, per quale motivo e quali conseguenze comporta il mancato conferimento. Inserire identità e contatti del titolare e del DPO, ove applicabile. [GDPR, artt. 13 e 37](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it) · [PR #225](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/225)
- **Art. 14.** Per referenti e utenti i cui dati arrivano da un'OPT, da un gestionale o da un CSV, verificare la fonte effettiva in OQ-05. Stabilire chi informa e con quale canale raggiunge anche chi non ha mai effettuato l'accesso, per esempio una comunicazione istituzionale inviata dal titolare competente. Registrare data, canale e versione dell'informativa con evidenze proporzionate. In via ordinaria l'informativa va resa entro un termine ragionevole e al massimo entro un mese, oppure al più tardi alla prima comunicazione all'interessato o al primo invio a un altro destinatario nei casi previsti. [GDPR, art. 14](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it) · [Aggiornamento della #171](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/171#issuecomment-7439158409)
- **Hosting e SMTP.** Chiedere prima quali infrastrutture e quale relay istituzionale il Banco può mettere a disposizione. L'alternativa è un servizio gestito con localizzazione documentata. Per entrambi verificare contratti ex art. 28 ove applicabili, subresponsabili, paesi di dati, copie e accessi di assistenza, eventuali trasferimenti fuori SEE, log del servizio, uscita e cancellazione. Per SMTP verificare inoltre TLS, autenticazione supportata dal relay, compatibilità con il deployment e collaudo su destinatari autorizzati. [Garante, doveri del titolare e del responsabile](https://www.garanteprivacy.it/home/docweb/-/docweb-display/docweb/8981258) · [Issue #169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169)

## Procedura per l'esercizio dei diritti degli interessati (artt. 15–22 GDPR)

In conformità al Regolamento (UE) 2016/679 e all'impostazione dell'opzione A (il **Banco** quale Titolare del trattamento per i flussi centralizzati di PICUS e le **OPT** quali Responsabili del trattamento ex art. 28 GDPR per le operazioni eseguite su istruzione nella piattaforma, come indicato su `/privacy`), la presente sezione definisce la procedura operativa e le misure tecniche implementate a supporto dei diritti degli interessati.

### 1. Canali di ricezione, verifica dell'identità e tempistiche (art. 12 GDPR)

* **Ricezione e presa in carico.** Le istanze di esercizio dei diritti sono indirizzate al Titolare tramite il canale privacy dedicato indicato nell'informativa `/privacy`. Se un'istanza relativa a trattamenti centralizzati PICUS perviene a un'OPT, quest'ultima la inoltra senza ritardo al referente privacy del Banco ex art. 28 GDPR, restando autonoma solo per eventuali trattamenti svolti fuori dal perimetro PICUS in qualità di autonomo titolare.
* **Verifica dell'identità dell'interessato (art. 12.6 GDPR).** Prima di dare seguito alla richiesta, il Titolare verifica l'identità del richiedente secondo due livelli:
  * *Account attivo e canale verificato:* se l'istanza proviene da una sessione autenticata in PICUS oppure dall'indirizzo email censito in `user_accounts`, l'identità si considera accertata per riscontro diretto con l'anagrafica dell'utenza.
  * *Account revocato o canale esterno non censito:* se l'account risulta già revocato o la richiesta proviene da un indirizzo non associato all'utenza, il referente privacy verifica l'identità tramite conferma formale del referente OPT di riferimento oppure mediante esibizione di un documento di riconoscimento, la cui copia viene eliminata subito dopo l'identificazione in ossequio al principio di minimizzazione (art. 5.1.c GDPR).
* **Tempi di riscontro (art. 12.3 GDPR).** Il Titolare fornisce riscontro senza ingiustificato ritardo e comunque **entro 1 mese** dal ricevimento della richiesta, prorogabile di **massimo 2 mesi** in caso di particolare complessità o numero elevato di istanze, informando l'interessato della proroga e dei motivi entro il primo mese.
* **Esecuzione tecnica.** Su autorizzazione del referente privacy del Banco, le operazioni tecniche in piattaforma sono eseguite dai ruoli abilitati (`AMMINISTRATORE_ACCOUNT` per export, limitazione e anonimizzazione dell'account; `OPERATORE_BANCO` per la rettifica delle schede trimestrali già inviate).

### 2. Matrice operativa dei diritti (artt. 15–22 GDPR)

| Articolo | Diritto | Ruolo abilitato | Modalità operativa in PICUS |
| --- | --- | --- | --- |
| **Art. 15** | **Diritto di accesso** | `AMMINISTRATORE_ACCOUNT` (su mandato del Titolare) | Generazione dell'export strutturato dell'account tramite `GET /admin/accounts/{id}/export?format=json` (o `csv`) dalla scheda `/admin/accounts/{id}` e trasmissione sicura all'interessato a cura del Banco, unitamente alle informazioni su finalità, categorie di dati, destinatari e conservazione. |
| **Art. 16** | **Diritto di rettifica** | `AMMINISTRATORE_ACCOUNT` / Operatore / `OPERATORE_BANCO` | **Dati account e profilo:** aggiornati dall'`AMMINISTRATORE_ACCOUNT` nella scheda `/admin/accounts/{id}`.<br>**Schede trimestrali in `BOZZA`:** modificate autonomamente dall'operatore titolare prima dell'invio.<br>**Schede trimestrali in `INVIATA`:** rettificate dall'`OPERATORE_BANCO` tramite la funzione dedicata nella vista di dettaglio scheda (`POST /banco/reporting/sheets/{id}/rectify`) previa verifica documentale, lasciando inalterati trimestre, stato `INVIATA` e conteggi/ore rendicontati. |
| **Art. 17** | **Diritto alla cancellazione (oblio)** | `AMMINISTRATORE_ACCOUNT` (su mandato del Titolare) | Applicabile agli account preventivamente revocati al termine del rapporto operativo mediante **anonimizzazione selettiva** (`POST /admin/accounts/{id}/anonymize`), in applicazione della deroga ex **art. 17.3.b GDPR** (adempimento di obblighi legali di rendicontazione ministeriale e tracciabilità amministrativa). Vedi §3. |
| **Art. 18** | **Limitazione del trattamento** | `AMMINISTRATORE_ACCOUNT` | Nel modello attuale la piattaforma dispone della **revoca definitiva dell'account** (`active = false`, non reversibile dall'interfaccia amministrativa), che inibisce l'accesso e ogni ulteriore operazione sull'utenza. Qualora sia necessaria una sospensione temporanea in pendenza di verifiche sull'esattezza dei dati (art. 16) o di un'opposizione (art. 21), il Banco applica il blocco operativo fuori piattaforma o procede alla revoca se il rapporto non deve proseguire; un'eventuale sospensione reversibile è demandata a sviluppi futuri. |
| **Art. 20** | **Portabilità dei dati** | `AMMINISTRATORE_ACCOUNT` | Estrazione dei dati personali riferiti all'interessato in formato strutturato, di uso comune e leggibile da dispositivo automatico (**JSON** o **CSV** UTF-8) tramite `GET /admin/accounts/{id}/export`. L'export esclude sempre credenziali (`passwordHash`) e token di sicurezza. |
| **Art. 21** | **Diritto di opposizione** | Titolare del trattamento (Banco) | Valutazione caso per caso da parte del referente privacy del Banco circa la prevalenza degli obblighi legali e delle finalità istituzionali di rendicontazione rispetto ai motivi addotti dall'interessato; in caso di accoglimento, revoca dell'account e applicazione dell'anonimizzazione selettiva. |
| **Art. 22** | **Processi decisionali automatizzati** | Non applicabile | PICUS non effettua profilazione né adotta decisioni basate unicamente sul trattamento automatizzato che producano effetti giuridici o incidano significativamente sugli interessati. |

### 3. Regole di anonimizzazione selettiva e conservazione (art. 17.3.b GDPR)

Per conciliare il diritto alla cancellazione dell'interessato con l'obbligo legale di conservazione dei dati aggregati ai fini della rendicontazione trimestrale al Ministero e della tenuta delle evidenze istituzionali, l'anonimizzazione di un account segue regole deterministiche sui moduli coinvolti:

1. **Prerequisito di revoca.** L'anonimizzazione è consentita **esclusivamente su account già revocati** (`active = false`) e non ancora anonimizzati; il dominio impedisce l'operazione su utenze attive.
2. **Modulo `identity` (utenza e profilo).** Lo `username` viene sostituito con l'identificativo tecnico non riconducibile alla persona `anonimo-{accountId}` (preservando il vincolo di unicità), l'indirizzo `email` viene rimosso/anonimizzato e l'hash della password viene invalidato. Il record associato in `operator_profiles` (nome completo, telefono, qualifica) e gli eventuali token di reset password vengono eliminati fisicamente.
3. **Modulo `reporting` (schede trimestrali).** Le schede rimaste in stato **`BOZZA`** (mai trasmesse al Banco) vengono eliminate fisicamente. Le schede in stato **`INVIATA`** vengono ripulite dai campi anagrafici e personali (nome, cognome, codice fiscale ed eventuali note anagrafiche; data e luogo di nascita non sono salvati, #174), **conservando** trimestre, stato `INVIATA`, monte ore e conteggi aggregati per categoria, così da mantenere intatti i riepiloghi trimestrali consolidati.
4. **Modulo `communications` (ricevute di lettura).** Nelle ricevute di apertura e conferma (`communication_recipients`) il campo nominativo `display_name` viene sovrascritto con `"Account anonimizzato"`, mantenendo i marcatori temporali (`opened_at`, `confirmed_at`) ai soli fini di prova dell'avvenuta comunicazione istituzionale.
5. **Moduli `requests` e `providers`.** I record personali di stato interfaccia (`request_outcome_seen`) vengono eliminati fisicamente, mentre le richieste restano riferite all'OPT di appartenenza; l'eventuale scheda operatore censita in `providers` (`operator_sheets`) associata all'account viene anonimizzata/rimossa.

### 4. Tracciamento e audit trail (art. 5.2 GDPR)

Ogni esecuzione tecnica produce una registrazione strutturata nei log applicativi di audit per dimostrare la conformità delle operazioni svolte:

* **Export dati (`AUDIT_GDPR_EXPORT`):** registra ID dell'account esportato, formato richiesto (`JSON`/`CSV`), ID dell'`AMMINISTRATORE_ACCOUNT` esecutore e timestamp UTC.
* **Anonimizzazione account (`AUDIT_GDPR_ANONYMIZATION`):** registra ID dell'account anonimizzato, ID dell'`AMMINISTRATORE_ACCOUNT` esecutore e timestamp UTC.
* **Rettifica scheda inviata (`AUDIT_GDPR_SHEET_RECTIFICATION`):** registra ID della scheda trimestrale, trimestre di riferimento, ID dell'`OPERATORE_BANCO` esecutore e timestamp UTC.

In nessun caso i log di audit registrano dati personali in chiaro (indirizzi email, nominativi, codici fiscali) né il contenuto dei file esportati.

[GDPR, artt. 12 e 15–22](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it) · [Issue #175](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/175)

## Procedura per le violazioni da validare

1. **Segnalare e contenere.** Chi rileva un incidente contatta il referente indicato dall'ente. Un responsabile informa il titolare senza ingiustificato ritardo. Il referente tecnico limita l'esposizione, preserva le evidenze necessarie e annota quando il titolare è venuto a conoscenza della violazione.
2. **Valutare.** Il titolare, con supporto tecnico e del DPO se nominato, identifica dati, interessati, destinatari dell'esposizione, conseguenze e misure. L'accordo fra enti indica chi coordina il caso e come avvisa gli altri.
3. **Notificare quando dovuto.** Il titolare notifica al Garante senza ingiustificato ritardo e, ove possibile, entro 72 ore da quando ne è venuto a conoscenza, salvo che sia improbabile un rischio per diritti e libertà. Un ritardo va motivato. In caso di rischio elevato il titolare comunica agli interessati senza ingiustificato ritardo, nei termini dell'art. 34 e fatte salve le relative eccezioni.
4. **Registrare e verificare.** Documentare ogni violazione, anche quando si decide di non notificare. Annotare fatti, tempi, effetti, motivazione, destinatari delle comunicazioni, misure e responsabili. Eseguire un'esercitazione con un CSV sintetico inviato al destinatario sbagliato o con un allegato accessibile a un'organizzazione errata.

[Garante, violazioni di dati personali](https://www.garanteprivacy.it/data-breach) · [GDPR, artt. 33–34](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it)

## Valutazione preliminare DPIA

Per la decisione sul rilascio reale, il team prepara una scheda con volumi e frequenza, accessi per ruolo e organizzazione, ampiezza della condivisione, uso di log e conferme di lettura, dati contrattuali dei lavoratori, possibili dati di persone vulnerabili in testo libero o allegati e rischio di identificazione da aggregati piccoli. Si verificano i casi dell'art. 35 e l'elenco del Garante. Il titolare registra l'esito motivato con perimetro, data e misure. Se il trattamento può presentare un rischio elevato effettua la DPIA prima di avviarlo. Se resta un rischio elevato dopo le misure previste, consulta il Garante prima di procedere ai sensi dell'art. 36. La valutazione va riesaminata quando cambia il rischio del trattamento. [Elenco del Garante](https://www.garanteprivacy.it/home/docweb/-/docweb-display/docweb/9058979) · [GDPR, artt. 35–36](https://eur-lex.europa.eu/eli/reg/2016/679/oj/?locale=it)

## Decisioni da registrare dopo la review

| Decisione richiesta | Chi fornisce la risposta | Evidenza da acquisire |
| --- | --- | --- |
| Il PO conferma di approfondire l'opzione A con il Banco? Quale perimetro si approva per la demo e quale si vuole approfondire per un eventuale rilascio reale? | PO e Banco | Esito della review e referente incaricato di raccogliere le decisioni. |
| Per ogni flusso, chi decide finalità e mezzi essenziali, chi opera su istruzioni e chi riceve i dati per proprie finalità? | Banco e OPT coinvolte | Mappa per flusso approvata, istruzioni e accordi applicabili. |
| Quale fonte giustifica ogni base, quali campi chiede effettivamente il Ministero e quali campi della scheda sono obbligatori? | Titolare con referente privacy e responsabile della rendicontazione | Riferimenti a norma, mandato o rapporto applicabile, tracciato ministeriale e decisione campo per campo. |
| Chi informa anche chi non accede a PICUS, da dove provengono i dati e qual è il contatto per istanze e incidenti? | Titolare o contitolari per il flusso, con il DPO ove nominato | Fonte verificata, canale, tempi, versione dell'informativa e referenti. |
| Dove girano app, database, backup e relay, con quali fornitori, e quanto durano i dati per finalità? | Banco, referente tecnico e referente privacy | Scheda fornitori, accordi applicabili, verifica trasferimenti e durate o criteri della #173. |
| Chi approva la procedura per le violazioni e qual è l'esito motivato sulla DPIA? | Titolare con referenti tecnici e DPO ove nominato | Procedura approvata, esercitazione sintetica ed esito datato della valutazione. |

Il team registra le risposte nel [log delle domande aperte](../requirements/06-open-questions-log.md) con data, interlocutore, fonte, decisione e responsabile del seguito. Le risposte alimentano la versione definitiva di `/privacy`, la tabella delle durate e le attività tecniche. La #171 resta da completare finché le relative decisioni e la documentazione richiesta sono in sospeso. [#171](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/171) · [#172](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/172) · [#173](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/173) · [#175](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/175)

## Minimizzazione dei dati (#174)

Decisioni del 08/12/2026 sulla [#174](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/174). Restano da confermare con il committente in OQ-06, come indicato sotto.

**Scopo di ogni campo della scheda trimestrale.** I campi seguono il modulo ufficiale «Scheda operatore 1.xlsx» (#221). Se il committente toglie un campo dal modulo, il campo si toglie anche da PICUS.

| Campo | Scopo | Dove finisce |
| --- | --- | --- |
| Nome, cognome | Identificare l'operatore nella rendicontazione al Ministero | Scheda, riepilogo e CSV del Banco |
| Codice fiscale | Identificare l'operatore sul portale. Da qui si ricavano data e luogo di nascita | Scheda e dettaglio per il Banco. Non nel CSV finché il tracciato del portale non è confermato |
| Data e luogo di nascita | Chiesti dal modulo ministeriale. Non si chiedono e non si salvano: PICUS li ricava dal codice fiscale quando prepara le pagine della scheda | Pagine della scheda. Non nel CSV finché il tracciato del portale non è confermato |
| Tipologia di operatore, contratto, livello, costo orario, ore | Rendicontare il costo del personale finanziato | Scheda, riepilogo e CSV |
| Nuclei, destinatari, accessi diretti, conteggi per categoria | Rendicontare le attività con soli numeri aggregati (QS-03) | Scheda, riepilogo e CSV |
| Nodi e note sulla rete dei servizi | Descrivere i raccordi attivati | Solo scheda |
| Dichiarazione e firma | Attestare l'invio da parte dell'operatore | Solo scheda |

**Luogo di nascita.** PICUS usa gli elenchi Istat SITUAS dei comuni attivi e dei comuni soppressi, scaricati l'08/12/2026 (`geo/codici-catastali.csv`, 10.325 codici: 7.894 attivi e 2.431 soppressi). Fonte, licenza CC BY 4.0, trasformazioni e modo di aggiornarlo sono in [`codici-catastali.FONTE.md`](../../src/main/resources/geo/codici-catastali.FONTE.md). Esempi:
- comune attivo: «Napoli (NA)», anche quelli nati da fusioni recenti come Castegnero Nanto (M439);
- comune soppresso, che resta nel codice fiscale di chi è nato prima: «Nanto (VI), comune soppresso nel 2026»;
- nati all'estero: «Stato estero (Z404)»;
- codice non in elenco: «Codice catastale X999».

**Data di nascita.** All'invio il codice fiscale deve avere il carattere di controllo corretto e una data esistente. L'anno ha due cifre, quindi il secolo si sceglie così:
- il riferimento è la fine del trimestre della scheda, che non cambia: la stessa scheda riletta in giorni diversi dà sempre la stessa data (prima si usava la data di oggi, e una scheda poteva cambiare secolo da un giorno all'altro);
- vale il secolo che dà un'età tra 16 (età minima per lavorare) e 100 anni a quel riferimento. La finestra è più corta di un secolo, quindi al più un secolo va bene e non ci sono casi ambigui;
- se nessun secolo va bene, la scheda non si può inviare e l'operatore deve controllare il codice fiscale. Così nessun caso dubbio arriva alle pagine del Banco.

**Schede inviate prima della #174.** Allora l’invio controllava solo il formato del codice fiscale, non il carattere di controllo. Da un codice con il carattere di controllo sbagliato non si ricava niente, perché anche la data o il luogo potrebbero essere sbagliati. Le pagine di dettaglio mostrano invece che il codice va verificato: il Banco può rettificarlo dal dettaglio della scheda, l’operatore lo segnala al Banco. Il reinvio identico di una di queste schede resta idempotente e risponde «già inviata»: le regole nuove valgono solo per il passaggio da bozza a inviata, e le modifiche a una scheda inviata restano rifiutate.

I dati di nascita si calcolano nel livello `application` e arrivano già pronti nei DTO di dettaglio (`OperatorQuarterlySheetView`, `BancoOperatorSheetDetailView`): i template li formattano soltanto.

**Conteggi piccoli negli aggregati: comportamento provvisorio.** Per la demo riepilogo e CSV mostrano i valori esatti anche sotto 3, senza soglia. Non è una decisione chiusa: dipende da quali valori chiede il portale, che la #166 e OQ-15 lasciano da confermare. Il modulo della #221 documenta i campi della scheda, non la granularità del portale.

Perché per ora i valori esatti:
- se il portale vuole i valori della scheda, un valore mascherato costringerebbe il Banco ad aprire ogni scheda e a ricopiarlo a mano;
- riepilogo e CSV li vede solo l'Operatore del Banco, che ha già accesso alle singole schede, e i conteggi non contengono dati identificativi (QS-03).

**Rischio di reidentificazione.** Un conteggio piccolo, per esempio 1 in «Senza dimora» o «Persone con disabilità» per una sola OPT in un trimestre, insieme a ciò che si sa del territorio può far risalire alla persona. Il rischio c'è:
- **nella consultazione:** la pagina del riepilogo mostra il conteggio a chi la apre;
- **nell'export:** il CSV può uscire da PICUS ed essere letto da chi non ha accesso alle schede.

Per ridurlo, la pagina del riepilogo mostra accanto ai download un avviso (`conteggi-piccoli-privacy`, verificato da `QuarterlySummaryFlowTests`). L'avviso dice che i valori esatti sono provvisori, che i conteggi piccoli possono identificare e che i file vanno custoditi come le schede e non inoltrati. Il CSV non ha righe di avviso, perché il Banco lo usa per copiare i valori sul portale e una riga in più ne romperebbe le colonne.

**Per chiudere il criterio della #174** serve una di queste due cose:
- la conferma scritta del committente che il portale vuole i valori esatti, da riportare in OQ-06;
- oppure una soglia concordata (per esempio «< 3» al posto del numero) applicata a riepilogo ed export, con i suoi test.

**Testi liberi.**
- `/opt/requests/new` avvisa di non inserire dati degli assistiti, come prima.
- Le note sulla rete dei servizi della scheda e la composizione delle comunicazioni hanno ora lo stesso avviso. Per le comunicazioni l'avviso copre anche gli allegati, che PICUS non legge.
- Le note delle richieste bloccano anche gli indirizzi email (`EmailAddressDetector`), come già le note della scheda. Un dominio internazionalizzato è riconosciuto in tutte le forme equivalenti: Unicode (`caffè`, `col·legi`), Punycode (`xn--…`), caratteri a larghezza piena e punti ideografici, grazie alla normalizzazione NFKC e ai caratteri contestuali IDNA 2008 (RFC 5892). La parte locale ammette tutti i simboli `atext` senza virgolette di RFC 5322 (3.2.3), per esempio `contatto!@example.org` e `contatto=@example.org`. È riconosciuta anche la parte locale tra virgolette (RFC 5322, 3.4.1), per esempio `"nome cognome"@example.org`, mentre il normale testo tra virgolette resta ammesso. Al posto del dominio è riconosciuto anche un indirizzo IP letterale (`nome@[192.0.2.1]`, `nome@[IPv6:2001:db8::1]`, RFC 5321). Il dominio finisce alla prima etichetta di sole lettere dopo la prima, quindi un indirizzo resta riconosciuto anche se lo segue un punto di fine frase e del testo senza spazio.
- Perimetro del filtro email: gli indirizzi scritti come si consegnano a un server di posta (grammatica `Mailbox` di RFC 5321 con le estensioni UTF-8 di RFC 6531). Scelte volute, per non bloccare testo normale: il dominio DNS deve finire con un'etichetta di almeno due lettere o in Punycode, come tutti i domini di primo livello pubblici (`mario@localhost`, `ore 10@sede` e `a@b.c` passano); non si riconoscono i commenti di RFC 5322 (`nome(commento)@example.org`) né gli indirizzi scritti per non essere riconosciuti (per esteso, con spazi attorno alla `@`, in codifica URL). Questi casi restano affidati all'avviso, come i nomi.
- Nomi, indirizzi postali e dati sanitari non si riconoscono in automatico: restano affidati all'avviso.

**Conferme di lettura e log.** Servono solo come prova di consegna delle comunicazioni (US-14) e per la sicurezza dell'applicazione. Non si usano per valutare gli operatori né per controllarne a distanza l'attività (art. 4 della L. 300/1970). L'informativa `/privacy` lo dice nella sezione sulle finalità. Un eventuale uso diverso richiederebbe le procedure dell'art. 4 e una nuova valutazione.

**Da confermare con il committente (OQ-06, OQ-15).**
- I campi del modulo e la conferma che il portale vuole i valori esatti per categoria.
- Il tracciato del portale: se chiede codice fiscale, data e luogo di nascita, si aggiungono al CSV degli operatori, ricavati dal codice fiscale con le regole sopra. Finché manca la conferma restano fuori.

Fino ad allora la #174 resta aperta solo per queste conferme.

## HTTPS e limiti contro le richieste abusive (#157)

Nell'esercizio PICUS risponde solo in HTTPS (`PICUS_REQUIRE_HTTPS=true`): le richieste HTTP vengono rimandate a HTTPS, con HSTS e cookie di sessione `Secure`. Credenziali, schede e note non viaggiano in chiaro (QS-01). Il TLS si termina in Spring Boot oppure in un reverse proxy sullo stesso host e gestito dal team; un servizio esterno che termina il TLS vedrebbe i dati in chiaro e andrebbe valutato come responsabile del trattamento (ADR-013 §6, proposta).

Il blocco dopo 5 accessi falliti per username e IP e il limite di 300 richieste al minuto per IP usano l'indirizzo IP e lo username solo in memoria e non li scrivono nei log. Finito il blocco o la finestra (valori predefiniti: 15 minuti per i login, 1 minuto per le richieste), la pulizia periodica `ExpiredLimitsCleanup` li toglie dalla memoria al primo passaggio utile, anche se non tornano più e la mappa non è piena. Ogni passaggio è pianificato 60 secondi dopo la fine del precedente (`fixedDelay`): una voce scaduta resta quindi in memoria circa un minuto più la durata del passaggio. Il minuto è il ritardo configurato tra i giri, non un massimo garantito. Il log registra solo che il blocco o il limite è scattato, con l'ID di correlazione e senza il percorso della richiesta. Le soglie e i dettagli sono in [05-matrice-ruolo-funzione.md](../sviluppo/05-matrice-ruolo-funzione.md).

## Hardening tecnico di sessione, header HTTP, log e cifratura at-rest (#176)

Per preparare la base tecnica a un eventuale esercizio con dati reali (mantenendo invariata l'esecuzione locale su H2), sono state implementate e verificate le seguenti misure di sicurezza trasversali:

1. **Hardening della sessione HTTP (`application.yml`, `SecurityConfiguration`):**
   - Tracciamento esclusivamente tramite cookie (`server.servlet.session.tracking-modes: cookie`), evitando l'esposizione di `jsessionid` negli URL o nei log di accesso.
   - Cookie di sessione configurato con `HttpOnly=true`, `SameSite=Lax`, timeout di inattività di `30m` (configurabile tramite `PICUS_SESSION_TIMEOUT`) e flag `Secure`. Con `PICUS_REQUIRE_HTTPS=true` il flag `Secure` è attivo in automatico, e `PICUS_SESSION_COOKIE_SECURE` resta per una scelta esplicita (#157).
   - Rotazione automatica dell'identificativo di sessione all'autenticazione (`changeSessionId()`) per prevenire attacchi di *Session Fixation* e limite massimo di 2 sessioni concorrenti per utente (`maximumSessions(2)` con `HttpSessionEventPublisher`).

2. **Header HTTP di sicurezza (`SecurityConfiguration`):**
   - `Content-Security-Policy`: `default-src 'self'; script-src 'self'; style-src 'self'; img-src 'self' data:; font-src 'self'; object-src 'none'; base-uri 'self'; form-action 'self'; frame-ancestors 'none'` (nessuno script o stile inline nei template Thymeleaf).
   - `X-Frame-Options: DENY`, `X-Content-Type-Options: nosniff`, `Referrer-Policy: strict-origin-when-cross-origin` e `Permissions-Policy: camera=(), microphone=(), geolocation=(), payment=(), usb=()`.

3. **Mascheramento dati sensibili e protezione da log injection (`MaskingMessageConverter`, `logback-spring.xml`):**
   - Tutti i messaggi emessi su console e file rotativi vengono filtrati dai converter Logback `%maskedMsg` e `%maskedEx`, che oscurano automaticamente (anche negli stack trace) Codici Fiscali (`[CF_OSCURATO]`), indirizzi email (`m***@dominio`), token/credenziali/cookie (`[OSCURATO]`) e neutralizza caratteri `CR`/`LF` per impedire *log injection*.

4. **Cifratura at-rest dei campi anagrafici sensibili (`SensitiveStringConverter`):**
   - I campi anagrafici e di firma delle schede trimestrali (`OperatorQuarterlySheet`: `first_name`, `last_name`, `tax_code`, `signature_name`) e il recapito telefonico del profilo operatore (`OperatorProfile`: `phone`) sono cifrati a livello applicativo con algoritmo autenticato **AES-256-GCM** e IV casuale da 96 bit per ogni scrittura (prefisso `enc:v1:`).
   - La chiave simmetrica è configurabile tramite `PICUS_DATA_ENCRYPTION_KEY`; impostando `PICUS_REQUIRE_CONFIGURED_ENCRYPTION_KEY=true` l'applicazione blocca l'avvio se non viene fornita una chiave esplicita diversa da quella demo.

[Issue #176](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/176)
  - Il campo contabile `hourly_gross_cost` (`DECIMAL(10,2)`) resta in chiaro per preservare la precisione decimale e i calcoli aggregati, non essendo direttamente identificativo una volta cifrati i campi anagrafici.
