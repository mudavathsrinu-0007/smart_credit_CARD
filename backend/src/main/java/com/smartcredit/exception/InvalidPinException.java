package com.smartcredit.exception;

public class InvalidPinException extends RuntimeException {

    private final String code;

    public InvalidPinException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String getCode() {
        return code;
    }
}
