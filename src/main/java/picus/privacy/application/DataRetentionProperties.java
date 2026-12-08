package picus.privacy.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("picus.retention")
public class DataRetentionProperties {
    private Duration quarterlySheets = Duration.ofDays(730);
    private Duration sectionOne = Duration.ofDays(730);
    private Duration communications = Duration.ofDays(730);
    private Duration readReceipts = Duration.ofDays(730);
    private Duration requests = Duration.ofDays(730);
    private Duration revokedAccounts = Duration.ofDays(730);
    private Duration auditEvents = Duration.ofDays(365);
    private String cron = "0 0 3 * * *";
    private boolean enabled = true;

    public Duration getQuarterlySheets() { return valid(quarterlySheets, Duration.ofDays(730)); }
    public void setQuarterlySheets(Duration quarterlySheets) { this.quarterlySheets = quarterlySheets; }
    public Duration getSectionOne() { return valid(sectionOne, Duration.ofDays(730)); }
    public void setSectionOne(Duration sectionOne) { this.sectionOne = sectionOne; }
    public Duration getCommunications() { return valid(communications, Duration.ofDays(730)); }
    public void setCommunications(Duration communications) { this.communications = communications; }
    public Duration getReadReceipts() { return valid(readReceipts, Duration.ofDays(730)); }
    public void setReadReceipts(Duration readReceipts) { this.readReceipts = readReceipts; }
    public Duration getRequests() { return valid(requests, Duration.ofDays(730)); }
    public void setRequests(Duration requests) { this.requests = requests; }
    public Duration getRevokedAccounts() { return valid(revokedAccounts, Duration.ofDays(730)); }
    public void setRevokedAccounts(Duration revokedAccounts) { this.revokedAccounts = revokedAccounts; }
    public Duration getAuditEvents() { return valid(auditEvents, Duration.ofDays(365)); }
    public void setAuditEvents(Duration auditEvents) { this.auditEvents = auditEvents; }
    public String getCron() { return cron == null || cron.isBlank() ? "0 0 3 * * *" : cron; }
    public void setCron(String cron) { this.cron = cron; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    private static Duration valid(Duration value, Duration fallback) {
        return value == null || value.isNegative() || value.isZero() ? fallback : value;
    }
}
