package picus.audit.domain;

/**
 * Tipologia interna degli eventi di audit salvati nel dominio.
 */
public enum AuditEventKind {

    RICHIESTA_PRESA_IN_CARICO(AuditEventScope.BANCO),
    RICHIESTA_PROPOSTA(AuditEventScope.BANCO),
    RICHIESTA_ACCETTATA(AuditEventScope.BANCO),
    RICHIESTA_RIFIUTATA_DA_EROGATORE(AuditEventScope.BANCO),
    RICHIESTA_RIFIUTATA(AuditEventScope.BANCO),
    APPUNTAMENTO_FISSATO(AuditEventScope.BANCO),
    APPUNTAMENTO_SPOSTATO(AuditEventScope.BANCO),
    APPUNTAMENTO_ANNULLATO(AuditEventScope.BANCO),

    ACCOUNT_OPT_CREATO(AuditEventScope.AMMINISTRATORE),
    ACCOUNT_OPERATORE_CREATO(AuditEventScope.AMMINISTRATORE),
    ACCOUNT_MODIFICATO(AuditEventScope.AMMINISTRATORE),
    ACCOUNT_REVOCATO(AuditEventScope.AMMINISTRATORE),
    OPT_REGISTRATA(AuditEventScope.AMMINISTRATORE),
    OPT_MODIFICATA(AuditEventScope.AMMINISTRATORE);

    private final AuditEventScope scope;

    AuditEventKind(AuditEventScope scope) {
        this.scope = scope;
    }

    public AuditEventScope getScope() {
        return scope;
    }
}