# QS-04: Protezione dei dati personali e contrattuali degli operatori nella scheda

> **Versione 0.3 dell'11/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

> **Revisione dell'11 novembre 2026 (v0.3):** restano solo le righe di verifica proprie di questo scenario. Campi della scheda dall'Appendice B del PDF 01, da validare (OQ-06).

**Area di qualità:** Privacy

* **Storie collegate:** US-15, US-16.
* **Esigenza PICUS:** i dati anagrafici e contrattuali degli operatori sono visibili solo all'operatore stesso e al Banco. I campi, dall'Appendice B del PDF 01 (nome, cognome, luogo e data di nascita, codice fiscale, tipologia contrattuale, area o livello, costo orario, ore prestate), sono da validare (OQ-06).
* **Sorgente:** utente di un'OPT o altro operatore.
* **Stimolo:** tenta di consultare la scheda di un operatore.
* **Ambiente:** normale operatività.
* **Artefatto:** gestione delle schede trimestrali.
* **Risposta:** il sistema nega l'accesso e registra il tentativo.
* **Misura:** **0** consultazioni non autorizzate in una suite di test dei permessi che copre tutti i ruoli. La proposta tecnica prevede 2 anni dalla registrazione della consegna al Ministero, poi anonimizzazione dei dati anagrafici e conservazione dei soli conteggi e totali; OQ-16 resta aperta e la pulizia automatica resta disattivata finché il Banco e il responsabile privacy non approvano le durate.
* **Stato delle soglie:** La visibilità limitata è un vincolo dalle fonti. I campi della scheda vengono dall'Appendice B del PDF 01 e vanno validati (OQ-06).
* **Metodo di verifica previsto:** Matrice dei permessi per ruolo su schede di prova: operatore proprietario, altro operatore, OPT, Banco.
