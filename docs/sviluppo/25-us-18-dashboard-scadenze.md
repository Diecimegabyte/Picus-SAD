# US-18 — Dashboard delle schede e sollecito a chi non ha inviato

> **Versione 0.1 del 27/11/2026** · Stato: **implementata** · Issue: [#23](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/23) · Branch: `feature/us-18-dashboard-scadenze` · Fonti: [04-product-backlog.md](../requirements/04-product-backlog.md) (US-18), [ADR-011](../adr/ADR-011-confine-reporting-e-ciclo-trimestrale.md) (OQ-13), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md) §2, [23-us-15-scheda-trimestrale.md](23-us-15-scheda-trimestrale.md), [QS-09](../quality-scenarios/QS-09-prova-di-lettura.md).

Il Banco vede, per il trimestre scelto, lo stato della scheda di ogni operatore pagato dal Banco (Bozza, Inviata, Mancante) e prepara con un clic un sollecito per chi non ha ancora inviato. Il sollecito è una normale comunicazione di US-12: il Banco la rilegge e la invia, gli operatori la trovano nella loro area comunicazioni e la conferma di lettura resta nel modulo `communications`.

---

## 1. Criteri di accettazione

| AC | Testo | Come è soddisfatto | Prova |
| --- | --- | --- | --- |
| 1 | La dashboard mostra l'elenco degli operatori e lo stato della scheda (Bozza, Inviata, Mancante) | La pagina di US-15 `GET /banco/reporting/sheets` già elencava gli operatori con lo stato. US-18 aggiunge il filtro **Mostra** (Tutti, Da sollecitare, Mancante, Bozza, Inviata) con «Azzera filtro» e il conteggio degli operatori mostrati | `BancoSheetsReminderFlowTests.theReminderGoesOnlyToWhoHasNotSubmitted` |
| 2 | Il Banco può inviare un sollecito a chi non ha consegnato usando il canale delle comunicazioni (US-12) verso un gruppo di operatori | Riquadro **Sollecito a chi non ha inviato** con il pulsante «Prepara il sollecito (N)». Con una `POST /banco/communications/prefill` apre il form di invio già compilato: destinatari «Operatori scelti uno per uno» con spuntati gli operatori da sollecitare, tipologia «Promemoria Scadenza Scheda Trimestrale», oggetto e testo con trimestre e scadenza | `BancoSheetsReminderFlowTests` (8 test), `RecipientResolverTests.chosenOperatorsReceiveItAndInactiveOnesAreIgnored` |

«Da sollecitare» vuol dire: account attivo e scheda in **Bozza**, **Mancante** o, dopo la scadenza indicativa, **Scaduta**. Gli account revocati restano nell'elenco, come in US-15, ma non entrano nel sollecito.

Il sollecito compare solo per i **trimestri chiusi**. Prima della chiusura la scheda non si può inviare (US-15, `submitForCurrentOperator`), quindi nessuno è in ritardo: il riquadro dice da che giorno si potrà inviare e rimanda alle comunicazioni per un promemoria anticipato, che la storia lascia a US-12.

## 2. Decisioni prese

| Tema | Decisione | Alternativa scartata |
| --- | --- | --- |
| Automazione (OQ-13) | **Sollecito manuale** proposto da ADR-011: la dashboard prepara, il Banco invia | Invio automatico alla scadenza: richiede un arco `reporting → communications.api` o il contrario, quindi un nuovo ADR e regole ArchUnit diverse |
| Come passano i destinatari | **Un form `POST` di sola preparazione** verso `/banco/communications/prefill`, con gli operatori in campi nascosti. `reporting` non importa nulla di `communications` | Chiamata diretta a un servizio di `communications`: vietata da ADR-010 §3. Link `GET` con un `selectedIds` per operatore: con 200 operatori l'URL supera 10 KB e il server risponde `400` prima di aprire il form (review di Gaggu097). Identificativo temporaneo in sessione: funziona, ma conserva stato sul server senza bisogno |
| Trimestre in corso | **Nessun sollecito** finché il trimestre non è chiuso | Promemoria anticipato con un testo diverso: la storia parla di chi è «in ritardo» e affida il promemoria di scadenza a US-12 |
| Tipo di destinatario | Nuovo `AudienceType.OPERATORI_SCELTI`: il Banco spunta chi riceve | Gruppo composto a mano (ADR-010 §2): obbligherebbe a creare un gruppo permanente per ogni sollecito. «Tutti gli operatori» con esclusioni: funziona, ma lo storico direbbe «Tutti gli operatori, tranne 4» invece di «3 operatori scelti» |
| Chi sollecitare | Bozza e Mancante, solo account attivi | Solo Mancante: chi ha una bozza non ha comunque consegnato |
| Testo proposto | Oggetto «Sollecito: scheda trimestrale del …», testo con la scadenza indicativa e la voce di menu «Scheda trimestrale». Il Banco può cambiarlo | Testo fisso non modificabile |

## 3. Architettura e MVC

```mermaid
flowchart LR
    subgraph reporting
        RC["web: BancoOperatorSheetsController"] --> RS["application: OperatorQuarterlySheetService"]
        RC --> RV["template: reporting/banco-operator-sheets"]
    end
    RV -- "form POST /banco/communications/prefill (audience, selectedIds, …)" --> CC
    subgraph communications
        CC["web: BancoCommunicationController"] --> CS["application: CommunicationService"]
        CS --> RR["application: RecipientResolver"]
        RR --> ID["identity.api: findActiveOperators"]
        CS --> SNAP["domain: communication_recipients (snapshot)"]
    end
```

Nessun nuovo arco tra moduli: la [module view](../architecture/03-module-view.md) e i [contratti API](../architecture/09-api-dei-moduli.md) non cambiano. `AudienceType` è in `communications.domain`, non nel package `api`.

### Cosa cambia per file

| Livello | File | Modifica |
| --- | --- | --- |
| `reporting.web` | `BancoOperatorSheetsController` | Parametro `stato` (enum `StatusFilter`, valore sconosciuto `400`), righe filtrate, conteggio, `quarterOpen` e bozza del sollecito (`ReminderDraft`) solo per i trimestri chiusi |
| template | `reporting/banco-operator-sheets.html` | Riquadro del sollecito come form `POST` con campi nascosti, nota per il trimestre in corso, filtro «Mostra» con «Azzera filtro», tabella sulle righe filtrate |
| `communications.domain` | `AudienceType` | Valore `OPERATORI_SCELTI` |
| `communications.application` | `RecipientResolver` | Con `OPERATORI_SCELTI` tiene solo gli operatori attivi spuntati. Nessuna spunta o solo account non più attivi: invio rifiutato. Salva come `SPECIFIC_OPERATORS`, etichetta «N operatori scelti» |
| `communications.application` | `CreateCommunicationCommand`, `CommunicationService` | Campo `selectedIds`, incluso nell'impronta dell'invio idempotente; metodo `selectableOperators()` |
| `communications.web` | `CreateCommunicationForm`, `BancoCommunicationController` | Campo `selectedIds`, `prefilled(...)`, validazione «Spunta almeno un operatore»; `GET /banco/communications` e `POST /banco/communications/prefill` accettano `title`, `content`, `category`, `audience`, `selectedIds` facoltativi |
| template e script | `communications/banco-list.html`, `communication-form.js` | Sezione «Scegli gli operatori» con le caselle; il conteggio conta le spunte invece di sottrarle |

## 4. Sicurezza

- Le due pagine restano solo per il Banco (`/banco/**` e `@PreAuthorize`). L'invio richiede CSRF come prima.
- La preparazione porta solo identificativi di account e testo del messaggio, nessun dato degli assistiti né dati della scheda (QS-03, QS-04). Essendo una `POST`, richiede il token CSRF e gli identificativi non finiscono nei log degli URL.
- `/prefill` non salva e non invia nulla: senza il `POST /banco/communications` del Banco non parte nessuna comunicazione.
- Gli identificativi proposti sono filtrati di nuovo all'invio: un account revocato nel frattempo, o un id inventato, non riceve nulla.

## 5. Prova manuale

1. Accedi come `operatore-banco` (password `picus-demo`) e apri **Schede operatori**.
2. Scegli il trimestre precedente: l'operatore demo risulta **Mancante** e il riquadro mostra «Prepara il sollecito (1)».
3. Scegli **Mostra › Da sollecitare**: resta solo chi non ha inviato. «Azzera filtro» riporta all'elenco completo.
4. Premi **Prepara il sollecito**: il form comunicazioni si apre con «Operatori scelti uno per uno», l'operatore spuntato e il conteggio «1 destinatario su 1».
5. Invia. Accedi come `operatore-pagato-dal-banco`: il sollecito è in **Comunicazioni**, con il badge dei non letti.
6. Come operatore invia la scheda, poi torna come Banco: il riquadro dice che non c'è nessuno da sollecitare.
7. Scegli il trimestre corrente: al posto del pulsante il riquadro dice che il trimestre non è ancora chiuso e da che giorno si potrà inviare la scheda.

## 6. Limiti noti

- Il sollecito non è automatico (OQ-13 resta «Sollecito manuale» finché il committente non chiede altro).
- La dashboard non sa se un sollecito è già stato mandato per quel trimestre: lo storico è nella pagina **Comunicazioni**.
