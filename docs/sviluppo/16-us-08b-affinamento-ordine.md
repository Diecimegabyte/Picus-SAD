# US-08b — Affinamento dell'Ordine dei Candidati

Implementazione per [issue #12](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/12), che raffina l'ordinamento dei soggetti erogatori suggeriti al Banco estendendo la prossimità geografica introdotta da US-08a ([issue #11](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/11), PR #104).

## Regole e Criteri di Accettazione

L'ordinamento dei candidati mostrati all'Operatore del Banco nel dettaglio di una pratica in lavorazione (`GET /banco/requests/{id}`) applica i seguenti criteri:

1. **Precedenza per tipologia a parità di prossimità:** A parità di distanza/prossimità geografica (stesso comune o comune confinante), il sistema posiziona prima gli operatori del programma (`OPERATORE_PAGATO_DAL_BANCO`) e poi le OPT erogatrici (`OPT_EROGATRICE`).
2. **Distribuzione del carico (appuntamenti assegnati):** Tra i candidati a pari distanza e pari tipologia, viene ordinato per primo chi ha meno appuntamenti assegnati. Come definito in `docs/requirements/04-product-backlog.md` (US-09, criterio 6), un appuntamento assegnato corrisponde a una proposta con esito `ACCEPTED` (stato `ACCETTATA`).
3. **Fallback Centro PICUS in modalità remota:** Se nessun altro candidato compatibile è nello stesso comune o in un comune confinante, il Centro PICUS (`CENTRO_PICUS`) è il primo suggerito quando offre la misura. Altrimenti rimane in fondo all’elenco come fallback. Il comune della sede del Centro non influisce sulla disponibilità locale perché il Centro eroga da remoto.
4. **Scelta del Suggerito:** Il primo candidato della lista risultante dall'ordinamento è contrassegnato con l'indicatore **Suggerito** (`suggestedProviderId`) ed è preselezionato nel form; il Banco conserva comunque la libertà di selezionare un candidato diverso (OQ-03).

## Architettura e Rispetto delle Dipendenze Modulari

- **Separazione delle responsabilità:**
  - Il modulo `providers` calcola la prossimità geografica (`proximityRank`: 0 = stesso comune, 1 = comune confinante, 2 = altro comune) esponendola nel record immutabile `ProviderView`.
  - Il modulo `requests` possiede il ciclo di vita delle richieste e lo storico delle proposte (`ServiceRequestRepository`). Per evitare dipendenze cicliche tra moduli (vietate dalla Regola 6 di ArchUnit in `ModuleRules`), il conteggio delle proposte accettate viene calcolato internamente a `requests` tramite `ServiceRequestRepository.countAcceptedProposalsByProviderId(Collection<UUID> providerIds)`.
- **Raffinamento in `RequestService`:**
  - Il metodo `rankCandidates` in `RequestService` unisce i dati di prossimità da `ProviderView`, la precedenza per tipo (`typeRank`), il conteggio delle accettazioni dal repository e la regola di fallback remoto del Centro PICUS.
  - L'ordinamento è deterministico: a parità di tutti i criteri di business, usa `displayName` (case-insensitive) e `id`.

## Come la pagina spiega l'ordine (#230)

Le regole sopra non cambiano. Dal 06/12/2026 la pagina del Banco le rende visibili ([#230](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/230)):

- **Dati:** `RequestService.findForBanco` passa a `BancoRequestDetails` il carico già calcolato per l'ordine (`acceptedByCandidate`) e l'OPT richiedente. `BancoController` legge il comune dell'OPT da `organizations.api`.
- **Modelli di vista** (livello web, nessuna regola nel template): `CandidatoProposto` traduce `proximityRank`, tipo e carico in pillola di vicinanza («Nel comune della richiesta», «Comune confinante», «Più lontano», «Da remoto») e testo del carico; per il Centro PICUS dice perché è primo o in fondo. `MappaCandidati` colora i comuni per vicinanza al comune della richiesta, senza contare il Centro PICUS, e marca quel comune con la classe `richiesta`.
- **Mappa:** `mappa-candidati.js` inquadra richiesta e candidato scelto e li collega con una linea tratteggiata (niente linea per il Centro PICUS, che lavora da remoto).
- **Dove lavora il candidato:** per un operatore il rango viene dal comune più vicino tra sede e comuni coperti. `ProviderView.nearestMunicipality` porta il nome di quel comune (a pari rango vince la sede), e tabella, mappa e linea usano quello, con la sede in piccolo quando è diversa. Esempio: l'operatore demo con sede a Casoria che copre Napoli, per una richiesta da Napoli, compare a «Napoli · sede: Casoria» con la pillola «Nel comune della richiesta» e nessuna linea; per una richiesta da Pozzuoli compare a Napoli con «Comune confinante», perché Napoli confina con Pozzuoli e Casoria no. Il filtro per comune cerca sia nella sede sia nel comune in cui lavora.
- **Nessun comune noto per l'OPT richiedente:** niente pillole né frase sull'ordine, e la mappa torna a due classi (con e senza candidati).

| Test | Livello | Cosa verifica |
| :--- | :--- | :--- |
| `CandidatoPropostoTests` | Unit (Web) | Pillole, carico, frasi del Centro PICUS, nessuna vicinanza senza comune della richiesta |
| `MappaCandidatiTests.coloursMunicipalitiesByProximityToTheRequest`, `candidateIsPlacedWhereItWorksNotAtItsSeat` | Unit (Web) | Livelli `l4`…`l1`, classe `richiesta`, titoli dei comuni, candidato contato nel comune coperto |
| `ProviderQueryServiceImplTests.operatorIsRanked…` | Unit (Application) | `nearestMunicipality` è il comune coperto che dà il rango; senza coperture è la sede |
| `BancoSuggestedProviderTests.explainsTheOrderWithProximityLoadAndTheRequestMunicipality` | Integration (MockMvc) | Frase con il comune della richiesta, pillole, carico, Centro PICUS in fondo |

## Prove Riproducibili

| Test | Livello | Criterio verificato |
| :--- | :--- | :--- |
| `CandidateRankingTests.criterion1_operatoreBeforeOptAtSameProximity` | Unit (Application) | Criterio 1: a pari prossimità, Operatore precede OPT |
| `CandidateRankingTests.criterion1_prossimitaStillDominatesType` | Unit (Application) | Prossimità geografica prevale sulla tipologia |
| `CandidateRankingTests.criterion2_lowerLoadGoesFirst` | Unit (Application) | Criterio 2: minor carico di proposte accettate va prima |
| `CandidateRankingTests.criterion2_zeroLoadBeatsNonZero` | Unit (Application) | Criterio 2: 0 appuntamenti precede 1+ appuntamenti |
| `CandidateRankingTests.criterion3_centroBeforeOthersWhenAllDistant` | Unit (Application) | Criterio 3: nessun erogatore in zona → Centro PICUS primo |
| `CandidateRankingTests.criterion3_centroIsLastWhenThereAreNearbyProviders` | Unit (Application) | Criterio 3: erogatori in zona presenti → Centro PICUS dopo |
| `CandidateRankingTests.criterion3_centroIsLastEvenWhenItIsInTheSameMunicipality` | Unit (Application) | Criterio 3: operatore confinante presente → Centro PICUS dopo tutti gli altri candidati anche quando ha sede nello stesso comune |
| `CandidateRankingTests.suggestedIsAlwaysFirstAfterRanking` | Unit (Application) | Il candidato suggerito è il primo della lista ordinata |
| `BancoSuggestedProviderTests.whenNoProvidersInZoneCentroPicusIsSuggested` | Integration (MockMvc) | Verifica HTTP/UI del form Banco con Centro PICUS suggerito quando la zona è priva di erogatori |

## Conformità Definition of Done

- Tutti i criteri di accettazione di US-08b sono implementati e coperti da test automatici.
- Build e suite completa con Java 21 tramite `mvn verify`. I risultati del commit verificato sono nel riepilogo della PR.
- Regole ArchUnit verificate (`ApiContractsTests`, `ModuleRulesTests`, `ProductionArchitectureTests`).
