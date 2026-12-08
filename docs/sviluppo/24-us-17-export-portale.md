# US-17 — Riepilogo trimestrale per il portale ministeriale (design)

> **Versione 0.1 del 26/11/2026** · Stato: **implementata su ipotesi (OQ-14, OQ-15), da validare con il committente** · Issue: [#22](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/22) · Fonti: [04-product-backlog.md](../requirements/04-product-backlog.md) (US-17), [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md), [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md), [22-us-21-sezione-1-opt.md](22-us-21-sezione-1-opt.md), [23-us-15-scheda-trimestrale.md](23-us-15-scheda-trimestrale.md), [OQ-15](../requirements/06-open-questions-log.md).

Il Banco sceglie un trimestre e ottiene un riepilogo consolidato con tre sezioni: schede degli operatori (US-15), attività per OPT e aggregati di Sezione 1 (US-21). Lo consulta a schermo e lo scarica in CSV per compilare a mano il portale del Ministero, che non accetta upload né API.

---

## 1. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Riproducibilità (OQ-15) | Vista **sempre ricalcolata** dalle consegne `Inviata`; nessuno snapshot né nuova tabella | Snapshot del consolidato alla consegna (aggiungibile dopo senza rompere questa scelta) |
| Sezione schede | **Una riga per operatore più i totali** | Solo aggregati; entrambe in sezioni separate |
| Codice fiscale | **Incluso nel solo CSV `operatori`** dalla #174 (08/12/2026), con data e luogo di nascita ricavati dal codice fiscale: li chiede il modulo ministeriale della scheda. Non compaiono nella pagina del riepilogo | Escluso, come fino alla #174 |
| Sezione per OPT | Assistiti (da Sezione 1 inviata), richieste fatte, richieste **accettate dall'erogatore** | Colonna rifiutate (scartata dal PO); "prestazioni erogate" (PICUS non registra l'erogazione, OQ-17) |
| Lettura delle richieste | Nuovo contratto `requests.api.RequestStatisticsQueryService` e nuovo arco `reporting → requests.api` | Metodo Banco nell'attuale `RequestQueryService` (contratto solo OPT); composizione nel web di `shell` |
| Formato | CSV scritto a mano, un file per sezione, separatore `;`, UTF-8 con BOM | Excel nativo (il CSV si apre già in Excel); libreria CSV |
| Base del branch | `feature/us-17-export-portale` da `feature/us-15-scheda-trimestrale` (PR #162), rebase su `main` dopo il merge | Attendere il merge; dividere in due PR |

## 2. Architettura e MVC

La storia rispetta MVC come il resto del progetto (ADR-002, ADR-003, [13-audit-mvc-antipattern.md](13-audit-mvc-antipattern.md)): controller sottili, logica in `application`, viste che ricevono solo record `*View`, mai entità di `domain`.

```mermaid
flowchart LR
    subgraph reporting
        C["web: BancoQuarterlySummaryController"] --> S["application: QuarterlySummaryService"]
        C --> CSV["application: QuarterlySummaryCsv"]
        S --> R1["domain: OperatorQuarterlySheetRepository"]
        S --> R2["domain: SectionOneReportRepository"]
        S --> Q1["api: SectionOneQueryService"]
    end
    S --> RQ["requests.api: RequestStatisticsQueryService (nuovo)"]
    S --> OR["organizations.api: OrganizationQueryService"]
    C --> V["template: reporting/banco-quarterly-summary"]
```

### Model (`reporting/application`, record immutabili)

* `QuarterlySummaryView`: trimestre, righe operatori, totali operatori, righe OPT, `optAssistedByCategoryTotals` (somma degli assistiti per categoria su tutte le righe OPT), `optAssistedTotal` (somma degli assistiti per misura, Donne + Uomini, di tutte le righe OPT), totali richieste create e accettate, `SectionOneAggregateView`.
* `OperatorSummaryRowView`: nome, cognome, tipo operatore, tipo e livello di contratto, costo orario lordo, ore lavorate, costo stimato (`estimatedTotalGrossCost()` di US-15), nuclei assistiti, beneficiari, accessi diretti e conteggi per ciascuna delle 12 categorie di `RecipientCategory` (in ordine di enum, 0 se assente). `OperatorSummaryTotalsView` espone i corrispondenti totali per ore, costo, nuclei, beneficiari, accessi diretti e per ciascuna categoria.
* `OptSummaryRowView`: nome OPT, Sezione 1 inviata sì/no, assistiti per categoria (`RecipientCategory`), assistiti per misura (`assistedTotal`: Donne + Uomini su tutte le misure), richieste fatte, richieste accettate. Genere ed Età ripartiscono i destinatari per misura, le Condizioni si sovrappongono e i Nuclei accompagnati contano nuclei familiari (non persone).

### Logica (`reporting/application`)

* `QuarterlySummaryService.summaryFor(ReportingQuarter)`: `@Transactional(readOnly = true)`. Il controllo del ruolo non è un `@PreAuthorize` sul service: il metodo privato `requireBanco()` legge l'utente corrente da `IdentityQueryService` e, se il ruolo non è `OPERATORE_BANCO`, lancia `AccessDeniedException`. `@PreAuthorize("hasRole('OPERATORE_BANCO')")` resta sul controller.
* `QuarterlySummaryCsv`: da `QuarterlySummaryView` a byte CSV, una funzione per sezione. Sta in `application` perché è formattazione dei dati e non HTTP; si testa senza MockMvc.

### Controller (`reporting/web/BancoQuarterlySummaryController`, `/banco/reporting/summary`)

* `GET ?quarter=YYYY-Q#` → vista `reporting/banco-quarterly-summary`: selettore del trimestre (riuso di `parseQuarterOr400` e `ReportingQuarter.recentQuarters`), tre tabelle, tre pulsanti di download.
* `GET /export/{sezione}.csv?quarter=` con `{sezione}` ∈ `operatori`, `opt`, `sezione-1` → `ResponseEntity<Resource>`, `text/csv; charset=UTF-8`, `Content-Disposition: attachment; filename="picus-<sezione>-<YYYY-Q#>.csv"`, come in `CommunicationAttachmentController`. Valore diverso → 404.
* `@PreAuthorize("hasRole('OPERATORE_BANCO')")` sulla classe. Link nella home Banco (`requests/banco.html`), dopo «Schede operatori».

### Nuovo contratto in `requests`

```java
// requests.api
public interface RequestStatisticsQueryService {
    /** Conteggi per OPT nell'intervallo semiaperto [from, to). Solo OPERATORE_BANCO. */
    List<OrganizationRequestCountView> countByOrganization(Instant from, Instant to);
}
public record OrganizationRequestCountView(UUID organizationId, long created, long accepted) {}
```

* `created`: richieste con `createdAt` in `[from, to)`.
* `accepted`: richieste in stato `ACCETTATA` con `resolvedAt` in `[from, to)`.
* Implementazione in `requests/application` con query aggregata (`GROUP BY organizationId`) sul repository di `requests`. Nessun dato degli assistiti.

### Regole e documenti da aggiornare

* `ProductionArchitectureTests.reportingDependsOnlyOnAllowedModuleApis`: aggiunta di `requests.api..` (restano vietati `requests.domain` e `requests.application`).
* `ApiContractsTests`: nuovo contratto.
* `09-api-dei-moduli.md`: nuova sezione del contratto e "Modifica registrata", da approvare dal gruppo prima del merge.
* ADR-011: modifica registrata per l'arco `reporting → requests.api`.
* `03-module-view.md`: US-17 implementata; `05-matrice-ruolo-funzione.md`: nuove rotte Banco; `06-open-questions-log.md`: OQ-15 con la scelta della vista ricalcolata e il codice fiscale in sospeso.

## 3. Flusso dei dati

`summaryFor(q)` in una transazione di sola lettura:

1. **Schede:** `OperatorQuarterlySheetRepository.findByQuarter(q)`, filtrate con `isSubmitted()`. Righe ordinate per cognome e nome; totali per ore, costo stimato, nuclei, beneficiari, accessi diretti e per tutte le 12 categorie di `RecipientCategory` (esposte anche nel CSV `operatori`).
2. **Sezione 1 per OPT:** consegne `SUBMITTED` del trimestre dal repository di `reporting`, raggruppate per `organizationId`, con totale per categoria e il totale "Subtotale dichiarato Donne + Uomini" (solo Donne e Uomini, per il motivo in §2).
3. **Richieste:** `countByOrganization(q.startInstant(), q.endInstant())`.
4. **Nomi OPT:** `organizations.api`.
5. **Unione per OPT:** una OPT compare se ha inviato la Sezione 1 **oppure** ha almeno una richiesta creata o accettata nel trimestre. Sezione 1 mancante → "non inviata"; richieste mancanti → 0. Ordine per nome OPT.
6. **Aggregati di Sezione 1:** riuso di `SectionOneQueryService.aggregateForQuarter`.

`ReportingQuarter` riceve `startInstant()` ed `endInstant()` (inizio del trimestre e del successivo, fuso `Europe/Rome`).

Oggi né la scheda né la Sezione 1 hanno una rettifica dopo l'invio: una consegna `SUBMITTED` è definitiva, quindi il caso "rettifica in corso" di ADR-011 non si presenta.

## 4. Casi limite ed errori

| Caso | Comportamento |
| --- | --- |
| Trimestre senza dati | Pagina con tabelle vuote e messaggio; CSV con la sola intestazione |
| Trimestre malformato o fuori range | 400 (`parseQuarterOr400`) |
| Sezione CSV inesistente | 404 |
| Utente non Banco | 403 su controller, `QuarterlySummaryService` e `RequestStatisticsQueryService` |
| Bozze | Sempre escluse da schede e Sezione 1 |
| Richiesta creata in un trimestre e accettata nel successivo | "Fatta" nel primo, "accettata" nel secondo; ogni colonna segue la propria data, spiegato nella pagina |
| Celle che iniziano con `=`, `+`, `-`, `@`, tab o CR | Prefisso apice (CSV injection) |
| Virgolette, `;`, a capo | Campo tra virgolette con virgolette raddoppiate (RFC 4180) |
| Decimali | Virgola come separatore decimale (Excel italiano) |

**Privacy:** nessun dato degli assistiti (QS-03). Dell'operatore escono solo nome e cognome. Il CSV è generato a ogni richiesta e non salvato (OQ-16).

## 5. Test (TDD)

| Livello | Classe | Casi |
| --- | --- | --- |
| domain | `ReportingQuarterTests` | `startInstant`/`endInstant`, anche a cavallo dell'ora legale |
| requests | `RequestStatisticsQueryServiceImplTests` | create dentro e fuori intervallo; accettate nel trimestre successivo; rifiutate non contate; due OPT; istante uguale a `to` escluso; 403 per OPT e operatore |
| reporting/application | `QuarterlySummaryServiceTests` | bozze escluse; totali; ordinamento per cognome; OPT con richieste senza Sezione 1; OPT con Sezione 1 senza richieste; trimestre vuoto; 403 |
| reporting/application | `QuarterlySummaryCsvTests` | intestazioni, `;`, BOM; escaping; CSV injection (`=HYPERLINK(...)`); decimali con virgola; nessuna colonna codice fiscale, data o luogo di nascita |
| reporting/web | `QuarterlySummaryFlowTests` | pagina 200 Banco, 403 OPT e operatore; 400 trimestre malformato; tre CSV con `Content-Type` e `Content-Disposition`; 404 sezione inesistente; bozze assenti da HTML e CSV |
| architettura | `ProductionArchitectureTests`, `ApiContractsTests` | nuovo arco ammesso, `requests.domain`/`application` ancora vietati; nuovo contratto |
| permessi | `RoleAccessMatrixTests` | rotte `/banco/reporting/summary/**` |

Verifica finale: `mvn verify` completo (Maven di sistema, il wrapper non c'è).

## 6. Fuori ambito

* Snapshot o versionamento del consegnato (OQ-15, alternativa).
* Export Excel nativo, upload o API verso il portale, SPID.
* Codice fiscale, finché OQ-15 non lo chiarisce.
* Conteggio delle prestazioni effettivamente erogate (OQ-17).
* Dashboard di stato e solleciti (US-18).
