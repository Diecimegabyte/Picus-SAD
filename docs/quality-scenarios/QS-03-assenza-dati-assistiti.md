# QS-03: Nessun dato identificativo degli assistiti

> **Versione 0.4 del 28/11/2026** · Stato: **proposta da validare** con il committente · Fonti: appunti della lezione, risposte del committente, backlog v0.3.

> **Revisione del 28 novembre 2026 (v0.4):** adottato il riconoscimento sintattico prudenziale dei possibili codici fiscali nel testo libero (`requests` e `reporting`), bloccando anche i codici con carattere di controllo errato e documentando il compromesso accettato sui codici pratica.
>
> **Revisione dell'11 novembre 2026 (v0.3):** ripristinata in coda la riga «Stato delle soglie» e «Metodo di verifica» di questo scenario, finita per errore in QS-04.

**Area di qualità:** Privacy

- **Storie collegate:** US-07, US-15.
- **Esigenza PICUS:** il sistema non deve contenere dati personali identificativi degli assistiti.
- **Sorgente:** operatore OPT che compila la richiesta o operatore pagato dal Banco che compila le note sulla rete dei servizi.
- **Stimolo:** inserisce per errore un codice fiscale (anche con un refuso sull'ultima lettera o in variante di omocodia), un nome o un indirizzo nel campo note.
- **Ambiente:** uso da smartphone o desktop, normale operatività.
- **Artefatto:** form di richiesta (`requests`) e scheda trimestrale dell'operatore (`reporting`).
- **Risposta:** i form non hanno campi strutturati per dati identificativi degli assistiti. Nel testo libero il sistema riconosce qualsiasi sequenza di 16 caratteri conforme al formato del codice fiscale italiano (incluse varianti di omocodia e minuscole), **indipendentemente dalla correttezza del carattere di controllo finale**, e blocca l'invio con un avviso. Il sistema avverte sempre l'operatore di non inserire dati personali.
- **Misura:** **0** campi strutturati per dati identificativi nel modello dati. **100%** delle sequenze compatibili con il formato del codice fiscale italiano (validi, con checksum errato e omocodici) presenti in un insieme di test bloccate nel testo libero. Nomi e indirizzi nel testo libero **non** sono rilevabili in modo affidabile: il limite è dichiarato e la protezione si basa su minimizzazione e avviso.
- **Compromesso dichiarato:** per evitare che un codice fiscale reale inserito con un refuso sull'ultima lettera di controllo venga salvato mantenendo comunque le informazioni anagrafiche identificative, il riconoscimento nel testo libero opera a livello sintattico senza verificare il carattere di controllo. Si accetta quindi il compromesso di rifiutare anche un eventuale codice pratica che abbia esattamente lo stesso formato di 16 caratteri di un codice fiscale italiano. La validazione completa di formato e carattere di controllo resta separata per i campi strutturati (`ItalianTaxCodeDetector.isValidFiscalCode`).
- **Stato delle soglie:** Il divieto di dati identificativi è un vincolo dalle fonti. La percentuale sui codici fiscali è un'ipotesi del team.
- **Metodo di verifica previsto:** Controllo del modello dati (nessun campo identificativo) e prova nel campo note con codici fiscali validi, con carattere di controllo errato, in variante di omocodia e con normale testo operativo.
- **Raccordo GDPR e limiti residui (#171):** il filtro sintattico sul codice fiscale è esteso anche al testo estratto dalle comunicazioni formattate ([ADR-012](../adr/ADR-012-testo-formattato-nelle-comunicazioni.md)); restano presidiati tramite avvisi UI, istruzioni ex art. 28 alle OPT e valutazione DPIA in [13-protezione-dati.md](../architecture/13-protezione-dati.md) i rischi residui su nomi/indirizzi nei campi liberi (inclusi luogo/referente in `US-36`), contenuti degli allegati (`US-13`) e conteggi su piccoli comuni (*small cells*, `#174`).