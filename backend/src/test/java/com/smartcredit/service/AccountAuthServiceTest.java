package com.smartcredit.service;

import com.smartcredit.dto.request.AccountLoginRequest;
import com.smartcredit.dto.request.RegisterRequest;
import com.smartcredit.dto.response.AuthResponse;
import com.smartcredit.entity.CustomerAccount;
import com.smartcredit.exception.AccountLockedException;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.exception.DuplicateResourceException;
import com.smartcredit.repository.CustomerAccountRepository;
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
class AccountAuthServiceTest {

    @Mock
    private CustomerAccountRepository customerAccountRepository;

    private JwtService jwtService;
    private AccountAuthService accountAuthService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService("test-only-jwt-signing-secret-at-least-32-bytes-long-12345", 300, 900);
        accountAuthService = new AccountAuthService(customerAccountRepository, jwtService, 5, 15);
    }

    @Test
    void registersNewCustomerAccountWithBcryptHash() {
        when(customerAccountRepository.existsByEmailIgnoreCase("alex@example.test")).thenReturn(false);
        when(customerAccountRepository.save(any(CustomerAccount.class))).thenAnswer(inv -> {
            CustomerAccount acc = inv.getArgument(0);
            acc.setId(1L);
            return acc;
        });

        AuthResponse response = accountAuthService.register(
            new RegisterRequest("Alex Mercer", "Alex@Example.test", "StrongPass123!")
        );

        assertEquals(JwtService.SCOPE_ACCOUNT_AUTH, response.scope());
        assertTrue(jwtService.parseAndValidateAccountToken(response.accessToken()).isPresent());
        verify(customerAccountRepository).save(argThat(acc ->
            acc.getEmail().equals("alex@example.test")
                && !acc.getPasswordHash().equals("StrongPass123!")
                && acc.getPasswordHash().startsWith("$2")
        ));
    }

    @Test
    void rejectsDuplicateEmailRegistration() {
        when(customerAccountRepository.existsByEmailIgnoreCase("alex@example.test")).thenReturn(true);

        assertThrows(
            DuplicateResourceException.class,
            () -> accountAuthService.register(new RegisterRequest("Alex", "alex@example.test", "StrongPass123!"))
        );
    }

    @Test
    void locksAccountAfterMaxFailedPasswordAttempts() {
        CustomerAccount account = new CustomerAccount();
        account.setId(2L);
        account.setEmail("alex@example.test");
        account.setPasswordHash("$2a$12$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ012345");
        account.setFailedAttempts(4);
        account.setTokenVersion(0L);

        when(customerAccountRepository.findByEmailIgnoreCase("alex@example.test"))
            .thenReturn(Optional.of(account));

        assertThrows(
            AccountLockedException.class,
            () -> accountAuthService.login(new AccountLoginRequest("alex@example.test", "wrong-pass"))
        );
        assertEquals(5, account.getFailedAttempts());
        assertNotNull(account.getLockedUntil());
    }

    @Test
    void rejectsUnknownEmailWithGenericError() {
        when(customerAccountRepository.findByEmailIgnoreCase("nobody@example.test"))
            .thenReturn(Optional.empty());

        assertThrows(
            AuthenticationFailedException.class,
            () -> accountAuthService.login(new AccountLoginRequest("nobody@example.test", "SomePass123!"))
        );
    }
}
