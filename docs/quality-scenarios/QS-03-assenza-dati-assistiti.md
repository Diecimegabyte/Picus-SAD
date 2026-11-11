# QS-03: Nessun dato identificativo degli assistiti

> **Versione 0.3 dell'11/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

> **Revisione dell'11 novembre 2026 (v0.3):** ripristinata in coda la riga «Stato delle soglie» e «Metodo di verifica» di questo scenario, finita per errore in QS-04.

**Area di qualità:** Privacy

* **Storie collegate:** US-07.
* **Esigenza PICUS:** il sistema non deve contenere dati personali identificativi degli assistiti.
* **Sorgente:** operatore OPT che compila la richiesta.
* **Stimolo:** inserisce per errore un codice fiscale, un nome o un indirizzo nel campo note.
* **Ambiente:** uso da smartphone, normale operatività.
* **Artefatto:** form di richiesta.
* **Risposta:** il form non ha campi strutturati per dati identificativi. Nel testo libero il sistema riconosce i formati riconoscibili con certezza (es. codice fiscale) e blocca l'invio con un avviso. Il sistema avverte sempre l'operatore di non inserire dati personali.
* **Misura:** **0** campi strutturati per dati identificativi nel modello dati. **100%** dei codici fiscali validi presenti in un insieme di test bloccati. Nomi e indirizzi nel testo libero **non** sono rilevabili in modo affidabile: il limite è dichiarato e la protezione si basa su minimizzazione e avviso.
* **Stato delle soglie:** Il divieto di dati identificativi è un vincolo dalle fonti. La percentuale sui codici fiscali è un'ipotesi del team.
* **Metodo di verifica previsto:** Controllo del modello dati (nessun campo identificativo) e prova con un insieme di codici fiscali validi e non validi nel campo note.
