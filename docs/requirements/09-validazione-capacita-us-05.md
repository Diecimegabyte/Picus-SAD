# US-05 — Validazione di OQ-07 e OQ-21

**Stato: decisioni del PO del 16/11/2026 sugli orari e del 18/11/2026 su OQ-21; il resto rimane un'ipotesi.** La proposta del 15/11 è sotto. Il PO ha risposto alla domanda 2 in [#80](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/80#issuecomment-6918842021): servono fasce orarie precise impostate dall'OPT. Il codice è adeguato nella PR #101 (issue #98). Vedi il [registro](#registro-della-decisione).

Fonti: [US-05 nel backlog](04-product-backlog.md#us-05-dichiarazione-delle-misure-erogate-e-della-capacità-di-erogazione), [contesto e stakeholder](01-contesto-e-stakeholder.md), [OQ-07/OQ-21](06-open-questions-log.md). Sono già richiesti misura, capacità obbligatoria, modifica OPT e consultazione Banco; il formato resta da concordare.

## Proposta concreta

| Punto | Ipotesi implementata da sottoporre al PO/committente | Effetto osservabile |
| --- | --- | --- |
| Significato | Capacità = quando l'OPT dichiara di erogare una specifica misura | Non è un numero di posti, un appuntamento o una disponibilità in tempo reale |
| Formato | Giorni ricorrenti lunedì–domenica, ciascuno con Mattina/Pomeriggio | Quattordici scelte; si possono selezionare più fasce |
| Orari | Nessun intervallo orario numerico presunto | Da confermare se le sole etichette bastano o servono orari precisi |
| Obbligatorietà | Almeno una fascia per ogni misura dichiarata | Salvataggio senza capacità respinto |
| Aggiornamento | L'OPT modifica la propria dichiarazione in qualsiasi momento; il nuovo insieme sostituisce il precedente | Il Banco vede il dato aggiornato alla consultazione successiva; nessuna scadenza/SLA inventata |
| Responsabilità OQ-21 | L'OPT mantiene misure/capacità; il Banco consulta tutte le dichiarazioni in sola lettura | Nessun comando Banco per modificare i dati delle OPT |
| Nessuna erogazione | Rimozione della dichiarazione quando l'OPT non offre più quella misura | Non è prevista una sospensione temporanea con calendario |

Queste sono scelte di lavoro, non nuovi requisiti già approvati. In particolare Mattina/Pomeriggio e la ricorrenza settimanale richiedono conferma: il requisito «quando» non le determina da solo.

## Domande per la validazione

1. Confermate le fasce settimanali ricorrenti **per misura** come rappresentazione sufficiente della capacità?
2. Sono sufficienti le etichette Mattina/Pomeriggio, oppure servono intervalli di orario concordati?
3. Confermate aggiornamento autonomo dell'OPT, senza approvazione preventiva del Banco, e Banco in sola lettura (OQ-21)?
4. Confermate rimozione della dichiarazione quando non più erogata, senza calendario di sospensioni, posti liberi o prenotazioni in questa storia?

## Prova pronta per il confronto

Il [percorso US-05](../sviluppo/12-us-05-misure-capacita.md) permette di mostrare Alpha e Beta che dichiarano capacità diverse, la consultazione globale Banco e la modifica/rimozione della sola dichiarazione propria. `OfferedMeasureFlowTests` esegue il flusso con login seed reali, sicurezza HTTP, template e persistenza. Non sostituisce la valutazione del formato da parte degli utenti.

## Registro della decisione

- Indicazione di Suman nella chat del 15/11/2026: «Mantieni come ipotesi da validare». Conferma lo stato di proposta; non è una risposta del PO/committente.
- **Risposta del PO**: Matteo Navato (`Diecimegabyte`), Product Owner, 16/11/2026, commento nella issue [#80](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/80#issuecomment-6918842021): «Bisogna introdurre le fasce orarie (ES: 8:00 - 17.00) che siano impostabili dalle Opt». È una decisione del PO, non una risposta diretta del committente.

| Domanda | Esito |
| --- | --- |
| 1. Fasce settimanali ricorrenti per misura | Non trattata: resta ipotesi |
| 2. Etichette o orari precisi | **Decisa dal PO**: orari precisi di inizio e fine (es. 08:00–17:00) al posto di Mattina/Pomeriggio. Richiede un adeguamento di codice e test |
| 3. Aggiornamento autonomo dell'OPT, Banco in sola lettura (OQ-21) | **Decisa dal PO il 18/11/2026**: l'OPT aggiorna in autonomia misure e fasce, senza approvazione del Banco; il Banco consulta in sola lettura. Il codice fa già così |
| 4. Rimozione senza calendario di sospensioni | Non trattata: resta ipotesi |

- **Precisazione del PO del 17/11/2026**, sessione di lavoro sulla #98: un giorno può avere più fasce orarie, impostate dall'OPT. Resta obbligatoria almeno una fascia per ogni misura dichiarata, come chiede il committente («dato obbligatorio», [04-product-backlog.md](04-product-backlog.md), criterio 2 di US-05).

- **Decisione del PO del 18/11/2026** su OQ-21, nella review delle PR aperte: confermati aggiornamento autonomo dell'OPT e Banco in sola lettura. Le domande 1 e 4 restano ipotesi.

OQ-07 è chiusa per quanto riguarda gli orari; OQ-21 è chiusa. L'adeguamento è tracciato in [#98](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/98), collegata a #7. Conservare `Refs #7` finché adeguamento e review non permettono di dichiarare soddisfatta la storia. Nessuna stima o scadenza viene assegnata qui.
