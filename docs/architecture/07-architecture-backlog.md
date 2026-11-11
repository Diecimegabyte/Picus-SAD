# Architecture backlog

> **Versione 0.2 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente (decisioni e lavoro architetturale aperto), [06-open-questions-log.md](../requirements/06-open-questions-log.md), [01-driver-architetturali.md](01-driver-architetturali.md), [03-module-view.md](03-module-view.md).

> **Revisione dell'11 novembre 2026 (v0.2):** AB-06 chiusa con [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) (Proposta); AB-07 in corso con i test ArchUnit (issue #44).

L'architecture backlog raccoglie i rischi non risolti e le decisioni da prendere nelle iterazioni successive. Le cinque voci "Open architecture work" sono dalle slide (**Fonte**). Priorità, collegamenti e ipotesi sono una **Proposta**. Una voce si chiude con una ADR o con una decisione registrata qui.

## 1. Lavoro architetturale aperto (dalle slide)

| ID | Voce | Perché è aperta | Collegamenti | Ipotesi (Proposta) | Quando |
| --- | --- | --- | --- | --- | --- |
| AB-01 | Regole di autorizzazione dettagliate | [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md) fissa l'approccio (Spring Security, quattro ruoli) ma non la matrice completa ruolo per funzione né il filtro per organizzazione su ogni consultazione | US-03, QS-01, QS-02, QS-04 | Matrice ruolo-funzione scritta insieme all'implementazione di US-03, con un test per ogni riga | Sprint S2 |
| AB-02 | Perimetro dell'audit trail | Il log di sicurezza di QS-01 è richiesto. Non è deciso cosa si registra oltre ai tentativi negati: cambi di stato, scelte del Banco (OQ-03), letture (QS-09) | QS-01, QS-09, OQ-03, OQ-16 | Nell'MVP: tentativi negati e transizioni di stato, senza il contenuto della nota. Il resto con le comunicazioni | Sprint S2 e S3 |
| AB-03 | Integrazione delle notifiche | Il canale (in-app, SMS o email) non è deciso. L'MVP mostra lo stato solo nell'applicazione | US-11, US-12, US-14, OQ-04, C5 | Dietro un'interfaccia di notifica nel modulo che entrerà per le comunicazioni. Nessun canale esterno nell'MVP | Dopo l'MVP |
| AB-04 | Ambiente di deployment | Le slide non dicono dove gira `picus.jar` né il database. Non sono decisi hosting, ambienti, backup, certificati | QS-07, [05-deployment-view.md](05-deployment-view.md) | Decidere con il committente e con la docente prima del primo rilascio reale | Prima del rilascio |
| AB-05 | Ipotesi di performance | Volumi e orari reali sono sconosciuti: utenti contemporanei, orario di servizio, fermo tollerato (C9, PDF 01 §7) | QS-06, QS-07, OQ-20 | Usare le soglie dei QS come ipotesi e verificarle quando esisterà software da misurare | Con il primo carico reale |

## 2. Altre decisioni aperte di questa baseline (Proposta)

| ID | Voce | Perché è aperta | Collegamenti |
| --- | --- | --- | --- |
| AB-06 | DBMS specifico | **Chiusa l'11/11** (Proposta, decisione del PO dell'11/11, da confermare nella sessione di validazione del gruppo): [ADR-004](../adr/ADR-004-strategia-di-persistenza.md) fissa H2 in memoria per sviluppo e test e PostgreSQL per la produzione | QS-07, AB-04 |
| AB-07 | Verifica automatica delle dependency rules | **In corso** (issue #44): i test ArchUnit entrano nella base tecnica. Le cinque regole non sono verificate dal compilatore | [03-module-view.md](03-module-view.md) |
| AB-08 | Gestione di schema e dati di prova | Come si crea lo schema e come si caricano account, catalogo ed erogatori di prova | MVP, US-04, US-05 |
| AB-09 | Formato dell'identificativo di pratica | L'UUID basta tecnicamente, ma per l'OPT e il Banco può servire un codice leggibile (US-07 criterio 3) | US-07 |
| AB-10 | Canale di risposta degli operatori di tipo 3 | Senza account (OQ-01): risposta registrata dal Banco, come ipotesi di lavoro | US-09, OQ-01 |
| AB-11 | Effetto di C7 e C8 sul modello | Se il committente conferma appuntamenti o altri stati, cambiano `ServiceRequest` e `RequestStatus` | C7, C8, OQ-17, OQ-19 |
| AB-12 | Transizioni di stato e scelte intermedie | Dove si registrano le proposte e i rifiuti intermedi dei candidati (non visibili all'OPT) | US-09, OQ-11 |
| AB-13 | Moduli rimandati | Quando e come entrano comunicazioni e notifiche, reporting; appuntamenti solo se C7 lo richiede | [03-module-view.md](03-module-view.md) |

## 3. Rischi del monolite modulare

Dalle slide (**Fonte**) i rischi sono quattro. Le mitigazioni sono una **Proposta**.

| Rischio | Come si manifesterebbe in PICUS | Mitigazione proposta |
| --- | --- | --- |
| Accoppiamento nascosto tra moduli | `requests` usa direttamente una classe interna di `providers` | Dependency rules, comunicazione solo tramite API, verifica automatica (AB-07) |
| Proprietà condivisa dei dati | Un modulo legge o scrive le tabelle di un altro, ad esempio `requests` che unisce direttamente le tabelle di `catalog` | Riferimenti per identificativo, regola 5 e revisione delle query |
| Servizi troppo grandi | `RequestService` accumula tutti i casi d'uso, anche quelli di `providers` | Servizi per caso d'uso quando crescono, revisione a ogni iterazione |
| Erosione dell'architettura | Scorciatoie sotto pressione di tempo (controller che chiama il repository) | Revisione del codice sulle cinque regole, ADR aggiornate, test di architettura |

## 4. Come si usa

Ogni voce ha uno stato (Aperta, In corso, Chiusa) e si rivede a ogni Backlog Refinement. Quando una voce diventa una decisione, si scrive una ADR in [../adr/](../adr/README.md) e la voce si chiude con il rimando.
