package com.smartcredit.service;

import com.smartcredit.entity.CreditApplication;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.Customer;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.enums.CardType;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CardServiceTest {

    @Mock
    private CreditCardRepository creditCardRepository;

    private CredentialProtectionService credentialProtectionService;
    private CardService cardService;

    @BeforeEach
    void setUp() {
        credentialProtectionService = new CredentialProtectionService("test-pepper", "test-lookup-key");
        cardService = new CardService(creditCardRepository, credentialProtectionService, 60);
    }

    @Test
    void mapsKnownScoresCorrectly() {
        var platinum = cardService.decideForScore(500);
        assertTrue(platinum.approved());
        assertEquals(CardType.PLATINUM, platinum.cardType());
        assertEquals(new BigDecimal("40000.00"), platinum.creditLimit());

        var gold = cardService.decideForScore(300);
        assertTrue(gold.approved());
        assertEquals(CardType.GOLD, gold.cardType());
        assertEquals(new BigDecimal("20000.00"), gold.creditLimit());

        var visa = cardService.decideForScore(150);
        assertTrue(visa.approved());
        assertEquals(CardType.VISA, visa.cardType());
        assertEquals(new BigDecimal("10000.00"), visa.creditLimit());

        var docs = cardService.decideForScore(50);
        assertFalse(docs.approved());
        assertNull(docs.cardType());
        assertNull(docs.creditLimit());
    }

    @Test
    void throwsControlledErrorOnUnexpectedScore() {
        assertThrows(IllegalStateException.class, () -> cardService.decideForScore(999));
    }

    @Test
    void issuesUniqueSyntheticCardWithHashedPin() {
        Customer customer = new Customer();
        customer.setId(1L);
        CreditApplication app = new CreditApplication();
        app.setId(10L);

        when(creditCardRepository.existsByApplicationId(10L)).thenReturn(false);
        when(creditCardRepository.existsByCardNumberFingerprint(anyString())).thenReturn(false);
        when(creditCardRepository.save(any(CreditCard.class))).thenAnswer(inv -> {
            CreditCard c = inv.getArgument(0);
            c.setId(100L);
            return c;
        });

        var result = cardService.issueCard(customer, app, cardService.decideForScore(500));

        assertNotNull(result.demoCardNumber());
        assertTrue(result.demoCardNumber().startsWith("4999"));
        assertEquals(16, result.demoCardNumber().length());
        assertTrue(result.temporaryPin().matches("^\\d{4}$"));
        assertEquals(CardStatus.PENDING_PIN, result.card().getStatus());
        assertNotEquals(result.temporaryPin(), result.card().getPinVerifier());
        assertTrue(credentialProtectionService.verifyPin(result.temporaryPin(), result.card().getPinVerifier()));
    }
}
