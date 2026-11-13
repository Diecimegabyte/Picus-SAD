# QS-07: Disponibilità in orario di lavoro

> **Versione 0.4 del 13/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, PDF 01 §7 (C9), decisione del PO del 13/11 (K4), da validare con il gruppo. Nessuna misura è stata ancora osservata: lo scenario è un piano di verifica. Le sigle K*n* sono le decisioni descritte in [01-driver-architetturali.md §8](../architecture/01-driver-architetturali.md).

> **Revisione del 13 novembre 2026 (v0.4):** tolte le soglie numeriche (99,5%, 15 minuti), che erano ipotesi non fondate. La misura deriva solo dalla fonte (PDF 01 §7, C9). Lo scenario non è driver del round MVP. I valori precisi sono rimandati a OQ-20.

**Area di qualità:** Availability

**Ruolo nel round:** non è un driver architetturale dell'MVP. Diventa critico con la rendicontazione trimestrale (K4).

* **Storie collegate:** tutte le storie operative, in particolare US-09 e US-12.
* **Esigenza PICUS:** il Banco usa la piattaforma in orario lavorativo. Il committente tollera un fermo notturno, festivo o occasionale di poche ore.
* **Sorgente:** guasto dell'applicazione o dell'infrastruttura.
* **Stimolo:** interruzione imprevista del servizio.
* **Ambiente:** orario di lavoro (lunedì-venerdì, 08:00-18:00, da confermare). Caso critico: la finestra di scadenza trimestrale, in cui nessun fermo è pianificato.
* **Artefatto:** applicazione e infrastruttura.
* **Risposta:** il servizio viene ripristinato senza perdita dei dati già salvati.
* **Misura (dalla fonte):**
  * fermo non pianificato risolto entro alcune ore (PDF 01 §7, C9);
  * nessun fermo pianificato nella finestra di scadenza trimestrale;
  * nessuna perdita di dati già confermati.
* **Stato delle soglie:** nessun valore numerico. Il PDF 01 (§7) accetta un fermo occasionale di alcune ore o, eccezionalmente, di un paio di giorni (C9). Percentuali e tempi precisi sono rimandati a OQ-20. Le soglie precedenti erano ipotesi arbitrarie e sono state rimosse.
* **Metodo di verifica previsto:** prova di interruzione e riavvio sulla demo locale. Nota: la misura "nessuna perdita di dati già confermati" vale solo con un database persistente (ambiente di produzione, K5 e K7). Con H2 in memoria della demo locale i dati non sopravvivono al riavvio. Il monitoraggio della disponibilità richiede un ambiente reale (AB-04) e si aggiunge quando entra la rendicontazione.
