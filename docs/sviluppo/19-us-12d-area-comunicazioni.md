# US-12d — Area comunicazioni dei destinatari e persistenza dei messaggi

> **Versione 0.1 del 24/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [issue #147](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/147) (sub-issue di US-12, #15), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md) §1, §4, §5, §7, [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) §2, [ADR-004](../adr/ADR-004-strategia-di-persistenza.md).

US-12a, US-12b e US-12c sono state chiuse, ma in `main` l'area dei destinatari era raggiungibile solo scrivendo l'indirizzo, senza layout, aperta a ogni utente autenticato, senza dettaglio né apertura, e i destinatari non venivano salvati all'invio. Questa storia completa quei punti seguendo ADR-010.

## Come si salvano i messaggi

### Prima

| Aspetto | Com'era | Problema |
| --- | --- | --- |
| Destinatari | «Tutte le OPT» e «tutti gli operatori»: si salvava solo il tipo (`ALL_*`); gruppi ed esclusioni: solo gli UUID (`SPECIFIC_*`) | Visibilità calcolata alla lettura: un'OPT registrata dopo vedeva le comunicazioni passate. Nessuna riga per destinatario su cui registrare apertura e conferma (US-14). Contrario a #124 AC 2 e ADR-007 §2 |
| Modello | `domain.Communication` più `CommunicationEntity` duplicata, enum `domain.RecipientGroupType`, bean `Clock` | ADR-010 §3 chiede un solo modello |
| Immutabilità | Nessuna modifica o cancellazione | Già conforme |
| Allegati | `communication_attachments`, `@Lob`, nella transazione di invio | Già conforme per la demo |
| Database | H2 in memoria, `ddl-auto: create-drop` | Ogni riavvio cancella tutte le comunicazioni |

### Adesso

- **Snapshot dei destinatari.** All'invio, nella stessa transazione della comunicazione, si scrive una riga per destinatario in `communication_recipients` (entità `domain.CommunicationRecipient`): comunicazione, tipo (`OPT` o `OPERATORE`), identificativo dell'organizzazione o dell'account, nome copiato all'invio. Un vincolo univoco impedisce righe doppie per lo stesso destinatario; un indice serve la lettura per destinatario.
- **Visibilità solo dallo snapshot.** Area comunicazioni, `listForOrganization`, `listForOperator` e download degli allegati leggono le righe. «Tutte le OPT» vuol dire le OPT che esistevano all'invio. Una modifica successiva di un gruppo o dell'anagrafica non cambia le comunicazioni già inviate.
- **Apertura sulla riga.** `opened_at` e `opened_by_account_id` registrano la prima apertura con un aggiornamento condizionale (`... WHERE id = :id AND opened_at IS NULL`): una seconda apertura o una richiesta concorrente non la cambia. US-14 aggiunge `confirmed_at` e `confirmed_by_account_id` alla stessa riga ([guida US-14](20-us-14-conferma-lettura.md)).

### Cosa resta

- `CommunicationEntity`, `domain.RecipientGroupType` (con le colonne `recipient_group`, `communication_target_organizations`, `communication_target_operators`, ora solo descrittive) e il bean `Clock` vanno ancora tolti (ADR-010 passo 2).
- **H2 in memoria**: ogni riavvio cancella comunicazioni, destinatari e allegati. È la scelta di ADR-004 per sviluppo e demo; prima dei dati reali servono PostgreSQL, migrazioni e prove di ripristino (AB-04, AB-08). Non fa parte di questa storia.

## Area comunicazioni

| Percorso | Cosa fa |
| --- | --- |
| `GET /communications` | Comunicazioni ricevute, dalla più recente; le non lette con «Da leggere», tipologia, data, numero di allegati e inizio del testo. Voce «Comunicazioni» nel menu di OPT e operatore, con il numero delle non lette |
| `POST /communications/{id}/open` | Pulsante «Leggi» di ogni comunicazione: registra la prima apertura e porta al dettaglio (Post-Redirect-Get, CSRF) |
| `GET /communications/{id}` | Dettaglio di sola lettura: oggetto, mittente («Banco, Centro Operativo Regionale»), data, tipologia, apertura, testo e allegati. Non registra l'apertura: un GET può partire per un precaricamento senza che la persona abbia letto (ADR-010 §7) |

Solo Operatore OPT e operatore pagato dal Banco: regola in `SecurityConfiguration` e `@PreAuthorize`; Banco e Amministratore Account ricevono 403. La visibilità la decide una sola classe, `CommunicationAccessPolicy`, dall'utente autenticato (mai da parametri del client). Una comunicazione di altri risponde 404, come una che non esiste.

Il badge del menu passa dal contratto `communications.api.CommunicationInboxQueryService`, usato solo da `shell` (ADR-010 §5).

## Riproduzione

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Con gli [account demo](01-ambiente-e-comandi.md):

1. Come `operatore-banco` apri «Comunicazioni» e invia una comunicazione a «Tutte le OPT», escludendo «OPT Beta».
2. Come `operatore-opt` (OPT Alpha): nel menu «Comunicazioni» ha il contatore 1; nell'area la comunicazione è «Da leggere». Premi «Leggi»: si apre il dettaglio e il contatore sparisce.
3. Come `operatore-opt-2` (OPT Beta): la comunicazione non c'è; il suo indirizzo `/communications/{id}` risponde 404.
4. Come `operatore-banco` o `amministratore-account`, `/communications` risponde 403.

## Evidenze automatiche

- `CommunicationInboxFlowTests`: snapshot all'invio, isolamento tra due OPT, 404 uniforme, GET del dettaglio che non registra l'apertura, seconda apertura che non cambia la prima, ruoli, CSRF, badge nel menu di OPT e operatore.
- `CommunicationServiceTests`: una riga per destinatario all'invio; senza riga nessuna comunicazione.
- `CommunicationAttachmentServiceTests`, `CommunicationAttachmentFlowTests`: il download degli allegati usa la stessa regola di accesso.
- `RoleAccessMatrixTests`: `/communications` con i quattro ruoli. `ApiContractsTests`: il nuovo contratto. `ShellUserTests`: il badge.
