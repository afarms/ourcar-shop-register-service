package com.ourcar.register.account.core.exception;

public final class AccountConflictException extends RuntimeException {

    public AccountConflictException() {
        super("E-mail ou documento já cadastrado.");
    }
}
