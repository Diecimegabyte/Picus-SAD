package picus.requests.domain;

/** Dato dell'appuntamento non valido: {@link #getField()} dice accanto a quale campo la pagina mostra l'errore. */
public class InvalidAppointmentException extends IllegalArgumentException {
    private final String field;

    public InvalidAppointmentException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
