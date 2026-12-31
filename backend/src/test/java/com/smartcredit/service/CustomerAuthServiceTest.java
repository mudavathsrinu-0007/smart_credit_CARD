package com.smartcredit.service;

import com.smartcredit.dto.request.CustomerLoginRequest;
import com.smartcredit.dto.response.AuthResponse;
import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.Customer;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.exception.AccountLockedException;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.security.CredentialProtectionService;
import com.smartcredit.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomerAuthServiceTest {

    @Mock
    private CreditCardRepository creditCardRepository;

    private CredentialProtectionService credentialProtectionService;
    private JwtService jwtService;
    private CustomerAuthService customerAuthService;

    @BeforeEach
    void setUp() {
        credentialProtectionService = new CredentialProtectionService("test-pepper", "test-lookup-key");
        jwtService = new JwtService("test-only-jwt-signing-secret-at-least-32-bytes-long-12345", 300, 900);
        customerAuthService = new CustomerAuthService(
            creditCardRepository,
            credentialProtectionService,
            jwtService,
            5,
            15
        );
    }

    @Test
    void rejectsPendingPinCardForRegularLogin() {
        CreditCard card = createCard(CardStatus.PENDING_PIN, "4321");
        when(creditCardRepository.findByCardNumberFingerprint(any())).thenReturn(Optional.of(card));

        assertThrows(
            AuthenticationFailedException.class,
            () -> customerAuthService.login(new CustomerLoginRequest("4999000000001234", "4321"))
        );
    }

    @Test
    void locksCardAfterMaxFailedAttempts() {
        CreditCard card = createCard(CardStatus.ACTIVE, "4321");
        card.setFailedAttempts(4);
        when(creditCardRepository.findByCardNumberFingerprint(any())).thenReturn(Optional.of(card));

        assertThrows(
            AccountLockedException.class,
            () -> customerAuthService.login(new CustomerLoginRequest("4999000000001234", "9999"))
        );
        assertEquals(5, card.getFailedAttempts());
        assertNotNull(card.getLockedUntil());
        verify(creditCardRepository).save(card);
    }

    @Test
    void issuesCustomerAuthTokenForActiveCardWithValidPin() {
        CreditCard card = createCard(CardStatus.ACTIVE, "4321");
        card.setFailedAttempts(2);
        when(creditCardRepository.findByCardNumberFingerprint(any())).thenReturn(Optional.of(card));

        AuthResponse response = customerAuthService.login(new CustomerLoginRequest("4999000000001234", "4321"));

        assertEquals(JwtService.SCOPE_CUSTOMER_AUTH, response.scope());
        assertEquals(900, response.expiresIn());
        assertEquals(0, card.getFailedAttempts());
        assertNull(card.getLockedUntil());
        assertTrue(jwtService.parseAndValidateCustomerToken(response.accessToken()).isPresent());
        assertTrue(jwtService.parseAndValidateSetupToken(response.accessToken()).isEmpty());
    }

    private CreditCard createCard(CardStatus status, String pin) {
        Customer customer = new Customer();
        customer.setId(10L);
        CreditCard card = new CreditCard();
        card.setId(20L);
        card.setCustomer(customer);
        card.setStatus(status);
        card.setPinVerifier(credentialProtectionService.hashPin(pin));
        card.setFailedAttempts(0);
        card.setCustomerTokenVersion(0L);
        return card;
    }
}
