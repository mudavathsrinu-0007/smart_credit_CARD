package com.smartcredit.security;

import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.CustomerAccount;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;

@Service
public class JwtService {

    public static final String SCOPE_PIN_SETUP = "PIN_SETUP";
    public static final String SCOPE_CUSTOMER_AUTH = "CUSTOMER_AUTH";
    public static final String SCOPE_ACCOUNT_AUTH = "ACCOUNT_AUTH";

    private final SecretKey signingKey;
    private final long setupExpirationSeconds;
    private final long customerExpirationSeconds;

    public JwtService(
        @Value("${smartcredit.jwt.secret}") String jwtSecret,
        @Value("${smartcredit.jwt.setup-expiration-seconds:300}") long setupExpirationSeconds,
        @Value("${smartcredit.jwt.customer-expiration-seconds:900}") long customerExpirationSeconds
    ) {
        this.signingKey = deriveSigningKey(jwtSecret);
        this.setupExpirationSeconds = setupExpirationSeconds;
        this.customerExpirationSeconds = customerExpirationSeconds;
    }

    private SecretKey deriveSigningKey(String secret) {
        byte[] rawBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (rawBytes.length >= 32) {
            return Keys.hmacShaKeyFor(rawBytes);
        }
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(rawBytes);
            return Keys.hmacShaKeyFor(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable", ex);
        }
    }

    /** Issues a short-lived JWT scoped strictly to PIN_SETUP for a single card and token version. */
    public String issueSetupToken(CreditCard card) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(setupExpirationSeconds);

        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(String.valueOf(card.getId()))
            .claim("scope", SCOPE_PIN_SETUP)
            .claim("tokenVersion", card.getSetupTokenVersion())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(signingKey)
            .compact();
    }

    /** Issues a customer-scoped JWT for an activated card, distinct from PIN_SETUP. */
    public String issueCustomerToken(CreditCard card) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(customerExpirationSeconds);

        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(String.valueOf(card.getCustomer().getId()))
            .claim("cardId", card.getId())
            .claim("scope", SCOPE_CUSTOMER_AUTH)
            .claim("tokenVersion", card.getCustomerTokenVersion())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(signingKey)
            .compact();
    }

    /** Issues an account-scoped JWT for registered customers. */
    public String issueAccountToken(CustomerAccount account) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(customerExpirationSeconds);

        return Jwts.builder()
            .id(UUID.randomUUID().toString())
            .subject(String.valueOf(account.getId()))
            .claim("scope", SCOPE_ACCOUNT_AUTH)
            .claim("tokenVersion", account.getTokenVersion())
            .issuedAt(Date.from(now))
            .expiration(Date.from(expiresAt))
            .signWith(signingKey)
            .compact();
    }

    public Optional<SetupTokenPrincipal> parseAndValidateSetupToken(String token) {
        return parseClaims(token)
            .filter(claims -> SCOPE_PIN_SETUP.equals(claims.get("scope", String.class)))
            .flatMap(claims -> {
                Long cardId = Long.valueOf(claims.getSubject());
                Number version = claims.get("tokenVersion", Number.class);
                return version == null
                    ? Optional.empty()
                    : Optional.of(new SetupTokenPrincipal(cardId, version.longValue()));
            });
    }

    public Optional<CustomerTokenPrincipal> parseAndValidateCustomerToken(String token) {
        return parseClaims(token)
            .filter(claims -> SCOPE_CUSTOMER_AUTH.equals(claims.get("scope", String.class)))
            .flatMap(claims -> {
                Long customerId = Long.valueOf(claims.getSubject());
                Number cardIdNum = claims.get("cardId", Number.class);
                Number version = claims.get("tokenVersion", Number.class);
                if (cardIdNum == null || version == null) {
                    return Optional.empty();
                }
                return Optional.of(new CustomerTokenPrincipal(
                    customerId,
                    cardIdNum.longValue(),
                    version.longValue()
                ));
            });
    }

    public Optional<AccountTokenPrincipal> parseAndValidateAccountToken(String token) {
        return parseClaims(token)
            .filter(claims -> SCOPE_ACCOUNT_AUTH.equals(claims.get("scope", String.class)))
            .flatMap(claims -> {
                Long accountId = Long.valueOf(claims.getSubject());
                Number version = claims.get("tokenVersion", Number.class);
                return version == null
                    ? Optional.empty()
                    : Optional.of(new AccountTokenPrincipal(accountId, version.longValue()));
            });
    }

    private Optional<Claims> parseClaims(String token) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
            return Optional.of(claims);
        } catch (JwtException | IllegalArgumentException ex) {
            return Optional.empty();
        }
    }

    public long getSetupExpirationSeconds() {
        return setupExpirationSeconds;
    }

    public long getCustomerExpirationSeconds() {
        return customerExpirationSeconds;
    }
}
