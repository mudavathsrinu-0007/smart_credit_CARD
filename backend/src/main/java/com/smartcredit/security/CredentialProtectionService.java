package com.smartcredit.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Locale;

@Service
public class CredentialProtectionService {

    private static final String HMAC_ALGORITHM = "HmacSHA256";
    private final SecureRandom secureRandom = new SecureRandom();
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);
    private final String pinPepper;
    private final byte[] lookupKeyBytes;

    public CredentialProtectionService(
        @Value("${smartcredit.security.pin-pepper}") String pinPepper,
        @Value("${smartcredit.security.lookup-key}") String lookupKey
    ) {
        this.pinPepper = pinPepper;
        this.lookupKeyBytes = lookupKey.getBytes(StandardCharsets.UTF_8);
    }

    /** Computes a keyed HMAC-SHA256 fingerprint so raw identifiers are never persisted. */
    public String computeFingerprint(String normalizedValue) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(lookupKeyBytes, HMAC_ALGORITHM));
            byte[] hash = mac.doFinal(normalizedValue.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException | InvalidKeyException ex) {
            throw new IllegalStateException("Unable to compute credential fingerprint", ex);
        }
    }

    public String normalizeDocumentNumber(String documentNumber) {
        return documentNumber == null ? "" : documentNumber.trim().toUpperCase(Locale.ROOT);
    }

    public String normalizeCardNumber(String cardNumber) {
        return cardNumber == null ? "" : cardNumber.replaceAll("[\\s-]+", "");
    }

    /** Hashes a 4-digit PIN using BCrypt with a server-side pepper. */
    public String hashPin(String rawPin) {
        return passwordEncoder.encode(rawPin + ":" + pinPepper);
    }

    public boolean verifyPin(String rawPin, String encodedVerifier) {
        if (rawPin == null || encodedVerifier == null) {
            return false;
        }
        return passwordEncoder.matches(rawPin + ":" + pinPepper, encodedVerifier);
    }

    /** Generates a 4-digit synthetic temporary PIN using SecureRandom. */
    public String generateTemporaryPin() {
        int code = secureRandom.nextInt(10000);
        return String.format("%04d", code);
    }

    /** Generates a 16-digit non-routable synthetic card number prefixed with 4999. */
    public String generateSyntheticCardNumber() {
        StringBuilder sb = new StringBuilder("4999");
        for (int i = 0; i < 12; i++) {
            sb.append(secureRandom.nextInt(10));
        }
        return sb.toString();
    }

    public String maskCardNumber(String rawCardNumber) {
        String normalized = normalizeCardNumber(rawCardNumber);
        String lastFour = normalized.length() >= 4
            ? normalized.substring(normalized.length() - 4)
            : normalized;
        return "•••• •••• •••• " + lastFour;
    }
}
