package com.smartcredit.controller;

import com.smartcredit.dto.request.ApplicationRequest;
import com.smartcredit.dto.response.ApplicationResponse;
import com.smartcredit.dto.response.ApplicationSummaryResponse;
import com.smartcredit.security.AccountTokenPrincipal;
import com.smartcredit.service.ApplicationService;
import jakarta.validation.Valid;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/applications")
public class ApplicationController {

    private final ApplicationService applicationService;

    public ApplicationController(ApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @PostMapping
    public ResponseEntity<ApplicationResponse> submitApplication(
        @Valid @RequestBody ApplicationRequest request,
        Authentication authentication
    ) {
        AccountTokenPrincipal accountPrincipal = authentication != null
            && authentication.getPrincipal() instanceof AccountTokenPrincipal principal
            ? principal
            : null;
        ApplicationResponse response = applicationService.submitApplication(request, accountPrincipal);
        return ResponseEntity.status(HttpStatus.CREATED)
            .cacheControl(CacheControl.noStore())
            .body(response);
    }

    @GetMapping("/me")
    public ResponseEntity<List<ApplicationSummaryResponse>> getMyApplications(
        @AuthenticationPrincipal AccountTokenPrincipal principal
    ) {
        return ResponseEntity.ok()
            .cacheControl(CacheControl.noStore())
            .body(applicationService.getApplicationsForAccount(principal));
    }
}
