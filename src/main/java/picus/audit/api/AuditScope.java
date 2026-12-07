package picus.audit.api;

/**
 * Ambito di visibilità degli eventi di audit. Ogni ruolo consulta solo il proprio ambito.
 */
public enum AuditScope {
    BANCO,
    AMMINISTRATORE
}