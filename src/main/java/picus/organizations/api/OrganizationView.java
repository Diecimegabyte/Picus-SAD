package picus.organizations.api;

import java.util.UUID;

/**
 * Vista di sola lettura di un'organizzazione (Banco o OPT).
 *
 * @param id identificativo dell'organizzazione
 * @param name nome dell'organizzazione
 * @param municipality comune di riferimento
 * @param type tipo di organizzazione
 * @param category tipologia o categoria dell'OPT (es. Parrocchia, Comune, Protezione Civile, Altro)
 */
public record OrganizationView(UUID id, String name, String municipality, OrganizationType type, String category) {

    public OrganizationView(UUID id, String name, String municipality, OrganizationType type) {
        this(id, name, municipality, type, null);
    }
}
