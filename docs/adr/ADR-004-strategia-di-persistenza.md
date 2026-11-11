# ADR-004: Strategia di persistenza

> **Versione 0.1 dell'11/11/2026** · Stato: **Proposto** (bozza da validare con il gruppo) · Fonti: slide ADD della docente (Initial technology baseline, relational persistence), [01-driver-architetturali.md](../architecture/01-driver-architetturali.md).

## Contesto

I dati di PICUS sono strutturati e con relazioni: richieste con stati espliciti, catalogo di misure, organizzazioni, erogatori. Servono transazioni consistenti per le transizioni di stato. Le slide indicano Spring Data JPA e un database relazionale come baseline (**Fonte**). Il DBMS specifico non è indicato.

## Decisione

**Proposta.**

* La persistenza usa Spring Data JPA e un database relazionale.
* Il dominio definisce le interfacce di repository (ad esempio `ServiceRequestRepository`) e l'`infrastructure` le implementa con adattatori JPA (ad esempio `JpaServiceRequestRepository`).
* Ogni modulo possiede le proprie entità e tabelle. Un modulo non legge né scrive le tabelle di un altro: i riferimenti tra moduli sono identificativi (UUID).
* Le transazioni sono locali e definite nel livello `application`.
* Il **DBMS specifico non è deciso** e resta nell'[architecture backlog](../architecture/07-architecture-backlog.md) (AB-06), insieme alla gestione dello schema e dei dati di prova (AB-08).

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Database documentale (NoSQL) | Dati relazionali e transizioni di stato consistenti sono più naturali con SQL. Nessun requisito di scala o di schema libero |
| Accesso diretto con JDBC, senza JPA | Più codice ripetitivo. JPA con Spring Data è nella baseline delle slide |
| Un database per modulo | Complessità non necessaria in un monolite. La proprietà dei dati si ottiene con la regola sulle tabelle |

## Conseguenze

* Transazioni locali e semplici, in linea con [ADR-001](ADR-001-monolite-modulare.md).
* Il dominio resta indipendente dalla persistenza, ma il mapping JPA richiede attenzione per non far entrare dettagli tecnici nelle entità. Se necessario, si separa il modello di persistenza da quello di dominio (da valutare con lo skeleton).
* Il catalogo nei dati rende QS-08 raggiungibile senza rilasci.
* Con un solo database condiviso, la proprietà dei dati tra moduli è garantita solo dalla disciplina (rischio dei dati condivisi, vedi backlog).
* Il modello dati di `requests` non contiene campi identificativi degli assistiti (QS-03).
