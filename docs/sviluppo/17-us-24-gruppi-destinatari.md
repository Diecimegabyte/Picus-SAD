# US-24 — Gruppi di destinatari

> **Versione 0.2 del 23/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [issue #16](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/16), [backlog](../requirements/04-product-backlog.md) US-24, [ADR-009](../adr/ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md), [ADR-010](../adr/ADR-010-struttura-del-modulo-communications.md) §2 e passo 4, [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) §2, [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §3.6, OQ-12.

> **Revisione del 23/11/2026 (v0.2):** criterio 3 completato con il passo 4 di ADR-010: il form di invio di US-12 permette di scegliere un gruppo ed escludere singoli destinatari. Comuni dei dati demo allineati ai codici ISTAT di `main`.

Il Banco definisce gruppi di OPT e di operatori pagati dal Banco, per indirizzare le comunicazioni solo ai destinatari interessati. La storia attiva il modulo `communications` (ADR-009, accettata il 02/12/2026). I gruppi si usano nel form di invio delle comunicazioni (US-12), dove il Banco può anche escludere singoli destinatari da quell'invio.

## Criteri di accettazione e dove sono soddisfatti

| Criterio | Come | Verifica |
| --- | --- | --- |
| 1. Il Banco crea, modifica ed elimina gruppi di OPT e gruppi di operatori | Pagine `/banco/recipient-groups` (elenco, nuovo, dettaglio, modifica, eliminazione con conferma). Voce «Gruppi destinatari» nel menu del Banco | `RecipientGroupFlowTests`: percorso Banco, rifiuto per gli altri ruoli, CSRF, 404 |
| 2. Composizione per tipologia (parrocchie, Comuni, Protezioni Civili) o a mano | Nel form si sceglie OPT o operatori, poi «Per tipologia» (una tipologia) o «A mano» (caselle). Per le OPT la tipologia si imposta dall'anagrafica (`/admin/organizations/{id}/edit`); per gli operatori è quella del profilo | `RecipientGroupServiceTests`, `RecipientGroupFlowTests`, `AccountAdministrationFlowTests` |
| 3. Il Banco esclude singoli destinatari da un invio | Nel form di invio `/banco/communications` si sceglie «Un gruppo di destinatari» e si spunta chi escludere da questo invio. `RecipientResolver` (ADR-010 §2) risolve il gruppo, toglie gli esclusi e salva gli identificativi; le esclusioni valgono anche per «Tutte le OPT» e «Tutti gli operatori» | `GroupCommunicationFlowTests`, `RecipientResolverTests`, `publicApiResolvesGroupWithPointExclusionsForUs12` |

## Regole del gruppo

- Nome obbligatorio (massimo 150 caratteri) e unico senza distinzione tra maiuscole e minuscole. Descrizione facoltativa (massimo 1000).
- **Per tipologia:** il gruppo salva solo la tipologia. Comprende le OPT o gli operatori che l'hanno oggi, anche quelli aggiunti dopo la creazione del gruppo. Il confronto ignora maiuscole e spazi.
- **A mano:** il gruppo salva gli UUID spuntati. Il servizio tiene solo gli identificativi che esistono per la tipologia di destinatari scelta: un'OPT non entra in un gruppo di operatori, un identificativo inventato non viene salvato. Se non ne resta nessuno, il form mostra un errore.
- Un account operatore revocato esce dai gruppi, perché `identity.api` restituisce solo gli operatori attivi.
- Eliminare un gruppo non tocca OPT e account.

## Invio a un gruppo ed esclusioni (criterio 3)

Le esclusioni non si salvano nel gruppo: sono una scelta del singolo invio, come dice il criterio 3. Gli identificativi dei destinatari si fissano al momento dell'invio (ADR-007 §2), quindi una modifica successiva del gruppo non cambia chi doveva ricevere una comunicazione già inviata. Questa è l'ipotesi di OQ-12, ancora da confermare con il committente.

Nel form di invio (`/banco/communications`, voce «Comunicazioni» nel menu del Banco):

1. in «A chi la mandi» il Banco sceglie «Tutte le OPT», «Tutti gli operatori pagati dal Banco» o «Un gruppo di destinatari»;
2. con il gruppo compare l'elenco dei gruppi, ciascuno con quanti destinatari ha oggi, per esempio «Parrocchie (3 OPT)»;
3. in «Escludi qualcuno da questo invio» spunta chi non deve riceverla; il conteggio «Riceveranno la comunicazione 2 destinatari su 3» si aggiorna mentre spunta (`static/js/communication-form.js`);
4. dopo l'invio lo storico mostra a chi è andata, per esempio «Gruppo «Parrocchie», tranne 1».

Un gruppo senza destinatari o un invio in cui sono stati esclusi tutti viene rifiutato con un messaggio nel form, e non si salva nulla. Gli identificativi che non appartengono alla scelta sono ignorati. Un gruppo di operatori raggiunge gli operatori: ciascuno la vede nella propria area comunicazioni.

Come si salva oggi: finché il passo 2 di ADR-010 non introduce lo snapshot `communication_recipients`, `RecipientResolver` traduce il risultato nel modello di US-12a (`SPECIFIC_OPTS` o `SPECIFIC_OPERATORS` con gli identificativi risolti, oppure `ALL_*` se non c'è nessuna esclusione). Dettagli in ADR-010, «Stato dell'attuazione».

Il dettaglio del gruppo mostra «Chi fa parte del gruppo» con i destinatari di oggi e spiega come si aggiorna: da solo per tipologia, con «Modifica il gruppo» se scelto a mano.

## Proprietà e confini

| Dato | Modulo proprietario | Come arriva a `communications` |
| --- | --- | --- |
| Gruppi, criteri e membri scelti a mano | `communications` (`recipient_groups`, `recipient_group_members`) | — |
| OPT, comune e tipologia | `organizations` | `OrganizationQueryService.findAllOpts()` |
| Operatori attivi, nome e tipologia | `identity` | `IdentityQueryService.findActiveOperators()` |

`communications` usa solo queste due api e nessun modulo usa la sua: lo verificano `ProductionArchitectureTests` e `ModuleRules` (nessun ciclo). Il controller chiama solo `RecipientGroupService`; form e command sono record senza Lombok, come chiede [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md). I cambi a `identity.api` e `organizations.api` sono solo aggiunte, registrate in [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §6, e vanno approvati dal gruppo.

Nessun dato degli assistiti entra nel modulo (QS-03). Degli operatori escono solo nome, username e tipologia, nessun dato contrattuale (QS-04).

## Interfaccia

Le pagine usano il layout comune (`fragments/layout`), il messaggio di esito (`flash`), le tabelle in `table-scroll`, l'elenco a caselle `.candidates` e la conferma `data-confirm` per l'eliminazione, come catalogo e richieste. Nessuna classe CSS nuova.

I testi parlano la lingua del Banco: «Chi riceve», «Come è composto» («Tutte le OPT di tipologia «Parrocchia»» oppure «Scelti uno per uno»), «Destinatari oggi». Nel form la composizione è una scelta a due voci, ciascuna con una riga di spiegazione, e accanto a ogni tipologia c'è quante OPT o quanti operatori la hanno oggi, per esempio «Parrocchia (3 oggi)». Il form mostra solo la sezione della combinazione scelta grazie a `static/js/recipient-group-form.js`; le sezioni nascoste sono disabilitate e non vengono inviate. Senza JavaScript resta visibile la sola sezione della scelta iniziale.

## Dati demo (H2)

Il database H2 si ricrea a ogni avvio con questi dati di fantasia, creati solo se mancano.

| OPT (`DemoOrganizationsInitializer`) | Comune | Tipologia |
| --- | --- | --- |
| OPT Alpha, OPT Beta (con account demo) | Napoli, Pozzuoli | Parrocchia, Comune |
| Parrocchia Santa Lucia (demo), Parrocchia San Vito (demo) | Napoli, Pozzuoli | Parrocchia |
| Comune di Casalnuovo (demo) | Casalnuovo di Napoli | Comune |
| Protezione Civile Pozzuoli (demo), Protezione Civile Portici (demo) | Pozzuoli, Portici | Protezione Civile |
| Associazione Mensa Solidale (demo) | Napoli | Altro |

Le sei OPT aggiunte non hanno account e non dichiarano misure, quindi non cambiano richieste, erogatori e offerta. Hanno identificativi fissi `a0000000-0000-4000-8000-00000000000n`.

| Gruppo (`DemoRecipientGroupsInitializer`) | Composizione | Destinatari oggi |
| --- | --- | --- |
| Parrocchie | OPT per tipologia «Parrocchia» | 3 |
| Comuni | OPT per tipologia «Comune» | 2 |
| Protezioni Civili | OPT per tipologia «Protezione Civile» | 2 |
| Napoli e Pozzuoli | OPT scelte a mano | 3 |
| Operatori interni | Operatori per tipologia «Interno» | 1 |

`DemoRecipientGroupsInitializer` sta in `communications.infrastructure` e gira con `@Order(2)`, dopo organizzazioni e account. Scrive gli UUID delle OPT come costanti proprie, senza importare classi di `organizations` (regola 4).

## Riproduzione

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Con gli [account demo](01-ambiente-e-comandi.md):

1. Come Banco apri «Gruppi destinatari»: ci sono i cinque gruppi demo.
2. Apri «Parrocchie»: tre OPT, tra cui OPT Alpha, e la spiegazione che il gruppo si aggiorna da solo. Apri «Napoli e Pozzuoli»: le tre OPT scelte a mano.
3. Come Amministratore Account apri la modifica di «OPT Beta» e cambia la tipologia da «Comune» a «Parrocchia». Come Banco riapri «Parrocchie»: ora le OPT sono quattro, senza modificare il gruppo.
4. Crea un gruppo nuovo: scegli operatori, poi «Scegliendo i destinatari uno per uno», e spunta l'operatore demo. Il form mostra le tipologie con il loro conteggio, per esempio «Parrocchia (3 oggi)».
5. Apri «Comunicazioni», scegli «Un gruppo di destinatari» e «Parrocchie (3 OPT)», spunta «Parrocchia San Vito (demo)» in «Escludi qualcuno da questo invio»: il conteggio dice 2 su 3. Invia: lo storico mostra «Gruppo «Parrocchie», tranne 1». Come `operatore-opt` (OPT Alpha) la comunicazione compare in `/communications`.
6. Elimina un gruppo: torni all'elenco con il messaggio di esito. Le comunicazioni già inviate a quel gruppo restano, con i loro destinatari.

## Limiti e punti aperti

- OQ-12 (gruppi salvati e conservazione dei destinatari effettivi) resta da confermare con il committente.
- La tipologia si imposta solo modificando un'OPT già creata, non nel form di creazione dell'account OPT.
- Le tipologie proposte (Parrocchia, Comune, Protezione Civile, Altro; Interno, Esterno sul territorio) sono fisse nel codice; altre tipologie compaiono appena un'OPT le usa.
- Il gruppo non ha lock ottimistico nel form: due modifiche contemporanee si sovrascrivono, l'ultima vince.
- `RecipientGroupQueryService.resolveRecipients` lancia `RecipientGroupNotFoundException` (tipo del dominio di `communications`) per un gruppo inesistente. Dentro il modulo il form di invio la intercetta e mostra «Il gruppo scelto non esiste più»; per un chiamante di un altro modulo andrebbe esposta un'eccezione del package `api`, ma oggi nessun modulo la usa.
- Il salvataggio dei destinatari è ancora quello transitorio descritto in ADR-010 («Stato dell'attuazione»): lo snapshot con nome e ricevute arriva con il passo 2.
