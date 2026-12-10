# Verifica del flusso MVP — US-09, US-11 e walking skeleton

Evidenze del 14/11/2026 per [issue #45](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/45) e stack #70. Si applicano al branch `feature/us-11-outcome-notifications`, che include i prerequisiti delle PR #66 → #67 → #68 → #69. Sono verifiche automatiche del ramo di sviluppo, non una dichiarazione di integrazione su `main` o una demo già svolta col gruppo.

**Aggiornamento del 15/11:** prova reale nel browser su nuovo processo/H2 completata al commit `bda1890` della PR #75, con FIFO e due OPT. [Registro, immagini, comandi e limiti](../reviews/S2-evidenze-demo-2026-11-15.md). La review del gruppo resta da svolgere.

## Perimetro attuale e traccia precedente

La prima traccia di #45 proponeva accesso → creazione account OPT → isolamento → catalogo delle 11 misure. Il [MVP corrente](../requirements/07-mvp.md) e #70 propongono il flusso richiesta/esito con account e dati predisposti. La guida [03](03-guida-walking-skeleton.md) conserva la sequenza storica di costruzione della baseline; questa guida descrive la verifica attuale. US-01 completa e catalogo completo US-04 restano fuori da questa demo.

Il flusso attraversa Spring MVC/Thymeleaf → application → dominio → JPA/H2, con autenticazione reale e offerte degli erogatori tramite `providers.api`. Il modulo `requests` legge le misure da `catalog.api` (`CatalogQueryService`): il form OPT elenca le misure attive e il dettaglio mostra il nome della misura. Non si dichiara implementato il ciclo di gestione delle organizzazioni.

## Test automatico riproducibile

Prerequisiti: Java 21 e Maven, nessun servizio esterno. Dalla radice di un checkout del branch:

```sh
mvn --batch-mode --no-transfer-progress clean verify
```

Per rieseguire soltanto il percorso, durante lo sviluppo:

```sh
mvn --batch-mode --no-transfer-progress -Dtest=WalkingMvpFlowTests test
```

Il comando mirato non sostituisce `verify` prima della PR. I caricamenti dei dati e degli utenti fittizi richiedono l'attivazione esplicita del profilo Spring `demo` (che nei test viene attivato da `src/test/resources/config/application.properties`). Gli account/password sono quelli della [guida di avvio](01-ambiente-e-comandi.md); sono dati fittizi per sviluppo.

`WalkingMvpFlowTests` usa `formLogin` di Spring Security e sessioni distinte di OPT Alpha, OPT Beta e Banco, non un'identità simulata tramite `@WithMockUser`. MockMvc attraversa la catena HTTP e rende i template; non avvia un browser o verifica l'aspetto grafico. Due esecuzioni coprono accettazione e rifiuto definitivo:

| Passo | Verifica |
| --- | --- |
| Login Alpha, Beta, Banco | Credenziali demo verificate dal database; sessioni separate |
| Alpha invia una richiesta | Form con CSRF, organizzazione corrente, stato Inviata |
| Beta tenta il dettaglio Alpha | 404, nessun contenuto della pratica |
| Banco consulta e prende in carico | Pratica in elenco ordinato; passaggio a In lavorazione |
| Proposta A e rifiuto intermedio | Pratica ancora In lavorazione; nessuna notifica OPT |
| Proposta B | Scelta tra erogatori che offrono la misura, UUID di proposta distinto |
| Accettazione B **oppure** rifiuto finale | Stato definitivo e una notifica persistita |
| Alpha consulta stato e notifica | Esito e motivazione finale se presente, nessun candidato/UUID di proposta |
| Beta tenta di consultare o segnare la notifica Alpha | Elenco vuoto e 404 sul comando estraneo |
| Alpha segna come vista | Conteggio personale da 1 a 0, nessuna seconda notifica |

Gli altri test completano questa prova: matrice dei quattro ruoli, CSRF, risposte obsolete/duplicate, concorrenza sulle proposte, isolamento nei due versi, rollback dell'esito se la notifica fallisce e conflitti sullo stato personale. Riferimenti: [guida US-09](07-us-09-proposte-e-storico.md), [erogatori per misura](08-us-09-erogatori-per-misura.md), [US-11](09-us-11-stato-notifiche.md).

## Evidenze e limiti

Il risultato di `clean verify` con Java 21 è riportato qui dopo la verifica finale: **233 test, zero fallimenti/errori/skipped**. JaCoCo: **523/543 linee (96,32%)**, **146/166 rami (87,95%)**, oltre le soglie esistenti dell'85%/70%, senza esclusioni aggiunte. `ProductionArchitectureTests` e `ApiContractsTests` sono inclusi; regole e fixture ArchUnit invariate. Nessuna nuova dipendenza.

**FIFO:** la correzione del 15/11 impone la prima richiesta Inviata nel caso d'uso, con lock transazionale e lo stesso ordine della lista. [Guida e prove US-23](11-us-23-coda-fifo.md): due pratiche, parità di data/UUID, doppia presa, attesa del lock e rollback, su H2 e PostgreSQL. I due percorsi originari di `WalkingMvpFlowTests` restano la prova del ciclo richiesta/esito; le nuove prove separate verificano il vincolo di coda. Review e verifica sul ramo integrato restano necessarie.

La prova browser documentata verifica il percorso sequenziale; non si dichiarano coperti: accessibilità, carico e soglie QS-06, database di produzione/migrazioni, notifiche di esiti pregressi, risposte dirette degli erogatori, suggerimento automatico, capacità/agende/appuntamenti, comunicazioni generali e prova ministeriale di lettura. Canale e semantica delle notifiche restano proposte in ADR-006/AB-03, da validare.

## Copione per ripetere la demo manuale

1. Avviare con `mvn spring-boot:run "-Dspring-boot.run.profiles=demo"` per caricare gli utenti e i dati fittizi, e usare finestre/sessioni distinte per Alpha, Beta e Banco. Al riavvio i dati H2 sono ricreati.
2. Alpha: login → Area OPT → nuova richiesta «Altro», destinatario Singolo, nota fittizia. Conservare il collegamento della pratica.
3. Beta: aprire il collegamento di Alpha e verificare 404; la propria lista non contiene quella pratica.
4. Banco: aprire l'elenco → prendere in carico la pratica → proporre Centro PICUS → registrare il rifiuto → proporre OPT erogatrice demo.
5. Alpha: verificare In lavorazione, nessun candidato e nessuna notifica intermedia.
6. Banco: registrare l'accettazione della seconda proposta. Alpha: aggiornare l'area OPT, verificare una nuova notifica, aprirla e segnarla come vista.
7. Ripetere con una nuova pratica e rifiuto finale con motivo sintetico, poi con motivo vuoto (facoltativo). Alpha verifica la motivazione, se presente, e la possibilità di un nuovo invio; Beta non vede gli esiti Alpha.

Le risposte dei candidati sono registrate manualmente dal Banco nell'ipotesi MVP: non si mostra un inoltro esterno o una risposta autonoma dell'erogatore. La prima esecuzione tecnica è registrata il 15/11 nel documento collegato; presentazione al gruppo e ripetizione sulla versione integrata restano successive.

## Prima di chiudere #45

- [ ] Review del gruppo su perimetro MVP, criteri di US-09/US-11 e ADR-006, coerentemente con ADR-001/issue #38.
- [ ] Review e integrazione ordinata delle PR dipendenti, destinazioni aggiornate a `main` e controlli rieseguiti dopo l'integrazione.
- [x] Esecuzione tecnica nel browser su nuovo processo/database H2, con esiti e problemi annotati (15/11, PR #75).
- [ ] Ripetizione sul ramo integrato e presentazione al gruppo.
- [ ] Review del vincolo FIFO US-23 e ripetizione delle prove sul ramo integrato.
- [ ] Evidenze effettive riportate nella preparazione della review #46, senza dichiarare Done le storie ancora da validare.