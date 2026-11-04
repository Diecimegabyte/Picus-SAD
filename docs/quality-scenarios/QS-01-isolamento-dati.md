# QS-01: Isolamento dei dati tra OPT

> **Versione 0.2 del 3/11/2026** · Stato: **proposta da validare** nel Refinement del 4/11 · Fonti: appunti della lezione, risposte del committente, backlog v0.2. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

**Area di qualità:** Security

* **Storie collegate:** US-03, US-07, US-11.
* **Esigenza PICUS:** nessuna OPT deve vedere richieste o dati di altre OPT. Sono circa 450.
* **Sorgente:** utente autenticato dell'OPT Alpha.
* **Stimolo:** richiede direttamente l'identificativo di una pratica dell'OPT Beta.
* **Ambiente:** normale operatività.
* **Artefatto:** controllo degli accessi del sistema.
* **Risposta:** il sistema rifiuta l'accesso e registra il tentativo nel log di sicurezza.
* **Misura:** **0** accessi a dati di altre OPT in una suite di test che copre tutte le funzioni con identificativi di altre OPT. Il tentativo risulta nel log.
