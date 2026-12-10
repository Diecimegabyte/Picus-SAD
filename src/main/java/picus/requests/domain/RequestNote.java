package picus.requests.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import picus.shared.domain.EmailAddressDetector;
import picus.shared.domain.ItalianTaxCodeDetector;

/** Nota senza dati identificativi: rileva i possibili codici fiscali e gli indirizzi email, non nomi o indirizzi postali (QS-03, #174). */
@Embeddable
public class RequestNote {
    public static final int MAX_LENGTH = 1000;

    @Column(name = "note", nullable = false, length = MAX_LENGTH)
    private String value;

    protected RequestNote() { }

    public RequestNote(String value) {
        value = value == null ? null : value.trim();
        if (value == null || value.isBlank() || value.length() > MAX_LENGTH) {
            throw new InvalidNoteException("Inserire una nota da 1 a 1000 caratteri, senza dati personali.");
        }
        if (ItalianTaxCodeDetector.containsPossibleFiscalCode(value)) {
            throw new InvalidNoteException("La nota non può contenere codici fiscali.");
        }
        if (EmailAddressDetector.containsEmailAddress(value)) {
            throw new InvalidNoteException("La nota non può contenere indirizzi email.");
        }
        this.value = value;
    }

    public String getValue() { return value; }
}