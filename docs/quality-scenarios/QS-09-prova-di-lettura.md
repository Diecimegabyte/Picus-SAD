# QS-09: Prova di lettura delle comunicazioni *(proposto)*

> **Versione 0.2 del 3/11/2026** · Stato: **proposta da validare** nel Refinement del 4/11 · Fonti: appunti della lezione, risposte del committente, backlog v0.2. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

**Area di qualità:** Auditability

* **Storie collegate:** US-12, US-14, US-18.
* **Esigenza PICUS:** la conferma di lettura è "di vitale importanza" per le scadenze ministeriali. Il Banco deve poter dimostrare chi ha letto e quando.
* **Sorgente:** destinatario di una comunicazione.
* **Stimolo:** apre e conferma la lettura di una comunicazione di scadenza.
* **Ambiente:** normale operatività.
* **Artefatto:** modulo comunicazioni.
* **Risposta:** il sistema registra data, ora e destinatario. Il Banco vede l'elenco di chi non ha letto.
* **Misura:** **100%** delle letture confermate registrate con data e ora. Il registro non è modificabile dagli utenti e resta consultabile per tutta la durata della comunicazione (da definire insieme a OQ-16); alla scadenza comunicazione e ricevute vengono cancellate nella stessa operazione. Elenco dei non lettori aggiornato entro **1 minuto**.
* **Limite:** se la notifica è solo in-app, chi non apre la Web App non la riceve. La prova di lettura dipende dal canale scelto (OQ-04).
* **Stato delle soglie:** Scenario proposto dal team. L'importanza della prova di lettura è dalle fonti. Le soglie sono ipotesi.
* **Metodo di verifica previsto:** Lettura di una comunicazione di prova con più destinatari. Controllo del registro (data, ora, destinatario) e dell'elenco dei non lettori.
