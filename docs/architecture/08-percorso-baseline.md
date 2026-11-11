# Percorso per stabilire la baseline di architettura

> **Versione 0.1 dell'11/11/2026** · Stato: **proposta del PO, da validare con il gruppo** · Fonti: slide ADD della docente (Definition of Done della baseline), checklist in [README.md](README.md), [07-architecture-backlog.md](07-architecture-backlog.md), issue S2 della board.

Questo documento elenca, in ordine, cosa resta da fare perché l'architettura di PICUS sia **stabilita**, cioè perché la Definition of Done delle slide sia vera e dimostrabile alla fine dell'Iteration 2 (19 novembre 2026).

## 1. Obiettivo e criterio di successo

Entro il 19/11/2026 valgono i sei criteri delle slide:

1. le tre viste sono coerenti tra loro;
2. ogni modulo ha responsabilità esplicite e dipendenze controllate;
3. le ADR spiegano le scelte principali e i trade-off;
4. il walking skeleton attraversa web, application, domain e persistence;
5. uno scenario funzionale e almeno due scenari di qualità sono analizzati;
6. le decisioni irrisolte sono nell'architecture backlog.

## 2. Punto di partenza

| Criterio | Stato all'11/11 |
| --- | --- |
| Tre viste coerenti | Bozza in Mermaid ([03](03-module-view.md), [04](04-component-connector-view.md), [05](05-deployment-view.md)) |
| Responsabilità e dipendenze dei moduli | Bozza. Le cinque dependency rules non sono verificate in automatico |
| ADR | Cinque, in stato Proposto ([adr/](../adr/README.md)) |
| Walking skeleton | **Assente.** Esiste solo la specifica ([06](06-walkthrough-mvp-e-walking-skeleton.md)) |
| Scenario funzionale e due QS | Analizzati solo sulla carta |
| Architecture backlog | Bozza, 13 voci |

## 3. Decisioni che guidano il percorso

Decisioni del PO dell'11/11, da confermare nella sessione di validazione (passo 4).

| Tema | Decisione | Motivo |
| --- | --- | --- |
| Traguardo | Definition of Done delle slide, entro il 19/11 | È ciò che la baseline deve dimostrare in review |
| Ordine | Due binari in parallelo, tecnico e di validazione, poi chiusura comune | Lo Sprint è in ritardo: la validazione non deve bloccare il codice |
| Codice | Base tecnica preparata dal PO; flusso della richiesta scritto dagli sviluppatori | Il gruppo deve conoscere e saper spiegare il codice del flusso |
| Database | H2 in sviluppo, PostgreSQL come scelta per la produzione | Nessuna installazione per il gruppo e per la CI. Chiude AB-06 |
| Sicurezza | Spring Security fuori dalla base tecnica: arriva con US-02 e US-03 | Lo skeleton usa un'OPT fissa, come nella specifica. Un login non progettato bloccherebbe ogni pagina |
| Regole di dipendenza | Verificate da un test ArchUnit nella base tecnica | Rende dimostrabile il criterio 2. Chiude AB-07 |
| Viste | Mermaid nella repo fa fede; su Lucid solo le tre viste per le slide della review | Le viste restano versionate con il codice |

## 4. Binario tecnico

### Passo 1: registrare le decisioni prese

* **Chi:** PO · **Entro:** 12/11 · **Issue:** #40, #41, #43
* [ADR-004](../adr/ADR-004-strategia-di-persistenza.md): H2 in sviluppo, PostgreSQL in produzione, con alternative e conseguenze. Le differenze di SQL tra i due si limitano usando solo JPA.
* [07-architecture-backlog.md](07-architecture-backlog.md): AB-06 chiusa, AB-07 collegata al passo 2.
* Dipendenze confermate: Thymeleaf, Spring Data JPA, Validation, H2, ArchUnit (solo per i test). Il rinvio di Spring Security è motivato in [ADR-005](../adr/ADR-005-approccio-di-autenticazione.md).
* Lo spike #43 si riduce a verificare che lo schema generato funzioni anche su PostgreSQL.

### Passo 2: base tecnica

* **Chi:** PO, con Pull Request revisionata dal gruppo · **Entro:** 13/11 · **Issue:** #44
* `pom.xml` con le dipendenze del passo 1.
* Package `it.unina.picus.<modulo>.{web, application, domain, infrastructure, api}` per i cinque moduli (`identity`, `organizations`, `catalog`, `requests`, `providers`), ciascuno con la propria responsabilità dichiarata.
* Configurazione di H2 e JPA in `application.yml`.
* Una pagina iniziale Thymeleaf minima, per provare lo stack web.
* Un test ArchUnit che fa fallire la build se un modulo viola una delle cinque dependency rules di [03-module-view.md](03-module-view.md).
* La CI esistente (`mvn verify`) resta verde.
* **Fuori perimetro:** login, entità di dominio, form della richiesta.

### Passo 3: flusso della richiesta (walking skeleton)

* **Chi:** sviluppatori, con revisione del PO · **Quando:** 14-17/11 · **Issue:** #45
* Un happy path di US-07, secondo [06-walkthrough-mvp-e-walking-skeleton.md](06-walkthrough-mvp-e-walking-skeleton.md): form, `RequestController`, `RequestService`, entità `ServiceRequest` con `RequestStatus`, repository JPA, pagina di esito con stato *Inviata*.
* L'issue #45 riporta il criterio di completamento della specifica.

## 5. Binario di validazione

### Passo 4: sessione di validazione del gruppo

* **Chi:** tutto il gruppo · **Entro:** 14/11 · **Issue:** #36, #37, #38, #39, #34
* Da approvare o correggere:
  * driver, ASR e rating dell'utility tree ([01](01-driver-architetturali.md));
  * i cinque moduli e la mappatura delle storie ([03](03-module-view.md));
  * le ADR da 001 a 005 e le decisioni della sezione 3;
  * la scelta di QS-01 e QS-03 per l'analisi;
  * l'MVP a 6 storie e i 4 stati della richiesta.
* Dopo la sessione: ADR da Proposto ad Accettato, documenti da bozza a validato, issue chiuse (il burndown scende alla chiusura).
* Nella stessa sessione: stime in story point nel campo Estimate della board.

### Passo 5: domande al committente

* **Chi:** PO · **Entro:** 13/11 · **Issue:** #35
* Un unico messaggio con le contraddizioni C1, C7, C8, C9, C10 e le domande OQ-01 e OQ-04 del [log](../requirements/06-open-questions-log.md), ciascuna con l'ipotesi di lavoro del team.

## 6. Chiusura comune

### Passo 6: analisi degli scenari sullo skeleton

* **Chi:** PO · **Quando:** 18/11
* Lo scenario funzionale (invio della richiesta fino all'esito), QS-01 e QS-03 vengono riletti sul codice in esecuzione, con le prove riportate nel documento [06](06-walkthrough-mvp-e-walking-skeleton.md).
* Per QS-01, senza login, l'analisi dichiara cosa è dimostrato (l'organizzazione richiedente non viene mai letta dal form) e cosa resta a US-03.

### Passo 7: riallineamento

* **Chi:** PO · **Quando:** 18/11 · **Issue:** #42
* Viste Mermaid corrette dove il codice si è discostato.
* Le tre viste ricreate su Lucid per le slide della review.
* Checklist della Definition of Done in [README.md](README.md) e architecture backlog aggiornati.

### Passo 8: preparazione della Sprint Review

* **Chi:** tutto il gruppo, su scaletta del PO · **Quando:** 19/11 · **Issue:** #46

## 7. Dipendenze tra i passi

```mermaid
flowchart LR
    P1["1. Decisioni registrate"] --> P2["2. Base tecnica"]
    P2 --> P3["3. Flusso della richiesta"]
    P3 --> P6["6. Analisi degli scenari"]
    P4["4. Validazione del gruppo"] --> P7["7. Riallineamento"]
    P6 --> P7
    P5["5. Domande al committente"] --> P7
    P7 --> P8["8. Sprint Review"]
```

I passi 4 e 5 non bloccano il binario tecnico.

## 8. Rischi

| Rischio | Probabilità | Risposta |
| --- | --- | --- |
| La validazione cambia moduli o stack a base tecnica avviata | Bassa: vengono dalle slide | Si corregge la base con una Pull Request |
| Il flusso della richiesta non è pronto il 17/11 | Media | La base del passo 2 è già dimostrabile (stack avviato, regole verificate). Lo skeleton si riduce a form e salvataggio |
| Il committente risponde su C7 o C8 cambiando stati o appuntamenti | Media | Registrato in AB-11. Non blocca la baseline: cambia `ServiceRequest` e `RequestStatus` in un'iterazione successiva |
| Differenze tra H2 e PostgreSQL | Bassa | Solo JPA, nessun SQL nativo. Verifica nello spike #43 |
