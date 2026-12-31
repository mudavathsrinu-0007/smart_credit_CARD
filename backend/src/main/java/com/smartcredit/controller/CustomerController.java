package com.smartcredit.controller;

import com.smartcredit.dto.response.CustomerCardSummary;
import com.smartcredit.dto.response.CustomerProfileResponse;
import com.smartcredit.security.AccountTokenPrincipal;
import com.smartcredit.security.CustomerTokenPrincipal;
import com.smartcredit.service.CustomerProfileService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class CustomerController {

    private final CustomerProfileService customerProfileService;

    public CustomerController(CustomerProfileService customerProfileService) {
        this.customerProfileService = customerProfileService;
    }

    @GetMapping("/customers/me")
    public ResponseEntity<CustomerProfileResponse> getMyProfile(Authentication authentication) {
        CustomerProfileResponse profile;
        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomerTokenPrincipal customerPrincipal) {
            profile = customerProfileService.getProfile(customerPrincipal);
        } else if (principal instanceof AccountTokenPrincipal accountPrincipal) {
            profile = customerProfileService.getProfileForAccount(accountPrincipal);
        } else {
            throw new AccessDeniedException("Unsupported authentication principal");
        }
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(profile);
    }

    @GetMapping("/cards/me")
    public ResponseEntity<List<CustomerCardSummary>> getMyCards(Authentication authentication) {
        List<CustomerCardSummary> cards;
        Object principal = authentication.getPrincipal();
        if (principal instanceof CustomerTokenPrincipal customerPrincipal) {
            cards = customerProfileService.getMyCards(customerPrincipal);
        } else if (principal instanceof AccountTokenPrincipal accountPrincipal) {
            cards = customerProfileService.getMyCardsForAccount(accountPrincipal);
        } else {
            throw new AccessDeniedException("Unsupported authentication principal");
        }
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(cards);
    }
}
