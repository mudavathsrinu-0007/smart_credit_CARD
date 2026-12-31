package com.smartcredit.service;

import com.smartcredit.entity.CreditApplication;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.Customer;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.enums.CardType;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Service
public class CardService {

    private static final Logger log = LoggerFactory.getLogger(CardService.class);

    public record CardDecision(boolean approved, CardType cardType, BigDecimal creditLimit) {
    }

    public record IssuedCardResult(
        CreditCard card,
        String maskedCardNumber,
        String demoCardNumber,
        String temporaryPin
    ) {
    }

    private final CreditCardRepository creditCardRepository;
    private final CredentialProtectionService credentialProtectionService;
    private final long tempPinExpiryMinutes;

    public CardService(
        CreditCardRepository creditCardRepository,
        CredentialProtectionService credentialProtectionService,
        @Value("${smartcredit.security.temp-pin-expiry-minutes:1440}") long tempPinExpiryMinutes
    ) {
        this.creditCardRepository = creditCardRepository;
        this.credentialProtectionService = credentialProtectionService;
        this.tempPinExpiryMinutes = tempPinExpiryMinutes;
    }

    /** Maps a known credit score to the agreed card type and limit, or DOCUMENTS_REQUIRED. */
    public CardDecision decideForScore(int score) {
        return switch (score) {
            case 500 -> new CardDecision(true, CardType.PLATINUM, new BigDecimal("40000.00"));
            case 300 -> new CardDecision(true, CardType.GOLD, new BigDecimal("20000.00"));
            case 150 -> new CardDecision(true, CardType.VISA, new BigDecimal("10000.00"));
            case 50 -> new CardDecision(false, null, null);
            default -> throw new IllegalStateException("Unexpected credit score: " + score);
        };
    }

    /** Generates and persists a unique synthetic card and temporary PIN for an approved application. */
    @Transactional
    public IssuedCardResult issueCard(Customer customer, CreditApplication application, CardDecision decision) {
        if (!decision.approved()) {
            throw new IllegalArgumentException("Cannot issue a card for a non-approved decision");
        }
        if (creditCardRepository.existsByApplicationId(application.getId())) {
            throw new IllegalStateException("A card has already been issued for application " + application.getId());
        }

        String rawCardNumber;
        String cardFingerprint;
        int attempts = 0;
        do {
            if (++attempts > 10) {
                throw new IllegalStateException("Unable to generate unique synthetic card number");
            }
            rawCardNumber = credentialProtectionService.generateSyntheticCardNumber();
            cardFingerprint = credentialProtectionService.computeFingerprint(rawCardNumber);
        } while (creditCardRepository.existsByCardNumberFingerprint(cardFingerprint));

        String temporaryPin = credentialProtectionService.generateTemporaryPin();
        String lastFour = rawCardNumber.substring(rawCardNumber.length() - 4);

        CreditCard card = new CreditCard();
        card.setApplication(application);
        card.setCustomer(customer);
        card.setCardNumberFingerprint(cardFingerprint);
        card.setLastFour(lastFour);
        card.setCardType(decision.cardType());
        card.setCreditLimit(decision.creditLimit());
        card.setPinVerifier(credentialProtectionService.hashPin(temporaryPin));
        card.setStatus(CardStatus.PENDING_PIN);
        card.setTemporaryPinExpiresAt(Instant.now().plus(tempPinExpiryMinutes, ChronoUnit.MINUTES));
        card.setFailedAttempts(0);
        card.setSetupTokenVersion(0L);

        CreditCard saved = creditCardRepository.save(card);
        log.info("Issued synthetic card cardId={} applicationId={} cardType={}",
            saved.getId(), application.getId(), decision.cardType());

        return new IssuedCardResult(
            saved,
            credentialProtectionService.maskCardNumber(rawCardNumber),
            rawCardNumber,
            temporaryPin
        );
    }
}
