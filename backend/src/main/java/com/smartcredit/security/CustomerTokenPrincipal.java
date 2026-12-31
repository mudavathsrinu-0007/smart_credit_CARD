package com.smartcredit.security;

public record CustomerTokenPrincipal(Long customerId, Long cardId, Long tokenVersion) {
}
