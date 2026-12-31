package com.smartcredit.dto.response;

import com.smartcredit.enums.CardStatus;
import com.smartcredit.enums.CardType;
import java.math.BigDecimal;
import java.time.Instant;

public record CustomerCardSummary(
    Long cardId,
    String cardholderName,
    String maskedCardNumber,
    CardType cardType,
    BigDecimal creditLimit,
    CardStatus status,
    Instant activatedAt
) {
}
