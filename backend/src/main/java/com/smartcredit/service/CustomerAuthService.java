package com.smartcredit.service;

import com.smartcredit.dto.request.CustomerLoginRequest;
import com.smartcredit.dto.response.AuthResponse;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.exception.AccountLockedException;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.CustomerTokenPrincipal;
import com.smartcredit.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class CustomerAuthService {

    private static final Logger log = LoggerFactory.getLogger(CustomerAuthService.class);
    private static final String GENERIC_LOGIN_ERROR = "Invalid card number or PIN.";

    private final CreditCardRepository creditCardRepository;
    private final CredentialProtectionService credentialProtectionService;
    private final JwtService jwtService;
    private final int maxLoginAttempts;
    private final long lockDurationMinutes;

    public CustomerAuthService(
        CreditCardRepository creditCardRepository,
        CredentialProtectionService credentialProtectionService,
        JwtService jwtService,
        @Value("${smartcredit.security.max-login-attempts:5}") int maxLoginAttempts,
        @Value("${smartcredit.security.lock-duration-minutes:15}") long lockDurationMinutes
    ) {
        this.creditCardRepository = creditCardRepository;
        this.credentialProtectionService = credentialProtectionService;
        this.jwtService = jwtService;
        this.maxLoginAttempts = maxLoginAttempts;
        this.lockDurationMinutes = lockDurationMinutes;
    }

    /**
     * Authenticates an activated card using card number and personal PIN.
     * Persists failed attempts even when AuthenticationFailedException is thrown.
     */
    @Transactional(noRollbackFor = {AuthenticationFailedException.class, AccountLockedException.class})
    public AuthResponse login(CustomerLoginRequest request) {
        String normalizedCard = credentialProtectionService.normalizeCardNumber(request.cardNumber());
        String cardFingerprint = credentialProtectionService.computeFingerprint(normalizedCard);

        CreditCard card = creditCardRepository.findByCardNumberFingerprint(cardFingerprint)
            .orElseThrow(() -> new AuthenticationFailedException(GENERIC_LOGIN_ERROR));

        Instant now = Instant.now();
        if (card.getLockedUntil() != null && card.getLockedUntil().isAfter(now)) {
            log.warn("Blocked customer login for locked cardId={}", card.getId());
            throw new AccountLockedException("Too many failed login attempts. Please try again later.");
        }

        // Only activated cards may use regular customer login; pending cards must complete first-time PIN setup.
        if (card.getStatus() != CardStatus.ACTIVE) {
            log.warn("Rejected customer login for non-active cardId={} status={}", card.getId(), card.getStatus());
            throw new AuthenticationFailedException(GENERIC_LOGIN_ERROR);
        }

        if (!credentialProtectionService.verifyPin(request.pin(), card.getPinVerifier())) {
            recordFailedAttempt(card, now);
        }

        card.setFailedAttempts(0);
        card.setLockedUntil(null);
        creditCardRepository.save(card);

        String token = jwtService.issueCustomerToken(card);
        log.info("Issued CUSTOMER_AUTH token for cardId={}", card.getId());
        return new AuthResponse(token, jwtService.getCustomerExpirationSeconds(), JwtService.SCOPE_CUSTOMER_AUTH);
    }

    /** Invalidates the active customer session by incrementing the card's customerTokenVersion. */
    @Transactional
    public void logoutCustomer(CustomerTokenPrincipal principal) {
        creditCardRepository.findWithLockById(principal.cardId()).ifPresent(card -> {
            if (principal.tokenVersion().equals(card.getCustomerTokenVersion())) {
                card.setCustomerTokenVersion(card.getCustomerTokenVersion() + 1);
                creditCardRepository.save(card);
                log.info("Invalidated customer session for cardId={}", card.getId());
            }
        });
    }

    private void recordFailedAttempt(CreditCard card, Instant now) {
        int attempts = card.getFailedAttempts() + 1;
        card.setFailedAttempts(attempts);
        if (attempts >= maxLoginAttempts) {
            card.setLockedUntil(now.plus(lockDurationMinutes, ChronoUnit.MINUTES));
            creditCardRepository.save(card);
            log.warn("Locked cardId={} after {} failed login attempts", card.getId(), attempts);
            throw new AccountLockedException("Too many failed login attempts. Please try again later.");
        }
        creditCardRepository.save(card);
        log.warn("Failed customer login attempt={} for cardId={}", attempts, card.getId());
        throw new AuthenticationFailedException(GENERIC_LOGIN_ERROR);
    }
}
