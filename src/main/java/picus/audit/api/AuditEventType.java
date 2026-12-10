package picus.audit.api;

import java.util.Arrays;
import java.util.List;

/**
 * Tipologie di eventi rilevanti salvati nello storico di audit.
 */
public enum AuditEventType {

    // Ambito Banco (pratiche)
    RICHIESTA_PRESA_IN_CARICO("Presa in carico pratica", AuditScope.BANCO),
    RICHIESTA_PROPOSTA("Proposta pratica a erogatore", AuditScope.BANCO),
    RICHIESTA_ACCETTATA("Accettazione pratica", AuditScope.BANCO),
    RICHIESTA_RIFIUTATA_DA_EROGATORE("Rifiuto proposta da erogatore", AuditScope.BANCO),
    RICHIESTA_RIFIUTATA("Rifiuto definitivo pratica", AuditScope.BANCO),
    APPUNTAMENTO_FISSATO("Appuntamento fissato", AuditScope.BANCO),
    APPUNTAMENTO_SPOSTATO("Appuntamento spostato", AuditScope.BANCO),
    APPUNTAMENTO_ANNULLATO("Appuntamento annullato", AuditScope.BANCO),

    // Ambito Amministratore Account (account e OPT)
    ACCOUNT_OPT_CREATO("Creazione account OPT", AuditScope.AMMINISTRATORE),
    ACCOUNT_OPERATORE_CREATO("Creazione account operatore", AuditScope.AMMINISTRATORE),
    ACCOUNT_MODIFICATO("Modifica account", AuditScope.AMMINISTRATORE),
    ACCOUNT_REVOCATO("Revoca account", AuditScope.AMMINISTRATORE),
    OPT_REGISTRATA("Registrazione OPT", AuditScope.AMMINISTRATORE),
    OPT_MODIFICATA("Modifica anagrafica OPT", AuditScope.AMMINISTRATORE);

    private final String label;
    private final AuditScope scope;

    AuditEventType(String label, AuditScope scope) {
        this.label = label;
        this.scope = scope;
    }

    public String getLabel() {
        return label;
    }

    public AuditScope getScope() {
        return scope;
    }

    public static List<AuditEventType> byScope(AuditScope scope) {
        return Arrays.stream(values())
                .filter(type -> type.scope == scope)
                .toList();
    }
}