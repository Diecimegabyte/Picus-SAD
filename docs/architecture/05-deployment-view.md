# Deployment view

> **Versione 1.0 del 02/12/2026** · Stato: **verificata sul codice, da validare con il gruppo** · Fonti: slide ADD della docente (deployment view), [03-module-view.md](03-module-view.md), [QS-07](../quality-scenarios/QS-07-disponibilita.md), `application.yml`, `pom.xml` e jar di `main` al commit `823af4d`.

> **Revisione del 2 dicembre 2026 (v1.0, #184):** la vista separa l'ambiente **reale** della demo (§2) da quello **previsto** per la produzione (§3), e dice per ogni servizio esterno se è reale, simulato o assente (§4). La baseline dell'11/11 descriveva un solo schema, con HTTPS e un database generico. Il confronto è in [12-verifica-viste-s3.md](12-verifica-viste-s3.md).

La vista risponde alla domanda "dove viene eseguito il software?": mostra nodi, artefatti e percorsi di comunicazione. Gli elementi (dispositivo, server applicativo, database) e la relazione tra loro sono dalle slide (**Fonte**).

## 1. In breve

| Aspetto | Reale: demo locale (K7) | Previsto: produzione |
| --- | --- | --- |
| Artefatto | `picus-0.0.1-SNAPSHOT.jar`, unico | Lo stesso |
| Protocollo dal browser | **HTTP**, porta **8081**, nessun TLS | **HTTPS** ([#157](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/157)) |
| Database | **H2 in memoria**, dentro la stessa JVM | **PostgreSQL** su un nodo separato ([ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [#158](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/158)) |
| Schema | Ricreato a ogni avvio (`ddl-auto: create-drop`) | Migrazioni Flyway (K5, AB-08) |
| Dati | Solo fittizi, dai seed. **Persi al riavvio** | Persistenti, con backup e prova di ripristino (AB-04) |
| Email di reset | Profilo `demo`: server SMTP locale in memoria su `127.0.0.1:3025` e pagina `/demo/mail` per leggere i link senza loggare dati personali ([#159](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/159)); base senza SMTP | Server SMTP ([#169](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/169)) |
| Stato | **In uso e verificato** | **Non realizzato**: decisione rimandata al primo rilascio reale |

## 2. Ambiente reale: la demo

```mermaid
flowchart LR
  subgraph PC["Computer di chi presenta"]
    BR["Browser"]
    subgraph JVM["Una JVM, Java 21"]
      JAR["picus.jar, Spring Boot 3.5.6, Tomcat embedded<br/>identity, organizations, catalog, providers,<br/>requests, communications, reporting<br/>e il guscio shell"]
      DB[("H2 in memoria<br/>jdbc:h2:mem:picus")]
      SMTP["Server SMTP locale di test (127.0.0.1:3025)<br/>profilo demo, casella /demo/mail (#159)"]
    end
  end
  BR -->|"HTTP, porta 8081"| JAR
  JAR -->|"JDBC, stesso processo"| DB
  JAR -->|"SMTP locale (profilo demo)"| SMTP