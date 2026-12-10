# US-06 — Profilazione degli operatori

> **Versione 0.1 del 24/11/2026** · Stato: **proposta, da validare con il gruppo**; le decisioni sugli operatori di tipo 3 sono da validare con il committente (OQ-01) · Fonti: [04-product-backlog.md](../requirements/04-product-backlog.md) (US-06), [06-open-questions-log.md](../requirements/06-open-questions-log.md) (OQ-01, OQ-16), [07-architecture-backlog.md](../architecture/07-architecture-backlog.md) (AB-10), [03-module-view.md](../architecture/03-module-view.md), [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md), [QS-04](../quality-scenarios/QS-04-protezione-dati-operatori.md), [16-us-08b-affinamento-ordine.md](16-us-08b-affinamento-ordine.md).

US-06 registra, per ogni operatore, tipologia, qualifica, territorio, modalità e contatti, così che il Banco possa proporlo per le richieste territoriali o a distanza. Prima di questa storia i profili erogatori non avevano qualifica, comuni coperti oltre al principale, né un modo per registrare gli operatori di tipo 3.

## Decisioni

Le quattro decisioni sono del PO del 24/11/2026 e restano da validare con il committente. Le decisioni 1 e 2 chiudono la parte di OQ-01 sul canale di risposta del tipo 3.

1. **Operatore di tipo 3.** La proposta arriva all'OPT di appartenenza, che si interfaccia con il suo operatore fuori da PICUS e risponde dal proprio account. Si usa il tipo erogatore `OPERATORE_OPT`, con `organizationId` = OPT di appartenenza. L'OPT non riceve i propri operatori come candidati per le proprie richieste (AB-10).
2. **Niente distanza per le OPT.** Gli operatori delle OPT lavorano sempre in presenza: la regola è nel dominio di `OperatorSheet`.
3. **Psicologi del Centro PICUS.** I due psicologi sono personale interno del Banco, disponibili a distanza. Hanno due schede «Interno pagato dal Banco · Centro PICUS» collegate al candidato Centro PICUS. US-08b non cambia: il Centro resta il ripiego a distanza.
4. **Territorio.** Il territorio è il comune principale più gli altri comuni coperti, indicati con i codici ISTAT. La prossimità di US-08a usa il comune più vicino tra quelli coperti.

Volontari e personale delle OPT non sono registrati come operatori (AC 4): il modello non ha una tipologia per loro.

## Modello

| Elemento | Dove | Cosa contiene |
| --- | --- | --- |
| `Provider` (candidato) | tabella `providers`; codici dei comuni coperti in `provider_municipalities` | Tipo interno `ProviderKind` (con `OPERATORE_OPT`); tipo pubblico `ProviderType` (con `OPERATORE_OPT`, [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §3.4); `coveredMunicipalityCodes` |
| `OperatorSheet` | tabella `operator_sheets` | Erogatore, categoria, account (solo per il Banco), qualifica (max 120 caratteri), modalità presenza e distanza, nome, telefono, email |
| `OperatorSheetCategory` | enum | `OPERATORE_DEL_BANCO`, `OPERATORE_OPT`, `CENTRO_PICUS` |

Regole nel dominio (`OperatorSheet`):

- `OPERATORE_DEL_BANCO` richiede l'account; le altre categorie non lo hanno.
- La scheda del Banco non copia nome, tipologia e contatti: restano nell'account (US-01). Nome, telefono ed email sono registrati solo per `OPERATORE_OPT` e `CENTRO_PICUS`, e sono obbligatori per queste due categorie.
- Qualifica obbligatoria. Almeno una modalità, presenza o distanza.
- `OPERATORE_OPT` è sempre in presenza (decisione 2).

I contatti degli operatori pagati dal Banco si leggono con `IdentityQueryService.findOperatorContact(UUID)`, che restituisce `OperatorContactView` (nome, tipologia, email, telefono, stato). È l'unico metodo di `identity.api` che espone contatti. Lo usa solo la scheda che vede il Banco (QS-04): nessun altro ruolo li riceve.

## Pagine e accesso

| Percorso | Cosa fa | Accesso |
| --- | --- | --- |
| `GET /banco/operators` | Elenco delle schede. Voce «Operatori» nel menu del Banco | Solo Operatore del Banco |
| `GET` e `POST /banco/operators/new?tipo=BANCO` | Nuova scheda di un operatore del Banco, collegata a un account | Solo Operatore del Banco, `POST` con CSRF |
| `GET` e `POST /banco/operators/new?tipo=OPT` | Nuova scheda di un operatore di tipo 3, con l'OPT di appartenenza | Solo Operatore del Banco, `POST` con CSRF |
| `GET` e `POST /banco/operators/{id}/edit` | Modifica di qualifica, modalità, comuni coperti, misure e contatti (dove previsti) | Solo Operatore del Banco, `POST` con CSRF; scheda inesistente: 404 |
| `GET /opt/proposals` (colonna «Erogatore») | Proposte ricevute dall'OPT: indica l'operatore di tipo 3 a cui è stata destinata | Solo proposte verso la propria organizzazione |

La regola `/banco/**` protegge le rotte, `@PreAuthorize` protegge il controller e `OperatorSheetService` controlla di nuovo il ruolo `OPERATORE_BANCO`. Le matrici di accesso sono in [05-matrice-ruolo-funzione.md](05-matrice-ruolo-funzione.md#schede-operatore-us-06-8).

## Ordinamento dei candidati

- **US-08a, prossimità** (`ProviderQueryService.findProvidersOffering(measureId, requestingOrganizationId)`): il codice ISTAT di un candidato è il comune principale più quelli coperti; il rango è il minimo tra i codici, 0 stesso comune, 1 comune confinante, 2 altro comune. Per un'OPT erogatrice vale il comune attuale dell'organizzazione. L'OPT richiedente è esclusa insieme ai suoi operatori di tipo 3.
- **US-08b, ordine secondario** (`RequestService.typeRank`): operatori pagati dal Banco 0, `OPERATORE_OPT` 1 come le OPT erogatrici, Centro PICUS 2. Solo gli operatori pagati dal Banco fanno parte del programma.
- Gli operatori di tipo 3 non sono mai a distanza. Per le richieste a distanza il ripiego resta il Centro PICUS.

## Dati demo

Il seed è in `DemoProvidersInitializer`. Tutti i contatti sono fittizi (domini `.example`).

- **Operatore pagato dal Banco** (account demo `operatore-pagato-dal-banco`): assistente sociale, in presenza; copre Napoli e Afragola, oltre a Casoria.
- **Due psicologi del Centro PICUS**: «Psicologa demo del Centro» e «Psicologo demo del Centro», qualifica Psicologo, a distanza.
- **Operatore di tipo 3 di OPT Alpha**: «Operatore demo di OPT Alpha», educatore, in presenza, comune di Napoli, misura «Accoglienza e ascolto». Risponde OPT Alpha.

## Evidenze automatiche

| Classe | Cosa verifica |
| --- | --- |
| `OperatorSheetTests` | Regole del dominio: account richiesto solo per il Banco, modalità, operatore OPT in presenza, contatti obbligatori, qualifica |
| `OperatorSheetServiceTests` | Creazione e modifica dal servizio, controllo del ruolo `OPERATORE_BANCO` |
| `OperatorSheetFlowTests` | MockMvc con sicurezza reale: elenco, creazione dei tre tipi, validazione, proposta che arriva all'OPT, modifica, 404 per scheda inesistente, rifiuto senza CSRF |
| `ProviderQueryServiceImplTests` | Prossimità con i comuni coperti; operatore di tipo 3 candidato per le altre OPT e non per la propria |
| `ProviderAccountLinkTests` | L'operatore di tipo 3 risponde tramite la sua OPT, richiede l'organizzazione e non ha un account utente |
| `ProviderTests` | Aggiornamento della copertura: nome, comune, codici ISTAT a sei cifre, misure; nome vuoto rifiutato |
| `CurrentUserServiceTests` | `findOperatorContact`: nome da profilo o username, tipologia, contatti; vuoto per altro ruolo o identificativo nullo |
| `RoleAccessMatrixTests` | `/banco/operators` e `/banco/operators/new` con tutti e quattro i ruoli |
| `ApiContractsTests` | Nuovo metodo `findOperatorContact` e record `OperatorContactView`; nessun dato identificativo nei record API |
| `ProximityOrderingIntegrationTests`, `ProviderPersistenceTests`, `ProviderQueryServiceTests` | Aggiornati per i comuni coperti e il nuovo tipo, senza nuove regole |

Prova nell'app del 24/11/2026 (H2 in memoria): suite completa con 679 test superati. Come `operatore-banco` l'elenco «Operatori» mostra le tre tipologie e i due psicologi del Centro a distanza; il form della nuova scheda di tipo 3 non offre la modalità a distanza. Il passo 3 della riproduzione (proposta all'operatore di tipo 3 e colonna «Erogatore») è verificato da `OperatorSheetFlowTests`, non a mano.

## Fuori perimetro

- Ordinamento degli operatori disponibili a distanza: oggi il ripiego a distanza è il Centro PICUS (US-08b).
- Creazione dall'interfaccia di nuovi psicologi del Centro: i due attuali vengono dal seed.
- Import massivo degli operatori.
- Conservazione dei dati di contatto degli operatori (OQ-16): non si assume alcun periodo.

## Domande aperte

- **OQ-01:** il committente deve confermare il canale di risposta del tipo 3 (decisioni 1 e 2). Finché non risponde, AB-10 resta un'ipotesi.
- **Decisioni 3 e 4:** da validare con il committente insieme al resto, come da backlog di US-06.
- **OQ-16:** per quanto tempo si conservano i dati di contatto degli operatori. Da verificare con il committente e il responsabile privacy.

## Riproduzione

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Con gli [account demo](01-ambiente-e-comandi.md):

1. Come `operatore-banco`, apri «Operatori»: l'elenco mostra la scheda del Banco, i due psicologi del Centro e l'operatore di tipo 3 di OPT Alpha.
2. Come `operatore-banco`, apri `/banco/operators/new?tipo=OPT` e registra un operatore di OPT Alpha: il modulo impone la presenza e i contatti obbligatori.
3. Come `operatore-opt` (OPT Alpha), apri «Proposte ricevute» dopo una proposta che il Banco ha destinato a un operatore di tipo 3 di OPT Alpha: la colonna «Erogatore» mostra quell'operatore.
4. Come `operatore-opt-2` (OPT Beta), `/banco/operators` risponde 403.
