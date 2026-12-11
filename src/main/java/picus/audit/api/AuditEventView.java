package picus.audit.api;

import java.time.Instant;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vista di sola lettura di un evento di audit per la consultazione da interfaccia.
 */
public record AuditEventView(
        UUID id,
        AuditEventType type,
        String actor,
        Instant occurredAt,
        AuditTargetType targetType,
        String targetId,
        String targetLabel) {

    private static final Pattern PROPOSAL_REFERENCE = Pattern.compile("\\(proposta ([0-9a-fA-F-]{36})\\)");

    /** Etichetta leggibile dell'oggetto interessato (codice pratica/username se presente, altrimenti ID). */
    public String displayTarget() {
        return (targetLabel != null && !targetLabel.isBlank()) ? targetLabel : targetId;
    }

    /** Restituisce l'UUID della proposta di modifica OPT collegata all'evento, se presente. */
    public String proposalId() {
        if (targetLabel == null) {
            return null;
        }
        Matcher matcher = PROPOSAL_REFERENCE.matcher(targetLabel);
        if (!matcher.find()) {
            return null;
        }
        try {
            return UUID.fromString(matcher.group(1)).toString();
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}