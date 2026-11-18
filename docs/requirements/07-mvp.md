# Attività 9: Proposta di Minimum Viable Product (MVP)

> **Versione 0.3 dell'11/11/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti** · Fonti: backlog v0.3, INVEST, Open Questions Log, PDF 01 delle richieste informali del committente.

> **Revisione dell'11 novembre 2026 (v0.3):** MVP ridotto da 10 a 6 storie (25 punti), dati di prova precaricati, nota di rischio su C7 e C8; chiariti i due passaggi della richiesta (l'OPT richiedente la invia al Banco, il Banco la inoltra a un erogatore) e i due ruoli OPT richiedente e OPT erogatrice, senza cambi di perimetro.

L'MVP è il sottoinsieme minimo di storie che realizza un **flusso end-to-end dimostrabile**: dall'OPT che invia una richiesta, al Banco che la prende in carico e sceglie un erogatore, fino allo stato visibile all'OPT. Non copre tutti i desiderata. Serve a dare valore subito e a validare le ipotesi più rischiose.

> **Estensione della demo richiesta da Suman il 18/11/2026:** l'operatore interno o esterno pagato dal Banco può ricevere e accettare direttamente la propria proposta, confermando data, ora e luogo dell'appuntamento; l'OPT li vede dopo l'accettazione. La prossimità US-08a è già integrata con PR #104; la demo aggiunge un'OPT confinante per una misura non offerta da OPT locali. Questo estende il precedente perimetro manuale e l'esclusione degli appuntamenti descritti sotto, senza dichiarare risolta con il committente OQ-17/C7. Copione e confini in [16-demo-proposte-operatori-appuntamento.md](../sviluppo/16-demo-proposte-operatori-appuntamento.md).

> **Revisione dell'11 novembre 2026 (decisione del PO, da validare con il gruppo e il committente):** l'MVP passa da 10 a **6 storie**: US-02, US-03, US-07, US-23, US-09, US-11. Escono US-01, US-04, US-05 e US-08a. Account, catalogo delle misure ed erogatori sono **dati di prova precaricati**. Nello stesso giorno il PO ha fissato i quattro stati della richiesta (*Inviata*, *In lavorazione*, *Accettata*, *Rifiutata*, vedi [02-processo-as-is-to-be.md](02-processo-as-is-to-be.md)). Sono due decisioni di Matteo, Product Owner: non sono ancora concordate con il gruppo né con il committente.
>
> **Nota di rischio dal PDF 01 (11/11):** due contraddizioni toccano il cuore dell'MVP. C7: il committente si aspetta la conferma dell'appuntamento con data, luogo e orario (OQ-17 riaperta), mentre il team li ha esclusi. C8: il committente suggerisce stati diversi (*In programmazione*, *Completata*, *Annullata*, *Rifiutata*). Le decisioni del team non sono ribaltate, ma vanno validate con il committente prima di investire sul flusso.
>
> **Revisione del 4 novembre 2026 (esiti del Refinement):** US-08 divisa in US-08a e US-08b, US-11 comprende stato e notifica, US-10, US-22 e US-25 eliminate, appuntamenti fuori dal sistema. Le stime del team sono nella sezione 9.6.
>
> **Revisione del 3 novembre 2026:** l'MVP segue il **ciclo sequenziale** (un candidato per volta, rifiuto, passaggio al successivo). La registrazione delle assegnazioni accettate non è una storia a sé: l'accettazione è registrata da US-09. Le misure sono 11 più «Altro» (C2). Le soglie e i tempi sono ipotesi. Il documento descrive solo requisiti e priorità: nessuna scelta architetturale o tecnica.

---

## 9.1 Storie dell'MVP

L'MVP si compone di **6 storie** su 22, dalle Epic 1, 3 e 4:

```text
 Account e accesso   US-02 Accesso (solo login) ──► US-03 Ruoli e isolamento dati
        │
 Richiesta           US-07 Invio richiesta (OPT richiedente → Banco) ──► US-23 Coda cronologica
        │
 Assegnazione        US-09 Inoltro all'erogatore: il Banco sceglie il candidato da un elenco e registra accetta o rifiuta
        │
 Stato ed esito      US-11 Stato visibile all'OPT nell'applicazione
```

Catena delle dipendenze: `US-02 → US-03 → US-07 → US-23 → US-09 → US-11`.

| ID | Titolo | Epic | Ruolo | Perché è nell'MVP |
| :--- | :--- | :---: | :--- | :--- |
| **US-02** | Accesso e recupero credenziali (solo login) | 1 | Tutti | Senza accesso non si dimostra nulla |
| **US-03** | Controllo accessi e isolamento dati | 1 | Tutti | Requisito di sicurezza trasversale (QS-01) |
| **US-07** | Invio richiesta (OPT richiedente → Banco) | 3 | OPT richiedente | Inizio del flusso, senza dati dell'assistito |
| **US-23** | Coda cronologica | 3 | Banco | Il Banco gestisce le richieste in ordine di arrivo e le prende in carico |
| **US-09** | Inoltro all'erogatore: proposta sequenziale e rifiuti | 3 | Banco, erogatore | Il ciclo centrale del servizio, con scelta manuale del candidato |
| **US-11** | Stato della richiesta e notifica | 4 | OPT, Banco | L'OPT vede a che punto è la richiesta e sa se è accettata o rifiutata |

Il flusso copre i cinque passi del flusso MVP delle slide della docente: l'OPT invia la richiesta (US-07), il Banco la esamina (US-23), il Banco assegna un erogatore (US-09), lo stato della richiesta si aggiorna e l'OPT vede l'esito (US-11). US-02 e US-03 sono abilitanti.

### Dati di prova precaricati

* Account dei ruoli: Operatore Banco, Operatore OPT, Operatore pagato dal Banco, Amministratore Account, con alcune OPT di esempio.
* Catalogo delle 11 misure più «Altro» (sola lettura nell'MVP).
* Erogatori (OPT e operatori) con misura erogata e comune.

### Perimetro ridotto delle storie nell'MVP

* **US-02:** solo il login (criterio 1). Cambio password al primo accesso e recupero credenziali arrivano dopo. Il 14/11 il PO ha deciso di farli subito dopo il login, in due PR separate (cambio password, poi reset via email), da validare con il gruppo.
* **US-03:** quattro ruoli e isolamento dei dati tra OPT. L'Amministratore Account non ha schermate nell'MVP, perché gli account sono dati di prova.
* **US-07:** la misura si sceglie dal catalogo precaricato. Non serve US-04 (gestione del catalogo).
* **US-23:** coda in ordine di arrivo e presa in carico della richiesta più vecchia, che porta lo stato da *Inviata* a *In lavorazione*. L'elenco delle richieste ferme da più giorni (criterio 3) è facoltativo.
* **US-09:** il Banco **sceglie a mano** il candidato da un elenco di erogatori (senza il suggerimento ordinato di US-08a) e registra accetta o rifiuto. Nessun passaggio automatico per mancata risposta (scelta del team) e nessun canale di risposta per gli operatori di tipo 3 (OQ-01): sono ipotesi di lavoro. Il criterio 4 (Centro PICUS a distanza) non è dimostrabile.
* **US-11:** stato visibile **nell'applicazione**, con i quattro stati *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata*. Il canale di notifica esterno (email o SMS) viene dopo (OQ-04).
* **Dipendenze del backlog sostituite:** US-07 dipende da US-04 e US-09 da US-08a. Nell'MVP le sostituiscono i dati di prova e la scelta manuale.

---

## 9.2 Valore e Ipotesi da Validare

### Valore per gli stakeholder
* **Banco:** una coda unica e ordinata e un elenco di erogatori da cui scegliere. Meno telefonate di ricerca e nessun foglio di calcolo.
* **OPT:** invio della richiesta da smartphone e stato visibile, senza solleciti.
* **Operatori e OPT erogatrici:** ricevono proposte chiare e rispondono (tramite il Banco, nell'ipotesi attuale).

### Ipotesi da validare con l'MVP
1. **Privacy:** una richiesta senza dati identificativi, con misura e comune, basta al Banco per trovare un erogatore.
2. **Usabilità mobile:** l'OPT completa una richiesta da smartphone in meno di 90 secondi (QS-05).
3. **Ciclo sequenziale:** proporre a un candidato per volta funziona senza passaggi automatici e lo stato visibile nell'applicazione basta all'OPT.
4. **Scelta manuale:** con un elenco di erogatori con misura e comune, il Banco sceglie il candidato senza un suggerimento ordinato. Se la scelta a mano pesa, US-08a è la prima da riprendere.
5. **Stati:** i quattro stati sono comprensibili agli utenti e coerenti con il processo (C8, OQ-19).

---

## 9.3 Esclusioni Consapevoli (Out of Scope)

Ordine di ripresa se avanza capacità: **US-04, US-08a, US-05, US-01**. Poi il resto come prima (US-08b, comunicazioni, scheda trimestrale, US-19, US-06).

| Storia | Priorità | Motivo dell'esclusione |
| :--- | :---: | :--- |
| **US-04** (catalogo misure) | Alta | Nell'MVP il catalogo è precaricato e in sola lettura. Prima ripresa |
| **US-08a** (candidati per misura e prossimità) | Alta | Il Banco sceglie a mano da un elenco. Seconda ripresa. Dipende da OQ-08. Implementata in PR #104 dopo il taglio MVP, con l'ipotesi di OQ-08 (adiacenze in `picus.municipality-adjacencies`) |
| **US-05** (misure erogate e capacità) | Alta | Le misure degli erogatori sono dati di prova. Orari precisi (OQ-07) e custode del dato (OQ-21) decisi dal PO; ricorrenza settimanale e rimozione restano ipotesi |
| **US-01** (gestione manuale e revoca account) | Media | Gli account sono dati di prova |
| **US-08b** (precedenza operatori, carico, Centro PICUS) | Alta | Raffinamento dell'ordine. Prima del rilascio reale |
| **US-19** (import CSV) | Alta | Formato del CSV non noto (OQ-05). **Necessaria prima dell'uso reale** |
| **US-12, US-14, US-24** (comunicazioni, conferma di lettura, gruppi) | Alta e Media | Seconda release. Dipendono dal canale di notifica (OQ-04) |
| **US-13** (allegati) | Media | Funzione secondaria delle comunicazioni |
| **US-15, US-21, US-16, US-17, US-18** (scheda trimestrale, Sezione 1, privacy, export, dashboard) | Alta, Media e Bassa | Terza release. Flusso a cadenza trimestrale, con campi da validare (OQ-06, OQ-14, OQ-15) |
| **US-06** (profilazione completa operatori) | Media | Nell'MVP gli operatori sono dati di prova. Dipende da OQ-01 |

**Nota onesta sulle priorità:** otto storie ad Alta priorità non sono nell'MVP (US-04, US-05, US-08a, US-08b, US-12, US-14, US-15, US-19). Il criterio di taglio è il flusso più rischioso e più dimostrabile, non solo la priorità. Se il committente dà più peso alle scadenze ministeriali o alla gestione autonoma del catalogo, l'ordine cambia: è un punto da discutere in review.

**Dimensione:** sei storie stanno dentro l'intervallo 4-7 indicato dalla dispensa e sono allineate al flusso in cinque passi delle slide.

---

## 9.4 Motivazione

1. **Dipendenze:** la catena `US-02 → US-03 → US-07 → US-23 → US-09 → US-11` non ha punti di blocco, perché i dati di prova sostituiscono le storie escluse. Ogni storia dipende solo da quelle che la precedono.
2. **Rischio principale:** il cuore del servizio è il coordinamento tra OPT, Banco ed erogatore. Verificarlo per primo riduce il rischio di aver frainteso il dominio prima di investire sui moduli secondari.
3. **Sequenza indicativa degli Sprint** (**Proposta**, da confermare in Sprint Planning con la stima della velocità):
   * **S2:** US-02, US-03, US-07 (11 punti).
   * **S3:** US-23, US-09, US-11 (14 punti).
4. **Release successive:** riprese nell'ordine della sezione 9.3. Poi comunicazioni e prova di lettura, scheda trimestrale ed export, import CSV e storie a priorità bassa.
5. **Fuori perimetro:** in questa fase non si decide l'architettura. L'MVP definisce cosa serve, non come si costruisce.

---

## 9.5 Tabella Riassuntiva

| ID | Titolo | Ruolo | Obiettivo nell'MVP | Priorità |
| :--- | :--- | :--- | :--- | :---: |
| **US-02** | Accesso (solo login) | Tutti | Accedere in sicurezza | Alta |
| **US-03** | Ruoli e isolamento dati | Tutti | Ogni OPT vede solo i propri dati | Alta |
| **US-07** | Invio richiesta (OPT richiedente → Banco) | OPT richiedente | Creare una richiesta senza dati dell'assistito | Alta |
| **US-23** | Coda cronologica | Banco | Gestire le richieste in ordine di arrivo e prenderle in carico | Alta |
| **US-09** | Inoltro all'erogatore: proposta sequenziale e rifiuti | Banco | Scegliere a mano un erogatore, un candidato per volta, e registrare accetta o rifiuto | Alta |
| **US-11** | Stato della richiesta | OPT, Banco | Vedere lo stato e sapere se la richiesta è accettata o rifiutata | Alta |

---

## 9.6 Stime del Team (Planning Poker, Refinement del 4/11)

Scala 1, 2, 3, 5, 8, 13. Storia di riferimento: US-02 = 3.

| ID | Stima | Nota |
| :--- | :---: | :--- |
| **US-02** | 3 | Storia di riferimento |
| **US-03** | 5 | Enabler Story |
| **US-07** | 3 | |
| **US-23** | 3 | |
| **US-09** | 8 | Non divisa. Stimata nel Refinement del 4/11 con US-08a nel perimetro: da riverificare con la scelta manuale |
| **US-11** | 3 | Stimata sulla versione con stato visibile e notifica |

**Totale delle stime dell'MVP: 3 + 5 + 3 + 3 + 8 + 3 = 25 punti** su 6 storie (erano 45 su 10). Stime del Refinement, non ancora ripetute sul perimetro ridotto. Le stime delle storie escluse (US-01 = 3, US-04 = 3, US-05 = 6 fuori scala da ristimare, US-08 = 8 prima dello split) restano quelle del Refinement. È solo un dato di partenza: la velocità reale si conosce dopo lo Sprint S2.
