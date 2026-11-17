# US-05 — Dichiarazioni OPT e consultazione Banco

Contributo della PR #79 alla issue #7. Le etichette Mattina/Pomeriggio descritte qui sono superate dalla [decisione del PO su OQ-07](../requirements/09-validazione-capacita-us-05.md#registro-della-decisione) del 16/11 (orari precisi impostati dall'OPT) e vanno adeguate. OQ-21 riguarda chi mantiene il dato. La presenza della funzione non costituisce approvazione del committente.

## Percorso e autorizzazioni

| Utente | Pagina | Operazioni |
| --- | --- | --- |
| OPT | Area OPT → Misure e capacità (`/opt/measures`) | Consulta, dichiara, modifica e rimuove esclusivamente le proprie dichiarazioni |
| Banco | Area Banco → Offerta delle OPT (`/banco/offered-measures`) | Consulta organizzazione, misura e fasce settimanali di tutte le dichiarazioni, senza comandi di modifica |
| Altri ruoli | Consultazione Banco | Accesso negato; un anonimo viene rinviato al login |

Le fasce sono mostrate in italiano e in ordine dal lunedì alla domenica, Mattina prima di Pomeriggio. Nessun posto libero, capacità quantitativa o appuntamento è dedotto dalla dichiarazione.

## Proprietà e confini

`providers` possiede dichiarazioni e fasce. Il caso d'uso applicativo controlla il ruolo Banco **prima** del repository globale `findAllForBanco`; le operazioni OPT mantengono `organizationId` ricavato dall'identità. Un parametro client non cambia organizzazione. Web riceve viste, non entità JPA; application usa repository di dominio.

I nomi delle misure arrivano da `catalog.api`, quelli delle organizzazioni da `organizations.api`. La nuova implementazione demo dell'anagrafica riconosce le due OPT fittizie Alpha/Beta del seed; non realizza una gestione anagrafica o account. Per un riferimento non presente, la vista conserva l'identificativo con etichetta OPT/Misura, senza inventare nomi.

I profili erogatori US-09 e le dichiarazioni US-05 restano distinti: non si presume che UUID di organizzazione e profilo siano uguali. La consultazione Banco non aggiunge automaticamente un candidato al flusso richieste, né un nuovo matching.

## Riproduzione

Java 21, Maven e configurazione H2 ordinaria, senza profili Spring:

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run
```

Con gli [account demo](01-ambiente-e-comandi.md): Alpha dichiara una misura lunedì mattina; Beta la stessa misura martedì pomeriggio. Banco apre Offerta delle OPT e vede entrambe. Alpha modifica in mercoledì mattina: alla successiva consultazione Banco vede il nuovo dato. Alpha può rimuovere la propria dichiarazione; Beta resta presente. Le OPT non accedono alla pagina globale.

## Evidenze automatiche

- `OfferedMeasureFlowTests`: stesso percorso con login reali, due organizzazioni, aggiornamento e rimozione persistiti; nomi leggibili, nessun comando Banco; POST Banco respinto e dati immutati; parametro organizzazione ignorato; matrice dei quattro ruoli e accesso anonimo.
- `OfferedMeasureServiceTests`: anche una chiamata diretta al caso d'uso nega ogni ruolo diverso dal Banco prima di leggere dati; coperti riferimenti non presenti in anagrafica/catalogo.
- `JpaOfferedMeasureRepositoryTests`: letture proprie separate e lettura globale esplicita. Restano i test di obbligatorietà della capacità e CSRF già presenti.
- `ProductionArchitectureTests` e `ApiContractsTests`: confini e contratti del monolite.

Si tratta di verifiche MockMvc/JPA, non di una nuova demo browser o di una validazione del formato OQ-07. I risultati del commit corrente sono nella PR; review umana e integrazione restano successive.
