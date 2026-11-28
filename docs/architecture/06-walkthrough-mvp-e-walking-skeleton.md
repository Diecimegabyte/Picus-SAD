# Walkthrough dell'MVP, analisi degli scenari e walking skeleton

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente (flusso MVP, walkthrough, walking skeleton), [07-mvp.md](../requirements/07-mvp.md), [QS-01](../quality-scenarios/QS-01-isolamento-dati.md), [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md), [03-module-view.md](03-module-view.md).

Il documento ha tre parti: il walkthrough del flusso MVP sugli elementi dell'architettura, l'analisi dei due scenari di qualità scelti (QS-01 e QS-03) e la **specifica** del walking skeleton. Lo skeleton non è ancora stato implementato: qui c'è solo l'input per gli sviluppatori, senza codice.

## 1. Walkthrough del flusso MVP

Il flusso (**Fonte**, slide) ha cinque passi: l'OPT richiedente invia una richiesta al Banco (US-07, "Invio richiesta (OPT richiedente → Banco)"), il Banco la esamina, il Banco la inoltra a un erogatore (US-09, "Inoltro all'erogatore: proposta sequenziale e rifiuti"), lo stato si aggiorna, l'OPT richiedente vede l'esito. Copre un ciclo di vita completo e attraversa i confini principali.

La tabella parte dal walkthrough delle slide (colonna 2). Il collegamento con le storie e con i metodi è una **Proposta**.

| Passo | Elementi principali (slide) | Storie | Dettaglio (Proposta) |
| --- | --- | --- | --- |
| Submit request | `requests.web`, `requests.application`, `requests.domain` | US-07 | `RequestController`, `RequestService.submitRequest`, `ServiceRequest` (stato *Inviata*) |
| Verify organization | `organizations.api` | US-07, US-03 | `OrganizationQueryService`; l'OPT richiedente viene dall'utente autenticato (`identity.api`) |
| Select support measure | `catalog.api` | US-07 | `CatalogQueryService`; misura scelta dal catalogo precaricato |
| Persist request | Repository di dominio e adattatore JPA | US-07 | `ServiceRequestRepository`, `JpaServiceRequestRepository` |
| Review (presa in carico) | `requests.application` | US-23 | `RequestService.takeCharge`: *Inviata* in *In lavorazione* |
| Assign provider | `requests.application` e `providers.api` | US-09 | Il Banco sceglie a mano da un elenco (`ProviderQueryService`) l'erogatore (OPT erogatrice, operatore o Centro PICUS) e gli inoltra la richiesta con `proposeToProvider`; poi `recordAcceptance` (*Accettata*) o `rejectRequest` (*Rifiutata*) |
| Show outcome | Controller Spring MVC e vista Thymeleaf | US-11 | Pagina dell’OPT richiedente con stato, motivazione finale se rifiutata e notifica interna dell’esito, persistita nella stessa transazione ([ADR-006](../adr/ADR-006-notifiche-esito-in-requests.md), proposta) |

Abilitanti: l'accesso con credenziali e i quattro ruoli (US-02, US-03) valgono per tutti i passi, vedi [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md).

Rischi del walkthrough, dai documenti dei requisiti: il candidato di tipo 3 non ha account (OQ-01), quindi nell'ipotesi attuale risponde tramite il Banco, che registra l'esito; il PDF 01 si aspetta anche la conferma di un appuntamento (C7, OQ-17) e propone altri stati (C8, OQ-19). Sono questioni aperte che toccano lo stesso flusso, non un cambio di architettura.

## 2. Analisi di QS-01: isolamento dei dati tra OPT

**Scenario** (**Fonte**, [QS-01](../quality-scenarios/QS-01-isolamento-dati.md)): un utente dell'OPT Alpha chiede direttamente l'identificativo di una pratica dell'OPT Beta. Risposta attesa: accesso rifiutato e tentativo nel log di sicurezza. Misura: 0 accessi a dati di altre OPT nella suite di test.

Analisi (**Proposta**, a tavolino):

| Aspetto | Come lo coprono gli elementi | Dove |
| --- | --- | --- |
| Identità dell'utente | Autenticazione con Spring Security. L'utente corrente e la sua organizzazione sono forniti da `identity.api` | `identity`, [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md) |
| Accesso per ruolo | Regole sugli URL per ruolo: le pagine del Banco non sono raggiungibili da un'OPT | Configurazione di sicurezza, `web` |
| Filtro per organizzazione | L'identificativo dell'OPT per le richieste viene sempre dall'utente autenticato, mai da un parametro del client. Le consultazioni passano per `RequestService`, che cerca per identificativo **e** organizzazione | `requests.application`, `ServiceRequestRepository` |
| Rifiuto e log | Se la pratica non appartiene all'organizzazione, la risposta è la stessa di una pratica inesistente (nessuna informazione trapela) e il tentativo viene registrato | `requests.application`, perimetro del log nell'architecture backlog |
| Accesso da altri moduli | `RequestQueryService` (api) applica lo stesso filtro. Nessun modulo legge le tabelle di `requests` | Regole 4 e 5 delle dependency rules |

Verifica prevista: la matrice di test di QS-01, con due OPT, un operatore e un utente Banco, su dati sintetici.

Rischi e punti aperti: il filtro è codice nostro, quindi un controllo dimenticato in una nuova consultazione è l'errore tipico. Mitigazioni proposte: un solo punto di accesso ai dati delle richieste nel livello application, test per ogni funzione che prende un identificativo, test di architettura sulle dependency rules. Le regole di autorizzazione dettagliate e il perimetro dell'audit sono nell'[architecture backlog](07-architecture-backlog.md).

## 3. Analisi di QS-03: nessun dato identificativo degli assistiti

**Scenario** (**Fonte**, [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md)): l'operatore inserisce per errore un codice fiscale, un nome o un indirizzo nel campo note. Risposta attesa: il form non ha campi strutturati identificativi, i formati riconoscibili con certezza (il codice fiscale) bloccano l'invio con un avviso, l'operatore è sempre avvertito. Misura: 0 campi identificativi nel modello dati, 100% dei codici fiscali validi di test bloccati. Nomi e indirizzi nel testo libero non sono rilevabili in modo affidabile: il limite è dichiarato.

Analisi (**Proposta**, a tavolino):

| Aspetto | Come lo coprono gli elementi | Dove |
| --- | --- | --- |
| Minimizzazione | `ServiceRequest` ha solo: identificativo, id dell'OPT, id della misura, tipo di destinatario (singolo o nucleo), nota, stato, data di creazione e, se rifiutata, motivazione. Nessun campo per nome, cognome, codice fiscale o indirizzo | `requests.domain` |
| Regola sul testo libero | La nota è un value object (`RequestNote`) che rifiuta qualsiasi testo contenente una sequenza compatibile con il formato del codice fiscale italiano (anche con carattere di controllo errato o omocodia, [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md)). È una regola di business, quindi sta nel dominio e vale per ogni ingresso, non solo per il form | `requests.domain`, `shared.domain` || Validazione e avviso | Il form mostra l'avviso di non inserire dati personali. Gli errori di validazione tornano all'utente senza ripetere il testo in log | `requests.web` |
| Persistenza | Nessuna colonna identificativa. Lo schema è verificabile nei test | `requests.infrastructure` |
| Log e audit | Il contenuto della nota non va scritto nei log applicativi (**Proposta**) | trasversale |

Limiti dichiarati: la regola riconosce il codice fiscale e non nomi o indirizzi. La protezione di questi si basa su avviso e minimizzazione. Verifica prevista: controllo del modello dati e prova con codici fiscali validi e non validi nel campo note.

## 4. Specifica del walking skeleton

Fonte (slide): un minimo di richiesta deve attraversare ogni elemento architetturale principale e restituire un risultato visibile. Pagina web, controller, caso d'uso, regola di dominio, persistenza. Lo skeleton è stretto: un happy path, validazione di base, una entità persistente. Tutto ciò che segue, in termini di classi, pagine e dettagli, è una **Proposta** del team, scritta come input per gli sviluppatori. Non c'è codice nella repository per questo passo.

### 4.1 Happy path

1. Un utente con ruolo Operatore OPT (OPT richiedente), già autenticato (nello skeleton può essere un utente di prova fisso), apre la pagina di nuova richiesta.
2. Sceglie una misura, il tipo di destinatario (singolo o nucleo) e scrive una nota.
3. Invia il form. La richiesta supera la validazione, viene salvata con stato *Inviata* e un identificativo univoco.
4. Il sistema porta l'utente a una pagina di dettaglio che mostra identificativo, misura, tipo di destinatario, nota e stato *Inviata*.

Risultato visibile: la pagina di dettaglio, con i dati letti dal database dopo il salvataggio.

### 4.2 Validazione di base

* misura e tipo di destinatario obbligatori;
* nota obbligatoria e con una lunghezza massima (valore da fissare in Sprint, **Proposta**);
* la nota non può contenere un codice fiscale valido (regola di dominio, QS-03): l'invio è bloccato con un avviso;
* avviso permanente di non inserire dati personali dell'assistito.

### 4.3 Semplificazioni ammesse nello skeleton

* l'OPT richiedente e la misura non arrivano da `organizations.api` e `catalog.api` ma da valori fissi o da un elenco fisso di misure (un'implementazione provvisoria nel modulo `requests`, da sostituire). La struttura dei package resta quella definitiva;
* ogni pagina richiede il login con utenti di prova in memoria, uno per ruolo, solo per la demo locale ([ADR-005](../adr/ADR-005-approccio-di-autenticazione.md), decisione del PO del 13/11, da validare con il gruppo). Account reali (US-02) e isolamento completo (US-03) sono storie successive;
* nessun ruolo diverso da Operatore OPT nel flusso dello skeleton;
* nessuna transizione di stato oltre alla creazione.

### 4.4 Classi e pagine attese

Package base `picus.requests`.

| Package | Elementi attesi | Responsabilità |
| --- | --- | --- |
| `web` | `RequestController`, `SubmitRequestForm` | Mostra il form, valida l'input, chiama `RequestService`, reindirizza al dettaglio |
| `application` | `RequestService` (`submitRequest`, una lettura per identificativo), `SubmitRequestCommand`, `RequestQueryServiceImpl` | Caso d'uso e transazione |
| `domain` | `ServiceRequest`, `RequestStatus` (con i quattro valori `INVIATA`, `IN_LAVORAZIONE`, `ACCETTATA`, `RIFIUTATA`), `RecipientType`, `RequestNote`, `ServiceRequestRepository` | Entità, enumerazioni, regola sulla nota, interfaccia di repository |
| `infrastructure` | `JpaServiceRequestRepository` | Implementa `ServiceRequestRepository` con Spring Data JPA |
| `api` | `RequestQueryService`, `RequestView` | Contratto verso gli altri moduli: dichiarato e implementato nello skeleton per fissare il pattern, senza ancora altri utilizzatori |

Pagine Thymeleaf (cartella `templates/requests/`):

| Pagina | Contenuto |
| --- | --- |
| `new.html` | Form di nuova richiesta: misura, tipo di destinatario, nota, avviso sui dati personali, messaggi di errore |
| `detail.html` | Dettaglio della richiesta inviata con identificativo e stato |

Entità persistente: `ServiceRequest`, unica tabella dello skeleton.

| Campo | Note |
| --- | --- |
| identificativo | UUID. Fa da identificativo di pratica (US-07 criterio 3). Un formato leggibile è da decidere |
| id dell'OPT | UUID. Riferimento per identificativo, non entità di un altro modulo |
| id della misura | UUID, come sopra |
| tipo di destinatario | singolo o nucleo (`RecipientType`) |
| nota | testo, regola di `RequestNote` |
| stato | `RequestStatus`, sempre `INVIATA` nello skeleton |
| data di creazione | istante di invio |

Il modello non ha alcun campo identificativo dell'assistito (QS-03).

### 4.5 Lavoro di configurazione

La configurazione è già nella base tecnica (issue #44): `pom.xml` contiene gli starter per Thymeleaf, Spring Data JPA e la validazione, il driver H2 e ArchUnit per i test di architettura. Il database è H2 in memoria in sviluppo e nei test, con PostgreSQL come scelta per la produzione (vedi [ADR-004](../adr/ADR-004-strategia-di-persistenza.md)). Spring Security si aggiunge quando si introduce US-02 (vedi [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md)). I package dei moduli e i contratti API esistono già (vedi [09-api-dei-moduli.md](09-api-dei-moduli.md)); la guida operativa per chi scrive il flusso è in [docs/sviluppo](../sviluppo/README.md).

### 4.6 Criterio di completamento

Lo skeleton è completo quando, sulla repository:

1. l'applicazione parte e la pagina `new.html` è raggiungibile;
2. un invio valido salva una riga di `ServiceRequest` con stato *Inviata* e porta a `detail.html`, che mostra i dati letti dal database;
3. un invio con dati mancanti o con un codice fiscale valido nella nota non salva nulla e mostra un avviso;
4. la catena rispetta le dependency rules: `RequestController` chiama solo `RequestService`, `RequestService` usa `ServiceRequestRepository`, `JpaServiceRequestRepository` sta in `infrastructure`;
5. un test automatico copre almeno l'happy path e il rifiuto del codice fiscale, e la build (`mvn verify`) passa;
6. le classi sono nei package della tabella 4.4, senza dipendenze di `domain` da Spring MVC.

Fuori dallo skeleton: account a database (US-02), matrice completa dei ruoli, altre transizioni di stato, scelta dell'erogatore, uso reale delle API degli altri moduli.

## Verifica del ramo MVP al 14/11/2026

La [guida end-to-end](../sviluppo/10-verifica-end-to-end-mvp.md) documenta i percorsi automatici con login reale, due OPT e notifica finale, insieme ai limiti e al copione manuale ancora da provare. La misura usa ancora un riferimento demo; la presa in carico FIFO è ora imposta e verificata sui due database, come descritto nella [guida US-23](../sviluppo/11-us-23-coda-fifo.md). Questa evidenza non dichiara chiusi #45, US-23 o le revisioni del gruppo, né aggiorna implicitamente il perimetro dei cinque moduli.

La selezione della misura usa ora il catalogo persistente (US-04) anziché il riferimento demo provvisorio;   i candidati con account (OPT erogatrice e Operatore pagato dal Banco) rispondono direttamente dalle proprie aree (/opt/proposals e /operatore/proposals);   il login smista direttamente ogni ruolo nella rispettiva area operativa.   