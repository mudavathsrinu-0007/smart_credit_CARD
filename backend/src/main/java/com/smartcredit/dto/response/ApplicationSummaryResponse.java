package com.smartcredit.dto.response;

import com.smartcredit.enums.ApplicationStatus;
import java.time.Instant;

public record ApplicationSummaryResponse(
    Long applicationId,
    ApplicationStatus status,
    Instant createdAt,
    Instant decisionAt
) {
}
