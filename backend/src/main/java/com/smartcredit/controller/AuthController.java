package com.smartcredit.controller;

import com.smartcredit.dto.request.AccountLoginRequest;
import com.smartcredit.dto.request.CustomerLoginRequest;
import com.smartcredit.dto.request.FirstTimeLoginRequest;
import com.smartcredit.dto.request.RegisterRequest;
import com.smartcredit.dto.response.AuthResponse;
import com.smartcredit.security.AccountTokenPrincipal;
import com.smartcredit.security.CustomerTokenPrincipal;
import com.smartcredit.security.SetupTokenPrincipal;
import com.smartcredit.service.AccountAuthService;
import com.smartcredit.service.CustomerAuthService;
import com.smartcredit.service.FirstTimeLoginService;
import com.smartcredit.service.PinService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final FirstTimeLoginService firstTimeLoginService;
    private final CustomerAuthService customerAuthService;
    private final AccountAuthService accountAuthService;
    private final PinService pinService;

    public AuthController(
        FirstTimeLoginService firstTimeLoginService,
        CustomerAuthService customerAuthService,
        AccountAuthService accountAuthService,
        PinService pinService
    ) {
        this.firstTimeLoginService = firstTimeLoginService;
        this.customerAuthService = customerAuthService;
        this.accountAuthService = accountAuthService;
        this.pinService = pinService;
    }

    @PostMapping("/first-time-login")
    public ResponseEntity<AuthResponse> firstTimeLogin(@Valid @RequestBody FirstTimeLoginRequest request) {
        AuthResponse response = firstTimeLoginService.verifyAndIssueSetupToken(request);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(response);
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> customerLogin(@Valid @RequestBody CustomerLoginRequest request) {
        AuthResponse response = customerAuthService.login(request);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(response);
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = accountAuthService.register(request);
        return ResponseEntity.status(HttpStatus.CREATED)
            .cacheControl(CacheControl.noStore())
            .body(response);
    }

    @PostMapping("/account-login")
    public ResponseEntity<AuthResponse> accountLogin(@Valid @RequestBody AccountLoginRequest request) {
        AuthResponse response = accountAuthService.login(request);
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(response);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(Authentication authentication) {
        if (authentication != null) {
            Object principal = authentication.getPrincipal();
            if (principal instanceof SetupTokenPrincipal setupPrincipal) {
                pinService.invalidateSetupSession(setupPrincipal);
            } else if (principal instanceof CustomerTokenPrincipal customerPrincipal) {
                customerAuthService.logoutCustomer(customerPrincipal);
            } else if (principal instanceof AccountTokenPrincipal accountPrincipal) {
                accountAuthService.logoutAccount(accountPrincipal);
            }
        }
        return ResponseEntity.noContent().build();
    }
}
