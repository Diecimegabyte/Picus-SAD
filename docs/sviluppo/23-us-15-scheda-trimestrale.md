# US-15 — Compilazione digitale della scheda trimestrale (Operatori e Banco)

> **Versione 0.1 del 26/11/2026** · Stato: **implementata su campi e regole di ipotesi (OQ-06, ADR-011), da validare con il committente** · Fonti: [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md), [03-module-view.md](../architecture/03-module-view.md), [04-product-backlog.md](../requirements/04-product-backlog.md) (US-15, US-16), [QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md), [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md), [05-matrice-ruolo-funzione.md](05-matrice-ruolo-funzione.md).

US-15 estende il modulo `reporting` per consentire agli **Operatori pagati dal Banco** (interni ed esterni sul territorio) di compilare in bozza, firmare e inviare al Banco la propria scheda di monitoraggio trimestrale secondo l'Appendice B, garantendo la riservatezza dei dati anagrafici e contrattuali verso OPT e colleghi (`QS-04`, `US-16`) e l'assenza di dati identificativi degli assistiti (`QS-03`).

---

## Criteri di accettazione

| Criterio | Come è realizzato |
| --- | --- |
| Form diviso in sezioni (Appendice B, OQ-06) | Form `/operatore/reporting/sheet` in 6 sezioni: (1) dati anagrafici (nome, cognome, codice fiscale; luogo e data di nascita si ricavano dal codice fiscale, #174), (2) tipologia di operatore, tipologia contrattuale, area o livello, (3) impegno e costo (costo orario lordo, ore prestate, trimestre), (4) destinatari aggregati (nuclei, destinatari finali, accessi diretti, categorie), (5) rete dei servizi, (6) dichiarazione e firma dell'operatore |
| Categorie dei destinatari (`RecipientCategory`) | Riutilizza `RecipientCategory` (opzione A #166 / #221) con le 12 voci di `Scheda operatore 1.xlsx`: **Genere** (`Donne`, `Uomini`), **Età** (`< 18`, `18-29`, `30-64`, `> 65`), **Condizione** (`Persone con disabilità`, `Cittadini paesi terzi`, `Stranieri e minoranze`, `Senza dimora`) e **Nuclei accompagnati** (`ai servizi pubblici`, `ai servizi privati`). All'invio: `Donne + Uomini` e la somma delle 4 fasce d'età devono uguagliare il totale destinatari finali; i nuclei accompagnati non possono superare i nuclei familiari incontrati |
| Accessi diretti senza richiesta PICUS | Campo esplicito `directAccessCount` («Di cui accessi diretti senza richiesta PICUS») e inclusione di tutte le prese in carico e degli accessi diretti nei totali e nelle categorie |
| Invio al Banco entro la scadenza trimestrale | Ciclo `Mancante → Bozza → Inviata` per trimestre (`ReportingQuarter`). L'invio definitivo salva stato, firma, autore e timestamp ed evidenzia il rispetto della scadenza indicativa (7 giorni dalla chiusura del trimestre, configurabile) |
| Volontari e personale delle OPT non compilano la scheda | Nessun account per volontari/personale OPT; `OPERATORE_OPT`, `OPERATORE_BANCO` e `AMMINISTRATORE_ACCOUNT` ricevono `403 Forbidden` su `/operatore/reporting/sheet/**` |

---

## Diagrammi del modulo `reporting` (US-15)

### 1. Architettura interna e dipendenze consentite (`ADR-003`, `ADR-011`)

```mermaid
flowchart LR
    OP["Operatore pagato dal Banco<br/>/operatore/reporting/sheet"] -->|"GET, POST draft / submit"| WOp["web<br/>OperatorQuarterlySheetController"]
    Banco["Operatore Banco<br/>/banco/reporting/sheets"] -->|"GET elenco e dettaglio /{id}"| WBanco["web<br/>BancoOperatorSheetsController"]

    subgraph M["Modulo reporting"]
        WOp --> App["application<br/>OperatorQuarterlySheetService"]
        WBanco --> App
        App --> Dom["domain<br/>OperatorQuarterlySheet, OperatorSheetContent,<br/>OperatorQuarterlySheetRepository"]
        Infra["infrastructure<br/>JpaOperatorQuarterlySheetRepository"] -->|"implements"| Dom
    end

    App -->|"uses"| IdApi["identity.api<br/>IdentityQueryService"]
```

### 2. Modello dati della scheda trimestrale (`QS-03`, `QS-04`)

```mermaid
erDiagram
    OPERATOR_QUARTERLY_SHEETS ||--o{ OPERATOR_QUARTERLY_SHEET_CATEGORIES : "contiene conteggi > 0"
    OPERATOR_QUARTERLY_SHEETS ||--o{ OPERATOR_QUARTERLY_SHEET_NETWORK_NODES : "nodi rete servizi"
    OPERATOR_QUARTERLY_SHEETS {
        uuid id PK
        uuid operator_account_id "vincolo univoco con trimestre"
        int report_year "2020..2100"
        int quarter_number "1..4"
        string status "DRAFT | SUBMITTED"
        string first_name
        string last_name
        string tax_code
        string operator_employment_type "INTERNO | ESTERNO_TERRITORIO"
        string contract_type "codice OperatorContractType, es. CO_CO_CO"
        string contract_level "codice OperatorContractLevel, es. D1"
        decimal hourly_gross_cost
        decimal hours_worked
        int assisted_households_count
        int total_beneficiaries_count
        int direct_access_count
        string service_network_notes
        boolean signature_accepted
        string signature_name
        instant signed_at
        instant updated_at
        uuid updated_by_account_id
        instant submitted_at
        uuid submitted_by_account_id
        long version "locking ottimistico"
    }
    OPERATOR_QUARTERLY_SHEET_CATEGORIES {
        uuid sheet_id FK
        string category "RecipientCategory"
        int people_count "1..1_000_000 (persone; nuclei familiari per il gruppo NUCLEI; nessun dato PII)"
    }
    OPERATOR_QUARTERLY_SHEET_NETWORK_NODES {
        uuid sheet_id FK
        string network_node "ServiceNetworkNode"
    }
```

### 3. Ciclo di vita della scheda trimestrale (`ADR-011`)

```mermaid
stateDiagram-v2
    [*] --> Mancante: "Nessuna scheda per (operatore, trimestre)"
    Mancante --> Bozza: "POST /draft (crea bozza privata)"
    Bozza --> Bozza: "POST /draft (aggiorna campi)"
    Mancante --> Inviata: "POST /submit (trimestre chiuso, firma e invio atomico)"
    Bozza --> Inviata: "POST /submit (trimestre chiuso, firma e invio atomico)"
    Inviata --> Inviata: "Retry identico (idempotente) — modifica rifiutata"
```

---

## Ipotesi di lavoro adottate (OQ-06 e ADR-011)

- **Campi e formati (OQ-06, #221):** la scheda copre tutti i campi dell'Appendice B (anagrafica completa con codice fiscale nel formato standard italiano a 16 caratteri, tipologia `INTERNO` / `ESTERNO_TERRITORIO`, tipologia contrattuale e area/livello scelte dagli elenchi `OperatorContractType` e `OperatorContractLevel` (si salva il codice, l'etichetta serve solo a form, viste e CSV), costo orario lordo e ore prestate, totali nuclei/destinatari/accessi diretti, le 12 categorie di `RecipientCategory`, nodi e note della rete dei servizi). In bozza sono ammessi salvataggi parziali pur validando formati e intervalli dei campi valorizzati; all'invio definitivo tutte le sezioni sono obbligatorie, `Donne + Uomini` e la somma delle 4 fasce d'età devono coincidere con `totalBeneficiariesCount`, e i conteggi del gruppo `NUCLEI` non possono superare `assistedHouseholdsCount`.
- **Firma digitale semplice (`ADR-011`):** al momento dell'invio definitivo l'operatore spunta la dichiarazione di veridicità e inserisce la propria firma nominativa; il server registra nella stessa transazione `signedAt`, `submittedAt` e `submittedByAccountId` dell'account autenticato.
- **Finestra temporale e scadenza:** coerente con US-21 (`22-us-21-sezione-1-opt.md`), la bozza è consentita per il trimestre corrente e i trimestri passati (vietata per i futuri), mentre la firma e l'invio definitivo sono abilitati a trimestre chiuso (`quarter < currentQuarter`). La scadenza indicativa è fissata a `picus.reporting.submission-grace-days` giorni dopo la fine del trimestre (predefinito `7`, settimana di consegna di `ADR-011`): gli invii successivi restano consentiti e vengono segnalati con il contrassegno «Oltre scadenza» fino alla validazione definitiva della politica di blocco/riapertura in `#143`. Dal 01/12/2026, dopo la scadenza, una scheda non inviata (bozza o mancante) si mostra **Scaduta** all'operatore e al Banco, che ha il contatore «Scadute» e il filtro omonimo; resta inviabile e conta tra quelle «Da sollecitare» (stesso criterio dei [dati quantitativi OPT](22-us-21-sezione-1-opt.md)).
- **Riservatezza (`QS-04`, `US-16`):** ogni operatore legge e modifica esclusivamente la propria scheda (`operatorAccountId` ricavato da `IdentityQueryService.currentUser()`). Le bozze non sono visibili al Banco nei dettagli né negli aggregati; `/banco/reporting/sheets/{id}` restituisce `404` uniforme per schede inesistenti o ancora in bozza.

---

## Rotte, sicurezza e isolamento

| Percorso | Ruolo consentito | Azione | Protezioni |
| --- | --- | --- | --- |
| `GET /operatore/reporting/sheet` | `OPERATORE_PAGATO_DAL_BANCO` | Carica la scheda del trimestre scelto e lo storico personale | `SecurityConfiguration` (`/operatore/reporting/sheet`), `@PreAuthorize`, `operatorAccountId` da `IdentityQueryService.currentUser()` |
| `POST /operatore/reporting/sheet/draft` | `OPERATORE_PAGATO_DAL_BANCO` | Salva/aggiorna bozza privata | CSRF, validazione formati lato server, rifiuto su trimestre futuro o scheda già `SUBMITTED` |
| `POST /operatore/reporting/sheet/submit` | `OPERATORE_PAGATO_DAL_BANCO` | Firma e invia definitivamente (`Bozza -> Inviata`) | CSRF, conferma modale (`section-one-form.js` + `confirm.js`), transazione atomica e idempotente |
| `GET /banco/reporting/sheets` | `OPERATORE_BANCO` | Stato consegne operatori e aggregati delle sole schede `Inviata` | `/banco/**`, `@PreAuthorize`, `requireBanco()` nel service |
| `GET /banco/reporting/sheets/{id}` | `OPERATORE_BANCO` | Dettaglio di sola lettura di una scheda `Inviata` (`404` su bozza o assente) | `/banco/**`, `@PreAuthorize`, `requireBanco()`, filtro `isSubmitted()` |

---

## Riproduzione locale

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Con gli [account demo](01-ambiente-e-comandi.md#accesso-allapplicazione):

1. Accedi come `operatore-pagato-dal-banco` e apri «Scheda trimestrale» dal menu o dalle scorciatoie.
2. Sul trimestre corrente (`2026-Q4`) verifica che sia disponibile il solo salvataggio in bozza («Salva bozza»).
3. Seleziona un trimestre chiuso (es. `2026-Q3`), salva una bozza parziale e poi verifica da `operatore-banco` in «Schede operatori» (`/banco/reporting/sheets?quarter=2026-Q3`) che lo stato sia `Bozza` senza esporre ore, destinatari o link al dettaglio.
4. Torna come `operatore-pagato-dal-banco` su `2026-Q3`, compila tutte le 6 sezioni, spunta la dichiarazione, inserisci la firma e premi «Firma e invia al Banco»: la scheda diventa di sola lettura (`Inviata`).
5. Accedi come `operatore-banco` su «Schede operatori» (`2026-Q3`): vedi i totali aggregati aggiornati e apri il dettaglio completo della scheda inviata tramite «Apri scheda».

---

## Verifiche automatiche

- `ReportingQuarterTests` e `OperatorQuarterlySheetTests`: scadenza trimestrale, formati e limiti di tutte le 6 sezioni, validazione codice fiscale/date/decimali, invio e idempotenza, rifiuto esplicito delle modifiche post-invio.
- `OperatorQuarterlySheetServiceTests`: controllo ruoli, finestra temporale bozza/invio, aggregazione Banco sulle sole schede `Inviata` (inclusi account revocati con scheda inviata), occultamento delle bozze e `detailForBanco`.
- `JpaOperatorQuarterlySheetRepositoryTests` e `OperatorQuarterlySheetConcurrencyTests`: persistenza H2 delle collezioni (`categoryEntries`, `networkNodes`), vincolo univoco `uk_op_quarterly_sheet_acc_qtr`, invii concorrenti atomici.
- `OperatorQuarterlySheetFlowTests`, `RoleAccessMatrixTests`, `ProductionArchitectureTests`, `ApiContractsTests`, `H2PersistenceSpikeIT`: flusso end-to-end MockMvc, isolamento tra due operatori (`QS-04`), esclusione di OPT/volontari (`AC 5`), CSRF, input non validi senza HTTP 500, ArchUnit (`ADR-011`) e verifica schema tabelle.
