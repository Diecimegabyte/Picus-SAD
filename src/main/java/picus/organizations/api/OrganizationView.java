package picus.organizations.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un'organizzazione (Banco o OPT).
 *
 * @param id identificativo dell'organizzazione
 * @param name nome dell'organizzazione
 * @param municipality comune di riferimento
 * @param type tipo di organizzazione
 * @param municipalityCode codice ISTAT del comune
 * @param category tipologia dell'OPT usata dai gruppi di destinatari (es. Parrocchia, Comune,
 *        Protezione Civile), {@code null} se non indicata o per il Banco (US-24)
 */
public record OrganizationView(UUID id, String name, String municipality, OrganizationType type,
        String municipalityCode, String category) {

    /**
     * Vista senza tipologia, per i chiamanti precedenti a US-24.
     *
     * @param id identificativo dell'organizzazione
     * @param name nome dell'organizzazione
     * @param municipality comune di riferimento
     * @param type tipo di organizzazione
     * @param municipalityCode codice ISTAT del comune
     */
    public OrganizationView(UUID id, String name, String municipality, OrganizationType type,
            String municipalityCode) {
        this(id, name, municipality, type, municipalityCode, null);
    }
}
