package com.smartcredit.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record ChangePinRequest(
    @NotBlank(message = "New PIN is required")
    @Pattern(regexp = "^\\d{4}$", message = "New PIN must be exactly 4 numeric digits")
    String newPin,

    @NotBlank(message = "Confirm PIN is required")
    @Pattern(regexp = "^\\d{4}$", message = "Confirm PIN must be exactly 4 numeric digits")
    String confirmPin
) {
}
