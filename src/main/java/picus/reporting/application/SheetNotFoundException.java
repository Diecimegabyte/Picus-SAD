package picus.reporting.application;

public class SheetNotFoundException extends RuntimeException {

    public SheetNotFoundException(Object id) {
        super("Scheda trimestrale non trovata: " + id);
    }
}