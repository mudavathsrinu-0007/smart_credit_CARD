package com.smartcredit.service;

import com.smartcredit.dto.request.AccountLoginRequest;
import com.smartcredit.dto.request.RegisterRequest;
import com.smartcredit.dto.response.AuthResponse;
import com.smartcredit.entity.CustomerAccount;
import com.smartcredit.exception.AccountLockedException;
import com.smartcredit.exception.AuthenticationFailedException;
import com.smartcredit.exception.DuplicateResourceException;
import com.smartcredit.repository.CustomerAccountRepository;
import com.smartcredit.security.AccountTokenPrincipal;
import com.smartcredit.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

@Service
public class AccountAuthService {

    private static final Logger log = LoggerFactory.getLogger(AccountAuthService.class);
    private static final String GENERIC_LOGIN_ERROR = "Invalid email or password.";

    private final CustomerAccountRepository customerAccountRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder(12);
    private final int maxLoginAttempts;
    private final long lockDurationMinutes;

    public AccountAuthService(
        CustomerAccountRepository customerAccountRepository,
        JwtService jwtService,
        @Value("${smartcredit.security.max-login-attempts:5}") int maxLoginAttempts,
        @Value("${smartcredit.security.lock-duration-minutes:15}") long lockDurationMinutes
    ) {
        this.customerAccountRepository = customerAccountRepository;
        this.jwtService = jwtService;
        this.maxLoginAttempts = maxLoginAttempts;
        this.lockDurationMinutes = lockDurationMinutes;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (customerAccountRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException(
                "EMAIL_ALREADY_REGISTERED",
                "An account with this email already exists."
            );
        }

        CustomerAccount account = new CustomerAccount();
        account.setFullName(request.fullName().trim());
        account.setEmail(normalizedEmail);
        account.setPasswordHash(passwordEncoder.encode(request.password()));
        account.setFailedAttempts(0);
        account.setTokenVersion(0L);

        CustomerAccount saved = customerAccountRepository.save(account);
        log.info("Registered customer accountId={}", saved.getId());

        String token = jwtService.issueAccountToken(saved);
        return new AuthResponse(token, jwtService.getCustomerExpirationSeconds(), JwtService.SCOPE_ACCOUNT_AUTH);
    }

    @Transactional(noRollbackFor = {AuthenticationFailedException.class, AccountLockedException.class})
    public AuthResponse login(AccountLoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        CustomerAccount account = customerAccountRepository.findByEmailIgnoreCase(normalizedEmail)
            .orElseThrow(() -> new AuthenticationFailedException(GENERIC_LOGIN_ERROR));

        Instant now = Instant.now();
        if (account.getLockedUntil() != null && account.getLockedUntil().isAfter(now)) {
            log.warn("Blocked account login for locked accountId={}", account.getId());
            throw new AccountLockedException("Too many failed login attempts. Please try again later.");
        }

        if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
            recordFailedAttempt(account, now);
        }

        account.setFailedAttempts(0);
        account.setLockedUntil(null);
        customerAccountRepository.save(account);

        String token = jwtService.issueAccountToken(account);
        log.info("Issued ACCOUNT_AUTH token for accountId={}", account.getId());
        return new AuthResponse(token, jwtService.getCustomerExpirationSeconds(), JwtService.SCOPE_ACCOUNT_AUTH);
    }

    @Transactional
    public void logoutAccount(AccountTokenPrincipal principal) {
        customerAccountRepository.findById(principal.accountId()).ifPresent(account -> {
            if (principal.tokenVersion().equals(account.getTokenVersion())) {
                account.setTokenVersion(account.getTokenVersion() + 1);
                customerAccountRepository.save(account);
                log.info("Invalidated account session for accountId={}", account.getId());
            }
        });
    }

    private void recordFailedAttempt(CustomerAccount account, Instant now) {
        int attempts = account.getFailedAttempts() + 1;
        account.setFailedAttempts(attempts);
        if (attempts >= maxLoginAttempts) {
            account.setLockedUntil(now.plus(lockDurationMinutes, ChronoUnit.MINUTES));
            customerAccountRepository.save(account);
            log.warn("Locked accountId={} after {} failed login attempts", account.getId(), attempts);
            throw new AccountLockedException("Too many failed login attempts. Please try again later.");
        }
        customerAccountRepository.save(account);
        log.warn("Failed account login attempt={} for accountId={}", attempts, account.getId());
        throw new AuthenticationFailedException(GENERIC_LOGIN_ERROR);
    }
}
