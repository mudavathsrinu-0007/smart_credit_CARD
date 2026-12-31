package com.smartcredit.service;

import com.smartcredit.dto.request.ChangePinRequest;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.exception.InvalidPinException;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.SetupTokenPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Service
public class PinService {

    private static final Logger log = LoggerFactory.getLogger(PinService.class);

    private final CreditCardRepository creditCardRepository;
    private final CredentialProtectionService credentialProtectionService;
    private final AuditService auditService;

    public PinService(
        CreditCardRepository creditCardRepository,
        CredentialProtectionService credentialProtectionService,
        AuditService auditService
    ) {
        this.creditCardRepository = creditCardRepository;
        this.credentialProtectionService = credentialProtectionService;
        this.auditService = auditService;
    }

    /**
     * Atomically replaces the temporary PIN with the new PIN, activates the card,
     * invalidates the setup token version, and writes an audit log entry.
     */
    @Transactional
    public void changePin(SetupTokenPrincipal principal, ChangePinRequest request) {
        if (!request.newPin().equals(request.confirmPin())) {
            throw new InvalidPinException("PIN_MISMATCH", "New PIN and confirmation PIN must match.");
        }

        CreditCard card = creditCardRepository.findWithLockById(principal.cardId())
            .orElseThrow(() -> new AuthenticationFailedException("Setup session is invalid."));

        boolean validSession = card.getStatus() == CardStatus.PENDING_PIN
            && principal.tokenVersion().equals(card.getSetupTokenVersion());
        if (!validSession) {
            throw new AuthenticationFailedException("Setup session has expired or already been used.");
        }

        if (credentialProtectionService.verifyPin(request.newPin(), card.getPinVerifier())) {
            throw new InvalidPinException("PIN_UNCHANGED", "New PIN must be different from your temporary PIN.");
        }

        card.setPinVerifier(credentialProtectionService.hashPin(request.newPin()));
        card.setStatus(CardStatus.ACTIVE);
        card.setTemporaryPinExpiresAt(null);
        card.setFailedAttempts(0);
        card.setLockedUntil(null);
        card.setSetupTokenVersion(card.getSetupTokenVersion() + 1);
        card.setActivatedAt(Instant.now());

        creditCardRepository.save(card);
        auditService.recordAction(card.getCustomer(), card, "PIN_CHANGED");
        log.info("Activated card and updated PIN for cardId={}", card.getId());
    }

    /** Invalidates the active setup token version for the card on logout. */
    @Transactional
    public void invalidateSetupSession(SetupTokenPrincipal principal) {
        creditCardRepository.findWithLockById(principal.cardId()).ifPresent(card -> {
            if (principal.tokenVersion().equals(card.getSetupTokenVersion())) {
                card.setSetupTokenVersion(card.getSetupTokenVersion() + 1);
                creditCardRepository.save(card);
                log.info("Invalidated setup session for cardId={}", card.getId());
            }
        });
    }
}
