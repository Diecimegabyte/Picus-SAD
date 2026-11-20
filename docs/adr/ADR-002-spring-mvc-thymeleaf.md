# ADR-002: Spring MVC con Thymeleaf

> **Versione 1.0 del 20/11/2026** · Stato: **Accettato** · Fonti: slide ADD della docente (Initial technology baseline), [QS-05](../quality-scenarios/QS-05-usabilita-mobile.md). Validata e accettata all'unanimità nella Sprint Review S2 del 20/11/2026 ([verbale](../reviews/S2-registro-review.md)).

> **Revisione del 13 novembre 2026 (v0.4):** aggiunta alla base tecnica `lombok` (opzionale, solo a compilazione) e reso esplicito l'uso di Mockito per i test, già incluso in `spring-boot-starter-test`. Richiesta di uno sviluppatore, da validare con il gruppo.

> **Revisione del 13 novembre 2026 (v0.3):** aggiunte alla base tecnica `spring-boot-starter-security` e `spring-security-test` (scope test), decisione del PO del 13/11, da validare con il gruppo.

> **Revisione del 16 novembre 2026:** criteri, alternative dello stack e elenco completo delle dipendenze e dei plugin del `pom.xml` (con `spring-boot-starter-mail`, non presente nella lista di questa ADR) sono in [ADR-008](ADR-008-stack-tecnologico.md). Proposta, da validare con il gruppo.

## Contesto

Gli operatori delle OPT usano il sistema soprattutto da smartphone (QS-05). Le slide indicano Spring MVC e Thymeleaf come baseline per il web e Spring Boot come framework (**Fonte**): un'interfaccia renderizzata sul server tiene semplice il primo artefatto distribuibile.

## Decisione

**Proposta.** L'interfaccia è realizzata con Spring MVC e pagine Thymeleaf renderizzate sul server, dentro lo stesso `picus.jar`. Le pagine sono responsive. I controller stanno nel package `web` di ogni modulo e non contengono regole di business.

Dipendenze confermate per la base tecnica (**Proposta**, decisione del PO dell'11/11, da confermare nella sessione di validazione del gruppo): `spring-boot-starter-web`, `spring-boot-starter-thymeleaf`, `spring-boot-starter-data-jpa`, `spring-boot-starter-validation`, `spring-boot-starter-security`, `spring-boot-starter-mail` (solo per il reset della password, US-02, [ADR-005](ADR-005-approccio-di-autenticazione.md); aggiunta il 14/11), `h2` (scope runtime), `spring-boot-starter-test`, `spring-security-test` e `archunit-junit5` (scope test). Le due dipendenze Security (`spring-boot-starter-security` e `spring-security-test`) sono aggiunte il 13/11: decisione del PO del 13/11, da validare con il gruppo. Le versioni delle dipendenze Spring vengono dal parent Spring Boot.

Strumenti di sviluppo (**Proposta**, 13/11, da validare con il gruppo):

* `lombok`, dipendenza `optional` configurata come annotation processor ed esclusa dal `picus.jar`: genera a compilazione codice ripetitivo (getter, costruttori, logger). Versione dal parent Spring Boot.
* **Mockito** per i test unitari dei servizi `application`, con mock dei repository e delle API degli altri moduli. Non è una dipendenza nuova: arriva con `spring-boot-starter-test`, insieme a `mockito-junit-jupiter`.

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Frontend separato (applicazione a pagina singola) con API | Aggiungerebbe decisioni su API, autenticazione e deployment (**Fonte**, slide) e un secondo artefatto da rilasciare |
| Applicazione nativa per smartphone | Fuori dal vincolo Spring Boot e dalle risorse del team. Gli utenti accedono dal browser |
| Solo API REST senza interfaccia | Non produce un risultato visibile per l'MVP |
| Niente Lombok: `record` Java 21 e codice scritto a mano | Resta la scelta per command, DTO e contratti `api`. Per entità e servizi Lombok riduce il codice ripetitivo, al costo di un annotation processor e del supporto nell'IDE |

## Conseguenze

* Un solo artefatto, una sola autenticazione (sessione gestita da Spring Security, vedi [ADR-005](ADR-005-approccio-di-autenticazione.md)).
* L'interfaccia è accoppiata al server: un client mobile futuro richiederebbe API nuove. Accettato per ora. I moduli espongono già contratti `api` interni, che potrebbero diventare la base.
* L'usabilità mobile (QS-05) dipende dal lavoro su HTML e CSS responsive, da verificare con il test di usabilità dello scenario.
* Regole d'uso di Lombok: niente `@Data`, `@EqualsAndHashCode` e `@ToString` sulle entità JPA (relazioni lazy e identità); niente `@Setter` nel dominio, dove gli invarianti stanno in costruttori o metodi espliciti (per esempio `RequestNote`, QS-03); `record` per command, DTO e contratti `api`. Ogni sviluppatore deve attivare l'annotation processing nell'IDE ([01-ambiente-e-comandi.md](../sviluppo/01-ambiente-e-comandi.md)).
* I connettori runtime sono descritti in [04-component-connector-view.md](../architecture/04-component-connector-view.md).

## Verifica della copertura (revisione del 14/11/2026)

**Proposta, da validare con il gruppo.** JaCoCo 0.8.12 è un plugin Maven per i test, non una dipendenza di produzione. `mvn verify` genera il report e verifica almeno l'85% delle linee e il 70% dei rami sull'intero codice di produzione, senza esclusioni configurate. Controller, configurazione di sicurezza, entità e servizi applicativi sono inclusi. Bucket4j e Caffeine non vengono introdotti: rate limit e cache non fanno parte di questa correzione.

## Strumenti opzionali dello spike S2-14 (#43)

Il profilo **Maven** `persistence-spike` aggiunge il driver PostgreSQL (`org.postgresql:postgresql`, scope test, versione gestita dal parent Spring Boot) e attiva Maven Failsafe per i test `*IT`. Non è un profilo Spring e non modifica il database H2 o le dipendenze del jar applicativo normale. Non introduce Testcontainers, un server incorporato o un nuovo framework di test.

Il driver è distribuito con [licenza BSD a due clausole](https://github.com/pgjdbc/pgjdbc/blob/master/LICENSE); Failsafe appartiene ad [Apache Maven](https://maven.apache.org/surefire/maven-failsafe-plugin/), licenza Apache-2.0. Sono strumenti di verifica, non una migrazione del deployment a PostgreSQL. L'attivazione di Flyway resta la decisione K5/ADR-004 per il primo rilascio reale.
