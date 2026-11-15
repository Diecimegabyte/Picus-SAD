package picus.organizations.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * Anagrafica di un'organizzazione del sistema PICUS.
 */
@Entity
@Table(name = "organizations")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Organization {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private String municipality;

    @Column(nullable = false)
    private String address;

    @Column(nullable = false)
    private String taxCode;

    @Column(nullable = false)
    private String contactPerson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private OrganizationKind type;

    public Organization(
            String name,
            String municipality,
            String address,
            String taxCode,
            String contactPerson,
            OrganizationKind type) {

        this.name = requiredText(name, "Ragione sociale");
        this.municipality = requiredText(municipality, "Comune");
        this.address = requiredText(address, "Indirizzo");
        this.taxCode = requiredText(taxCode, "Codice fiscale")
            .toUpperCase(Locale.ROOT);
        this.contactPerson = requiredText(contactPerson, "Referente");
        this.type = Objects.requireNonNull(type, "Tipologia obbligatoria");
    }

    private static String requiredText(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(
                fieldName + " obbligatorio."
            );
        }

        return value.trim();
    }
}