# QS-02: Gestione degli account da parte del solo Amministratore Account *(proposto)*

> **Versione 0.3 dell'11/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

> **Revisione dell'11 novembre 2026 (v0.3):** restano solo la riga «Stato delle soglie» e «Metodo di verifica» propri di questo scenario.

**Area di qualità:** Security

* **Storie collegate:** US-01, US-19, US-02.
* **Esigenza PICUS:** solo l'Amministratore Account crea, modifica e cancella gli account. Nessuno modifica il database a mano.
* **Sorgente:** utente con ruolo diverso da Amministratore Account.
* **Stimolo:** prova a creare, modificare o disattivare un account.
* **Ambiente:** normale operatività.
* **Artefatto:** funzioni di gestione account.
* **Risposta:** il sistema nega l'operazione e la registra.
* **Misura:** **0** operazioni sugli account riuscite con ruoli diversi da Amministratore Account. Ogni creazione, modifica e disattivazione è tracciata con autore e data.
* **Stato delle soglie:** Vincolo dalle fonti (solo l'Amministratore gestisce gli account). Lo zero è un requisito.
* **Metodo di verifica previsto:** Prova con un utente per ogni ruolo su creazione, modifica e disattivazione. Controllo che ogni operazione riuscita sia tracciata con autore e data.
