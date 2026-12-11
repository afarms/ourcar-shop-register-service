package com.ourcar.register.account.core.exception;

public final class IdentityException extends RuntimeException {
    public enum Kind { INVALID_REQUEST, UNAUTHENTICATED, CONFIRMATION_REQUIRED, CHALLENGE_REQUIRED, THROTTLED, UNAVAILABLE }
    private final Kind kind;

    public IdentityException(Kind kind) {
        super(kind.name());
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }
}
