# ADR-002: Spring MVC con Thymeleaf

> **Versione 0.1 dell'11/11/2026** · Stato: **Proposto** (bozza da validare con il gruppo) · Fonti: slide ADD della docente (Initial technology baseline), [QS-05](../quality-scenarios/QS-05-usabilita-mobile.md).

## Contesto

Gli operatori delle OPT usano il sistema soprattutto da smartphone (QS-05). Le slide indicano Spring MVC e Thymeleaf come baseline per il web e Spring Boot come framework (**Fonte**): un'interfaccia renderizzata sul server tiene semplice il primo artefatto distribuibile.

## Decisione

**Proposta.** L'interfaccia è realizzata con Spring MVC e pagine Thymeleaf renderizzate sul server, dentro lo stesso `picus.jar`. Le pagine sono responsive. I controller stanno nel package `web` di ogni modulo e non contengono regole di business.

## Alternative considerate

| Alternativa | Perché non è stata scelta |
| --- | --- |
| Frontend separato (applicazione a pagina singola) con API | Aggiungerebbe decisioni su API, autenticazione e deployment (**Fonte**, slide) e un secondo artefatto da rilasciare |
| Applicazione nativa per smartphone | Fuori dal vincolo Spring Boot e dalle risorse del team. Gli utenti accedono dal browser |
| Solo API REST senza interfaccia | Non produce un risultato visibile per l'MVP |

## Conseguenze

* Un solo artefatto, una sola autenticazione (sessione gestita da Spring Security, vedi [ADR-005](ADR-005-approccio-di-autenticazione.md)).
* L'interfaccia è accoppiata al server: un client mobile futuro richiederebbe API nuove. Accettato per ora. I moduli espongono già contratti `api` interni, che potrebbero diventare la base.
* L'usabilità mobile (QS-05) dipende dal lavoro su HTML e CSS responsive, da verificare con il test di usabilità dello scenario.
* I connettori runtime sono descritti in [04-component-connector-view.md](../architecture/04-component-connector-view.md).
