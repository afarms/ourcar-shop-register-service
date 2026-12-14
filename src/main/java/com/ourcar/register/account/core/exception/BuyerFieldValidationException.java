package com.ourcar.register.account.core.exception;

public final class BuyerFieldValidationException extends IllegalArgumentException {
    private final String field;

    public BuyerFieldValidationException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
