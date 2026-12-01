# Deployment view

> **Versione 0.1 dell'11/11/2026** · Stato: **bozza da validare con il gruppo** · Fonti: slide ADD della docente (deployment view), [03-module-view.md](03-module-view.md), [QS-07](../quality-scenarios/QS-07-disponibilita.md).

La vista risponde alla domanda "dove viene eseguito il software?": mostra nodi, artefatti e percorsi di comunicazione. Gli elementi sono dalle slide (**Fonte**). Ciò che le slide non dicono (ambiente di hosting, DBMS specifico, rete, backup) non è deciso qui: è nell'[architecture backlog](07-architecture-backlog.md).

## 1. Elementi

| Nodo | Artefatto o contenuto | Note |
| --- | --- | --- |
| Dispositivo dell'utente | Browser web | Gli utenti accedono dal browser sui propri dispositivi, in particolare da smartphone (QS-05) |
| Server applicativo | `picus.jar` in una JVM con web server embedded | Tutti i moduli funzionali (`identity`, `organizations`, `catalog`, `requests`, `providers`, `communications`, `reporting`) sono impacchettati e distribuiti insieme in un unico artefatto Spring Boot (elenco aggiornato il 01/12/2026) |
| Database | Database relazionale | Può stare su un server separato in produzione |

| Percorso di comunicazione | Protocollo |
| --- | --- |
| Browser e `picus.jar` | HTTPS |
| `picus.jar` e database | JDBC |

```mermaid
flowchart LR
  subgraph DEV["Dispositivo dell'utente"]
    BR["Browser"]
  end
  subgraph APP["Server applicativo, una JVM"]
    JAR["picus.jar<br/>web server embedded<br/>identity, organizations, catalog,<br/>requests, providers,<br/>communications, reporting"]
  end
  subgraph DBN["Nodo database"]
    DB[("Database relazionale")]
  end
  BR -->|"HTTPS"| JAR
  JAR -->|"JDBC"| DB
```

## 2. Sviluppo e produzione

**Fonte** (slide): in produzione il database può stare su un server separato. In sviluppo l'applicazione e il database possono stare sulla stessa macchina, ma la relazione logica di deployment non cambia.

| Aspetto | Sviluppo | Produzione |
| --- | --- | --- |
| Posizione del database | Stessa macchina dell'applicazione (**Fonte**) | Possibile server separato (**Fonte**) |
| Artefatto | `picus.jar` avviato dal team | `picus.jar` |
| Relazione logica | Browser, HTTPS, `picus.jar`, JDBC, database | Identica |
| Configurazione | Parametri di connessione al database specifici dell'ambiente, fuori dal codice (**Proposta**) | Come sviluppo, con credenziali separate (**Proposta**) |

## 3. Legame con gli scenari di qualità

* **Un solo artefatto e una sola JVM** semplificano il rilascio (driver "Two-week iterations") ma sono un punto singolo di guasto per QS-07. Il committente tollera fermi di alcune ore o, eccezionalmente, di un paio di giorni (PDF 01 §7, C9); la soglia di ripristino sotto i 15 minuti resta un'ipotesi.
* **HTTPS** è il percorso con cui passano credenziali e dati delle richieste: supporta QS-01 (riservatezza). La gestione dei certificati dipende dall'ambiente.
* **QS-08** non richiede deployment: il catalogo sta nel database e si modifica senza rilasciare un nuovo `picus.jar`.

## 4. Non deciso in questa baseline

Restano nell'architecture backlog: dove ospitare `picus.jar` e il database, il DBMS specifico, backup e ripristino, certificati e dominio, più ambienti (test, collaudo), monitoraggio della disponibilità e eventuale ridondanza.
