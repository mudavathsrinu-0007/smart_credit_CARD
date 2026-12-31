package com.smartcredit.service;

import com.smartcredit.dto.request.ChangePinRequest;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.Customer;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.exception.InvalidPinException;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.SetupTokenPrincipal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PinServiceTest {

    @Mock
    private CreditCardRepository creditCardRepository;

    @Mock
    private AuditService auditService;

    private CredentialProtectionService credentialProtectionService;
    private PinService pinService;

    @BeforeEach
    void setUp() {
        credentialProtectionService = new CredentialProtectionService("test-pepper", "test-lookup-key");
        pinService = new PinService(creditCardRepository, credentialProtectionService, auditService);
    }

    @Test
    void rejectsMismatchedConfirmationPin() {
        var principal = new SetupTokenPrincipal(1L, 0L);
        var request = new ChangePinRequest("1234", "5678");

        InvalidPinException ex = assertThrows(InvalidPinException.class, () -> pinService.changePin(principal, request));
        assertEquals("PIN_MISMATCH", ex.getCode());
        verifyNoInteractions(creditCardRepository, auditService);
    }

    @Test
    void rejectsUnchangedTemporaryPin() {
        CreditCard card = pendingCard("1234");
        when(creditCardRepository.findWithLockById(1L)).thenReturn(Optional.of(card));

        InvalidPinException ex = assertThrows(
            InvalidPinException.class,
            () -> pinService.changePin(new SetupTokenPrincipal(1L, 0L), new ChangePinRequest("1234", "1234"))
        );
        assertEquals("PIN_UNCHANGED", ex.getCode());
        verify(auditService, never()).recordAction(any(), any(), any());
    }

    @Test
    void rejectsReplayedTokenVersion() {
        CreditCard card = pendingCard("1234");
        card.setSetupTokenVersion(1L);
        when(creditCardRepository.findWithLockById(1L)).thenReturn(Optional.of(card));

        assertThrows(
            AuthenticationFailedException.class,
            () -> pinService.changePin(new SetupTokenPrincipal(1L, 0L), new ChangePinRequest("4321", "4321"))
        );
    }

    @Test
    void activatesCardUpdatesPinIncrementsVersionAndAudits() {
        CreditCard card = pendingCard("1234");
        when(creditCardRepository.findWithLockById(1L)).thenReturn(Optional.of(card));

        pinService.changePin(new SetupTokenPrincipal(1L, 0L), new ChangePinRequest("4321", "4321"));

        assertEquals(CardStatus.ACTIVE, card.getStatus());
        assertEquals(1L, card.getSetupTokenVersion());
        assertNotNull(card.getActivatedAt());
        assertNull(card.getTemporaryPinExpiresAt());
        assertTrue(credentialProtectionService.verifyPin("4321", card.getPinVerifier()));
        verify(creditCardRepository).save(card);
        verify(auditService).recordAction(card.getCustomer(), card, "PIN_CHANGED");
    }

    private CreditCard pendingCard(String tempPin) {
        Customer customer = new Customer();
        customer.setId(5L);
        CreditCard card = new CreditCard();
        card.setId(1L);
        card.setCustomer(customer);
        card.setStatus(CardStatus.PENDING_PIN);
        card.setSetupTokenVersion(0L);
        card.setPinVerifier(credentialProtectionService.hashPin(tempPin));
        return card;
    }
}
