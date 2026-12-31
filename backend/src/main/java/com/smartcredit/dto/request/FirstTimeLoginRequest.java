package com.smartcredit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record FirstTimeLoginRequest(
    @NotBlank(message = "Card number is required")
    @Pattern(regexp = "^[0-9\\s-]{12,24}$", message = "Enter a valid synthetic card number")
    String cardNumber,

    @NotBlank(message = "Temporary PIN is required")
    @Pattern(regexp = "^\\d{4}$", message = "Temporary PIN must be 4 numeric digits")
    String temporaryPin,

    @NotBlank(message = "Document number is required")
    @Size(min = 3, max = 50, message = "Document number must be 3 to 50 characters")
    String documentNumber
) {
}
