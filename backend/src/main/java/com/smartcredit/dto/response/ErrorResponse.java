package com.smartcredit.dto.response;

import java.util.Map;

public record ErrorResponse(
    int status,
    String code,
    String message,
    Map<String, String> fieldErrors,
    String correlationId
) {
    public ErrorResponse(int status, String code, String message, String correlationId) {
        this(status, code, message, null, correlationId);
    }
}
