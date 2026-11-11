# Attività 9: Proposta di Minimum Viable Product (MVP)

> **Versione 0.2 del 3/11/2026** · Stato: **esiti del Refinement del 4/11 recepiti** · Fonti: backlog v0.2, INVEST, Open Questions Log.

L'MVP è il sottoinsieme minimo di storie che realizza un **flusso end-to-end dimostrabile**: dall'OPT che invia una richiesta, al Banco che trova un erogatore, fino alla notifica dell'esito all'OPT. Non copre tutti i desiderata. Serve a dare valore subito e a validare le ipotesi più rischiose.

> **Revisione del 4 novembre 2026 (esiti del Refinement):** US-08 è divisa in US-08a (nell'MVP) e US-08b (fuori dall'MVP). L'OPT vede lo stato della richiesta, quindi US-11 comprende lo stato e la notifica. US-10, US-22 e US-25 sono state eliminate. Gli appuntamenti restano fuori dal sistema. Le stime del team sono nella sezione 9.6.
>
> **Revisione del 3 novembre 2026:** ricalcolata sul backlog di allora (24 storie, vedi [04-product-backlog.md](04-product-backlog.md)) e sulle risposte del committente. Le differenze principali rispetto alla prima versione:
> * L'MVP segue il **ciclo sequenziale** (un candidato per volta, rifiuto, passaggio al successivo), che è il cuore del servizio. Prima c'era solo il "percorso felice".
> * La **registrazione delle assegnazioni accettate** non è una storia a sé: l'accettazione è già registrata da US-09 e giorno, data e ora non sono gestiti dal sistema.
> * Gli account arrivano dall'**Amministratore** con creazione manuale. L'import CSV (US-19) resta fuori finché non conosciamo il formato (OQ-05).
> * Le misure sono 11 (C2).
> * Le soglie e i tempi sono ipotesi. Il documento descrive solo requisiti e priorità: nessuna scelta architetturale o tecnica.

> **Nota di rischio dal PDF 01 (11/11):** due contraddizioni toccano il cuore dell'MVP. C7: il committente si aspetta la conferma dell'appuntamento con data, luogo e orario (OQ-17 riaperta), mentre il team li ha esclusi. C8: il committente suggerisce stati diversi (*In programmazione*, *Completata*, *Annullata*, *Rifiutata*). Le decisioni del team non sono ribaltate, ma vanno validate con il committente prima di investire sul flusso.

---

## 9.1 Storie dell'MVP

L'MVP si compone di **10 storie** su 22, dalle Epic 1, 2, 3 e 4:

```text
 Account e accesso        US-02 Accesso ──► US-03 Ruoli e isolamento dati ──► US-01 Creazione account
        │
 Catalogo e offerta       US-04 Catalogo (11 misure) ──► US-05 Misure erogate e capacità
        │
 Richiesta                US-07 Inoltro richiesta ──► US-23 Coda cronologica
        │
 Assegnazione             US-08a Candidati per misura e prossimità ──► US-09 Proposta sequenziale e rifiuti
        │
 Stato ed esito            US-11 Stato della richiesta e notifica (accettata o rifiutata dal Banco)
```

| ID | Titolo | Epic | Ruolo | Perché è nell'MVP |
| :--- | :--- | :---: | :--- | :--- |
| **US-02** | Accesso e recupero credenziali | 1 | Tutti | Senza accesso non si dimostra nulla |
| **US-03** | Controllo accessi e isolamento dati | 1 | Tutti | Requisito di sicurezza trasversale (QS-01) |
| **US-01** | Gestione manuale e revoca account | 1 | Amministratore Account | Serve a creare gli utenti della demo. Nell'MVP basta la creazione |
| **US-04** | Catalogo misure | 1 | Banco | Prerequisito di ogni richiesta |
| **US-05** | Misure erogate e capacità | 2 | OPT | Dice chi può erogare cosa: base dei candidati |
| **US-07** | Inoltro richiesta | 3 | OPT | Inizio del flusso, senza dati dell'assistito |
| **US-23** | Coda cronologica | 3 | Banco | Il Banco gestisce le richieste in ordine di arrivo |
| **US-08a** | Candidati per misura e prossimità | 3 | Banco | Il sistema suggerisce, il Banco decide |
| **US-09** | Proposta sequenziale e rifiuti | 3 | Banco, candidato | Il ciclo centrale del servizio |
| **US-11** | Stato della richiesta e notifica | 4 | OPT, Banco | L'OPT vede a che punto è la richiesta e sa se è accettata o rifiutata |

### Perimetro ridotto di alcune storie nell'MVP

* **US-01:** solo creazione e modifica. La revoca e le eccezioni possono arrivare dopo.
* **US-08a:** solo misura, prossimità e scelta libera del Banco. La precedenza agli operatori del programma, il carico (minor numero di appuntamenti) e il Centro PICUS a distanza sono in **US-08b**, fuori dall'MVP (split deciso nel Refinement del 4/11, vedi [05-invest.md](05-invest.md)). Nell'MVP il Banco sceglie a mano tra i candidati e il criterio 4 di US-09 non è dimostrabile.
* **US-11:** stati *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (decisione del PO dell'11/11, da validare; OQ-19).
* **US-09:** il Banco registra la risposta del candidato (accetta o rifiuta). Nessun passaggio automatico per mancata risposta (scelta del team) e nessun canale di risposta per gli operatori di tipo 3 (OQ-01): sono ipotesi di lavoro.
* **US-05:** la capacità di erogazione è dichiarata in forma semplice, in attesa del formato definitivo (OQ-07).
* **Dati iniziali:** operatori e Comuni confinanti sono caricati come dati di prova. La profilazione completa degli operatori (US-06) e la tabella di adiacenza (OQ-08) sono rimandate.
* **Dipendenza di US-02:** nel backlog dipende da US-19 (import). Nell'MVP la dipendenza è sostituita dagli account creati con US-01.

---

## 9.2 Valore e Ipotesi da Validare

### Valore per gli stakeholder
* **Banco:** una coda unica e ordinata, con i candidati già suggeriti. Meno telefonate di ricerca e nessun foglio di calcolo.
* **OPT:** invio della richiesta da smartphone, stato visibile e notifica dell'esito, senza solleciti.
* **Operatori e OPT erogatrici:** ricevono proposte chiare e rispondono (tramite il Banco, nell'ipotesi attuale).

### Ipotesi da validare con l'MVP
1. **Privacy:** una richiesta senza dati identificativi, con misura e comune, basta al Banco per trovare un erogatore.
2. **Usabilità mobile:** l'OPT completa una richiesta da smartphone in meno di 90 secondi (QS-05).
3. **Ciclo sequenziale:** proporre a un candidato per volta funziona senza passaggi automatici e lo stato visibile con la notifica dell'esito bastano all'OPT.
4. **Suggerimento dell'ordine:** l'ordine calcolato dal sistema coincide con quello che sceglierebbe il Banco. Se il Banco lo cambia spesso, i criteri vanno rivisti (OQ-03, OQ-08).
5. **Capacità di erogazione:** il formato semplice scelto è sufficiente (OQ-07).

---

## 9.3 Esclusioni Consapevoli (Out of Scope)

| Storia | Priorità | Motivo dell'esclusione |
| :--- | :---: | :--- |
| **US-19** (import CSV) | Alta | Formato del CSV non noto (OQ-05). Nell'MVP gli account si creano a mano. **Necessarie prima dell'uso reale** |
| **US-12, US-14, US-24** (comunicazioni, conferma di lettura, gruppi) | Alta e Media | Seconda release. Hanno valore per le scadenze ministeriali, ma non servono al flusso delle richieste. Dipendono dal canale di notifica (OQ-04) |
| **US-13** (allegati) | Media | Funzione secondaria delle comunicazioni |
| **US-15, US-21, US-16, US-17, US-18** (scheda trimestrale, Sezione 1, privacy, export, dashboard) | Alta, Media e Bassa | Terza release. Flusso a cadenza trimestrale, con campi ancora da chiarire (OQ-06, OQ-14, OQ-15) |
| **US-06** (profilazione completa operatori) | Media | Nell'MVP gli operatori sono dati di prova. Dipende da OQ-01 |
| **US-08b** (precedenza operatori del programma, carico, Centro PICUS) | Alta | Raffinamento dell'ordine. Nell'MVP il Banco sceglie a mano. Prima del rilascio reale |

**Nota onesta sulle priorità:** cinque storie ad Alta priorità non sono nell'MVP (US-08b, US-12, US-14, US-15, US-19). Il criterio di taglio è il flusso più rischioso e più dimostrabile, non solo la priorità. Le comunicazioni e la scheda trimestrale vanno in release successive. Se il committente dà più peso alle scadenze ministeriali, l'ordine cambia: è un punto da discutere in review.

---

## 9.4 Motivazione

1. **Dipendenze:** la catena `US-02 → US-03 → US-01 → US-04 → US-05 → US-07 → US-23 → US-08a → US-09 → US-11` non ha punti di blocco. Ogni storia dipende solo da quelle che la precedono.
2. **Rischio principale:** il cuore del servizio è il coordinamento tra OPT, Banco ed erogatore. Verificarlo per primo riduce il rischio di aver frainteso il dominio prima di investire sui moduli secondari.
3. **Sequenza indicativa degli Sprint** (da confermare in Sprint Planning con la stima della velocità):
   * **S2:** US-02, US-03, US-01, US-04.
   * **S3:** US-05, US-07, US-23, US-11.
   * **S4:** US-08a, US-09 e rifinitura. US-08b se resta capacità.
4. **Release successive:** R2 con comunicazioni e prova di lettura. R3 con scheda trimestrale ed export. Poi import CSV, profilazione operatori e storie a priorità bassa.
5. **Fuori perimetro:** in questa fase non si decide l'architettura. L'MVP definisce cosa serve, non come si costruisce.

---

## 9.5 Tabella Riassuntiva

| ID | Titolo | Ruolo | Obiettivo nell'MVP | Priorità |
| :--- | :--- | :--- | :--- | :---: |
| **US-02** | Accesso e recupero credenziali | Tutti | Accedere in sicurezza | Alta |
| **US-03** | Ruoli e isolamento dati | Tutti | Ogni OPT vede solo i propri dati | Alta |
| **US-01** | Gestione manuale account | Amministratore Account | Creare gli utenti | Media |
| **US-04** | Catalogo misure | Banco | Configurare le 11 misure | Alta |
| **US-05** | Misure erogate e capacità | OPT | Dichiarare cosa si eroga | Alta |
| **US-07** | Inoltro richiesta | OPT | Creare una richiesta senza dati dell'assistito | Alta |
| **US-23** | Coda cronologica | Banco | Gestire le richieste in ordine di arrivo | Alta |
| **US-08a** | Candidati per misura e prossimità | Banco | Ricevere un suggerimento sugli erogatori | Alta |
| **US-09** | Proposta sequenziale e rifiuti | Banco | Trovare un erogatore, un candidato per volta | Alta |
| **US-11** | Stato della richiesta e notifica | OPT, Banco | Vedere lo stato e sapere se la richiesta è accettata o rifiutata | Alta |

---

## 9.6 Stime del Team (Planning Poker, Refinement del 4/11)

Scala 1, 2, 3, 5, 8, 13. Storia di riferimento: US-02 = 3.

| ID | Stima | Nota |
| :--- | :---: | :--- |
| **US-02** | 3 | Storia di riferimento |
| **US-03** | 5 | Enabler Story |
| **US-01** | 3 | |
| **US-04** | 3 | |
| **US-05** | 6 | Valore fuori scala: la storia è ancora poco chiara (OQ-07). Da ristimare |
| **US-07** | 3 | |
| **US-23** | 3 | |
| **US-08** | 8 | Stima data prima dello split. US-08a e US-08b vanno ristimate in Sprint Planning |
| **US-09** | 8 | Non divisa |
| **US-11** | 3 | Stimata sulla versione con stato visibile e notifica |

**Totale delle stime prima dello split di US-08: 45 punti** su 10 storie. È solo un dato di partenza: la velocità reale si conosce dopo lo Sprint S2.
