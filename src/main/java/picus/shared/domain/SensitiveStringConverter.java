package picus.shared.domain;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Convertitore JPA per la cifratura at-rest (AES-256-GCM) dei campi anagrafici sensibili (#176).
 *
 * <p>Ogni scrittura genera un vettore di inizializzazione (IV) casuale da 96 bit e produce un
 * payload autenticato con prefisso {@code enc:v1:}. In lettura verifica l'integrità del tag GCM
 * prima di restituire il valore in chiaro.
 */
@Converter
public class SensitiveStringConverter implements AttributeConverter<String, String> {

    public static final String CIPHER_PREFIX = "enc:v1:";
    public static final String DEFAULT_DEMO_KEY_BASE64 = "MDEyMzQ1Njc4OWFiY2RlZjAxMjM0NTY3ODlhYmNkZWY=";

    private static final byte[] DEFAULT_DEMO_KEY_BYTES = Base64.getDecoder().decode(DEFAULT_DEMO_KEY_BASE64);
    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int AES_KEY_BYTES = 32;
    private static final int GCM_IV_BYTES = 12;
    private static final int GCM_TAG_BITS = 128;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private static volatile SecretKey activeKey = new SecretKeySpec(DEFAULT_DEMO_KEY_BYTES, "AES");

    /**
     * Configura la chiave simmetrica AES-256 codificata in Base64.
     *
     * @param base64Key chiave Base64 da 32 byte (256 bit)
     * @param requireExplicitKey se {@code true}, rifiuta la chiave demo predefinita (profilo reale)
     */
    public static void configureKeyBase64(String base64Key, boolean requireExplicitKey) {
        byte[] keyBytes = decodeKeyBytes(base64Key);
        if (requireExplicitKey && MessageDigest.isEqual(keyBytes, DEFAULT_DEMO_KEY_BYTES)) {
            throw new IllegalStateException(
                    "In ambiente reale picus.security.encryption.key non può usare la chiave demo predefinita.");
        }
        activeKey = new SecretKeySpec(keyBytes, "AES");
    }

    /** Ripristina la chiave demo predefinita (utile per l'isolamento dei test). */
    public static void resetDefaultKey() {
        activeKey = new SecretKeySpec(DEFAULT_DEMO_KEY_BYTES, "AES");
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        if (attribute.startsWith(CIPHER_PREFIX)) {
            return attribute;
        }
        try {
            byte[] iv = new byte[GCM_IV_BYTES];
            SECURE_RANDOM.nextBytes(iv);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, activeKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] cipherText = cipher.doFinal(attribute.getBytes(StandardCharsets.UTF_8));

            ByteBuffer buffer = ByteBuffer.allocate(iv.length + cipherText.length);
            buffer.put(iv);
            buffer.put(cipherText);
            return CIPHER_PREFIX + Base64.getEncoder().encodeToString(buffer.array());
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException("Impossibile cifrare il campo sensibile prima della persistenza.", ex);
        }
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        if (!dbData.startsWith(CIPHER_PREFIX)) {
            return dbData;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(dbData.substring(CIPHER_PREFIX.length()));
            if (payload.length <= GCM_IV_BYTES) {
                throw new IllegalStateException("Payload cifrato non valido o troncato.");
            }
            ByteBuffer buffer = ByteBuffer.wrap(payload);
            byte[] iv = new byte[GCM_IV_BYTES];
            buffer.get(iv);
            byte[] cipherText = new byte[buffer.remaining()];
            buffer.get(cipherText);

            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, activeKey, new GCMParameterSpec(GCM_TAG_BITS, iv));
            byte[] plainBytes = cipher.doFinal(cipherText);
            return new String(plainBytes, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException | GeneralSecurityException ex) {
            throw new IllegalStateException("Impossibile decifrare il campo sensibile dal database.", ex);
        }
    }

    private static byte[] decodeKeyBytes(String base64Key) {
        if (base64Key == null || base64Key.isBlank()) {
            throw new IllegalStateException("La chiave di cifratura picus.security.encryption.key è obbligatoria.");
        }
        final byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(base64Key.trim());
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException("La chiave di cifratura non è in formato Base64 valido.", ex);
        }
        if (keyBytes.length != AES_KEY_BYTES) {
            throw new IllegalStateException(
                    "La chiave AES-256 deve essere esattamente di 32 byte (trovati: " + keyBytes.length + ").");
        }
        return keyBytes;
    }
}