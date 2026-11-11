# ADR-004: Strategia di persistenza

> **Versione 0.2 dell'11/11/2026** · Stato: **Proposto** (bozza da validare con il gruppo) · Fonti: slide ADD della docente (Initial technology baseline, relational persistence), [01-driver-architetturali.md](../architecture/01-driver-architetturali.md).

> **Revisione dell'11 novembre 2026 (v0.2):** scelti H2 in memoria per sviluppo e test e PostgreSQL per la produzione (Proposta); aggiunte alternative e conseguenze del database.

## Contesto

I dati di PICUS sono strutturati e con relazioni: richieste con stati espliciti, catalogo di misure, organizzazioni, erogatori. Servono transazioni consistenti per le transizioni di stato. Le slide indicano Spring Data JPA e un database relazionale come baseline (**Fonte**). Il DBMS specifico non è indicato.

## Decisione

**Proposta.**

* La persistenza usa Spring Data JPA e un database relazionale.
* Il dominio definisce le interfacce di repository (ad esempio `ServiceRequestRepository`) e l'`infrastructure` le implementa con adattatori JPA (ad esempio `JpaServiceRequestRepository`).
* Ogni modulo possiede le proprie entità e tabelle. Un modulo non legge né scrive le tabelle di un altro: i riferimenti tra moduli sono identificativi (UUID).
* Le transazioni sono locali e definite nel livello `application`.
* Per lo sviluppo e i test il database è **H2 in memoria**. Per la produzione la scelta è **PostgreSQL**, da attivare con un profilo quando si decide l'ambiente di deployment (AB-04). Nessun SQL nativo: solo JPA. Lo schema in sviluppo è generato da Hibernate all'avvio. Questa scelta è **Proposta** (decisione del PO dell'11/11, da confermare nella sessione di validazione del gruppo) e chiude la voce AB-06 dell'[architecture backlog](../architecture/07-architecture-backlog.md).
* Resta aperta la gestione dello schema e dei dati di prova (AB-08).

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Database documentale (NoSQL) | Dati relazionali e transizioni di stato consistenti sono più naturali con SQL. Nessun requisito di scala o di schema libero |
| Accesso diretto con JDBC, senza JPA | Più codice ripetitivo. JPA con Spring Data è nella baseline delle slide |
| Un database per modulo | Complessità non necessaria in un monolite. La proprietà dei dati si ottiene con la regola sulle tabelle |
| PostgreSQL da subito con Docker Compose | Ogni membro del gruppo e la CI dovrebbero avviare un servizio in più per lo skeleton |
| Decidere il DBMS dopo lo spike #43 | Bloccherebbe la base tecnica, che deve partire subito |

## Conseguenze

* Transazioni locali e semplici, in linea con [ADR-001](ADR-001-monolite-modulare.md).
* Il dominio resta indipendente dalla persistenza, ma il mapping JPA richiede attenzione per non far entrare dettagli tecnici nelle entità. Se necessario, si separa il modello di persistenza da quello di dominio (da valutare con lo skeleton).
* Il catalogo nei dati rende QS-08 raggiungibile senza rilasci.
* Con un solo database condiviso, la proprietà dei dati tra moduli è garantita solo dalla disciplina (rischio dei dati condivisi, vedi backlog).
* Il modello dati di `requests` non contiene campi identificativi degli assistiti (QS-03).
* Con H2 in memoria i dati di sviluppo si perdono a ogni riavvio: accettato per lo skeleton.
* Rischio di differenze tra H2 e PostgreSQL (dialetti SQL, tipi di dato), da verificare nello spike #43.
