# US-05 — Dichiarazioni OPT e consultazione Banco

Contributo della PR #79 alla issue #7. Le fasce sono orari precisi impostati dall'OPT, come da [decisione del PO su OQ-07](../requirements/09-validazione-capacita-us-05.md#registro-della-decisione) del 16/11; l'adeguamento a tale decisione è della issue #98. Su OQ-21 il PO ha deciso il 18/11: l'OPT mantiene il dato, il Banco consulta in sola lettura. La presenza della funzione non costituisce approvazione del committente.

## Percorso e autorizzazioni

| Utente | Pagina | Operazioni |
| --- | --- | --- |
| OPT | Area OPT → Misure e capacità (`/opt/measures`) | Consulta, dichiara, modifica e rimuove esclusivamente le proprie dichiarazioni |
| Banco | Area Banco → Offerta delle OPT (`/banco/offered-measures`) | Consulta organizzazione, misura e fasce settimanali di tutte le dichiarazioni, senza comandi di modifica |
| Altri ruoli | Consultazione Banco | Accesso negato; un anonimo viene rinviato al login |

Ogni misura dichiarata ha almeno una fascia, obbligatoria: senza fasce il salvataggio è respinto. Ogni fascia indica giorno della settimana, orario di inizio e orario di fine (HH:mm); la fine deve essere successiva all'inizio. Un giorno può avere più fasce, ma due fasce dello stesso giorno non possono sovrapporsi: fasce contigue (08:00–12:00 e 12:00–13:00) sono ammesse, fasce con un orario in comune (08:00–12:00 e 11:00–13:00, oppure due fasce identiche) sono respinte con un messaggio nel form. Nel form c'è una sezione per giorno, con una casella: si spunta il giorno in cui la misura è erogata e si aggiungono le fasce con «Aggiungi fascia», rimovibili con «Rimuovi». I giorni non spuntati non vengono salvati, e le righe vuote sono ignorate. Senza JavaScript tutte le righe restano visibili, con una riga vuota per giorno, e il salvataggio funziona lo stesso; in quel caso però le caselle non escludono i giorni. Le fasce sono mostrate in italiano come «Lunedì 08:00–17:00», in ordine dal lunedì alla domenica e poi per orario di inizio. Nessun posto libero, capacità quantitativa o appuntamento è dedotto dalla dichiarazione.

## Proprietà e confini

`providers` possiede dichiarazioni e fasce. Il caso d'uso applicativo controlla il ruolo Banco **prima** del repository globale `findAllForBanco`; le operazioni OPT mantengono `organizationId` ricavato dall'identità. Un parametro client non cambia organizzazione. Web riceve viste, non entità JPA; application usa repository di dominio.

I nomi delle misure arrivano da `catalog.api`, quelli delle organizzazioni da `organizations.api`. La nuova implementazione demo dell'anagrafica riconosce le due OPT fittizie Alpha/Beta del seed; non realizza una gestione anagrafica o account. Per un riferimento non presente, la vista conserva l'identificativo con etichetta OPT/Misura, senza inventare nomi.

I profili erogatori US-09 e le dichiarazioni US-05 restano distinti: non si presume che UUID di organizzazione e profilo siano uguali. Per un'OPT erogatrice la dichiarazione è però la fonte dei candidati: `ProviderQueryService.findProvidersOffering` la considera candidata per la misura dichiarata, escluso l'OPT richiedente, e crea il profilo erogatore se manca alla prima dichiarazione. La consultazione Banco non aggiunge da sola un candidato: lo fa la dichiarazione. Non c'è un nuovo matching.

## Riproduzione

Java 21, Maven e configurazione H2 ordinaria, senza profili Spring:

```sh
mvn --batch-mode --no-transfer-progress clean verify
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Con gli [account demo](01-ambiente-e-comandi.md): Alpha dichiara una misura lunedì 08:00–13:00; Beta la stessa misura martedì 14:00–18:00. Banco apre Offerta delle OPT e vede entrambe. Alpha modifica in mercoledì 08:00–13:00: alla successiva consultazione Banco vede il nuovo dato. Alpha può rimuovere la propria dichiarazione; Beta resta presente. Le OPT non accedono alla pagina globale.

## Evidenze automatiche

- `OfferedMeasureFlowTests`: stesso percorso con login reali, due organizzazioni, aggiornamento e rimozione persistiti; nomi leggibili, nessun comando Banco; POST Banco respinto e dati immutati; parametro organizzazione ignorato; matrice dei quattro ruoli e accesso anonimo.
- `OfferedMeasureServiceTests`: anche una chiamata diretta al caso d'uso nega ogni ruolo diverso dal Banco prima di leggere dati; coperti riferimenti non presenti in anagrafica/catalogo.
- `JpaOfferedMeasureRepositoryTests`: letture proprie separate e lettura globale esplicita. Restano i test di obbligatorietà della capacità e CSRF già presenti.
- `ProductionArchitectureTests` e `ApiContractsTests`: confini e contratti del monolite.

Si tratta di verifiche MockMvc/JPA, non di una nuova demo browser o di una validazione del formato OQ-07. I risultati del commit corrente sono nella PR; review umana e integrazione restano successive.
