# US-24 — Gruppi di destinatari

> **Versione 0.1 del 22/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [issue #16](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/16), [backlog](../requirements/04-product-backlog.md) US-24, [ADR-009](../adr/ADR-009-modulo-communications-per-i-gruppi-di-destinatari.md), [ADR-007](../adr/ADR-007-comunicazione-e-tracciamento-lettura.md) §2, [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §3.6, OQ-12.

Il Banco definisce gruppi di OPT e di operatori pagati dal Banco, per indirizzare le comunicazioni solo ai destinatari interessati. La storia attiva il modulo `communications` (ADR-009, Proposto). L'invio vero e proprio è US-12, non ancora implementata: qui c'è solo ciò che le servirà.

## Criteri di accettazione e dove sono soddisfatti

| Criterio | Come | Verifica |
| --- | --- | --- |
| 1. Il Banco crea, modifica ed elimina gruppi di OPT e gruppi di operatori | Pagine `/banco/recipient-groups` (elenco, nuovo, dettaglio, modifica, eliminazione con conferma). Voce «Gruppi destinatari» nel menu del Banco | `RecipientGroupFlowTests`: percorso Banco, rifiuto per gli altri ruoli, CSRF, 404 |
| 2. Composizione per tipologia (parrocchie, Comuni, Protezioni Civili) o a mano | Nel form si sceglie OPT o operatori, poi «Per tipologia» (una tipologia) o «A mano» (caselle). Per le OPT la tipologia si imposta dall'anagrafica (`/admin/organizations/{id}/edit`); per gli operatori è quella del profilo | `RecipientGroupServiceTests`, `RecipientGroupFlowTests`, `AccountAdministrationFlowTests` |
| 3. Il Banco esclude singoli destinatari da un invio | `RecipientGroupQueryService.resolveRecipients(groupId, excludedIds)` toglie gli esclusi. Nel dettaglio del gruppo il Banco prova le esclusioni con le caselle «Escludi»: il gruppo salvato non cambia | `publicApiResolvesGroupWithPointExclusionsForUs12`, `detailPreviewKeepsEveryExclusion` |

## Regole del gruppo

- Nome obbligatorio (massimo 150 caratteri) e unico senza distinzione tra maiuscole e minuscole. Descrizione facoltativa (massimo 1000).
- **Per tipologia:** il gruppo salva solo la tipologia. Comprende le OPT o gli operatori che l'hanno oggi, anche quelli aggiunti dopo la creazione del gruppo. Il confronto ignora maiuscole e spazi.
- **A mano:** il gruppo salva gli UUID spuntati. Il servizio tiene solo gli identificativi che esistono per la tipologia di destinatari scelta: un'OPT non entra in un gruppo di operatori, un identificativo inventato non viene salvato. Se non ne resta nessuno, il form mostra un errore.
- Un account operatore revocato esce dai gruppi, perché `identity.api` restituisce solo gli operatori attivi.
- Eliminare un gruppo non tocca OPT e account.

## Esclusioni e futuro invio (US-12)

Le esclusioni non si salvano nel gruppo: sono una scelta del singolo invio, come dice il criterio 3. US-12 chiamerà `resolveRecipients` con gli esclusi scelti dal Banco e conserverà l'insieme risolto al momento della pubblicazione (ADR-007 §2). Una modifica successiva del gruppo non cambia i destinatari di un invio già fatto. Questa è l'ipotesi di OQ-12, ancora da confermare con il committente.

Nel dettaglio del gruppo l'anteprima usa il parametro `excludeId` ripetuto (`GET /banco/recipient-groups/{id}?excludeId=…&excludeId=…`). Gli identificativi che non appartengono al gruppo sono ignorati, e il conteggio mostra «N destinatari effettivi su M».

## Proprietà e confini

| Dato | Modulo proprietario | Come arriva a `communications` |
| --- | --- | --- |
| Gruppi, criteri e membri scelti a mano | `communications` (`recipient_groups`, `recipient_group_members`) | — |
| OPT, comune e tipologia | `organizations` | `OrganizationQueryService.findAllOpts()` |
| Operatori attivi, nome e tipologia | `identity` | `IdentityQueryService.findActiveOperators()` |

`communications` usa solo queste due api e nessun modulo usa la sua: lo verificano `ProductionArchitectureTests` e `ModuleRules` (nessun ciclo). Il controller chiama solo `RecipientGroupService`; form e command sono record senza Lombok, come chiede [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md). I cambi a `identity.api` e `organizations.api` sono solo aggiunte, registrate in [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §6, e vanno approvati dal gruppo.

Nessun dato degli assistiti entra nel modulo (QS-03). Degli operatori escono solo nome, username e tipologia, nessun dato contrattuale (QS-04).

## Interfaccia

Le pagine usano il layout comune (`fragments/layout`), il messaggio di esito (`flash`), le tabelle in `table-scroll`, l'elenco a caselle `.candidates` e la conferma `data-confirm` per l'eliminazione, come catalogo e richieste. Il form mostra solo la sezione della combinazione scelta grazie a `static/js/recipient-group-form.js`; le sezioni nascoste sono disabilitate e non vengono inviate. Senza JavaScript resta visibile la sola sezione della scelta iniziale.

## Riproduzione

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run
```

Con gli [account demo](01-ambiente-e-comandi.md):

1. Come Amministratore Account apri la modifica di «OPT Alpha»: la tipologia demo è «Parrocchia» («OPT Beta» è «Comune»).
2. Come Banco apri «Gruppi destinatari» e crea «Parrocchie», OPT, Per tipologia, Parrocchia: il dettaglio mostra OPT Alpha.
3. Crea «Operatori demo», operatori, A mano, spuntando l'operatore demo.
4. Crea un gruppo a mano con OPT Alpha e OPT Beta, spunta «Escludi» su Beta e premi «Aggiorna anteprima»: «1 destinatari effettivi su 2». Il gruppo salvato ne contiene ancora due.
5. Elimina un gruppo: torna all'elenco con il messaggio di esito.

## Limiti e punti aperti

- OQ-12 (gruppi salvati e conservazione dei destinatari effettivi) resta da confermare con il committente.
- La tipologia si imposta solo modificando un'OPT già creata, non nel form di creazione dell'account OPT.
- Le tipologie proposte (Parrocchia, Comune, Protezione Civile, Altro; Interno, Esterno sul territorio) sono fisse nel codice; altre tipologie compaiono appena un'OPT le usa.
- Il gruppo non ha lock ottimistico nel form: due modifiche contemporanee si sovrascrivono, l'ultima vince.
- `RecipientGroupQueryService.resolveRecipients` lancia `RecipientGroupNotFoundException` (tipo del dominio di `communications`) per un gruppo inesistente; per un chiamante di un altro modulo va deciso con US-12 se restituire una lista vuota o un'eccezione del package `api`.
