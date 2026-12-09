# Guide per gli sviluppatori

> **Versione 0.1 dell'11/11/2026** · Stato: **proposta, da validare con il gruppo** · Fonti: [03-module-view.md](../architecture/03-module-view.md), [06-walkthrough-mvp-e-walking-skeleton.md](../architecture/06-walkthrough-mvp-e-walking-skeleton.md), [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md), [ADR-004](../adr/ADR-004-strategia-di-persistenza.md), [CONTRIBUTING.md](../../CONTRIBUTING.md).

Queste guide servono a chi scrive codice per PICUS. Spiegano come si avvia il progetto, in quale package va ogni classe e come si costruisce il primo flusso end-to-end, il walking skeleton (issue #45).

Non serve aver seguito le riunioni: le guide bastano da sole. Se un passo non torna, la fonte è l'architettura, indicata in ogni guida. Prima di cambiare un'architettura, chiedi al gruppo.

## Da dove partire

Leggi i tre file in quest'ordine. Ogni guida usa i termini della precedente.

1. [01-ambiente-e-comandi.md](01-ambiente-e-comandi.md): installa Java 21 e Maven, avvia il progetto, esegui i test.
2. [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md): capisci in quale package va una classe e che cosa può importare.
3. [03-guida-walking-skeleton.md](03-guida-walking-skeleton.md): segui i sette passi della issue #45.

## File

| File | Contenuto | Quando serve |
| --- | --- | --- |
| [01-ambiente-e-comandi.md](01-ambiente-e-comandi.md) | Prerequisiti, comandi Maven, database H2, CI, problemi comuni | Prima di tutto, e ogni volta che qualcosa non parte |
| [02-dove-mettere-il-codice.md](02-dove-mettere-il-codice.md) | Tabella dei package, regole di dipendenza, uso delle API, test di architettura | Ogni volta che crei una classe o un import |
| [03-guida-walking-skeleton.md](03-guida-walking-skeleton.md) | Passi della issue #45, test da scrivere prima, criterio di completamento | Mentre sviluppi il primo flusso |
| [05-matrice-ruolo-funzione.md](05-matrice-ruolo-funzione.md) | Quale ruolo può usare ogni funzione e quali test lo verificano | Quando aggiungi o modifichi una rotta |
| [06-verifica-correzioni-pr-60.md](06-verifica-correzioni-pr-60.md) | Verifica delle correzioni della PR #60 (documento storico) | Per ricostruire quelle scelte |
| [07-us-09-proposte-e-storico.md](07-us-09-proposte-e-storico.md) | Identità e storico delle proposte, risposte obsolete, concorrenza e visibilità | Mentre sviluppi US-09 |
| [08-us-09-erogatori-per-misura.md](08-us-09-erogatori-per-misura.md) | API erogatori, filtro per misura, dati demo e percorso A rifiuta → B accetta | Mentre sviluppi e verifichi US-09 |
| [09-us-11-stato-notifiche.md](09-us-11-stato-notifiche.md) | Esiti, notifiche interne, consultazione personale, isolamento e atomicità | Mentre sviluppi e verifichi US-11 |
| [10-verifica-end-to-end-mvp.md](10-verifica-end-to-end-mvp.md) | Flusso con login reale, evidenze automatiche, copione manuale e limiti aperti | Per #45 e la preparazione della review #46 |
| [13-audit-mvc-antipattern.md](13-audit-mvc-antipattern.md) | Audit MVC: anti-pattern trovati, correzioni e commit collegati | Quando verifichi che un cambio rispetti MVC e le module rules |
| [16-us-08b-affinamento-ordine.md](16-us-08b-affinamento-ordine.md) | Ordinamento candidati: tipologia, carico di appuntamenti e fallback Centro PICUS | Per US-08b (#12) e consultazione candidati Banco |
| [17-us-24-gruppi-destinatari.md](17-us-24-gruppi-destinatari.md) | Gruppi di destinatari, criteri di accettazione, esclusioni per US-12, confini del modulo `communications` | Mentre sviluppi e verifichi US-24 o progetti US-12 |
| [18-us-13-allegati-comunicazioni.md](18-us-13-allegati-comunicazioni.md) | Caricamento allegati (PDF, DOCX, XLSX; max 10 MB) e download sicuro per i destinatari | Mentre sviluppi e verifichi US-13 (#17) |
| [19-us-12d-area-comunicazioni.md](19-us-12d-area-comunicazioni.md) | Persistenza dei messaggi e snapshot dei destinatari, area comunicazioni di OPT e operatori, apertura, badge | Mentre sviluppi US-14 o tocchi la visibilità delle comunicazioni (#147) |
| [20-us-14-conferma-lettura.md](20-us-14-conferma-lettura.md) | Conferma di lettura dei destinatari, percentuale e non lettori lato Banco, registro di lettura | Mentre sviluppi e verifichi US-14 (#18) |
| [21-us-06-profilazione-operatori.md](21-us-06-profilazione-operatori.md) | Schede operatore del Banco, operatori di tipo 3 con risposta dell'OPT, comuni coperti, ordinamento, dati demo | Mentre sviluppi o verifichi US-06 (#8) o tocchi i candidati degli erogatori |
| [22-us-21-sezione-1-opt.md](22-us-21-sezione-1-opt.md) | Modulo `reporting`: dati quantitativi di Sezione 1 delle OPT, ciclo bozza/invio, aggregati Banco e diagrammi Mermaid | Mentre sviluppi e verifichi US-21 (#20) o integri US-17 |
| [23-us-15-scheda-trimestrale.md](23-us-15-scheda-trimestrale.md) | Modulo `reporting`: scheda trimestrale degli operatori pagati dal Banco (6 sezioni Appendice B, firma, consultazione Banco) | Mentre sviluppi o verifichi US-15 / US-16 / US-17 / US-18 |
| [24-us-17-export-portale.md](24-us-17-export-portale.md) | Design di US-17: riepilogo trimestrale Banco (schede, attività per OPT, Sezione 1), anteprima e CSV per il portale, nuovo contratto `requests.api` | Per rivedere o validare US-17 (#22) con il committente |
| [25-us-18-dashboard-scadenze.md](25-us-18-dashboard-scadenze.md) | Dashboard delle schede con filtro per stato e sollecito a chi non ha inviato tramite il form comunicazioni («Operatori scelti uno per uno») | Mentre sviluppi o verifichi US-18 (#23) o tocchi i destinatari delle comunicazioni |
| [26-us-19-import-csv.md](26-us-19-import-csv.md) | Tracciato tecnico provvisorio SAP, validazione strutturale e regole di importazione degli account | Mentre sviluppi o verifichi US-19; da validare con il committente (OQ-05) |
| [27-149-nuova-interfaccia.md](27-149-nuova-interfaccia.md) | Passaggio dalla grafica della prima versione a quella dei mockup: guscio, componenti, pannello, comunicazioni in tre schede, testo formattato, pagina di benvenuto | Prima di toccare template, CSS o script dell'interfaccia (#149) |
| [31-us-42-appuntamento-dal-banco.md](31-us-42-appuntamento-dal-banco.md) | L'appuntamento lo fissa il Banco: accettazione senza appuntamento, «Appuntamenti da fissare» del Banco, notifiche interne a OPT richiedente ed erogatore | Mentre sviluppi o verifichi US-42 (#249), o una storia di EPIC-07 che legge o cambia l'appuntamento |
| [30-us-39-agenda-appuntamenti.md](30-us-39-agenda-appuntamenti.md) | Agenda degli appuntamenti di OPT e Operatori pagati dal Banco: prossimi e passati per giorno, «Da fissare», filtro dell'OPT, dettaglio della richiesta assegnata | Mentre sviluppi o verifichi US-39 (#218), o leggi gli appuntamenti per US-38 e US-41 |
| [29-us-36-appuntamento-accettazione.md](29-us-36-appuntamento-accettazione.md) | Appuntamento fissato all'accettazione: modello nell'aggregato della richiesta, pagina del modulo, Centro PICUS, «Da fissare», 404 per gli estranei, decisioni su AB-11 | Mentre sviluppi o verifichi US-36 (#215) o una storia di EPIC-07 (US-37…US-41) |
| [32-us-29-promemoria-proposte.md](32-us-29-promemoria-proposte.md) | Giorni di attesa della proposta aperta, soglia configurabile in giorni lavorativi, «Da sollecitare» nell'elenco Banco e promemoria al candidato tramite il form comunicazioni («OPT scelte una per una») | Mentre sviluppi o verifichi US-29 (#191) o tocchi le proposte aperte o i destinatari delle comunicazioni |
| [28-us-33-export-csv-elenchi.md](28-us-33-export-csv-elenchi.md) | «Scarica CSV» su coda, richieste chiuse, offerta delle OPT e schede: filtri, colonne, privacy, formula injection, posizione del pulsante | Mentre sviluppi o verifichi US-33 (#195) o aggiungi un altro export |

Per la presa in carico e le prove concorrenti della coda, vedi [11-us-23-coda-fifo.md](11-us-23-coda-fifo.md).

## Documenti di architettura utili

- [03-module-view.md](../architecture/03-module-view.md): moduli, livelli e le cinque dependency rules (§1 e §3).
- [06-walkthrough-mvp-e-walking-skeleton.md](../architecture/06-walkthrough-mvp-e-walking-skeleton.md): specifica del walking skeleton (§4). È la fonte dei nomi delle classi.
- [09-api-dei-moduli.md](../architecture/09-api-dei-moduli.md): i contratti che ogni modulo espone agli altri.
- [ADR-003](../adr/ADR-003-struttura-interna-dei-moduli.md): struttura interna dei moduli.
- [ADR-004](../adr/ADR-004-strategia-di-persistenza.md): persistenza. In sviluppo e nei test si usa H2 in memoria; PostgreSQL è la scelta per la produzione.

## Regole del progetto

Il flusso di lavoro (branch, PR, Definition of Done) è in [CONTRIBUTING.md](../../CONTRIBUTING.md). Se una guida cambia perché cambia il codice, aggiorna la guida nella stessa PR.

## Verifica opzionale della persistenza

Lo [spike S2-14](../architecture/11-spike-persistenza.md) descrive confronto, comando, risultati reali H2/PostgreSQL e limiti. Il profilo Maven `persistence-spike` è separato dall'avvio ordinario H2 e non richiede un profilo Spring.

La [prova nel browser del 15/11/2026](../reviews/S2-evidenze-demo-2026-11-15.md) registra ambiente pulito, commit, passi eseguiti, immagini e attività ancora da validare con il gruppo.

[US-05: dichiarazioni OPT e consultazione Banco](12-us-05-misure-capacita.md), con autorizzazioni, prova riproducibile e proposta di validazione OQ-07/OQ-21.

[Strategia di test](14-strategia-di-test.md): livelli, strumenti, comandi, lacune note e conteggi del 01/12/2026 (S2-12/#41).

[Verifica della base tecnica S2-15](15-verifica-base-tecnica-s2-15.md): criteri #44, struttura, dipendenze, build locale/CI e prova della configurazione tramite ambiente.