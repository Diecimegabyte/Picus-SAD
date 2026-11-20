# US-08b — Affinamento dell'Ordine dei Candidati

Implementazione per [issue #12](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/12), che raffina l'ordinamento dei soggetti erogatori suggeriti al Banco estendendo la prossimità geografica introdotta da US-08a ([issue #11](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/11), PR #104).

## Regole e Criteri di Accettazione

L'ordinamento dei candidati mostrati all'Operatore del Banco nel dettaglio di una pratica in lavorazione (`GET /banco/requests/{id}`) applica i seguenti criteri:

1. **Precedenza per tipologia a parità di prossimità:** A parità di distanza/prossimità geografica (stesso comune o comune confinante), il sistema posiziona prima gli operatori del programma (`OPERATORE_PAGATO_DAL_BANCO`) e poi le OPT erogatrici (`OPT_EROGATRICE`).
2. **Distribuzione del carico (appuntamenti assegnati):** Tra i candidati a pari distanza e pari tipologia, viene ordinato per primo chi ha meno appuntamenti assegnati. Come definito in `docs/requirements/04-product-backlog.md` (US-09, criterio 6), un appuntamento assegnato corrisponde a una proposta con esito `ACCEPTED` (stato `ACCETTATA`).
3. **Fallback Centro PICUS in modalità remota:** Se nessun soggetto è disponibile in zona (ovvero tutti i candidati si trovano a distanza `proximityRank == 2`), il Centro PICUS (`CENTRO_PICUS`) viene proposto in modalità remota come primo candidato suggerito. Quando invece sono presenti candidati in zona (stesso comune o confinanti), il Centro PICUS viene posizionato in coda all'elenco come fallback.
4. **Scelta del Suggerito:** Il primo candidato della lista risultante dall'ordinamento è contrassegnato con l'indicatore **Suggerito** (`suggestedProviderId`) ed è preselezionato nel form; il Banco conserva comunque la libertà di selezionare un candidato diverso (OQ-03).

## Architettura e Rispetto delle Dipendenze Modulari

- **Separazione delle responsabilità:**
  - Il modulo `providers` calcola la prossimità geografica (`proximityRank`: 0 = stesso comune, 1 = comune confinante, 2 = altro comune) esponendola nel record immutabile `ProviderView`.
  - Il modulo `requests` possiede il ciclo di vita delle richieste e lo storico delle proposte (`ServiceRequestRepository`). Per evitare dipendenze cicliche tra moduli (vietate dalla Regola 6 di ArchUnit in `ModuleRules`), il conteggio delle proposte accettate viene calcolato internamente a `requests` tramite `ServiceRequestRepository.countAcceptedProposalsByProviderId(Collection<UUID> providerIds)`.
- **Raffinamento in `RequestService`:**
  - Il metodo `rankCandidates` in `RequestService` unisce i dati di prossimità da `ProviderView`, la precedenza per tipo (`typeRank`), il conteggio delle accettazioni dal repository e la regola di fallback remoto del Centro PICUS (`picusFallbackRank`).
  - L'ordinamento è deterministico: a parità di tutti i criteri di business, usa `displayName` (case-insensitive) e `id`.

## Prove Riproducibili

| Test | Livello | Criterio verificato |
| :--- | :--- | :--- |
| `CandidateRankingTests.criterion1_operatoreBeforeOptAtSameProximity` | Unit (Application) | Criterio 1: a pari prossimità, Operatore precede OPT |
| `CandidateRankingTests.criterion1_prossimitaStillDominatesType` | Unit (Application) | Prossimità geografica prevale sulla tipologia |
| `CandidateRankingTests.criterion2_lowerLoadGoesFirst` | Unit (Application) | Criterio 2: minor carico di proposte accettate va prima |
| `CandidateRankingTests.criterion2_zeroLoadBeatsNonZero` | Unit (Application) | Criterio 2: 0 appuntamenti precede 1+ appuntamenti |
| `CandidateRankingTests.criterion3_centroBeforeOthersWhenAllDistant` | Unit (Application) | Criterio 3: nessun erogatore in zona → Centro PICUS primo |
| `CandidateRankingTests.criterion3_centroIsLastWhenThereAreNearbyProviders` | Unit (Application) | Criterio 3: erogatori in zona presenti → Centro PICUS dopo |
| `CandidateRankingTests.criterion3_centroIsLastEvenForOperatoreAdjacentVsCentroDistant` | Unit (Application) | Criterio 3: erogatore confinante presente → Centro PICUS dopo |
| `CandidateRankingTests.suggestedIsAlwaysFirstAfterRanking` | Unit (Application) | Il candidato suggerito è il primo della lista ordinata |
| `BancoSuggestedProviderTests.whenNoProvidersInZoneCentroPicusIsSuggested` | Integration (MockMvc) | Verifica HTTP/UI del form Banco con Centro PICUS suggerito quando la zona è priva di erogatori |

## Conformità Definition of Done

- Tutti i criteri di accettazione di US-08b sono implementati e coperti da test automatici.
- Suite completa di 470 test superata con zero errori, zero fallimenti e zero test disabilitati (`@Disabled`).
- Regole ArchUnit verificate (`ApiContractsTests`, `ModuleRulesTests`, `ProductionArchitectureTests`).
