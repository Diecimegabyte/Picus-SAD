# QS-06: Carico alla scadenza trimestrale

> **Versione 0.2 del 3/11/2026** · Stato: **proposta da validare** nel Refinement del 4/11 · Fonti: appunti della lezione, risposte del committente, backlog v0.2. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

**Area di qualità:** Performance

* **Storie collegate:** US-15, US-21, US-17.
* **Esigenza PICUS:** alla scadenza trimestrale molti utenti inviano schede e dati di Sezione 1 nello stesso periodo. Utenti coinvolti: operatori pagati dal Banco (dell'ordine di decine, totale da confermare) e circa 450 OPT.
* **Sorgente:** operatori e OPT che inviano i dati.
* **Stimolo (ipotesi):** fino a **100 utenti attivi contemporaneamente** che salvano e inviano moduli nell'ultimo giorno utile.
* **Ambiente:** picco di fine trimestre.
* **Artefatto:** salvataggio e invio di schede e dati.
* **Risposta:** il sistema elabora le operazioni senza errori e senza rallentare le altre funzioni (richieste, comunicazioni).
* **Misura (ipotesi):** tempo di risposta al 95° percentile **inferiore a 2 secondi** per il salvataggio. Tasso di errori del server **inferiore allo 0,1%**.
* **Nota:** il precedente scenario ipotizzava 150 richieste al secondo, molto più di quanto le fonti giustifichino. Il valore va confrontato con il numero reale di utenti (OQ-20).
* **Stato delle soglie:** Ipotesi del team. I volumi reali sono una domanda aperta (OQ-20).
* **Metodo di verifica previsto:** Prova di carico con 100 utenti simulati sul salvataggio delle schede. Non eseguibile finché non esiste un prototipo.
