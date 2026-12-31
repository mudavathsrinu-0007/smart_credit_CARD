package com.smartcredit.dto.response;

import com.smartcredit.enums.ApplicationStatus;
import com.smartcredit.enums.CardType;
import java.math.BigDecimal;

public record ApplicationResponse(
    Long applicationId,
    ApplicationStatus status,
    Integer creditScore,
    String cardholderName,
    CardType cardType,
    BigDecimal creditLimit,
    String maskedCardNumber,
    String demoCardNumber,
    String temporaryPin
) {
    public static ApplicationResponse documentsRequired(Long applicationId, Integer creditScore) {
        return new ApplicationResponse(
            applicationId,
            ApplicationStatus.DOCUMENTS_REQUIRED,
            creditScore,
            null,
            null,
            null,
            null,
            null,
            null
        );
    }
}
