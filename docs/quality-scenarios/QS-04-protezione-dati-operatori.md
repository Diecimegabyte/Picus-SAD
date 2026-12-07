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
* **Misura:** **0** consultazioni non autorizzate in una suite di test dei permessi che copre tutti i ruoli. Periodo di conservazione dei dati: da definire (OQ-16).
* **Stato delle soglie:** La visibilità limitata è un vincolo dalle fonti. I campi della scheda vengono dall'Appendice B del PDF 01 e vanno validati (OQ-06).
* **Metodo di verifica previsto:** Matrice dei permessi per ruolo su schede di prova: operatore proprietario, altro operatore, OPT, Banco.
* **Raccordo GDPR, Statuto dei lavoratori e DPIA PostgreSQL (#171):** in [13-protezione-dati.md](../architecture/13-protezione-dati.md) il trattamento delle schede è inquadrato su base contrattuale/legale (art. 6.1.b/c e art. 88 GDPR, mai consenso), con divieto di uso valutativo di conferme di lettura (`US-14`) e registro attività (`US-35`) ex art. 4 L. 300/1970 e con obbligo di DPIA ex art. 35 prima della persistenza su PostgreSQL (`#158`, `OQ-25`).
