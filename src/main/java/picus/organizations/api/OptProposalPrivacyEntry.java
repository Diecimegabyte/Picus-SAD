package picus.organizations.api;

import java.util.List;

/**
 * Singola voce esportabile di una proposta di modifica anagrafica ai fini GDPR (artt. 15 e 20, #175).
 */
public record OptProposalPrivacyEntry(List<Field> fields) {

    /**
     * Singola coppia chiave-valore esportata.
     */
    public record Field(String key, String value) {
    }
}