# US-14 — Notifiche e conferma di lettura

> **Versione 0.1 del 24/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [issue #18](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/18) (EPIC-05, #28), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md) §1, §4, §5, §7 (passo 7), [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) §3, [QS-09](../quality-scenarios/QS-09-prova-di-lettura.md), [guida US-12d](19-us-12d-area-comunicazioni.md).

Il Banco deve poter dimostrare chi ha letto una comunicazione e quando, e vedere chi non l'ha ancora letta, senza telefonare. Questa storia completa il passo 7 di ADR-010: aggiunge la conferma di lettura alla riga destinatario salvata all'invio (US-12d) e le statistiche lato Banco.

## Criteri di accettazione

| Criterio | Come è realizzato |
| --- | --- |
| All'apertura il sistema registra data e ora; il destinatario può confermare | L'apertura è già registrata da `POST /communications/{id}/open` (US-12d). Nel dettaglio compare il riquadro «Conferma di lettura» con il pulsante «Confermo di aver letto» (`POST /communications/{id}/confirm`, CSRF): salva `confirmed_at` e `confirmed_by_account_id` della **prima** conferma. Se l'apertura manca, la registra insieme |
| La notifica resta visibile finché la comunicazione non è letta | Il badge «Comunicazioni» del menu e l'etichetta «Da leggere» restano finché la comunicazione non viene aperta o confermata (ADR-010 §5). Dopo l'apertura, finché manca la conferma, l'elenco mostra «Lettura da confermare» |
| Il Banco vede la percentuale di lettura e chi non ha letto | Nell'elenco `/banco/communications` la colonna «Conferme di lettura» (per esempio «1 su 2 (50%)») porta al dettaglio `GET /banco/communications/{id}`: percentuale, barra, numero di aperture, elenco «Non hanno ancora confermato» (con «non ancora aperta» oppure «aperta il …, senza conferma») |
| Il log di lettura è conservato per tracciabilità | Il «Registro di lettura» del dettaglio Banco mostra per ogni destinatario la prima apertura e la prima conferma. Le colonne si scrivono solo con aggiornamenti condizionali (`... WHERE confirmed_at IS NULL`): nessun caso d'uso le modifica o le cancella, e la comunicazione è immutabile (ADR-010 §1). Ogni prima conferma è anche scritta nel log applicativo |

Le statistiche contano solo le **conferme**: l'apertura è un'informazione in più, non una prova di lettura (ADR-010 §1). La percentuale è arrotondata per difetto, così 100% compare solo quando hanno confermato tutti.

## Modello

Nessuna tabella nuova: due colonne in `communication_recipients` (entità `domain.CommunicationRecipient`).

| Colonna | Significato |
| --- | --- |
| `confirmed_at` | Data e ora della prima conferma |
| `confirmed_by_account_id` | Account che ha confermato per primo. Per un'OPT basta una conferma dell'organizzazione e si registra l'operatore che l'ha data (ipotesi di ADR-007 sulla granularità, da confermare con OQ-13) |

`CommunicationRecipientRepository.markConfirmed` è l'aggiornamento condizionale atomico; `CommunicationInboxService.confirm` lo chiama dopo `markOpened`, rilegge la riga e restituisce la conferma registrata. Con due POST concorrenti ne vince uno e l'altro riceve la stessa ricevuta.

Lato Banco, `CommunicationService.detailForBanco` costruisce `BancoCommunicationDetailView` (registro e mancanti) e `readingStats` i conteggi `ReadingStats` della colonna dell'elenco.

## Percorsi

| Percorso | Ruolo | Cosa fa |
| --- | --- | --- |
| `POST /communications/{id}/confirm` | OPT, operatore | Prima conferma di lettura, PRG verso il dettaglio con messaggio «Lettura confermata». Comunicazione assente o di altri: 404 uniforme |
| `GET /banco/communications/{id}` | Banco | Stato di lettura: percentuale, non confermate, registro, testo e allegati. Comunicazione assente: 404 |

Entrambi rientrano nelle regole già presenti in `SecurityConfiguration` (`/communications/**`, `/banco/**`) e nei `@PreAuthorize` dei controller; nessuna nuova API tra moduli.

## Riproduzione

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Con gli [account demo](01-ambiente-e-comandi.md):

1. Come `operatore-banco` apri «Comunicazioni» e invia una comunicazione a «Tutte le OPT». Nella tabella «Comunicazioni inviate» la colonna «Conferme di lettura» mostra «0 su N (0%)».
2. Come `operatore-opt` (OPT Alpha) apri «Comunicazioni», premi «Leggi»: il contatore del menu sparisce e la comunicazione resta con «Lettura da confermare». Nel dettaglio premi «Confermo di aver letto»: compare «Lettura confermata» con data e ora.
3. Come `operatore-opt-2` (OPT Beta) premi solo «Leggi», senza confermare.
4. Come `operatore-banco` apri la comunicazione dall'elenco: la percentuale conta solo Alpha; Beta compare tra chi non ha confermato, «aperta il …, senza conferma»; il registro mostra date e ore di entrambi.

## Evidenze automatiche

- `CommunicationReadReceiptFlowTests`: conferma con data e account, seconda conferma che non cambia la prima, conferma senza apertura che registra anche l'apertura e spegne il badge, percentuale e mancanti calcolati sulle sole conferme, colonna dell'elenco Banco, operatore destinatario, isolamento tra due OPT e 404 uniforme, ruoli e CSRF.
- `ConcurrentReadConfirmationTests`: quattro conferme concorrenti dello stesso destinatario conservano una sola conferma, restituita a tutte le richieste.

## Fuori da questa storia

- Sollecito automatico ai non lettori (OQ-13) e canali esterni come email o SMS (OQ-04): con la sola Web App chi non entra non vede la notifica.
- Nome dell'operatore OPT che ha confermato nel registro del Banco: oggi si salva l'account, ma `identity.api` non espone ancora la lettura del nome per identificativo.
- Durata di conservazione del registro (OQ-16) ed esportazione del registro.
