package picus.identity.infrastructure;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import picus.shared.domain.SensitiveStringConverter;

/**
 * Inizializza la chiave AES-256-GCM per {@link SensitiveStringConverter} dalle proprietà applicative (#176).
 */
@Configuration
public class SensitiveDataEncryptionConfiguration {

    private final String encryptionKey;
    private final boolean requireExplicitKey;

    public SensitiveDataEncryptionConfiguration(
            @Value("${picus.security.encryption.key:" + SensitiveStringConverter.DEFAULT_DEMO_KEY_BASE64 + "}")
            String encryptionKey,
            @Value("${picus.security.encryption.require-configured-key:false}")
            boolean requireExplicitKey) {
        this.encryptionKey = encryptionKey;
        this.requireExplicitKey = requireExplicitKey;
    }

    @PostConstruct
    void initEncryptionKey() {
        SensitiveStringConverter.configureKeyBase64(encryptionKey, requireExplicitKey);
    }
}