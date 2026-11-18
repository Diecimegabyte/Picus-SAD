# US-05 — Proposta da validare per OQ-07 e OQ-21

**Stato: proposta, 15/11/2026.** Nessuna risposta del committente o approvazione del PO è stata trovata nei documenti e nei commenti delle issue #7/#79 consultati. Il codice rende l'ipotesi dimostrabile, senza chiudere le domande.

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

- Referente PO e interlocutore del committente: **da indicare**.
- Data, canale e collegamento alla risposta: **da registrare**.
- Risposte ai quattro punti, eventuali correzioni e perimetro approvato: **in attesa**.
- Indicazione di Suman nella chat del 15/11/2026: «Mantieni come ipotesi da validare». Conferma lo stato di proposta; non è una risposta del PO/committente e non chiude OQ-07/OQ-21.

Dopo la risposta, aggiornare questo registro, OQ-07/OQ-21, backlog e issue #7; adeguare codice/test se necessario. Conservare `Refs #7` nella #79 finché validazione e review non consentono di dichiarare soddisfatta la storia. Nessuna stima o scadenza viene assegnata da questa proposta.
