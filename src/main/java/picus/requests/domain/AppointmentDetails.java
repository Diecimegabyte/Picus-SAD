package picus.requests.domain;

import java.net.URI;
import java.time.Instant;
import java.util.Locale;
import picus.shared.domain.ItalianTaxCodeDetector;

/**
 * Dati di un appuntamento già controllati (US-36): in presenza luogo, referente e recapito, a distanza il collegamento
 * {@code https://}. I campi dell'altra modalità si scartano. Nessun dato della persona assistita (QS-03): il
 * controllo automatico riconosce i codici fiscali, la pagina ricorda il resto.
 *
 * <p>Che la data sia futura lo controlla {@link ServiceRequest}, che riceve l'istante di riferimento.
 */
public record AppointmentDetails(Instant startsAt, AppointmentMode mode, String place, String contactPerson,
                                 String videoLink) {
    public static final int PLACE_MAX = 200;
    public static final int CONTACT_MAX = 120;
    public static final int LINK_MAX = 500;

    public AppointmentDetails {
        if (startsAt == null) {
            throw new InvalidAppointmentException("date", "Indicare data e ora dell'appuntamento.");
        }
        if (mode == null) {
            throw new InvalidAppointmentException("mode", "Scegliere se l'appuntamento è in presenza o a distanza.");
        }
        if (mode == AppointmentMode.IN_PRESENZA) {
            place = text(place, "place", PLACE_MAX, "Indicare il luogo dell'appuntamento.");
            contactPerson = text(contactPerson, "contactPerson", CONTACT_MAX, "Indicare il referente e un recapito.");
            videoLink = null;
        } else {
            videoLink = link(videoLink);
            place = null;
            contactPerson = null;
        }
    }

    private static String text(String value, String field, int max, String missing) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidAppointmentException(field, missing);
        }
        if (trimmed.length() > max) {
            throw new InvalidAppointmentException(field, "Al massimo " + max + " caratteri.");
        }
        if (ItalianTaxCodeDetector.containsPossibleFiscalCode(trimmed)) {
            throw new InvalidAppointmentException(field, "Non inserire codici fiscali o altri dati della persona assistita.");
        }
        return trimmed;
    }

    private static String link(String value) {
        String trimmed = value == null ? "" : value.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidAppointmentException("videoLink", "Indicare il collegamento alla videochiamata.");
        }
        if (trimmed.length() > LINK_MAX) {
            throw new InvalidAppointmentException("videoLink", "Al massimo " + LINK_MAX + " caratteri.");
        }
        if (!trimmed.toLowerCase(Locale.ROOT).startsWith("https://") || !hasHost(trimmed)) {
            throw new InvalidAppointmentException("videoLink",
                "Il collegamento deve essere un indirizzo completo che inizia con https://");
        }
        // Nomi di stanza o parametri del collegamento possono contenere il codice fiscale dell'assistito (QS-03).
        if (ItalianTaxCodeDetector.containsPossibleFiscalCode(trimmed)) {
            throw new InvalidAppointmentException("videoLink", "Non inserire codici fiscali o altri dati della persona assistita.");
        }
        return trimmed;
    }

    private static boolean hasHost(String value) {
        try {
            String host = URI.create(value).getHost();
            return host != null && !host.isBlank();
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
