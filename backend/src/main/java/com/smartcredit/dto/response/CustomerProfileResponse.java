package com.smartcredit.dto.response;

import com.smartcredit.enums.EmploymentType;
import java.util.List;

public record CustomerProfileResponse(
    String fullName,
    String email,
    String phone,
    EmploymentType employmentType,
    String employerName,
    Integer creditScore,
    List<CustomerCardSummary> cards
) {
}
