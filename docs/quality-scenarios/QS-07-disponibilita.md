# QS-07: Disponibilità in orario di lavoro

> **Versione 0.3 dell'11/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3. Nessuna misura è stata ancora osservata: gli scenari sono piani di verifica.

> **Revisione dell'11 novembre 2026 (v0.3):** fonte del fermo tollerato aggiornata con il PDF 01 §7 (C9). Le soglie restano ipotesi.

**Area di qualità:** Availability

* **Storie collegate:** tutte le storie operative, in particolare US-09 e US-12.
* **Esigenza PICUS:** il Banco usa la piattaforma in orario lavorativo. Il committente tollera un fermo notturno, festivo o occasionale di poche ore.
* **Sorgente:** guasto dell'applicazione o dell'infrastruttura.
* **Stimolo:** interruzione imprevista del servizio.
* **Ambiente:** orario di lavoro (lunedì-venerdì, 08:00-18:00, da confermare).
* **Artefatto:** applicazione e infrastruttura.
* **Risposta:** il servizio viene ripristinato senza perdita dei dati già salvati.
* **Misura (ipotesi):** disponibilità in orario di lavoro **≥ 99,5%**, tempo di ripristino **inferiore a 15 minuti**, **0** dati salvati persi.
* **Stato delle soglie:** Il fermo tollerato è una fonte: il PDF 01 (§7) accetta un fermo occasionale di alcune ore o, eccezionalmente, di un paio di giorni (C9). 99,5% e 15 minuti restano ipotesi del team.
* **Metodo di verifica previsto:** Monitoraggio della disponibilità in orario di lavoro e prova di interruzione e ripristino su un ambiente di prova.
