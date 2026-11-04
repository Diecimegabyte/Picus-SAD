# QS-08: Aggiornamento del catalogo misure senza sviluppatori

> **Versione 0.2 del 3/11/2026** · Stato: **proposta da validare** nel Refinement del 4/11 · Fonti: appunti della lezione, risposte del committente, backlog v0.2. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

**Area di qualità:** Modifiability

* **Storie collegate:** US-04.
* **Esigenza PICUS:** il Banco aggiorna il catalogo in autonomia. Le misure standardizzate dal Ministero sono 11.
* **Sorgente:** operatore del Banco.
* **Stimolo:** aggiunge una nuova misura al catalogo.
* **Ambiente:** sistema in produzione.
* **Artefatto:** gestione del catalogo.
* **Risposta:** la misura viene salvata e subito selezionabile da tutte le OPT, senza riavvio.
* **Misura:** operazione completata in **meno di 3 minuti**, con **0** modifiche al codice e **0** deployment.
* **Stato delle soglie:** Il vincolo "senza sviluppatori" è dalle fonti. I 3 minuti sono un'ipotesi del team.
* **Metodo di verifica previsto:** Un utente del Banco aggiunge una misura cronometrando il tempo. Verifica che non servano modifiche al codice né nuove installazioni.
