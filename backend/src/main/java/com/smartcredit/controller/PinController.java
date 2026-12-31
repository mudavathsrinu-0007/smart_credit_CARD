package com.smartcredit.controller;

import com.smartcredit.dto.request.ChangePinRequest;
import com.smartcredit.security.SetupTokenPrincipal;
import com.smartcredit.service.PinService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/cards")
public class PinController {

    private final PinService pinService;

    public PinController(PinService pinService) {
        this.pinService = pinService;
    }

    @PostMapping("/change-pin")
    public ResponseEntity<Void> changePin(
        @AuthenticationPrincipal SetupTokenPrincipal principal,
        @Valid @RequestBody ChangePinRequest request
    ) {
        pinService.changePin(principal, request);
        return ResponseEntity.noContent().build();
    }
}
