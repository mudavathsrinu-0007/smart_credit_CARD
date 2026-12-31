package com.smartcredit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record CustomerLoginRequest(
    @NotBlank(message = "Card number is required")
    @Pattern(regexp = "^[0-9\\s-]{12,24}$", message = "Enter a valid synthetic card number")
    String cardNumber,

    @NotBlank(message = "PIN is required")
    @Pattern(regexp = "^\\d{4}$", message = "PIN must be 4 numeric digits")
    String pin
) {
}
