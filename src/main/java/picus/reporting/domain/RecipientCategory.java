package picus.reporting.domain;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * Categorie dei destinatari della rendicontazione trimestrale, come nella scheda operatore ufficiale
 * ({@code Scheda operatore 1.xlsx}, #221). Un solo elenco per la scheda dell'operatore (US-15) e per i dati
 * quantitativi delle OPT (US-21), quindi anche per il riepilogo del portale (US-17) (#166, opzione A).
 *
 * <p>Il gruppo dice come si legge ogni conteggio, vedi {@link Group}: Genere ed Età ripartiscono i destinatari
 * finali, le Condizioni si sovrappongono, i Nuclei contano nuclei familiari e non persone.
 */
@Getter
@RequiredArgsConstructor
public enum RecipientCategory {

    DONNE("Donne", Group.GENERE),
    UOMINI("Uomini", Group.GENERE),
    ETA_UNDER_18("Età < 18 anni", Group.ETA),
    ETA_18_29("Età 18-29 anni", Group.ETA),
    ETA_30_64("Età 30-64 anni", Group.ETA),
    ETA_OVER_65("Età > 65 anni", Group.ETA),
    PERSONE_CON_DISABILITA("Persone con disabilità", Group.CONDIZIONE),
    CITTADINI_PAESI_TERZI("Cittadini paesi terzi", Group.CONDIZIONE),
    STRANIERI_E_MINORANZE("Stranieri e minoranze", Group.CONDIZIONE),
    SENZA_DIMORA("Senza dimora", Group.CONDIZIONE),
    NUCLEI_SERVIZI_PUBBLICI("Nuclei accompagnati ai servizi pubblici", Group.NUCLEI),
    NUCLEI_SERVIZI_PRIVATI("Nuclei accompagnati ai servizi privati", Group.NUCLEI);

    private final String label;
    private final Group group;

    /**
     * Etichetta del gruppo, usata come intestazione «Ambito» nelle viste.
     *
     * @return etichetta del gruppo
     */
    public String getGroupLabel() {
        return group.getLabel();
    }

    /**
     * Gruppi di categorie della scheda ufficiale e regola di lettura dei relativi conteggi.
     */
    @Getter
    @RequiredArgsConstructor
    public enum Group {

        /** Donne + Uomini = numero dei destinatari finali. */
        GENERE("Genere", true),
        /** La somma delle quattro fasce = numero dei destinatari finali. */
        ETA("Età", true),
        /** Categorie sovrapponibili: una persona può stare in più categorie o in nessuna. */
        CONDIZIONE("Condizione", false),
        /** Nuclei familiari accompagnati ai servizi: l'unità è il nucleo, non la persona. */
        NUCLEI("Nuclei accompagnati", false);

        private final String label;
        /** {@code true} se le categorie del gruppo, sommate, danno il numero dei destinatari finali. */
        private final boolean partitionOfRecipients;
    }
}
