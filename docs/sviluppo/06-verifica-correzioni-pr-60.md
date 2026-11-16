# Verifica delle correzioni della PR #60

Revisione del 14/11/2026, in risposta al feedback del Product Owner. I branch di sostituzione partono dal main aggiornato; la PR delle richieste dipende dalla PR separata delle regole per ruolo. La vecchia PR resta disponibile come riferimento, senza riscriverne la storia.

| Richiesta del PO | Risultato |
| --- | --- |
| Package e tipi già presenti in main | Solo package `picus`; riuso di `CurrentUser`, `UserRole`, `SecurityConfiguration`, account e login di US-02 già integrati con PR #61. Nessuna seconda implementazione del login. |
| Confini dei moduli | Controller OPT, Banco e operatore in `requests.web`; uso di `identity.api` e repository del dominio; ArchUnit invariato. Nessun package config/security aggiuntivo, nessun setter sulle entità. |
| Isolamento K6 | Letture OPT con `organizationId` obbligatorio, derivato dall'identità. Metodi Banco espliciti protetti nei casi d'uso. API del modulo filtrata. |
| Operatore pagato dal Banco | Nessuna lista globale e nessuna operazione sulle richieste. Le proposte direttamente indirizzate agli account degli erogatori sono rimandate. |
| Test effettivi | MockMvc contro catena di sicurezza e H2 reali, con due OPT, matrice di lettura/scrittura, CSRF e accesso diretto per UUID. Nessuna esclusione JaCoCo. |
| Funzioni non decise | Non vengono portati blocco account, storico/scadenza password, rate limit, Caffeine o retention arbitraria dell'audit. Le regole password già approvate in main restano quelle di ADR-005. |
| Dipendenze e configurazione | Solo JaCoCo come plugin di test, registrato in ADR-002; Lombok gestito dal parent. Demo senza profili, console H2 disattivata, nessun DEBUG Spring Security, come su main. |
| ADR-001 | PR autonoma; la settimana disponibile è attribuita all'indicazione di Suman nella conversazione di lavoro, da confermare con il committente. |

## Perimetro delle richieste e lavoro ancora aperto

Questa correzione conserva invio, elenco, dettaglio e transizioni controllate. Il Banco può registrare una proposta, un rifiuto intermedio e l'accettazione del candidato corrente: non sono ammesse proposte simultanee o accettazioni senza proposta. Gli errori di stato restituiscono 409; il modello usa una versione per rilevare aggiornamenti concorrenti.

La baseline iniziale aveva una misura (`Altro`) e un erogatore (`Centro PICUS`), con UUID fissi. Nei passi successivi di US-09, [storico](07-us-09-proposte-e-storico.md) ed [elenco per misura](08-us-09-erogatori-per-misura.md) introducono tentativi persistiti e tre erogatori demo tramite `providers.api`; la misura è ora letta da `catalog.api`. La semplificazione iniziale era ammessa dal walkthrough §4.3; il passo sugli erogatori implementa ora la lettura dell’offerta nel relativo modulo, mentre catalogo completo e gestione anagrafica rimangono fuori perimetro. Per la chiusura completa di US-09 restano da validare il perimetro MVP e i criteri dell’issue, comprese le proposte indirizzate ai destinatari reali; le estensioni implementate sono descritte nelle due guide US-09. L'accesso diretto degli erogatori resta negato finché queste regole non sono implementate.

US-11 mostra l'esito e la motivazione all'OPT; le notifiche interne non sono ancora implementate. US-23 ha l'ordine cronologico delle letture Banco, ma monitoraggio delle pratiche ferme e vincolo operativo sulla presa in carico FIFO restano da completare. US-01, catalogo completo, reporting e comunicazioni non vengono implementati in questa correzione. Le issue di queste storie non sono dichiarate chiuse.

I log registrano identificativi, tentativi negati e operazioni di stato, senza nota o motivazione. Non sono ancora un registro di audit persistente con garanzie di immutabilità; AB-02 resta aperta. Non viene introdotta una durata di conservazione non decisa.

## Verifica ripetibile

Usare Java 21, come nella CI, ed eseguire `mvn --batch-mode --no-transfer-progress clean verify`. Il report di copertura è in `target/site/jacoco/index.html`. Le soglie sono 85% linee e 70% rami, senza esclusioni configurate. `ProductionArchitectureTests`, `ApiContractsTests` e le fixture ArchUnit non sono modificati.

Esito della baseline iniziale delle correzioni del 14/11/2026 con Java 21: **178 test, 0 fallimenti, 0 errori**. Copertura JaCoCo: **391/416 linee (93,99%)**, **116/136 rami (85,29%)**. `SecurityConfiguration`, `ServiceRequest`, `RequestService`, `OptController` e `BancoController` hanno il 100% delle linee coperte. Le soglie sono superate senza escludere classi.
