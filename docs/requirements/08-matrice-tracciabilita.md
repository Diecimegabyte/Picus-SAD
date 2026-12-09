# Matrice di Tracciabilità (S1-10)

> **Versione 0.4 del 01/12/2026** · Stato: **esiti del Refinement del 4/11 e richieste informali (PDF 01) recepiti** · Fonti: documenti `01`-`07` e catalogo QS, PDF 01 delle richieste informali del committente.

> **Revisione del 1 dicembre 2026 (v0.4):** aggiornate le note di implementazione. Al 01/12 le issue GitHub delle 22 storie risultano chiuse; la colonna «MVP» continua a indicare il perimetro deciso l'11/11. Collegamenti a QS e OQ delle 22 storie non rivisti. Aggiunte US-29…US-35, con issue aperte: i collegamenti riportano solo i riferimenti presenti nelle issue.
>
> **Revisione dell'11 novembre 2026 (v0.3):** riallineata a OQ-21, C7-C10, quattro stati e MVP a 6 storie; titoli di US-07 e US-09 allineati ai due passaggi della richiesta (OPT richiedente, Banco, erogatore).

Collega ogni storia a Epic, scenari di qualità (QS), domande aperte (OQ) e MVP. Serve a verificare che nulla sia rimasto scollegato. Collegamenti aggiornati all'11 novembre 2026.

**Fonti dei collegamenti:** [03-epic.md](03-epic.md), [04-product-backlog.md](04-product-backlog.md), [05-invest.md](05-invest.md), [06-open-questions-log.md](06-open-questions-log.md), [07-mvp.md](07-mvp.md), [quality-scenarios](../quality-scenarios/README.md).

## 1. Storie, scenari di qualità, domande aperte e MVP

| Storia | Epic | Priorità | QS collegati | OQ collegate | MVP |
| :--- | :---: | :---: | :--- | :--- | :---: |
| US-19 Import CSV | 1 | Alta | QS-02 | OQ-05 | No |
| US-01 Gestione manuale account | 1 | Media | QS-02 | OQ-05 | No (dati di prova) |
| US-02 Accesso e credenziali | 1 | Alta | QS-02 | OQ-05 | Sì (solo login) |
| US-03 Ruoli e isolamento dati | 1 | Alta | QS-01 | | Sì |
| US-04 Catalogo misure | 1 | Alta | QS-08 | C2 | No (catalogo precaricato) |
| US-05 Misure erogate e capacità | 2 | Alta | | OQ-07, OQ-21 | No (dati di prova) |
| US-06 Profilazione operatori | 2 | Media | | OQ-01 | No |
| US-07 Invio richiesta (OPT richiedente → Banco) | 3 | Alta | QS-01, QS-03, QS-05 | | Sì |
| US-23 Coda cronologica | 3 | Alta | | OQ-18 | Sì |
| US-08a Candidati per misura e prossimità | 3 | Alta | | OQ-03, OQ-08 | No (scelta manuale; implementata in PR #104 dopo il taglio MVP, con l'ipotesi di OQ-08) |
| US-08b Affinamento dell'ordine | 3 | Alta | | OQ-10 | No |
| US-09 Inoltro all'erogatore: proposta sequenziale e rifiuti | 3 | Alta | QS-07 | OQ-01, OQ-10, OQ-11, OQ-17 (C7) | Sì |
| US-11 Stato della richiesta e notifica | 4 | Alta | QS-01, QS-05 | OQ-04, OQ-11, OQ-19 (C8) | Sì |
| US-12 Invio comunicazioni | 5 | Alta | QS-07, QS-09 | OQ-04, OQ-12 | No |
| US-24 Gruppi di destinatari | 5 | Media | QS-03, QS-04 | OQ-12 | No (implementata dopo il taglio MVP, issue #16, con l'ipotesi di OQ-12) |
| US-13 Allegati | 5 | Media | | | No |
| US-14 Conferma di lettura | 5 | Alta | QS-09 | OQ-04, OQ-13 | No |
| US-15 Scheda trimestrale | 6 | Alta | QS-04, QS-06 | OQ-06, OQ-14 | No |
| US-21 Dati di Sezione 1 | 6 | Media | QS-06 | OQ-14 | No |
| US-16 Protezione dati scheda | 6 | Media | QS-04 | OQ-06, OQ-16 (C10) | No |
| US-17 Export per il portale | 6 | Media | QS-06 | OQ-15 | No |
| US-18 Dashboard e solleciti | 6 | Bassa | QS-09 | OQ-13 | No (implementata dopo il taglio MVP, issue #23, con sollecito manuale come da OQ-13) |
| US-29 Promemoria proposte senza risposta | 3 | Alta | QS-03 | | No (implementata dopo il taglio MVP, issue #191, con soglia di 3 giorni lavorativi e invio manuale da confermare) |
| US-30 Notifiche email | 5 | Media | QS-03 | | No |
| US-31 Capacità e carico dei candidati | 3 | Media | | | No |
| US-32 Verifica in due passaggi | 1 | Media | | | No |
| US-33 Export CSV degli elenchi | 6 | Bassa | QS-03, QS-04 | | No |
| US-34 Modifica anagrafica OPT | 1 | Bassa | QS-02 | | No |
| US-35 Registro attività | 6 | Bassa | QS-03 | OQ-16 | No |

## 2. Scenari di qualità e storie

| QS | Area | Storie |
| :--- | :--- | :--- |
| QS-01 | Security | US-03, US-07, US-11 |
| QS-02 | Security | US-01, US-02, US-19, US-34 |
| QS-03 | Privacy | US-07, US-29, US-30, US-33, US-35 |
| QS-04 | Privacy | US-15, US-16, US-33 |
| QS-05 | Usability | US-07, US-11 |
| QS-06 | Performance | US-15, US-17, US-21 |
| QS-07 | Availability | Trasversale (in particolare US-09, US-12) |
| QS-08 | Modifiability | US-04 |
| QS-09 | Auditability | US-12, US-14, US-18 |

## 3. Domande aperte e storie bloccate

| OQ | Storie coinvolte | Effetto |
| :--- | :--- | :--- |
| OQ-01 | US-06, US-09 | Contatto degli operatori di tipo 3 |
| OQ-02 | Nessuna (chiusa) | Nessun timeout: scelta del team, da validare |
| OQ-03 | US-08a | Il Banco può scavalcare l'ordine suggerito |
| OQ-04 | US-11, US-12, US-14 | Canale interno scelto dal PO il 13/11, da validare con il committente |
| OQ-05 | US-01, US-02, US-19 | Creazione degli account |
| OQ-06 | US-15, US-16 | Campi della scheda: risposta parziale dal PDF 01 (Appendice B), in attesa di validazione |
| OQ-07 | US-05 | Formato della capacità di erogazione |
| OQ-08 | US-08a | Distanza tra comuni |
| OQ-09 | US-25 rimossa | Erogatori fuori programma esclusi dalla baseline (Refinement 4/11), da validare |
| OQ-10 | US-08b, US-09 | Copertura del Centro PICUS |
| OQ-11 | US-09, US-11 | Motivo facoltativo per il rifiuto finale, decisione PO del 18/11 (PR #105) |
| OQ-12 | US-12, US-24 | Gruppi di destinatari |
| OQ-13 | US-14, US-18 | Elenco dei non lettori e solleciti |
| OQ-14 | US-15, US-21 | Dati di Sezione 1 |
| OQ-15 | US-17 | Formato del riepilogo e accesso al portale |
| OQ-16 | US-16, US-35 | Conservazione dei dati (responsabile privacy, C10) |
| OQ-17 | US-09, US-11 | Appuntamenti: riaperta con priorità alta, il PDF 01 contraddice la scelta del team (C7) |
| OQ-18 | US-23 | Eccezioni alla coda cronologica |
| OQ-19 | US-11 | Stati visibili all'OPT: i quattro stati *Inviata*, *In lavorazione*, *Accettata*, *Rifiutata* (decisione del PO dell'11/11), da validare (C8) |
| OQ-20 | QS-06, QS-07 | Volumi e orari reali (fermo tollerato, C9) |
| OQ-21 | US-05 | Chi modifica le misure erogate: decisa dal PO il 18/11, l'OPT in autonomia e il Banco in sola lettura |

## 4. Controlli di coerenza

* **Epic coperte:** tutte e 6 hanno almeno una storia. Epic 1: 7 storie. Epic 2: 2. Epic 3: 7. Epic 4: 1. Epic 5: 5. Epic 6: 7 (per US-29…US-35 l'Epic è una proposta).
* **Storie senza QS:** US-05, US-06, US-23, US-08a, US-08b, US-24, US-13, US-31, US-32. Sono storie funzionali: non servono scenari propri, ma US-08a e US-08b (prestazioni dell'ordinamento) e US-23 potrebbero averne.
* **Storie senza OQ:** US-03, US-07, US-13, che sono le più stabili, e da US-29 a US-34, i cui punti da decidere sono nelle issue e non ancora nel log.
* **Domande che bloccano di più:** OQ-01 incide sul cuore dell'MVP (US-09). Le ipotesi di lavoro sono scritte nel log.
* **QS senza storia diretta:** QS-07 è trasversale.
* **MVP:** 6 storie (US-02, US-03, US-07, US-23, US-09, US-11), 25 punti, decisione del PO dell'11/11 da validare con il gruppo. Le altre 23 storie sono fuori, in ordine di ripresa US-04, US-08a, US-05, US-01.
* **Storie MVP con domande aperte:** US-02 (OQ-05), US-09 (OQ-01 e OQ-17), US-11 (OQ-04 e OQ-19, in attesa di validazione), US-23 (OQ-18). Sono rischi da dichiarare in review. OQ-03, OQ-07, OQ-08 e OQ-21 riguardano storie rimandate (US-08a, US-05).
* **Contraddizioni tra le fonti:** C1…C10 sono nel [log](06-open-questions-log.md). Quelle nuove dal PDF 01 sono C7 (appuntamenti, OQ-17), C8 (stati, OQ-19), C9 (fermo tollerato, QS-07) e C10 (responsabile privacy, OQ-16).
* **Da fare:** la matrice va rigenerata quando cambiano storie, QS o OQ. Nel prossimo Refinement si verifica che ogni nuova storia entri qui.
