package picus.identity.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import picus.shared.domain.SensitiveStringConverter;

/**
 * Dati anagrafici dell'account di un Operatore pagato dal Banco (US-01, criterio 1): tipologia, nome e
 * contatti. Il contatto email è quello dell'account; qui si aggiunge il telefono.
 *
 * <p>Ha lo stesso identificativo dell'account a cui appartiene, separato da {@link UserAccount} che non
 * contiene dati anagrafici. Il recapito telefonico è cifrato at-rest (#176).
 */
@Entity
@Table(name = "operator_profiles")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class OperatorProfile {

    @Id
    private UUID accountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private OperatorType type;

    @Column(nullable = false)
    private String fullName;

    @Convert(converter = SensitiveStringConverter.class)
    @Column(nullable = false, length = 512)
    private String phone;

    /**
     * Crea il profilo di un operatore.
     *
     * @param accountId identificativo dell'account dell'operatore
     * @param type tipologia
     * @param fullName nome e cognome
     * @param phone telefono
     */
    public OperatorProfile(UUID accountId, OperatorType type, String fullName, String phone) {
        this.accountId = Objects.requireNonNull(accountId, "L'account è obbligatorio");
        update(type, fullName, phone);
    }

    /**
     * Aggiorna tipologia, nome e telefono.
     *
     * @param type tipologia
     * @param fullName nome e cognome
     * @param phone telefono
     */
    public void update(OperatorType type, String fullName, String phone) {
        if (type == null) {
            throw new IllegalArgumentException("La tipologia è obbligatoria");
        }
        String checkedName = requiredText(fullName, "Il nome è obbligatorio");
        String checkedPhone = requiredText(phone, "Il telefono è obbligatorio");
        this.type = type;
        this.fullName = checkedName;
        this.phone = checkedPhone;
    }

    private static String requiredText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }
}