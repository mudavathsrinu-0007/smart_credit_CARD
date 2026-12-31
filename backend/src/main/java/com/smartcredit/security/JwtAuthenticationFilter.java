package com.smartcredit.security;

import com.smartcredit.entity.CreditCard;
import com.smartcredit.entity.CustomerAccount;
import com.smartcredit.enums.CardStatus;
import com.smartcredit.repository.CreditCardRepository;
import com.smartcredit.repository.CustomerAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";
    private final JwtService jwtService;
    private final CreditCardRepository creditCardRepository;
    private final CustomerAccountRepository customerAccountRepository;

    public JwtAuthenticationFilter(
        JwtService jwtService,
        CreditCardRepository creditCardRepository,
        CustomerAccountRepository customerAccountRepository
    ) {
        this.jwtService = jwtService;
        this.creditCardRepository = creditCardRepository;
        this.customerAccountRepository = customerAccountRepository;
    }

    @Override
    protected void doFilterInternal(
        HttpServletRequest request,
        HttpServletResponse response,
        FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (authHeader == null || !authHeader.startsWith(BEARER_PREFIX)) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(BEARER_PREFIX.length()).trim();

        if (SecurityContextHolder.getContext().getAuthentication() == null) {
            Optional<SetupTokenPrincipal> setupPrincipal = jwtService.parseAndValidateSetupToken(token);
            if (setupPrincipal.isPresent()) {
                authenticateSetupToken(setupPrincipal.get(), request);
            } else {
                Optional<CustomerTokenPrincipal> customerPrincipal = jwtService.parseAndValidateCustomerToken(token);
                if (customerPrincipal.isPresent()) {
                    authenticateCustomerToken(customerPrincipal.get(), request);
                } else {
                    jwtService.parseAndValidateAccountToken(token)
                        .ifPresent(principal -> authenticateAccountToken(principal, request));
                }
            }
        }

        filterChain.doFilter(request, response);
    }

    private void authenticateSetupToken(SetupTokenPrincipal principal, HttpServletRequest request) {
        Optional<CreditCard> cardOpt = creditCardRepository.findById(principal.cardId());
        if (cardOpt.isEmpty()) {
            return;
        }
        CreditCard card = cardOpt.get();
        // Verify token version and PENDING_PIN status against DB to prevent replay after PIN change or logout.
        boolean validState = card.getStatus() == CardStatus.PENDING_PIN
            && principal.tokenVersion().equals(card.getSetupTokenVersion());
        if (validState) {
            setAuthentication(principal, "SCOPE_" + JwtService.SCOPE_PIN_SETUP, request);
        }
    }

    private void authenticateCustomerToken(CustomerTokenPrincipal principal, HttpServletRequest request) {
        Optional<CreditCard> cardOpt = creditCardRepository.findById(principal.cardId());
        if (cardOpt.isEmpty()) {
            return;
        }
        CreditCard card = cardOpt.get();
        // Verify card is ACTIVE, belongs to the token's customer, and token version matches.
        boolean validState = card.getStatus() == CardStatus.ACTIVE
            && card.getCustomer().getId().equals(principal.customerId())
            && principal.tokenVersion().equals(card.getCustomerTokenVersion());
        if (validState) {
            setAuthentication(principal, "SCOPE_" + JwtService.SCOPE_CUSTOMER_AUTH, request);
        }
    }

    private void authenticateAccountToken(AccountTokenPrincipal principal, HttpServletRequest request) {
        Optional<CustomerAccount> accountOpt = customerAccountRepository.findById(principal.accountId());
        if (accountOpt.isEmpty()) {
            return;
        }
        CustomerAccount account = accountOpt.get();
        if (principal.tokenVersion().equals(account.getTokenVersion())) {
            setAuthentication(principal, "SCOPE_" + JwtService.SCOPE_ACCOUNT_AUTH, request);
        }
    }

    private void setAuthentication(Object principal, String authority, HttpServletRequest request) {
        var auth = new UsernamePasswordAuthenticationToken(
            principal,
            null,
            List.of(new SimpleGrantedAuthority(authority))
        );
        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(auth);
    }
}
