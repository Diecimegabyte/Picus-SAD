# ADR-012 — Testo formattato nelle comunicazioni del Banco

**Stato:** Accettato il 01/12/2026 (opzione A; approvato da un revisore con la PR #207, conferma collegiale da registrare nella review S3), con la realizzazione della [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149).

**Data:** 01/12/2026.

**Ambito:** [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149) (grafica e usabilità), US-12 (invio delle comunicazioni), US-13 (allegati), US-14 (prova di lettura). Riguarda anche US-30 ([#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192)), le notifiche email. Estende [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md) e [ADR-010](ADR-010-struttura-del-modulo-communications.md). Valuta una dipendenza nuova con i criteri di [ADR-008](ADR-008-stack-tecnologico.md).

## Contesto

Nel mockup della #149 il Banco scrive le comunicazioni con un editor simile a Word, che offre:

- titoli e sottotitoli;
- grassetto, corsivo, sottolineato e barrato;
- colori del testo ed evidenziato;
- elenchi puntati e numerati;
- collegamenti.

Le comunicazioni sono avvisi lunghi con scadenze, istruzioni ed elenchi di cose da portare. Oggi sono testo semplice e le informazioni importanti si perdono nel paragrafo.

Com'è oggi in `main` (commit `6a7cf6b`):

| Aspetto | Stato attuale |
| --- | --- |
| Salvataggio | `Communication.content` è una `String` salvata nella colonna `content TEXT` (`CommunicationEntity`). Dopo l'invio non cambia (ADR-007). |
| Visualizzazione | `banco-detail.html` e `inbox-detail.html` dividono il testo sulle righe vuote e mostrano ogni paragrafo con `th:text`. Thymeleaf fa l'escape, quindi nessun HTML inserito dall'utente arriva al browser. |
| Dati degli assistiti | `ItalianTaxCodeDetector` (`shared.domain`) blocca i codici fiscali nella nota della richiesta (`RequestNote`) e nella scheda dell'operatore (`OperatorSheetContent`). **Nel testo delle comunicazioni non c'è un controllo lato server**: c'è solo l'avviso nel form. |
| Limiti | L'oggetto ha `@Size(max = 200)`. Il testo non ha un limite esplicito. |
| Sicurezza dei contenuti | Non c'è un'intestazione `Content-Security-Policy`. |

La formattazione cambia la natura del dato: il contenuto smette di essere testo e diventa markup. Se il server salva e mostra HTML scritto dall'utente, chiunque possa inviare una comunicazione può far eseguire codice nel browser dei destinatari (XSS memorizzato). Oggi può farlo solo il Banco, ma l'account di un operatore del Banco compromesso basterebbe a colpire tutte le OPT. La scelta tocca:

- la sicurezza (ADR-005);
- l'assenza di dati degli assistiti ([QS-03](../quality-scenarios/QS-03-assenza-dati-assistiti.md));
- la prova di lettura ([QS-09](../quality-scenarios/QS-09-prova-di-lettura.md)): chi conferma deve aver letto proprio il testo salvato;
- l'usabilità da telefono ([QS-05](../quality-scenarios/QS-05-usabilita-mobile.md));
- le email di US-30.

## Opzioni

| | A. HTML con lista di tag ammessi | B. Markdown ridotto | C. Testo semplice con convenzioni | D. Nessun cambio |
| --- | --- | --- | --- | --- |
| **Cosa vede chi scrive** | Editor come nel mockup: si vede subito il risultato | Pulsanti che inseriscono `**grassetto**`, `- elenco`; anteprima a parte | Righe con `- ` diventano elenchi; nessun grassetto | Testo semplice, come oggi |
| **Colori** | Sì, solo da una tavolozza fissa | No (il Markdown non li prevede) | No | No |
| **Dipendenza nuova** | Sì: [OWASP Java HTML Sanitizer](https://github.com/OWASP/java-html-sanitizer) (Apache 2.0, senza dipendenze transitive pesanti) | Sì: `commonmark-java` (BSD-2), più comunque una sanitizzazione dell'HTML prodotto | No | No |
| **Rischio XSS** | Gestito dalla lista di tag ammessi, applicata dal server a ogni salvataggio | Basso se l'HTML grezzo è disattivato, ma il link `javascript:` va comunque filtrato | Nessuno | Nessuno |
| **Email (US-30)** | L'HTML pulito si usa anche nell'email; serve una versione in solo testo | L'HTML generato si usa nell'email; il Markdown stesso è già leggibile come testo | Solo testo | Solo testo |
| **Lavoro** | Medio: editor JavaScript, sanitizzatore, formato salvato, test | Medio: parser, anteprima, sanitizzazione, test | Basso | Nessuno |
| **Soddisfa la richiesta** | Sì | In parte (niente colori, meno immediato per utenti non esperti) | Poco | No |

## Decisione

**Opzione A, con questi vincoli.**

1. **Lista chiusa di tag ammessi.** `p`, `br`, `h3`, `h4`, `b`/`strong`, `i`/`em`, `u`, `s`, `ul`, `ol`, `li`, `a` e `span`.
   - `a`: solo con `href` che inizia con `https://`; il server aggiunge `rel="noopener noreferrer"` e `target="_blank"`.
   - `span`: solo con una classe della tavolozza (`c-testo`, `c-oliva`, `c-arancio`, `c-rosso`, `c-blu`, `c-viola`, `evidenziato`).
   - Niente attributi `style`, niente immagini, tabelle, script, `iframe` o form. Tutto il resto viene tolto, mantenendo il testo.
   - **Perché le classi e non i colori liberi:** i 6 colori sono scelti per avere contrasto AA sullo sfondo chiaro (WCAG 2.1, [#149](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/149)). Con un colore libero il testo potrebbe diventare illeggibile, e lo stile in linea renderebbe più difficile una futura CSP.
2. **La pulizia la fa il server, sempre.** Il valore del form passa dal sanitizzatore in `communications.application` prima di creare la `Communication`. L'editor nel browser è solo comodità e non è mai la garanzia. Il contenuto salvato è già pulito, e ADR-007 impedisce di modificarlo dopo l'invio: chi conferma la lettura ha letto esattamente quello (QS-09).
3. **Controllo del codice fiscale sul testo senza tag.** Il server estrae il testo dal contenuto pulito e lo passa a `ItalianTaxCodeDetector.containsPossibleFiscalCode`. Se trova un possibile codice fiscale rifiuta l'invio con lo stesso messaggio della nota della richiesta. Questo chiude anche la lacuna di oggi, che esiste pure senza formattazione (QS-03).
4. **Limiti espliciti.** Al massimo 10.000 caratteri di testo visibile e 50 KB di contenuto salvato. Oltre, l'errore è sul campo.
5. **Formato salvato.** Nuova colonna `content_format` (`PLAIN` o `HTML`, predefinito `PLAIN`) accanto a `content`. Le comunicazioni già inviate restano `PLAIN` e si mostrano come oggi. Le nuove sono `HTML` e si mostrano con `th:utext` **solo** perché il contenuto è già stato pulito al salvataggio. Il template non pulisce di nuovo, ma un test verifica che nessun percorso salvi HTML non pulito.
6. **Editor senza librerie front-end.** Si usa uno script in `static/js`, come gli altri del progetto (ADR-002, nessuna fase di build), con `contenteditable` e i comandi del browser; il mockup lo dimostra (`mockups/banco/comunicazioni.html`).
   - Il contenuto va in un campo nascosto del form.
   - Senza JavaScript resta la `textarea` di oggi, e il testo viene salvato `PLAIN`.
   - Incollando da Word arriva solo il testo.
   - L'API dei comandi del browser è deprecata ma supportata da tutti i browser: se un giorno sparisse, si sostituisce lo script senza toccare il server.
7. **Email (US-30, aggiornato il 06/12/2026 con [#192](https://github.com/SAD-2026-UNINA-Projects/picus-G04-NotSoSAD/issues/192)).** In conformità al criterio 2 di US-30 e ad [ADR-007](ADR-007-comunicazione-e-tracciamento-lettura.md), l'avviso email è in solo testo e riporta esclusivamente il titolo della comunicazione e il link all'area riservata: né l'HTML del contenuto né il testo del corpo escono via email, così testo integrale, allegati e conferma di lettura restano solo nella piattaforma.
8. **Intestazione CSP.** Si raccomanda di aggiungere in un secondo momento una `Content-Security-Policy` che vieti gli script in linea. Riduce il danno di un eventuale errore nella lista dei tag ammessi. Non è un prerequisito di questa ADR, ma va registrata nell'architecture backlog.

## Conseguenze

- **Dipendenza nuova** nel `pom.xml`: `com.googlecode.owasp-java-html-sanitizer:owasp-java-html-sanitizer`. Va aggiunta alla tabella delle librerie di ADR-008 con motivazione e licenza.
- **Persistenza:** una colonna in più in `communications` (ADR-004). Con H2 `create-drop` non serve migrazione; per PostgreSQL va aggiunta allo script quando il profilo persistente sarà usato davvero.
- **Struttura del modulo (ADR-010):** nessun nuovo arco tra moduli di dominio. Sanitizzatore, estrazione del testo e limiti stanno in `communications`. La regola ArchUnit di ADR-010 §3 (`communicationsDependsOnlyOnAllowedModuleApis`) si allarga a `picus.shared.domain` (il rilevatore del codice fiscale, già usato da `requests` e `reporting`) e a `org.owasp.html`.
- **Test da aggiungere:**
  - tag e attributi vietati vengono tolti (`script`, `onerror`, `style`, `javascript:`, `data:`, `iframe`);
  - i link senza `https` vengono tolti, mantenendo il testo;
  - le classi della tavolozza passano, le altre no;
  - un codice fiscale nascosto tra tag (es. `RSS<b>MRA</b>80A01F839X`) viene trovato sul testo estratto;
  - le comunicazioni `PLAIN` già inviate si vedono come prima;
  - un test MockMvc che invia HTML malevolo e verifica che la pagina del destinatario non lo contenga.
- **Accessibilità:** i titoli dell'editor diventano `h3`/`h4` dentro la pagina, quindi la gerarchia dei titoli resta corretta. Il colore non deve essere l'unico modo di dare un'informazione: il testo d'aiuto dell'editor lo ricorda.
- **Documentazione:** aggiornare la guida di US-12, la matrice ruolo/funzione (nuovo campo, stessi permessi) e `DESIGN.md` con la tavolozza.

## Realizzazione (01/12/2026)

| Punto | Dove |
| --- | --- |
| Lista chiusa di tag | `communications.application.RichTextPolicy` (OWASP Java HTML Sanitizer 20261110.1): blocchi `p`, `div`, `br`, `h3`, `h4`, liste; `b`, `strong`, `i`, `em`, `u`, `s`, `strike`; `a` solo `https` con `rel="noopener noreferrer nofollow"`; `span` solo con le classi della tavolozza. |
| Pulizia sul server | `CommunicationService.checkedContent`, prima di creare la `Communication`. |
| Codice fiscale e limiti | Sul testo senza tag (`Communication.plainTextOf`), per **entrambi** i formati: chiude anche la lacuna del testo semplice. Al massimo 10.000 caratteri visibili e 50.000 salvati. |
| Formato salvato | `ContentFormat` (`PLAIN`, `HTML`) nella colonna `content_format`, predefinito `PLAIN`. |
| Visualizzazione | `banco-detail.html` e `inbox-detail.html` usano `th:utext` solo se `richText()`; l'anteprima dell'elenco usa il testo senza tag. |
| Editor | `static/js/editor.js` sulla `textarea[data-editor]`: senza JavaScript resta il testo semplice. Colori come classi della tavolozza, incolla solo testo. Gli style inline scritti da `execCommand` diventano subito classi nell'area, perché la CSP `style-src 'self'` non li applicherebbe; il contatore conta come `RichTextPlain` lato server (#265). |
| Test | `RichTextPolicyTests` (tag, link, colori, testo senza tag, codice fiscale spezzato dai tag) e `RichTextCommunicationFlowTests` (dal form al destinatario, HTML malevolo, codice fiscale nei due formati, testo vuoto). |

**Differenza dalla proposta.** L'allineamento del testo (centrato, a sinistra) non c'è: richiederebbe di ammettere attributi `style` o `align`, esclusi dal punto 1. La CSP del punto 8 resta da fare ed è registrata come lavoro futuro.
