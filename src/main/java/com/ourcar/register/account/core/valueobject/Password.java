package com.ourcar.register.account.core.valueobject;

public final class Password {

    private Password() {
    }

    public static void validate(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Senha é obrigatória.");
        }
        int length = value.codePointCount(0, value.length());
        if (length < 6 || length > 20) {
            throw new IllegalArgumentException("Senha deve ter entre 6 e 20 caracteres.");
        }
    }
}
