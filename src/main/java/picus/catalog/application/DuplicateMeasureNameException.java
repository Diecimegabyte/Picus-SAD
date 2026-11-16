package picus.catalog.application;

public class DuplicateMeasureNameException extends RuntimeException {

    public DuplicateMeasureNameException(String name) {
        super("Esiste già una misura con il nome: " + name);
    }
}
