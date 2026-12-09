# US-21 — Dati quantitativi di Sezione 1 (OPT e Banco)

> **Versione 0.1 del 26/11/2026** · Stato: **implementata su dati e categorie di ipotesi (OQ-14), da validare con il committente** · Fonti: [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md), [03-module-view.md](../architecture/03-module-view.md), [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md), [04-product-backlog.md](../requirements/04-product-backlog.md) (US-21, #20), [05-matrice-ruolo-funzione.md](05-matrice-ruolo-funzione.md).

US-21 attiva il modulo `reporting` per raccogliere i conteggi aggregati trimestrali di Sezione 1 da parte delle OPT (inclusi accessi diretti e attività di volontari e personale) e consentirne la consultazione aggregata al Banco, senza registrare alcun dato personale degli assistiti (`QS-03`).

---

## Diagrammi del modulo `reporting` (US-21)

### 1. Architettura interna e dipendenze consentite (`ADR-003`, `ADR-011`)

```mermaid
flowchart LR
    OPT["Operatore OPT<br/>/opt/reporting/section-one"] -->|"GET, POST draft / submit"| WOpt["web<br/>OptSectionOneController"]
    Banco["Operatore Banco<br/>/banco/reporting/section-one"] -->|"GET trimestre"| WBanco["web<br/>BancoSectionOneController"]

    subgraph M["Modulo reporting"]
        WOpt --> App["application<br/>SectionOneService"]
        WBanco --> App
        App --> Dom["domain<br/>SectionOneReport, ReportingQuarter,<br/>SectionOneReportRepository"]
        Infra["infrastructure<br/>JpaSectionOneReportRepository"] -->|"implements"| Dom
        AppImpl["application<br/>SectionOneQueryServiceImpl"] -->|"implements"| Api["api<br/>SectionOneQueryService"]
        AppImpl --> App
    end

    App -->|"uses"| IdApi["identity.api<br/>IdentityQueryService"]
    App -->|"uses"| OrgApi["organizations.api<br/>OrganizationQueryService"]
    App -->|"uses"| CatApi["catalog.api<br/>CatalogQueryService"]
    US17["Futura US-17 (Export)"] -.->|"usa"| Api
```

### 2. Modello dati di Sezione 1 (`QS-01`, `QS-03`)

```mermaid
erDiagram
    SECTION_ONE_REPORTS ||--o{ SECTION_ONE_ENTRIES : "contiene conteggi (in bozza anche 0)"
    SECTION_ONE_REPORTS {
        uuid id PK
        uuid organization_id "vincolo univoco con trimestre"
        int report_year "2020..2100"
        int quarter_number "1..4"
        string status "DRAFT | SUBMITTED"
        instant updated_at
        uuid updated_by_account_id
        instant submitted_at "null in bozza"
        uuid submitted_by_account_id "null in bozza"
        long version "locking ottimistico"
    }
    SECTION_ONE_ENTRIES {
        uuid report_id FK
        uuid measure_id "misura da catalog.api"
        string category "RecipientCategory"
        int people_count "0..1_000_000 in bozza (0 per distinguere gli zeri espliciti dalle celle vuote); 1..1_000_000 all'invio (nessun dato PII)"
    }
```

### 3. Ciclo di vita della dichiarazione trimestrale (`ADR-011`)

```mermaid
stateDiagram-v2
    [*] --> Mancante: "Nessuna riga per (OPT, trimestre)"
    Mancante --> Bozza: "POST /draft (crea SectionOneReport DRAFT)"
    Bozza --> Bozza: "POST /draft (aggiorna conteggi)"
    Mancante --> Inviata: "POST /submit (trimestre chiuso, salvataggio atomico)"
    Bozza --> Inviata: "POST /submit (trimestre chiuso, conferma atomica)"
    Inviata --> Inviata: "Retry identico (idempotente) — rettifica con dati diversi rifiutata"
```

---

## Ipotesi di lavoro adottate (OQ-14 e ADR-011)

Le scelte operative seguenti sono implementate come ipotesi di lavoro in attesa delle risposte di committente, Banco e OPT. [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) è accettata dal gruppo dal 02/12/2026, ma le sue decisioni aperte restano ipotesi (#166):

- **Origine dei conteggi:** inserimento manuale da parte dell'Operatore OPT autenticato per trimestre (`YYYY-Q#`), su tutte le misure attive del catalogo (`CatalogQueryService.activeMeasures()`), così `reporting` non dipende da `providers` o `requests` e copre anche gli accessi diretti e le attività di volontari/personale.
- **Categorie (`RecipientCategory`, opzione A #166 / #221):** elenco unificato di 12 categorie allineato al modulo `Scheda operatore 1.xlsx`, diviso in quattro gruppi (`RecipientCategory.Group`): **Genere** (`Donne`, `Uomini`), **Età** (`Età < 18 anni`, `Età 18-29 anni`, `Età 30-64 anni`, `Età > 65 anni`), **Condizione** (`Persone con disabilità`, `Cittadini paesi terzi`, `Stranieri e minoranze`, `Senza dimora`, sovrapponibili) e **Nuclei accompagnati** (`Nuclei accompagnati ai servizi pubblici`, `Nuclei accompagnati ai servizi privati`, conteggi di nuclei familiari e non di persone). All'invio definitivo, per ogni misura in cui siano compilati sia **Genere** sia **Età**, i due totali devono coincidere (i salvataggi parziali in bozza restano consentiti). Uno zero inserito conta come gruppo compilato: con `Donne = 0`, `Uomini = 0` e `Età 18-29 anni = 5` l'invio è rifiutato. Un campo lasciato vuoto non compila il gruppo. In bozza gli zeri espliciti sono conservati così alla riapertura del form restano distinti dalle celle vuote; all'invio definitivo vengono salvati solo i conteggi positivi (`> 0`). I totali tra categorie diverse non vanno sommati come totale di persone distinte.
- **Finestra temporale del trimestre:** il salvataggio in bozza è consentito per i trimestri passati e per quello corrente (`Europe/Rome`) ed è vietato per i trimestri futuri; l'invio definitivo al Banco è consentito soltanto a trimestre chiuso (`quarter < currentQuarter`, decisione aperta in ADR-011 sulla scadenza di trimestre).
- **Scadenza e stato «Scaduta» (01/12/2026):** come per le schede operatori, la scadenza indicativa è `picus.reporting.submission-grace-days` giorni dopo la fine del trimestre (predefinito `7`). Dopo quella data una consegna non inviata, in bozza o assente, si mostra **Scaduta** a OPT e Banco (`SectionOneDisplayStatus.EXPIRED`, calcolato e non salvato). È solo un'etichetta: l'invio resta consentito e viene marcato **Oltre scadenza**. Il Banco vede scadenza, «Scadute» e invii oltre scadenza nel riepilogo della pagina. Il blocco dell'invio con riapertura proposto da ADR-011 non è implementato.
- **Nome nell'interfaccia:** dal 01/12/2026 le pagine si chiamano **Dati quantitativi** (OPT) e **Dati quantitativi OPT** (Banco); il testo ricorda che corrispondono alla Sezione 1 della scheda ministeriale. URL (`/…/reporting/section-one`), nome del CSV (`sezione-1`) e classi Java restano invariati.
- **Scelta del trimestre:** tutte le pagine di rendicontazione usano due tendine, **Anno** (dal 2026 all'anno corrente, una voce in più all'anno) e **Trimestre** (1–4), con i parametri `anno` e `trimestre` (frammento `fragments/trimestre.html`, `ReportingQuarterSupport`). Il parametro `quarter=YYYY-Q#` resta valido per i collegamenti; valori non validi rispondono 400. Prima c'era una finestra fissa di 6 trimestri e quelli più vecchi si raggiungevano solo dall'URL.
- **Immutabilità e gestione rettifiche dopo l'invio:** una volta confermato `Invia dati al Banco`, la dichiarazione passa in sola lettura (`SUBMITTED`). Un nuovo invio identico (doppio clic o retry concorrente) è idempotente e conserva data e account originali; un tentativo con conteggi diversi viene **rifiutato esplicitamente** con messaggio di errore senza scartare silenziosamente i dati. Eventuali riaperture/rettifiche controllate restano fuori perimetro fino alla chiusura di `ADR-011`.

---

## Rotte, sicurezza e isolamento

| Percorso | Ruolo consentito | Azione | Protezioni |
| --- | --- | --- | --- |
| `GET /opt/reporting/section-one` | `OPERATORE_OPT` | Carica prospetto del trimestre (propria OPT) e storico | `/opt/**`, `@PreAuthorize`, `organizationId` da `IdentityQueryService.currentUser()` |
| `POST /opt/reporting/section-one/draft` | `OPERATORE_OPT` | Salva/aggiorna bozza | CSRF, validazione numerica lato server, rifiuto se già `SUBMITTED` |
| `POST /opt/reporting/section-one/submit` | `OPERATORE_OPT` | Conferma definitiva (`Bozza -> Inviata`) | CSRF, conferma modale (`section-one-form.js` + `confirm.js`), transazione atomica |
| `GET /banco/reporting/section-one` | `OPERATORE_BANCO` | Consulta aggregati delle sole consegne `Inviata` e stato per OPT | `/banco/**`, `@PreAuthorize`, `requireBanco()` nel service |

---

## Verifiche automatiche

- `ReportingQuarterTests` e `SectionOneReportTests`: parsing/ordinamento trimestri, invarianti sui conteggi (`0..1_000_000`), transizione `DRAFT -> SUBMITTED`, immutabilità post-invio.
- `SectionOneServiceTests`: controllo ruoli, rifiuto misure non attive, aggregazione Banco sulle sole consegne `Inviata`, contratto `SectionOneQueryService`.
- `JpaSectionOneReportRepositoryTests` e `SectionOneConcurrencyTests`: persistenza reale su H2, vincolo univoco `uk_section_one_org_quarter`, invii concorrenti con esito atomico.
- `SectionOneConflictFlowTests`: un altro salvataggio della stessa consegna arriva prima del commit. Invio identico mostrato come «già inviati», conteggi diversi dopo la consegna rifiutati, conflitto su bozza con «Aggiornamento simultaneo rilevato». L'esito lo decide `SectionOneService` dopo aver riletto la consegna in una transazione nuova (#213).
- `SectionOneFlowTests`, `RoleAccessMatrixTests`, `ProductionArchitectureTests`, `ApiContractsTests`, `H2PersistenceSpikeIT`: flusso end-to-end MockMvc con isolamento OPT (`QS-01`), matrice ruoli, CSRF, input non validi senza HTTP 500, regole ArchUnit di `ADR-011` e verifica tabelle `section_one_reports` / `section_one_entries`.
