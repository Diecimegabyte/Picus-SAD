# PICUS

Repository for the PICUS Software Architecture Design project.

## Group

- **Group number:** `G04`
- **Group name:** `NotSoSAD`

## Members

| Name and surname | GitHub account | Responsibility |
|---|---|---|
Matteo Navato | @Diecimegabyte |	Product Owner
Biagio Landi |	@Biagio29 |	Developer
Gagandeep Suman | 	@Gaggu097	| Scrum Master
Marco Galasso |	@marcogalasso22	| Developer
Mattia Tartaglia |	@n0tR3tr0-code |	Developer
Giuseppe Boccia |	@pbcc2723 |	Developer
Ciro Circolo | @connectionl0st | Developer

## Project description
PICUS (Programma Integrativo Contro Urgenze Sociali) è un sistema informatico che aiuta il Banco (Centro Operativo Regionale) a coordinare le misure di accompagnamento rivolte alle persone e ai nuclei in difficoltà. Oggi il coordinamento passa da telefonate, e-mail, fogli di calcolo e moduli cartacei. PICUS lo porta in un unico sistema: circa 450 Organizzazioni Partner Territoriali (OPT) inviano richieste senza dati personali degli assistiti, il Banco le gestisce in ordine di arrivo e propone l’erogatore più adatto (OPT, operatore o Centro PICUS), e le OPT seguono lo stato di ogni pratica. Il sistema offre anche comunicazioni con conferma di lettura e la scheda di monitoraggio trimestrale, per ridurre i passaggi manuali verso la rendicontazione al Ministero. Il progetto parte come applicazione monolitica, con la possibilità di migrarla a microservizi, ed è sviluppato dal gruppo GR-04 con Scrum.

## Documentation

- [Requirements](docs/requirements/README.md)
- [Quality scenarios](docs/quality-scenarios/README.md)
- [Architecture](docs/architecture/README.md)
- [Architecture Decision Records](docs/adr/README.md)
- [Guide per gli sviluppatori](docs/sviluppo/README.md)
- [Iteration reviews](docs/reviews/README.md)
- [Contribution workflow](CONTRIBUTING.md)

## Build and test

Prerequisites: Java 21 and Maven 3.9 or later.

```bash
mvn verify
```

`mvn verify` esegue anche i test di architettura (`ProductionArchitectureTests`), che fanno fallire la build se una dependency rule tra moduli o livelli è violata.

## Run

```bash
mvn spring-boot:run
```

Per la demo con proposte agli operatori interni/esterni, accettazione con appuntamento e scelta di un'OPT confinante, vedi il [copione della demo](docs/sviluppo/16-demo-proposte-operatori-appuntamento.md).

Aprire `http://localhost:8080/login` ed entrare con username o email di un account demo, password `picus-demo`. Le email sono `<username>@picus.example`, per esempio `operatore-banco@picus.example` oppure `operatore-opt@picus.example`. L'elenco completo è in [Accesso all'applicazione](docs/sviluppo/01-ambiente-e-comandi.md#accesso-allapplicazione).

## Repository visibility and licensing

This repository is used for an academic project and must remain private for the
entire duration of the course and until the examination process is completed.

No open-source license is initially assigned to the project. Consequently, the
source code and documentation may not be copied, redistributed or reused
outside the project team without the consent of all contributors.

After the examination, the group may decide, with the agreement of all its
members, whether to:

- keep the repository private;
- make it public without granting reuse rights;
- make it public and adopt an open-source license, preferably the MIT License.

The group is responsible for checking the licenses of third-party software,
libraries, datasets and other materials included in the project.
