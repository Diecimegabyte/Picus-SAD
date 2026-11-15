# Guida al walking skeleton (issue #45)

> **Nota del 14/11/2026:** questa guida conserva i passi di costruzione della prima baseline. Il percorso attuale con login, due OPT, proposte e notifiche è nella [verifica end-to-end MVP](10-verifica-end-to-end-mvp.md), con evidenze e limiti aperti. L'elenco finale delle funzionalità rimandate va letto nel contesto della baseline iniziale.

> **Versione 0.1 dell'11/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [06-walkthrough-mvp-e-walking-skeleton.md](../architecture/06-walkthrough-mvp-e-walking-skeleton.md) §4 (specifica), [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md), [01-ambiente-e-comandi.md](01-ambiente-e-comandi.md), [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md), [CONTRIBUTING.md](../../CONTRIBUTING.md).

Questa guida ti porta, passo per passo, al primo flusso end-to-end di PICUS, il **walking skeleton**. Lo skeleton è stretto: un solo percorso, con validazione di base e una sola entità salvata. Il suo scopo è far passare una richiesta da ogni elemento dell'architettura (pagina, controller, servizio, dominio, persistenza) e mostrare un risultato.

Prima di iniziare, leggi [01-ambiente-e-comandi.md](01-ambiente-e-comandi.md) e [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md). La specifica è nel documento 06, §4.

**Come leggere i nomi.** Classi e package sono quelli della specifica (06 §4.4). Dove la specifica non fissa un nome, una firma o un valore, questa guida scrive **da decidere**: la scelta va fatta nella PR e segnalata al gruppo. Non inventare nomi nuovi senza averne parlato.

## 1. Il flusso in breve

Dalla specifica (06 §4.1), il flusso è:

1. un utente con ruolo Operatore OPT, già autenticato, apre la pagina di nuova richiesta;
2. sceglie una misura, il tipo di destinatario (singolo o nucleo) e scrive una nota;
3. invia il form: la richiesta viene validata, salvata con stato *Inviata* e un identificativo univoco;
4. il sistema porta l'utente alla pagina di dettaglio, che mostra identificativo, misura, tipo di destinatario, nota e stato *Inviata*.

Il risultato visibile è la pagina di dettaglio, con i dati letti dal database dopo il salvataggio.

La validazione di base (06 §4.2):

- misura e tipo di destinatario obbligatori;
- nota obbligatoria, con una lunghezza massima (valore **da decidere**);
- la nota non può contenere un codice fiscale valido: l'invio è bloccato con un avviso (QS-03);
- un avviso permanente ricorda di non inserire dati personali dell'assistito (testo **da decidere**).

### Le semplificazioni ammesse

La specifica (06 §4.3) dice:

> l'OPT richiedente e la misura non arrivano da `organizations.api` e `catalog.api` ma da valori fissi o da un elenco fisso di misure (un'implementazione provvisoria nel modulo `requests`, da sostituire). La struttura dei package resta quella definitiva;

Inoltre: nessun ruolo diverso da Operatore OPT, nessun login reale, nessuna transizione di stato oltre alla creazione.

### Le API degli altri moduli

Il flusso usa tre contratti (09 §3 e 06 §1):

| Contratto | A che cosa serve nel flusso |
| --- | --- |
| `IdentityQueryService` | Utente corrente, con l'organizzazione di appartenenza |
| `OrganizationQueryService` | Verifica dell'OPT richiedente |
| `CatalogQueryService` | Elenco e verifica della misura |

Nessuno dei tre ha ancora un'implementazione. Quindi lo skeleton li sostituisce con valori fissi, come dice la specifica (06 §4.3, citata sopra). La specifica non nomina `identity.api` in quel punto: l'utente di prova fisso viene dal punto 1 del flusso (06 §4.1, «nello skeleton può essere un utente di prova fisso»). È un'interpretazione da confermare.

Regola di sicurezza: anche con valori fissi, l'identificativo dell'OPT **non viene mai dal form o da un parametro della richiesta** (06 §2, QS-01). Il form non ha un campo per l'organizzazione.

### Dati di prova

Per le prove usa dati inventati. Non inserire mai dati reali di persone, neppure nella nota di prova (QS-03, CONTRIBUTING).

## 2. I passi

I passi sono sette, nell'ordine della issue #45. Il passo 1 non scrive codice. I passi 2–5 scrivono codice e test. Il passo 6 è una prova manuale. Il passo 7 apre la PR.

### Passo 1: branch e issue

**Obiettivo.** Lavorare su un branch breve creato da `main`, collegato alla issue #45.

**File da creare.** Nessuno.

**Come fare.**

```bash
git switch main
git pull
git switch -c feature/walking-skeleton
```

Il nome del branch è un esempio: CONTRIBUTING chiede un nome descrittivo. Nei commit usa il riferimento alla issue, per esempio `Aggiunge RequestStatus e ServiceRequest (#45)`.

**Test da scrivere prima.** Nessuno.

**Fatto quando.** Sei su un branch nuovo creato da `main` aggiornato, e la issue #45 è assegnata a te.

### Passo 2: dominio

**Obiettivo.** Creare le classi del dominio di `requests`, con le regole di creazione della richiesta e della nota.

**File da creare.** Il percorso base è `src/main/java/picus/requests/domain/`.

| File | Contenuto (06 §4.4 e §4.2) |
| --- | --- |
| `RequestStatus.java` | Enumerazione con quattro valori: `INVIATA`, `IN_LAVORAZIONE`, `ACCETTATA`, `RIFIUTATA`. Lo skeleton usa solo `INVIATA`. |
| `RecipientType.java` | Enumerazione: singolo o nucleo. Nomi dei valori: **da decidere**. |
| `RequestNote.java` | Value object: un testo che non può contenere un codice fiscale valido (QS-03) e rispetta la lunghezza massima. Lunghezza massima e regola di riconoscimento del codice fiscale: **da decidere**. |
| `ServiceRequest.java` | Entità con i campi della tabella seguente. |

Campi di `ServiceRequest` (06 §4.4). I nomi proposti riprendono quelli di `RequestView`, e vanno confermati:

| Campo (06 §4.4) | Tipo proposto | Nota |
| --- | --- | --- |
| identificativo | `UUID` (nome proposto: `id`) | Fa da identificativo di pratica. Un formato leggibile: **da decidere**. |
| id dell'OPT | `UUID` (`requestingOrganizationId`) | Riferimento per identificativo, non entità di `organizations`. |
| id della misura | `UUID` (`measureId`) | Riferimento per identificativo, non entità di `catalog`. |
| tipo di destinatario | `RecipientType` (`recipientType`) | |
| nota | `RequestNote` (`note`) | |
| stato | `RequestStatus` (`state`) | Sempre `INVIATA` nello skeleton. |
| data di creazione | `Instant` (`submittedAt`) | Istante di invio. |

Il modello non ha alcun campo per nome, cognome, codice fiscale o indirizzo (QS-03).

**Nota sulla persistenza.** ADR-004 (Conseguenze) dice che il mapping JPA non deve far entrare dettagli tecnici nelle entità. Se annotare `ServiceRequest` con le annotazioni JPA o separare un modello di persistenza è **da decidere** con il gruppo. Le annotazioni `jakarta.persistence` nel dominio sono ammesse.

**Test da scrivere prima.** Due classi di test, nome da confermare: `ServiceRequestTests` e `RequestNoteTests`, nella cartella `src/test/java/picus/requests/domain/`.

`ServiceRequestTests`:

- una richiesta appena creata ha stato `INVIATA`;
- due richieste create separatamente hanno identificativi diversi;
- una richiesta senza misura o senza tipo di destinatario non può essere creata. Il comportamento (eccezione o errore) è **da decidere**.

`RequestNoteTests`:

- una nota normale viene accettata;
- una nota che contiene un codice fiscale valido viene rifiutata (criterio 3 e 5 della specifica);
- una nota vuota viene rifiutata, se la regola sta nel dominio (**da decidere** se nel dominio o nel form);
- una nota più lunga del massimo viene rifiutata, quando il massimo è deciso.

**Comando.**

```bash
mvn -Dtest=ServiceRequestTests,RequestNoteTests test
```

Prima di scrivere le classi il comando non compila: è atteso.

**Fatto quando.** I test del passo passano, e `mvn verify` passa. Il test di architettura sul dominio (nessuna dipendenza verso altri livelli né verso Spring MVC) è verde.

### Passo 3: repository e persistenza

**Obiettivo.** Salvare una richiesta nel database e rileggerla.

**File da creare.**

| File | Contenuto (06 §4.4) |
| --- | --- |
| `src/main/java/picus/requests/domain/ServiceRequestRepository.java` | Interfaccia del repository. Metodi: **da decidere**. Il minimo è salvare una richiesta e leggerla per identificativo; nomi suggeriti `save` e `findById`. |
| `src/main/java/picus/requests/infrastructure/JpaServiceRequestRepository.java` | Implementa `ServiceRequestRepository` con Spring Data JPA. |

La configurazione di H2 e JPA è già nel progetto (`src/main/resources/application.yml`). Non serve aggiungere dipendenze: `pom.xml` contiene già gli starter JPA e H2.

**Test da scrivere prima.** `JpaServiceRequestRepositoryTests`, nome da confermare, nella cartella `src/test/java/picus/requests/infrastructure/`. Il database è H2 in memoria. Il modo di attivare il test di persistenza è **da decidere** con il gruppo.

- una richiesta salvata può essere riletta con gli stessi valori (identificativo, misura, tipo di destinatario, nota, stato, data);
- la lettura di un identificativo che non esiste produce un risultato vuoto, non `null`. Il contratto è **da decidere** per il repository;
- lo schema della tabella non ha colonne per nome, cognome, codice fiscale o indirizzo (QS-03: la specifica dice che lo schema è verificabile nei test).

**Comando.**

```bash
mvn -Dtest=JpaServiceRequestRepositoryTests test
```

**Fatto quando.** Il test passa. `ProductionArchitectureTests` passa: `infrastructure` non dipende da `web` né da `application`.

### Passo 4: servizio applicativo

**Obiettivo.** Il caso d'uso `submitRequest` crea la richiesta con stato *Inviata*, la salva e restituisce il suo identificativo. Una lettura per identificativo serve alla pagina di dettaglio.

**File da creare.** Il percorso base è `src/main/java/picus/requests/application/`.

| File | Contenuto (06 §4.4) |
| --- | --- |
| `RequestService.java` | Servizio con `submitRequest` e una lettura per identificativo. Nomi e firme, tipo di ritorno e nome del metodo di lettura: **da decidere**. Il parametro di `submitRequest` è, per proposta, un `SubmitRequestCommand`. Usa `ServiceRequestRepository`. |
| `SubmitRequestCommand.java` | Dati in ingresso: misura, tipo di destinatario, nota. Record o classe: **da decidere**. Se il comando porta anche l'OPT richiedente, il valore viene dall'utente di prova, non dal form (QS-01): **da decidere**. |
| `RequestQueryServiceImpl.java` | Implementa `RequestQueryService` (`findById` e `findByRequestingOrganization`). |

Due punti della specifica da tenere presenti:

- `RequestQueryServiceImpl` deve implementare entrambi i metodi del contratto, perché la specifica dice che il contratto è «dichiarato e implementato nello skeleton». Ma la specifica non dice come, e `findByRequestingOrganization` richiede una ricerca per organizzazione che il repository del passo 3 non prevede: **da decidere** (un metodo in più nel repository o altro).
- La conversione da `RequestStatus` (dominio) a `RequestState` (api) sta nel livello `application` (09 §3.5). `RequestState` esiste già nella base, in `requests/api/RequestState.java`, anche se la tabella 06 §4.4 non la elenca.

**Test da scrivere prima.** `RequestServiceTests`, nome da confermare, nella cartella `src/test/java/picus/requests/application/`. Il repository può essere un finto o quello reale: **da decidere**.

- inviare una richiesta valida la salva con stato `INVIATA`;
- l'invio restituisce l'identificativo della richiesta salvata, e con quell'identificativo la lettura restituisce la stessa richiesta;
- la lettura di un identificativo inesistente restituisce un risultato vuoto, non `null` (regola della api, 09 §2);
- una richiesta con una nota che contiene un codice fiscale valido non viene salvata (QS-03).

**Comando.**

```bash
mvn -Dtest=RequestServiceTests test
```

**Fatto quando.** Il test passa. `ProductionArchitectureTests` passa: `application` non dipende da `web` né da `infrastructure`. Un import di `JpaServiceRequestRepository` in `application` fa fallire la build (vedi [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md), regola 2).

### Passo 5: controller, form e pagine

**Obiettivo.** Rendere il flusso raggiungibile dal browser: form, invio, validazione, redirect al dettaglio.

**File da creare.**

| File | Contenuto (06 §4.4 e §4.2) |
| --- | --- |
| `src/main/java/picus/requests/web/RequestController.java` | Mostra il form, riceve l'invio, chiama `RequestService` e reindirizza al dettaglio. Usa solo `RequestService` (regola 1). |
| `src/main/java/picus/requests/web/SubmitRequestForm.java` | Campi del form: misura, tipo di destinatario, nota. Validazione con le annotazioni di Bean Validation (`spring-boot-starter-validation` è già in `pom.xml`). Nomi dei campi: proposta `measureId`, `recipientType`, `note`, da confermare. Il form non ha un campo per l'organizzazione (06 §2). |
| `src/main/resources/templates/requests/new.html` | Form di nuova richiesta: misura, tipo di destinatario, nota, avviso sui dati personali, messaggi di errore. |
| `src/main/resources/templates/requests/detail.html` | Dettaglio della richiesta: identificativo, misura, tipo di destinatario, nota, stato *Inviata*. |

Da decidere in questo passo:

- URL delle due pagine e del salvataggio (la specifica non li fissa);
- elenco fisso delle misure (la specifica dice «un elenco fisso di misure», in un'implementazione provvisoria nel modulo `requests`): valori e posizione della classe;
- testo dell'avviso sui dati personali e messaggi di errore;
- lunghezza massima della nota.

Regole di validazione (06 §4.2): misura e tipo obbligatori; nota obbligatoria. Se la nota contiene un codice fiscale valido, l'invio è bloccato e l'utente vede un avviso. Gli errori tornano all'utente senza ripetere il testo della nota nei log (06 §3).

**Test da scrivere prima.** `RequestControllerTests`, nome da confermare, nella cartella `src/test/java/picus/requests/web/`, con MockMvc (come `HomeControllerTests`). Il servizio nel test è un finto: il modo di sostituirlo è **da decidere**.

- la pagina di nuova richiesta risponde 200 e mostra il form con l'avviso sui dati personali;
- un invio valido reindirizza alla pagina di dettaglio e il servizio riceve i dati del form;
- un invio con misura o tipo di destinatario mancanti torna al form con errori, e nulla viene salvato;
- un invio con una nota che contiene un codice fiscale valido non salva nulla e mostra un avviso (criterio 3 e 5 della specifica).

**Comando.**

```bash
mvn -Dtest=RequestControllerTests test
```

**Fatto quando.** Il test passa. `ProductionArchitectureTests` passa: il controller non dipende da repository né da `infrastructure`.

### Passo 6: prova manuale nel browser

**Obiettivo.** Verificare il flusso reale, non solo i test.

**Come fare.**

1. Avvia l'applicazione:

   ```bash
   mvn spring-boot:run
   ```

2. Apri la pagina di nuova richiesta (URL da decidere nel passo 5).
3. **Caso A, invio valido.** Scegli una misura, un tipo di destinatario, scrivi una nota di prova inventata. Invia. Devi arrivare alla pagina di dettaglio, con i dati inseriti e lo stato *Inviata*.
4. **Caso B, codice fiscale nella nota.** Scrivi un codice fiscale valido nella nota di prova. Invia. Devi vedere l'avviso, e non devi arrivare al dettaglio. Nello skeleton non c'è una pagina di elenco: il controllo che nulla sia salvato è nel test del passo 5.
5. Ferma l'applicazione con `Ctrl+C`.

Ricorda: i dati sono in H2 in memoria, quindi si perdono al riavvio (vedi [01-ambiente-e-comandi.md](01-ambiente-e-comandi.md), sezione 5).

**Fatto quando.** I due casi si comportano come descritto. Salva uno screenshot della pagina di dettaglio per la sezione *Evidence* della PR.

### Passo 7: pull request

**Come fare.**

1. Invia il branch e apri una PR verso `main`.
2. Compila il template `.github/pull_request_template.md`:
   - *Related Issue*: `Closes #45`;
   - *Changes introduced*: le classi create, per package;
   - *Verification*: spunta le voci vere, con l'output di `mvn verify`;
   - *Architectural impact*: indica se hai cambiato un'ADR, un contratto API o uno scenario di qualità, oppure scrivi `None`;
   - *Evidence*: lo screenshot del passo 6 e l'output dei test.
3. Verifica la checklist della Definition of Done (sotto).

**Checklist della Definition of Done** (da [CONTRIBUTING.md](../../CONTRIBUTING.md), tradotta):

- [ ] tutti i criteri di accettazione sono soddisfatti;
- [ ] l'implementazione è stata revisionata con una PR;
- [ ] i test automatici sono stati aggiunti o aggiornati dove serve;
- [ ] tutti i test e i controlli di build passano;
- [ ] la documentazione e le decisioni architetturali rilevanti sono aggiornate;
- [ ] nessuna credenziale, dato personale o artefatto di build è stato committato;
- [ ] la issue e i campi del Project sono aggiornati.

Se il passo ha cambiato i nomi della specifica, aggiorna anche la specifica (06 §4) o questa guida nella stessa PR.

## 3. Criterio di completamento

Copiato dalla specifica (06 §4.6). Lo skeleton è completo quando, sulla repository:

1. l'applicazione parte e la pagina `new.html` è raggiungibile;
2. un invio valido salva una riga di `ServiceRequest` con stato *Inviata* e porta a `detail.html`, che mostra i dati letti dal database;
3. un invio con dati mancanti o con un codice fiscale valido nella nota non salva nulla e mostra un avviso;
4. la catena rispetta le dependency rules: `RequestController` chiama solo `RequestService`, `RequestService` usa `ServiceRequestRepository`, `JpaServiceRequestRepository` sta in `infrastructure`;
5. un test automatico copre almeno l'happy path e il rifiuto del codice fiscale, e la build (`mvn verify`) passa;
6. le classi sono nei package della tabella 4.4, senza dipendenze di `domain` da Spring MVC.

## 4. Che cosa NON fa lo skeleton

Dalla specifica (06 §4.6): «login, ruoli, altre transizioni di stato, scelta dell'erogatore, uso reale delle API degli altri moduli». Quindi lo skeleton non fa:

- login e ruoli (US-02 e US-03 vengono dopo);
- altre transizioni di stato: presa in carico, inoltro all'erogatore, accettazione, rifiuto;
- scelta dell'erogatore;
- uso reale delle API di `identity`, `organizations`, `catalog` e `providers`: per ora ci sono valori fissi;
- notifiche (non sono nella lista della specifica, ma la module view le rimanda a dopo: 03 §1, «Moduli rimandati»).
