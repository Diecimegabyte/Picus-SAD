# US-19 — Importazione degli account da CSV

> **Tracciato tecnico provvisorio** · Il formato effettivo SAP e la gestione delle OPT cessate restano da validare con il committente (OQ-05). Questa guida descrive l'ipotesi implementata, non un contratto SAP approvato.

## Caricamento

L'Amministratore Account carica il file dalla pagina `/admin/accounts/import`. Il file deve essere UTF-8, separato da punto e virgola e non superare 5 MB. Il parser verifica l'intero CSV e le intestazioni prima di creare account; un CSV strutturalmente non valido non produce importazioni. Gli errori nei dati sono invece isolati alla singola riga.

## Intestazioni e valori

Le intestazioni sono obbligatorie, ma possono essere riordinate. Non sono ammesse intestazioni mancanti, duplicate o non riconosciute.

```csv
tipo;username;email;password;ragione_sociale;codice_comune;indirizzo;codice_fiscale;referente;stato_opt;tipologia_operatore;nome_completo;telefono
OPT;opt-esempio;opt@example.org;password-iniziale;Cooperativa Esempio;063049;Via Roma 1;CF123;Mario Rossi;ATTIVA;;;
OPERATORE;operatore-esempio;operatore@example.org;password-iniziale;;;;;;;INTERNO;Anna Bianchi;081 000
```

- `tipo`: `OPT` o `OPERATORE`.
- Entrambi i tipi richiedono `username`, `email` e `password`; il sistema non invia le credenziali e impone il cambio password al primo accesso.
- Le OPT richiedono ragione sociale, codice ISTAT del comune, indirizzo, codice fiscale, referente e `stato_opt` (`ATTIVA` o `CESSATA`). Le OPT cessate sono scartate.
- Gli operatori richiedono `tipologia_operatore` (`INTERNO` o `ESTERNO`), nome completo e telefono.
- Le colonne non pertinenti al tipo di riga si lasciano vuote.
- Username/email già importati o già presenti nel sistema, e codici fiscali OPT ripetuti nel file, vengono scartati con il motivo. Ogni account importato resta attivo.

## Limiti dell'ipotesi

Il sistema non deduce lo stato da date SAP e non aggiorna o disattiva account esistenti: importa soltanto le OPT esplicitamente marcate `ATTIVA`, scarta le `CESSATA` e segnala i duplicati di account. Confermare con il committente il tracciato reale, il significato dello stato e l'identificativo stabile di OPT prima dell'uso su dati di produzione.

La verifica automatizzata è in `AccountCsvImportServiceTests` e `AccountCsvImportFlowTests`; eseguire `mvn -Dtest=AccountCsvImportServiceTests,AccountCsvImportFlowTests test`.
