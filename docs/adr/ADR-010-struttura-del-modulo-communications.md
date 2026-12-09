# ADR-010 — Struttura unica del modulo communications

**Stato:** Accettato il 02/12/2026 ([decisione del gruppo nella PR #210](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/210#issuecomment-7345821617)). Attuato in `main` con US-12, US-13, US-14, US-18 e US-24; le dipendenze del §3 sono verificate da `ProductionArchitectureTests`.

**Data:** 23/11/2026.

**Ambito:** EPIC-05 ([#28](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/28)): US-12 ([#15](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/15); sotto-storie [#124](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/124), [#125](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/125), [#126](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/126)), US-13 ([#17](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/17)), US-14 ([#18](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/18)), US-24 ([#16](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/16)).

**Fonti:** [ADR-003](ADR-003-struttura-interna-dei-moduli.md) (cinque livelli), [ADR-004](ADR-004-strategia-di-persistenza.md) (proprietà dei dati), [ADR-006](ADR-006-notifiche-esito-in-requests.md) (notifiche di esito), [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md) §2-§4 (destinatari risolti all'invio, ricevute, immutabilità), [ADR-009](ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md) (attivazione del modulo e gruppi), review delle PR #134-#138 del 23/11.

## Contesto

ADR-009 attiva il modulo `communications` per i gruppi di US-24. Nella stessa settimana sono arrivate quattro PR sullo stesso modulo, scritte in parallelo senza un modello comune:

| PR | Storia | Cosa definisce per conto suo |
| --- | --- | --- |
| #134 | US-24 | `package-info`, regole ArchUnit, `communications.api.RecipientGroupType {OPT, OPERATORE}`, `RecipientGroupQueryService.resolveRecipients` |
| #135 | US-12a | un secondo `communications.domain.RecipientGroupType {ALL_OPTS, ALL_OPERATORS}`; entità JPA separata dal dominio (`CommunicationEntity` più `Communication`); un bean `Clock` globale |
| #137 | indicata come US-12b | invio a OPT scelte (`SPECIFIC_OPTS`) con un elenco di UUID a parte, invece dei gruppi di US-24 |
| #138 | indicata come US-12c | categoria «promemoria», senza notifica né conteggio dei non letti |
| #136 | US-13 | di nuovo `package-info` e regole ArchUnit; allegati con un'API pubblica e una `CommunicationAccessPolicy` opzionale senza implementazione |

Ne derivano tre problemi concreti:

1. **Conflitti strutturali:** #134 e #136 vanno in conflitto su dieci file (gli scheletri del modulo e i test di architettura).
2. **Visibilità calcolata alla lettura:** #135 salva solo il tipo di destinatario. Così non rispetta né il criterio 2 di US-12a («destinatari risolti al momento dell'invio e salvati») né ADR-007 §2, e US-14 non avrebbe righe su cui registrare la lettura.
3. **Controllo per ruolo assente:** chiunque sia autenticato senza OPT vede le comunicazioni per gli operatori, compresi il Banco e l'Amministratore Account.

Serve un'unica struttura del modulo che ogni storia completi senza ridefinirla.

## Decisione

### 1. Un modulo, un modello: la comunicazione con i suoi destinatari

Il cuore del modulo è la **comunicazione inviata con l'elenco dei destinatari risolto all'invio**. Tutte le storie leggono o scrivono questo elenco:

```mermaid
erDiagram
    RECIPIENT_GROUP ||--o{ RECIPIENT_GROUP_MEMBER : "criteri (US-24)"
    COMMUNICATION ||--|{ COMMUNICATION_RECIPIENT : "snapshot all'invio (US-12a)"
    COMMUNICATION ||--o{ COMMUNICATION_ATTACHMENT : "allegati (US-13)"
    COMMUNICATION {
        uuid id
        string subject
        text body
        enum category "COMUNICAZIONE | PROMEMORIA_SCHEDA"
        string audience_label "es. Tutte le OPT, Gruppo Parrocchie"
        uuid author_account_id
        instant sent_at
    }
    COMMUNICATION_RECIPIENT {
        enum recipient_kind "OPT | OPERATORE"
        uuid recipient_id "organizationId o accountId"
        string display_name "copia all'invio"
        instant opened_at "prima apertura (avviso)"
        uuid opened_by_account_id
        instant confirmed_at "US-14, prima conferma (prova di lettura)"
        uuid confirmed_by_account_id
    }
```

| Tabella | Storia | Regola |
| --- | --- | --- |
| `recipient_groups`, `recipient_group_members` | US-24 (#134) | Il gruppo conserva solo i criteri (ADR-009). |
| `communications` | US-12a | **Immutabile dopo l'invio**: niente modifica né cancellazione. Una correzione è una nuova comunicazione, quindi le ricevute si riferiscono sempre al testo letto (ADR-007 §2) senza una tabella di versioni. |
| `communication_recipients` | US-12a, poi US-12b, US-12c, US-14 | Si scrive nella **stessa transazione** dell'invio. Vincolo univoco su (`communication_id`, `recipient_kind`, `recipient_id`). È l'**unica** fonte di visibilità, notifica e lettura. |
| `communication_attachments` | US-13 | Collegata alla comunicazione; contenuto in `@Lob` per la demo (vedi §6). |

Apertura e conferma sono due eventi distinti, come in ADR-007 §3, e stanno come colonne della riga destinatario invece che in una tabella a parte:

| Evento | Come si registra | Cosa salva | A cosa serve |
| --- | --- | --- | --- |
| **Apertura** | `POST /communications/{id}/open` (§7), mai un GET | data e account della **prima** apertura (`opened_at`, `opened_by_account_id`) | spegnere l'avviso di non letta e il badge (US-12c, US-14 AC 2) |
| **Conferma** | `POST /communications/{id}/confirm` | data e account della **prima** conferma (`confirmed_at`, `confirmed_by_account_id`); se l'apertura manca, la registra insieme | prova di lettura: percentuale e elenco delle conferme mancanti lato Banco (US-14, QS-09) |

Le statistiche del Banco contano solo le **conferme**; l'apertura è un'informazione in più, non una ricevuta. Il vincolo univoco garantisce che esista una sola riga per destinatario; per conservare autore e data della **prima** scrittura, entrambi gli eventi sono un **aggiornamento condizionale atomico** (`UPDATE … SET confirmed_at = :ora, confirmed_by_account_id = :account WHERE id = :riga AND confirmed_at IS NULL`, e lo stesso per l'apertura). Se l'aggiornamento non tocca righe, perché la conferma esisteva già o un POST concorrente è arrivato prima, il caso d'uso rilegge la riga e restituisce la ricevuta esistente senza cambiarla. Per un'OPT basta una ricevuta, che registra l'account che ha confermato: è l'ipotesi di ADR-007 sulla granularità, ancora da confermare con OQ-13.

**Tipo di destinatario:** si usa solo `RecipientGroupTarget {OPT, OPERATORE}` nel dominio e `RecipientGroupType {OPT, OPERATORE}` in `api`, entrambi di #134. L'enum `domain.RecipientGroupType {ALL_OPTS, ALL_OPERATORS, SPECIFIC_OPTS}` di #135/#137 si elimina. Il «a chi mando» diventa il valore `Audience` del §2.

### 2. Un solo punto che risolve i destinatari

Il componente `RecipientResolver` (in `application`, package-private) trasforma la scelta del Banco in destinatari:

| `AudienceType` | Fonte | Storia |
| --- | --- | --- |
| `TUTTE_LE_OPT` | `OrganizationQueryService.findAllOpts()` | US-12a |
| `TUTTI_GLI_OPERATORI` | `IdentityQueryService.findActiveOperators()` | US-12a |
| `GRUPPO` (con `groupId`) | `RecipientGroupService`, la stessa logica di `resolveRecipients` | US-24 AC 3 |
| `OPERATORI_SCELTI` (con `selectedIds`) | `IdentityQueryService.findActiveOperators()`, tenendo solo gli spuntati | US-18 AC 2 |
| `OPT_SCELTE` (con `selectedIds`) | `OrganizationQueryService.findAllOpts()`, tenendo solo le spuntate | US-29 AC 3 (proposta) |

Le esclusioni dei singoli destinatari valgono per **tutti** i tipi e si applicano prima di salvare lo snapshot. Chi scrive un nuovo tipo di destinatario lo aggiunge qui e da nessun'altra parte. L'invio «a OPT scelte a mano» di #137 si ottiene con un gruppo composto a mano (US-24) e non con un tipo in più. Fa eccezione il sollecito delle schede di US-18: vedi «Aggiornamento del 27/11/2026: US-18». Per il promemoria delle proposte di US-29 vedi «Aggiornamento del 09/12/2026: US-29», da validare con il gruppo.

### 3. Livelli e classi (ADR-003)

| Livello | Contenuto stabilito | Cosa non ci va |
| --- | --- | --- |
| `api` | `RecipientGroupQueryService` (#134); `CommunicationInboxQueryService.countUnread(...)` per il badge del menu (US-12c) | Servizi degli allegati: nessun altro modulo li usa, quindi la `CommunicationAttachmentService` di #136 passa in `application` |
| `application` | `RecipientGroupService`; `CommunicationService` (invio, elenco Banco, area destinatari, apertura, conferma); `RecipientResolver`; `CommunicationAccessPolicy` (implementazione unica, §4); `CommunicationAttachmentService` | Logica di accesso nei controller |
| `domain` | `RecipientGroup`, `Communication` con `CommunicationRecipient`, `CommunicationAttachment`, `CommunicationCategory`, `AudienceType`, repository di dominio | Annotazioni Spring MVC |
| `infrastructure` | `Jpa*Repository` che estendono `JpaRepository` e il repository di dominio, come in `requests`; i seed demo | Classi `*Entity` duplicate del dominio; bean `Clock` |
| `web` | `RecipientGroupController`, `BancoCommunicationController`, `CommunicationInboxController`; form e template | Accesso ai repository |

**Persistenza come nel resto del progetto:**
- **Entità:** le entità JPA stanno in `domain` (come `ServiceRequest` e `RecipientGroup`) e i repository Spring Data in `infrastructure`. Niente classi di mappatura parallele.
- **Tempo:** si usa `Instant.now()` come negli altri moduli. Se serve un `Clock` per i test, si apre un'issue per un unico bean condiviso, non uno per modulo.
- **Build:** nessuna modifica al `pom.xml`, in particolare alla versione di Lombok (#131).

**Dipendenze** (verificate da `ProductionArchitectureTests`):
- `communications` usa solo `identity.api` e `organizations.api`.
- Dei moduli fuori dal dominio, solo `shell` può usare `communications.api`, e solo per il badge.
- Nessun modulo di dominio dipende da `communications`.

### 4. Accesso e sicurezza

- **Ruoli per percorso** in `SecurityConfiguration`:
  - `/banco/recipient-groups/**` e `/banco/communications/**` sono riservati a `OPERATORE_BANCO` (regola `/banco/**` già presente);
  - `/communications/**` è riservato a `OPERATORE_OPT` e `OPERATORE_PAGATO_DAL_BANCO`, con un `requestMatchers` nuovo. Tutti gli altri ruoli ricevono 403.
- **Regola di visibilità, una sola e in `CommunicationAccessPolicy`:** un utente vede una comunicazione se esiste una riga destinatario con (`OPT`, la sua `organizationId`) oppure (`OPERATORE`, il suo `accountId`). Identità e organizzazione si leggono da `IdentityQueryService.currentUser()`, mai da parametri del client.
- **Dove si applica la regola:** a elenco, dettaglio, apertura, conferma e download degli allegati. Una comunicazione assente o estranea dà sempre **404 uniforme**.
- **Scritture:** sono tutte POST con CSRF, comprese apertura e conferma; i GET sono di sola lettura e non cambiano nessuno stato. Il caricamento degli allegati è `multipart/form-data` nel form di invio.
- **Test obbligatori in ogni PR che aggiunge un percorso:** una riga in `RoleAccessMatrixTests` e un test di isolamento tra due OPT.

### 5. Notifiche e promemoria (US-12c)

La «notifica interna» di US-12c **non** usa le tabelle di `requests` (ADR-006), che sono legate a una pratica. Riprende però lo stesso schema di US-11:
- una comunicazione è **non letta** finché `opened_at` è vuoto, cioè finché il destinatario non l'ha aperta con il POST di apertura (§1, §7);
- il conteggio arriva nel menu tramite `ShellModelAdvice` e `CommunicationInboxQueryService.countUnread`, come il contatore del Banco;
- la notifica resta visibile finché la comunicazione non viene aperta, come chiede US-14 AC 2.

Il promemoria della scheda trimestrale è una comunicazione con `category = PROMEMORIA_SCHEDA` inviata dallo stesso caso d'uso. Per ora lo invia il Banco a mano. L'invio automatico in base alle scadenze dipende da US-15 e US-18 e avrà la sua decisione. I canali esterni restano fuori finché OQ-04 non è decisa (ADR-007).

### 6. Allegati (US-13)

- **Quando si caricano:** gli allegati si caricano nel form di composizione e si salvano **nella stessa transazione** dell'invio. Non esiste una comunicazione inviata con gli allegati a metà.
- **Formati e limiti:** PDF, DOCX e XLSX, fino a 10 MB ciascuno. Il server controlla estensione, tipo dichiarato e dimensione; il limite multipart di Spring va allineato in `application.yml`.
- **Download:** `GET /communications/{id}/attachments/{attachmentId}` per i destinatari e `GET /banco/communications/{id}/attachments/{attachmentId}` per il Banco, con `Content-Disposition: attachment`. L'allegato si cerca sempre **dentro** la comunicazione già autorizzata, mai da solo per id.
- **Archiviazione:** `@Lob` nel database va bene per la demo. Spostare i file su disco o su uno storage esterno è una decisione di deployment (AB-04), non di questa storia.

### 7. Percorsi e template

| Percorso | Ruolo | Storia |
| --- | --- | --- |
| `GET/POST /banco/recipient-groups/**` | Banco | US-24 |
| `GET /banco/communications` (elenco inviate), `GET /banco/communications/new`, `POST /banco/communications` (invio) | Banco | US-12a, US-13 |
| `GET /banco/communications/{id}`: dettaglio con destinatari, percentuale di lettura e non lettori | Banco | US-12a, US-14 |
| `GET /communications`: area del destinatario, dalla più recente, con le non lette evidenziate | OPT, operatore | US-12b, US-12c |
| `POST /communications/{id}/open`: registra la prima apertura e reindirizza al dettaglio (PRG). Nell'area destinatario ogni comunicazione si apre con un piccolo form verso questo percorso, non con un link | OPT, operatore | US-12b |
| `GET /communications/{id}`: dettaglio (oggetto, testo, mittente, data, allegati), di **sola lettura** | OPT, operatore | US-12b |
| `POST /communications/{id}/confirm`: prima conferma, atomica (§1) | OPT, operatore | US-14 |

I template stanno in `templates/communications/` con i prefissi `banco-*`, `inbox-*` e `group-*`. La voce di menu «Comunicazioni» compare per Banco, OPT e operatori, con il badge delle non lette per i destinatari.

L'apertura passa da un POST e non dal GET del dettaglio perché un GET può partire senza che la persona abbia letto nulla: precaricamento del browser, anteprima di un link, scanner di sicurezza. In quel caso l'avviso si spegnerebbe da solo. Il form verso `/open` funziona anche senza JavaScript; chi arriva al dettaglio da un segnalibro vede il contenuto, e l'avviso si spegne alla prima apertura dall'area o alla conferma.

## Alternative considerate

### A. Modulo unico con snapshot dei destinatari (scelta)

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Media: una tabella di destinatari e un componente di risoluzione |
| Costo | Riscrittura parziale di #135, #137 e #138; rebase di #136 |
| Coerenza con le ADR | Rispetta ADR-003, ADR-004, ADR-007 §2-§3 e ADR-009 |
| Familiarità del team | Alta: stesso schema di `requests` (entità in `domain`, `Jpa*Repository`, badge in `ShellModelAdvice`) |

**Pro:** visibilità, notifica, lettura e allegati poggiano sulla stessa riga; US-14 non richiede migrazioni; un solo punto di controllo degli accessi.
**Contro:** le PR già aperte vanno rifatte in parte; lo snapshot copia il nome del destinatario, perciò una modifica successiva all'anagrafica non si riflette sulle comunicazioni passate (ed è voluto).

### B. Lasciare a ogni storia il proprio modello (le PR così come sono)

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Bassa per la singola PR, alta per il modulo |
| Costo | Basso subito, alto al primo merge: dieci file in conflitto, due enum omonimi |
| Coerenza con le ADR | Viola ADR-007 §2 (nessuno snapshot) e il criterio 2 di US-12a |

**Pro:** nessun lavoro di riallineamento immediato.
**Contro:** US-14 non avrebbe dove registrare le letture; tre regole di visibilità diverse; il bug di autorizzazione di #135 resta.

### C. Comunicazioni nel canale notifiche di `requests` (ADR-006)

Lettura alla lettera del criterio 1 di US-12c («riusando il canale di US-11»).

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Bassa all'inizio |
| Coerenza con le ADR | Contraria ad ADR-007 §1 (la notifica di esito «non coincide» con la comunicazione istituzionale) e ai confini di ADR-001 |

**Pro:** riusa codice esistente.
**Contro:** `requests` diventerebbe proprietario di contenuti che non riguardano le pratiche; le notifiche non hanno destinatari operatore né ricevute di conferma.

### D. Visibilità calcolata alla lettura (per tipo o per gruppo, senza snapshot)

| Dimensione | Valutazione |
| --- | --- |
| Complessità | Bassa |
| Coerenza con le ADR | Esclusa esplicitamente da ADR-007 §2 |

**Pro:** nessuna tabella di destinatari.
**Contro:** un'OPT aggiunta dopo vedrebbe comunicazioni passate; la modifica di un gruppo riscriverebbe chi doveva ricevere; non c'è un insieme fisso su cui misurare la percentuale di lettura (QS-09).

## Analisi dei compromessi

La scelta costa una riscrittura di parte del lavoro già aperto. In cambio il modulo resta uno solo e ogni storia aggiunge un pezzo senza toccare quelli degli altri: US-12b legge lo snapshot, US-12c lo conta, US-13 vi aggancia i file, US-14 ne riempie due colonne. Le alternative B e D costano meno oggi ma rendono US-14 irrealizzabile senza migrazioni; la C sposta il problema in un modulo che non ne è proprietario.

## Conseguenze

- **Più facile:** dividere il lavoro tra le storie, perché il modello e i punti di estensione sono fissati; verificare la sicurezza con un'unica policy; dimostrare QS-09 (percentuale di lettura e non lettori sono una query sullo snapshot).
- **Più difficile:** correggere una comunicazione già inviata, che va rinviata; cambiare il destinatario di una comunicazione passata, che è impossibile per scelta.
- **Da rivedere più avanti:**
  - granularità della ricevuta per OPT (OQ-13);
  - canali esterni (OQ-04);
  - promemoria automatici (US-15/US-18);
  - archiviazione degli allegati fuori dal database (AB-04);
  - conservazione delle ricevute (OQ-16).
- **Documenti:** ogni PR aggiorna la [module view](../architecture/03-module-view.md), le [API dei moduli](../architecture/09-api-dei-moduli.md) e la [matrice ruolo-funzione](../sviluppo/05-matrice-ruolo-funzione.md) per la sua parte. Le guide di storia in `docs/sviluppo/` prendono il primo numero libero al momento del merge.

## Ordine di lavoro e PR aperte

| Passo | Storia | Da fare | PR di partenza |
| --- | --- | --- | --- |
| 1 | US-24 AC 1-2 | Scheletro del modulo, `package-info`, regole ArchUnit, gruppi | **già in `main`** (#134, 23/11) |
| 2 | US-12a (#124) | `Communication`, `CommunicationRecipient`, `RecipientResolver` con `TUTTE_LE_OPT` e `TUTTI_GLI_OPERATORI`, pagine Banco, vincoli di accesso del §4. Eliminare `domain.RecipientGroupType`, `CommunicationEntity`, il bean `Clock` e la modifica al `pom.xml` | **snapshot fatto con US-12d (#147)**; restano le eliminazioni |
| 3 | US-12b (#125) | Area destinatari e dettaglio, `CommunicationAccessPolicy`, `POST /open` con `opened_at` e `opened_by_account_id`, test di isolamento tra OPT | **fatto con US-12d (#147)** |
| 4 | US-24 AC 3 | `AudienceType.GRUPPO` ed esclusioni nel form di invio | **fatto sul branch `feature/us-24-recipient-groups`** (23/11), prima del passo 2: vedi «Stato dell'attuazione» |
| 5 | US-13 (#17) | Allegati nella transazione di invio e download lato Banco; il download lato destinatario usa la `CommunicationAccessPolicy` del passo 3, servizio spostato in `application`, `package-info` e test ArchUnit uniti a quelli di #134 | rebase di #136 |
| 6 | US-12c (#126) | `countUnread`, badge nel menu, categoria `PROMEMORIA_SCHEDA` | **badge fatto con US-12d (#147)**; la categoria resta `QUARTERLY_REPORT_REMINDER` di #138 |
| 7 | US-14 (#18) | `confirmed_at` e `confirmed_by_account_id` con aggiornamento atomico, conferma via POST, percentuale e conferme mancanti lato Banco | **fatto sul branch `feature/us-14-conferma-lettura`** (24/11): vedi «Aggiornamento del 24/11/2026: US-14» |

Dopo il passo 2 i passi 3 e 4 procedono in parallelo. Il passo 5 può partire dopo il 2 per la parte Banco, ma il download lato destinatario si integra solo dopo il 3, che introduce `CommunicationAccessPolicy`. Il passo 6 dipende dal 3, perché il badge si spegne con l'apertura registrata lì; anche il 7 dipende dal 3.

## Stato dell'attuazione (23/11/2026)

Le PR di US-12a, US-12b e US-12c sono state unite in `main` così com'erano, prima che questa ADR fosse accettata: il modulo usa ancora il modello di #135 (`domain.RecipientGroupType`, `CommunicationEntity`, bean `Clock`, visibilità calcolata dal tipo). I passi 2 e 3 restano quindi da fare.

Il **passo 4** (US-24 AC 3) è stato fatto comunque, in modo che il passo 2 debba cambiare un solo punto:

| Elemento | Come è fatto | Cosa cambia col passo 2 |
| --- | --- | --- |
| `domain.AudienceType {TUTTE_LE_OPT, TUTTI_GLI_OPERATORI, GRUPPO}` | Come al §2. È il valore scelto nel form e passato nel comando di invio | Nulla |
| `application.RecipientResolver` (package-private) | Unico punto di risoluzione, come al §2. Usa `findAllOpts`, `findActiveOperators` e la stessa logica di `resolveRecipients` per i gruppi. Le esclusioni valgono per tutti i tipi e si applicano prima di salvare; un invio senza destinatari è rifiutato | Restituisce le righe dello snapshot invece del risultato tradotto |
| Salvataggio | Il resolver traduce nel modello attuale: senza esclusioni `ALL_OPTS` e `ALL_OPERATORS`; con esclusioni o con un gruppo `SPECIFIC_OPTS` (OPT) oppure il nuovo `SPECIFIC_OPERATORS` (account operatore, tabella `communication_target_operators`), con gli identificativi risolti all'invio. La colonna `audience_label` conserva «Gruppo «Parrocchie», tranne 1» come al §1 | Gli identificativi passano in `communication_recipients`; `SPECIFIC_*` sparisce con `domain.RecipientGroupType` |
| Form di invio `/banco/communications` | Scelta tra le tre `AudienceType`, elenco dei gruppi con il numero di destinatari, caselle «Escludi qualcuno da questo invio» per la scelta corrente e conteggio di chi riceverà. Template nel layout comune, script `communication-form.js`, voce «Comunicazioni» nel menu del Banco | Nulla |
| Area destinatario | Un operatore vede anche le comunicazioni mandate a un gruppo di operatori che lo comprende (`findForOperator`) | Sostituita dalla `CommunicationAccessPolicy` del passo 3 |

Il gruppo resta un insieme di criteri (ADR-009): una modifica successiva del gruppo non cambia chi doveva ricevere una comunicazione già inviata, perché gli identificativi si fissano all'invio.

### Aggiornamento del 24/11/2026: US-12d (#147)

L'area dei destinatari in `main` era raggiungibile solo scrivendo l'indirizzo, senza layout, aperta a ogni utente autenticato e senza dettaglio né apertura. US-12d (#147, branch `feature/us-12d-area-comunicazioni`) realizza lo snapshot del passo 2, il passo 3 e il badge del passo 6:

| Elemento | Come è fatto |
| --- | --- |
| Snapshot (§1) | Entità `domain.CommunicationRecipient`, tabella `communication_recipients`: comunicazione, tipo (`RecipientKind` OPT o OPERATORE), identificativo, nome copiato all'invio, `opened_at`, `opened_by_account_id`. Vincolo univoco su (comunicazione, tipo, destinatario), indice per destinatario. Le righe si scrivono nella stessa transazione dell'invio, una per ogni destinatario che `RecipientResolver` restituisce (`ResolvedAudience.recipients`) |
| Visibilità | Solo dalle righe: `listForOrganization`, `listForOperator`, area destinatari e download degli allegati. Le letture del vecchio modello (`findForOrganization`, `findForOperator`, che calcolavano «tutte le OPT» alla lettura) sono state tolte. Un'OPT registrata dopo l'invio non vede le comunicazioni passate |
| Accesso (§4) | `application.CommunicationAccessPolicy`, unica regola: utente corrente da `IdentityQueryService`, riga (OPT, organizzazione) o (OPERATORE, account). `/communications/**` riservato a OPT e operatori in `SecurityConfiguration` e con `@PreAuthorize`; assente o estranea → 404 uniforme |
| Area e apertura (§7) | `GET /communications` (`inbox-list.html`, layout comune, «Da leggere»), `POST /communications/{id}/open` con CSRF e aggiornamento condizionale atomico della prima apertura, `GET /communications/{id}` di sola lettura (`inbox-detail.html`: oggetto, testo, mittente, data, allegati). Rimosso `recipient-list.html` |
| Badge (§5) | Contratto `communications.api.CommunicationInboxQueryService.countUnreadForCurrentUser()`, usato solo da `shell` per il contatore della voce «Comunicazioni» nel menu di OPT e operatore |

Restano aperti: l'eliminazione di `CommunicationEntity`, `domain.RecipientGroupType` (con le colonne `recipient_group`, `communication_target_*`, ora solo descrittive) e del bean `Clock`; la conferma di lettura (passo 7, US-14), che aggiungerà `confirmed_at` e `confirmed_by_account_id` alla stessa riga.

### Aggiornamento del 24/11/2026: US-14 (#18)

US-14 (branch `feature/us-14-conferma-lettura`) realizza il passo 7 come al §1, senza tabelle né contratti nuovi:

| Elemento | Come è fatto |
| --- | --- |
| Conferma (§1) | Colonne `confirmed_at` e `confirmed_by_account_id` in `communication_recipients`. `CommunicationRecipientRepository.markConfirmed` è l'aggiornamento condizionale atomico; `CommunicationInboxService.confirm` registra prima l'apertura se manca, poi la conferma, e rilegge la riga per restituire la ricevuta esistente |
| Percorso (§7) | `POST /communications/{id}/confirm` con CSRF e PRG verso il dettaglio, dal pulsante «Confermo di aver letto»; regola di accesso di `CommunicationAccessPolicy`, 404 uniforme |
| Banco | `GET /banco/communications/{id}`: percentuale calcolata sulle sole conferme, non confermate (con lo stato dell'apertura) e registro di lettura; colonna «Conferme di lettura» nell'elenco delle inviate |
| Verifica | `CommunicationReadReceiptFlowTests` e `ConcurrentReadConfirmationTests` (quattro conferme concorrenti, una sola registrata) |

Restano aperti: nome dell'operatore OPT che ha confermato nel registro del Banco (serve una lettura per identificativo in `identity.api`), solleciti automatici (OQ-13), canali esterni (OQ-04), conservazione del registro (OQ-16).

### Aggiornamento del 27/11/2026: US-18 (#23)

Il sollecito di US-18 va a un insieme di operatori che cambia a ogni trimestre: chi ha la scheda in bozza o mancante. Un gruppo composto a mano (ADR-009) andrebbe creato e poi cancellato a ogni sollecito e resterebbe nell'elenco dei gruppi. Per questo si aggiunge un quarto tipo, `OPERATORI_SCELTI`, sempre risolto da `RecipientResolver`:

- il form mostra gli operatori attivi con una casella «Invia»: la spunta indica chi riceve, non chi escludere;
- all'invio restano solo gli operatori attivi spuntati; nessuna spunta o solo account non più attivi: invio rifiutato;
- si salva come gli altri invii a operatori (`SPECIFIC_OPERATORS` e righe di `communication_recipients`), con etichetta «N operatori scelti»;
- `selectedIds` entra nell'impronta dell'invio idempotente.

La dashboard di `reporting` apre il form precompilato con un form `POST /banco/communications/prefill` di sola preparazione (gli operatori nel corpo, non nell'URL) e non chiama `communications`: le regole di dipendenza del §3 e di ADR-011 non cambiano. Per le OPT resta valida la regola del §2, che usa i gruppi composti a mano. Guida: [25-us-18-dashboard-scadenze.md](../sviluppo/25-us-18-dashboard-scadenze.md).

### Aggiornamento del 09/12/2026: US-29 (#191) — proposta, da validare con il gruppo

Il promemoria di una proposta senza risposta va a un solo destinatario, l'OPT o l'operatore che risponde per il candidato, e cambia a ogni pratica. Per l'operatore basta `OPERATORI_SCELTI`. Per l'OPT valgono le stesse ragioni di US-18: un gruppo composto a mano andrebbe creato per ogni promemoria e resterebbe nell'elenco dei gruppi, mentre «Tutte le OPT» con le altre escluse darebbe l'etichetta «Tutte le OPT, tranne 59». Si propone quindi un quinto tipo, `OPT_SCELTE`, simmetrico a `OPERATORI_SCELTI`:

- il form mostra le OPT con una casella «Invia»; all'invio restano solo le OPT spuntate ancora nell'elenco, senza spunte l'invio è rifiutato;
- si salva come `SPECIFIC_OPTS` con le righe di `communication_recipients`, etichetta «N OPT scelte»;
- `selectedIds` è lo stesso campo di `OPERATORI_SCELTI` ed entra già nell'impronta dell'invio idempotente.

Il dettaglio della pratica di `requests` apre il form precompilato con `POST /banco/communications/prefill`, come la dashboard di `reporting`: nessun nuovo arco tra moduli. Questo aggiornamento supera, per il solo caso delle OPT scelte una per una, la frase del §2 sull'invio di #137 con un gruppo composto a mano; i gruppi restano lo strumento per gli insiemi di OPT che si riusano. Guida: [32-us-29-promemoria-proposte.md](../sviluppo/32-us-29-promemoria-proposte.md).

## Verifica

- `ProductionArchitectureTests`: dipendenze ammesse del modulo come al §3 (un solo insieme di regole).
- `ApiContractsTests`: firme di `RecipientGroupQueryService` e `CommunicationInboxQueryService`.
- `RoleAccessMatrixTests`: ogni percorso del §7 con tutti i ruoli.
- Passo 4, già presente: `RecipientResolverTests` (tutti i tipi, compreso `OPERATORI_SCELTI` di US-18, esclusioni, gruppo di OPT e di operatori, gruppo vuoto o assente) e `GroupCommunicationFlowTests` (invio al gruppo demo «Parrocchie» con un escluso, invio a «Operatori interni», errori del form, solo Banco e CSRF).
- US-12d, già presente: `CommunicationInboxFlowTests` (snapshot all'invio, isolamento tra due OPT e 404 uniforme, GET del dettaglio che non registra l'apertura, prima apertura conservata a un secondo POST, ruoli, CSRF, badge nel menu) e `CommunicationServiceTests` (una riga per destinatario all'invio).
- Test di flusso per storia: invio con snapshot e immutabilità (US-12a), isolamento tra due OPT e 404 uniforme (US-12b), un GET del dettaglio che non cambia `opened_at` e un'apertura che spegne il badge (US-12b, US-12c), allegato rifiutato per formato o dimensione e download negato a un non destinatario (US-13), prima conferma conservata con autore e data in caso di doppio POST concorrente, e statistiche Banco calcolate sulle sole conferme (US-14).

## Aggiornamento del 01/12/2026: ADR-012

Il testo formattato delle comunicazioni ([ADR-012](ADR-012-testo-formattato-nelle-comunicazioni.md)) allarga le dipendenze ammesse del modulo a due pacchetti che non sono moduli di dominio: `picus.shared.domain` (il rilevatore del codice fiscale `ItalianTaxCodeDetector`, già usato da `requests` e `reporting`) e `org.owasp.html` (la lista chiusa di tag). Nessun nuovo arco tra moduli. La regola `communicationsDependsOnlyOnAllowedModuleApis` di `ProductionArchitectureTests` è aggiornata di conseguenza.
