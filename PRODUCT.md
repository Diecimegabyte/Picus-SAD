# Product

<!-- impeccable:product-schema 1 -->

## Platform

web

## Users
- **Operatore del Banco** (Centro Operativo Regionale): lavora da desktop, tutto il giorno, la coda cronologica delle richieste. Prende in carico, propone un erogatore e gestisce il catalogo delle misure.
- **OPT** (circa 450 Organizzazioni Partner Territoriali, un account per OPT, spesso volontari e utenti non tecnici, di ogni età): invia richieste per i propri assistiti, segue gli esiti, dichiara le misure che offre e la capacità settimanale. Usa desktop e telefono.
- **Operatore pagato dal Banco**: risponde alle proposte di assegnazione, spesso dal telefono.
- **Amministratore Account**: crea, importa e disattiva gli account di OPT e operatori.
- Pubblico secondario: la docente e il committente, che valutano le demo d'esame (Ingegneria del Software / SAD, UNINA).

## Product Purpose
Sostituire telefonate, email, fogli di calcolo e moduli cartacei con un unico sistema in cui le OPT inviano richieste per misure di accompagnamento, il Banco le gestisce in ordine di arrivo e propone l'erogatore (OPT, operatore o Centro PICUS), e le OPT seguono lo stato di ogni pratica. Successo: nessuna richiesta persa, una coda equa e tracciabile, meno trascrizioni manuali verso il Ministero.

## Positioning
È un tramite tra Banco e rete territoriale che non acquisisce mai dati personali degli assistiti. Usa una coda strettamente cronologica, senza priorità per urgenza. Il sistema suggerisce, il Banco decide.

## Operating Context
- Banco: postazione desktop d'ufficio, sessioni lunghe, lavoro ripetitivo sulla coda.
- OPT e operatori: accessi saltuari da PC dell'associazione o da smartphone, per notifiche, esiti e proposte.
- Appuntamenti concordati fuori dal sistema tra operatore e OPT.

## Capabilities and Constraints
- Web app server-rendered: Spring Boot e Thymeleaf, monolite modulare, senza un framework JS.
- Quattro ruoli con aree separate (`/opt`, `/banco`, `/operatore`, `/admin`) e isolamento dei dati tra OPT.
- Stati della richiesta: 4, proposta del PO dell'11/11, da validare.
- Catalogo: 11 misure ministeriali più «Altro da definire», gestite dal Banco.
- Le note sul bisogno non devono contenere nome, cognome, codice fiscale o indirizzo degli assistiti (il controllo automatico riconosce solo il CF).
- La terminologia del dominio va mantenuta: OPT, Banco, misura, erogatore, presa in carico, proposta, esito.

## Brand Commitments
- Nome: PICUS, Programma Integrativo Contro Urgenze Sociali. Nessun logo o asset proprio.
- Riferimento di stile vincolante, scelto da Matteo: il sito del committente, Banco Alimentare (screenshot fuori dal repo, in `D:\UNI\SAD\foto`). Se ne riprendono il carattere visivo, cioè arancio pieno, verde oliva scuro, fondo beige caldo, titoli in un sans geometrico molto pesante, corpo umanista arioso e la fascia arancio a tutta larghezza con il breadcrumb, ma non il logo, il nome o le fotografie di Banco Alimentare. PICUS ha una wordmark propria.
- Preferenza stabile di Matteo (16/11/2026): PICUS deve sembrare un gestionale istituzionale per un ente regionale, non un sito di campagna. L'asticella di cura è Bootstrap Italia (Designers Italia): header istituzionale, breadcrumb, form e tabelle accessibili, componenti standard. I colori e i titoli del riferimento Banco restano dentro questa struttura.

## Evidence on Hand
Niente testimonianze, metriche d'uso o clienti reali: non vanno inventati. Ci sono i dati demo dei seed (utenti, misure, erogatori).

## Product Principles
1. Chiarezza prima di tutto: chi usa PICUS saltuariamente deve capire subito cosa fare e a che punto è la pratica.
2. Privacy visibile: il divieto di dati identificativi va ricordato nel punto in cui si scrive.
3. Equità percepibile: l'ordine della coda e il perché di ogni passaggio sono sempre leggibili.
4. Sobrietà da servizio pubblico: affidabile e non commerciale.

## Accessibility & Inclusion
WCAG 2.1 AA. Gli utenti OPT sono eterogenei per età e competenza digitale. Deve funzionare su desktop e telefono, a partire da 375px di larghezza, ed essere usabile da tastiera.
