package com.smartcredit.dto.request;

import com.smartcredit.enums.DocumentType;
import com.smartcredit.enums.EmploymentType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ApplicationRequest(
    @NotBlank(message = "Full name is required")
    @Size(max = 120, message = "Full name must not exceed 120 characters")
    String fullName,

    @NotBlank(message = "Email is required")
    @Email(message = "Please enter a valid email address")
    @Size(max = 150, message = "Email must not exceed 150 characters")
    String email,

    @NotBlank(message = "Phone number is required")
    @Pattern(regexp = "^[0-9+\\-()\\s]{7,20}$", message = "Phone number must be 7 to 20 valid characters")
    String phone,

    @NotNull(message = "Employment type is required")
    EmploymentType employmentType,

    @Size(max = 120, message = "Employer name must not exceed 120 characters")
    String employerName,

    @NotNull(message = "Annual salary is required")
    @DecimalMin(value = "0.00", message = "Annual salary must be non-negative")
    @Digits(integer = 13, fraction = 2, message = "Annual salary must have at most 2 decimal places")
    BigDecimal annualSalary,

    @NotNull(message = "Existing credit card count is required")
    @Min(value = 0, message = "Existing card count must be non-negative")
    @Max(value = 100, message = "Existing card count must not exceed 100")
    Integer existingCardCount,

    @NotNull(message = "Document type is required")
    DocumentType documentType,

    @NotBlank(message = "Document number is required")
    @Size(min = 3, max = 50, message = "Document number must be 3 to 50 characters")
    String documentNumber,

    @NotBlank(message = "Submission key is required")
    @Size(max = 64, message = "Submission key must not exceed 64 characters")
    String submissionKey
) {
}
