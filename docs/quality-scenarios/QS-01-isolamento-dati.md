# QS-01: Isolamento dei dati tra OPT

> **Versione 0.3 dell'11/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

> **Revisione dell'11 novembre 2026 (v0.3):** ripristinata in coda la riga «Stato delle soglie» e «Metodo di verifica» di questo scenario, finita per errore in QS-02.

**Area di qualità:** Security

* **Storie collegate:** US-03, US-07, US-11.
* **Esigenza PICUS:** nessuna OPT deve vedere richieste o dati di altre OPT. Sono circa 450.
* **Sorgente:** utente autenticato dell'OPT Alpha.
* **Stimolo:** richiede direttamente l'identificativo di una pratica dell'OPT Beta.
* **Ambiente:** normale operatività.
* **Artefatto:** controllo degli accessi del sistema.
* **Risposta:** il sistema rifiuta l'accesso e registra il tentativo nel log di sicurezza.
* **Misura:** **0** accessi a dati di altre OPT in una suite di test che copre tutte le funzioni con identificativi di altre OPT. Il tentativo risulta nel log.
* **Stato delle soglie:** Vincolo dalle fonti (riservatezza tra OPT): lo zero è un requisito, non un'ipotesi.
* **Metodo di verifica previsto:** Matrice di test con due OPT, un operatore e un utente Banco, su dati sintetici. Ogni funzione è provata con identificativi di altre OPT e il risultato è confrontato con i casi consentiti.
