# ADR-009 — Modulo communications per i gruppi di destinatari

**Stato:** Accettato il 02/12/2026 ([decisione del gruppo nella PR #210](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/pull/210#issuecomment-7345821617)). Attuato in `main` con US-24 e verificato da `ProductionArchitectureTests`.

**Data:** 22/11/2026.

**Ambito:** US-24 ([issue #16](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/16)).

**Fonti:** [ADR-001](ADR-001-monolite-modulare.md) (cinque moduli della baseline), [ADR-003](ADR-003-struttura-interna-dei-moduli.md) (struttura interna), [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md) §2 (pubblicazione e destinatari per US-12/US-14), [module view](../architecture/03-module-view.md) (moduli rimandati, AB-13), [backlog](../requirements/04-product-backlog.md) US-24 e US-12, OQ-12.

## Contesto

ADR-001 organizza PICUS in cinque moduli. La module view elenca tra i moduli rimandati quello delle comunicazioni, che entra quando le sue storie diventano obiettivo di un'iterazione (**Fonte**, slide). ADR-007 e AB-13 lo tengono fuori dalla baseline: le comunicazioni generali non avevano ancora una storia in lavorazione.

US-24 chiede al Banco di definire gruppi di OPT e di operatori, per tipologia o a mano, e di escludere singoli destinatari da un invio. I gruppi servono solo alle comunicazioni (US-12) e non appartengono a nessuno dei cinque moduli: `organizations` possiede l'anagrafica delle OPT, `identity` gli account, ma un gruppo li combina per uno scopo di comunicazione.

## Decisione

1. Si attiva il modulo `communications`, il sesto, con i cinque livelli di ADR-003. Per ora contiene solo i gruppi di destinatari (tabelle `recipient_groups` e `recipient_group_members`). Invio, allegati e conferma di lettura (US-12, US-13, US-14) entreranno nello stesso modulo con le loro storie.
2. `communications` usa solo `identity.api` (operatori attivi) e `organizations.api` (OPT e loro tipologia). Nessun altro modulo usa `communications.api` finché US-12 non lo richiede. `ProductionArchitectureTests` verifica entrambe le regole.
3. Un gruppo conserva solo criteri: la tipologia oppure gli UUID scelti a mano. I destinatari si risolvono a ogni lettura dalle api degli altri moduli, senza copiare nomi o anagrafiche.
4. Le esclusioni non fanno parte del gruppo: le passa chi invia a `RecipientGroupQueryService.resolveRecipients`. Il futuro invio conserverà l'insieme risolto al momento della pubblicazione, come previsto da ADR-007 §2.
5. Per comporre i gruppi per tipologia, `organizations` aggiunge una tipologia facoltativa all'OPT, modificabile dall'Amministratore Account. Gli operatori usano la tipologia già presente nel loro profilo (Interno, Esterno sul territorio).

## Alternative considerate

- **Gruppi in `organizations`:** copre le OPT ma non gli operatori, che stanno in `identity`; `organizations` dovrebbe usare `identity.api` e creerebbe un ciclo con `identity`, che usa già `organizations.api` (regola 6).
- **Gruppi in `identity`:** gli operatori ci sono, ma `identity` diventerebbe proprietario di uno scopo di comunicazione che non riguarda l'accesso.
- **Nessun gruppo salvato, destinatari scelti a ogni invio:** è l'altra ipotesi di OQ-12. Non soddisfa AC 1 (creare, modificare ed eliminare gruppi) e obbliga il Banco a ripetere la scelta.
- **Copia dei destinatari nel gruppo:** un gruppo per tipologia non comprenderebbe le OPT aggiunte dopo e duplicherebbe dati di altri moduli.

## Conseguenze e limiti

- Il monolite resta un solo `picus.jar`. Cambiano la module view (v0.4), il documento delle API (v0.3, §3.6 e §6) e la matrice dei permessi. Le viste C&C e di deployment non mostrano ancora il modulo.
- Le modifiche ai contratti `identity.api` e `organizations.api` sono solo aggiunte; i chiamanti esistenti non cambiano. Vanno approvate secondo la procedura di [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md) §6.
- Questa ADR non cambia ADR-001 e ADR-007: estende la baseline con un modulo che la module view prevedeva già tra i rimandati. Con l'accettazione del 02/12/2026, la nota in testa ad [ADR-001](ADR-001-monolite-modulare.md) segnala che i moduli sono sette, con `communications` e `reporting`.
- OQ-12 resta aperta con il committente: questa ADR applica l'ipotesi «gruppi salvati con filtri o scelte a mano».

## Verifica

- `ProductionArchitectureTests`: `communicationsDependsOnlyOnAllowedModuleApis`, `noDomainModuleDependsOnCommunications`, `modulesDoNotDependOnShell`; assenza di cicli in `ModuleRules`.
- `ApiContractsTests`: firme di `RecipientGroupQueryService` e dei due metodi nuovi.
- `RecipientGroupFlowTests` e `RecipientGroupServiceTests`: percorso Banco, ruoli, CSRF e risoluzione con esclusioni. Dettagli nella [guida US-24](../sviluppo/17-us-24-gruppi-destinatari.md).

## Seguito (23/11/2026)

La struttura completa del modulo è in [ADR-010](ADR-010-struttura-del-modulo-communications.md), che riprende i punti 2-4 di questa ADR. Il punto 4 è realizzato dal passo 4 di ADR-010: nell'invio l'esclusione passa da un unico componente interno, `RecipientResolver`, che usa la stessa logica di `resolveRecipients` e fissa i destinatari al momento dell'invio. `GroupCommunicationFlowTests` verifica l'invio a un gruppo con un escluso.
