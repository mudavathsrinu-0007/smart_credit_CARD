package com.smartcredit.service;

import com.smartcredit.dto.request.FirstTimeLoginRequest;
import com.smartcredit.dto.response.AuthResponse;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.exception.AccountLockedException;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class FirstTimeLoginService {

    private static final Logger log = LoggerFactory.getLogger(FirstTimeLoginService.class);
    private static final String GENERIC_AUTH_ERROR = "Invalid card number, temporary PIN, or document ID.";

    private final CreditCardRepository creditCardRepository;
    private final CredentialProtectionService credentialProtectionService;
    private final JwtService jwtService;
    private final int maxLoginAttempts;
    private final long lockDurationMinutes;

    public FirstTimeLoginService(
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
     * Verifies synthetic card number, temporary PIN, and original document ID.
     * Persists failed attempts even when AuthenticationFailedException is thrown.
     */
    @Transactional(noRollbackFor = {AuthenticationFailedException.class, AccountLockedException.class})
    public AuthResponse verifyAndIssueSetupToken(FirstTimeLoginRequest request) {
        String normalizedCard = credentialProtectionService.normalizeCardNumber(request.cardNumber());
        String cardFingerprint = credentialProtectionService.computeFingerprint(normalizedCard);

        CreditCard card = creditCardRepository.findByCardNumberFingerprint(cardFingerprint)
            .orElseThrow(() -> new AuthenticationFailedException(GENERIC_AUTH_ERROR));

        Instant now = Instant.now();
        if (card.getLockedUntil() != null && card.getLockedUntil().isAfter(now)) {
            log.warn("Blocked first-time login for locked cardId={}", card.getId());
            throw new AccountLockedException("Too many failed verification attempts. Please try again later.");
        }

        boolean cardEligible = card.getStatus() == CardStatus.PENDING_PIN
            && card.getTemporaryPinExpiresAt() != null
            && card.getTemporaryPinExpiresAt().isAfter(now);

        if (!cardEligible) {
            log.warn("Rejected first-time login for ineligible cardId={} status={}", card.getId(), card.getStatus());
            throw new AuthenticationFailedException(GENERIC_AUTH_ERROR);
        }

        String normalizedDoc = credentialProtectionService.normalizeDocumentNumber(request.documentNumber());
        String docFingerprint = credentialProtectionService.computeFingerprint(normalizedDoc);
        boolean docMatches = docFingerprint.equals(card.getCustomer().getDocumentFingerprint());
        boolean pinMatches = credentialProtectionService.verifyPin(request.temporaryPin(), card.getPinVerifier());

        if (!docMatches || !pinMatches) {
            recordFailedAttempt(card, now);
        }

        card.setFailedAttempts(0);
        card.setLockedUntil(null);
        creditCardRepository.save(card);

        String token = jwtService.issueSetupToken(card);
        log.info("Issued PIN_SETUP token for cardId={}", card.getId());
        return new AuthResponse(token, jwtService.getSetupExpirationSeconds(), JwtService.SCOPE_PIN_SETUP);
    }

    private void recordFailedAttempt(CreditCard card, Instant now) {
        int attempts = card.getFailedAttempts() + 1;
        card.setFailedAttempts(attempts);
        if (attempts >= maxLoginAttempts) {
            card.setLockedUntil(now.plus(lockDurationMinutes, ChronoUnit.MINUTES));
            creditCardRepository.save(card);
            log.warn("Locked cardId={} after {} failed attempts", card.getId(), attempts);
            throw new AccountLockedException("Too many failed verification attempts. Please try again later.");
        }
        creditCardRepository.save(card);
        log.warn("Failed first-time login attempt={} for cardId={}", attempts, card.getId());
        throw new AuthenticationFailedException(GENERIC_AUTH_ERROR);
    }
}
