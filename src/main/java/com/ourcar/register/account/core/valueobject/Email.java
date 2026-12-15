package com.ourcar.register.account.core.valueobject;

import java.util.Locale;
import java.util.regex.Pattern;

public record Email(String value) {

    private static final int MAX_LENGTH = 254;
    private static final Pattern FORMAT = Pattern.compile(
            "[a-z0-9_!#$%&'*+/=?^`{|}~-]++(?:\\.[a-z0-9_!#$%&'*+/=?^`{|}~-]++)*+"
                    + "@[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?+"
                    + "(?:\\.[a-z0-9](?:[a-z0-9-]{0,61}[a-z0-9])?+)++");

    @Override
    public String toString() {
        return "Email[REDACTED]";
    }

    public Email {
        if (value == null) {
            throw new IllegalArgumentException("E-mail é obrigatório.");
        }

        value = value.strip().toLowerCase(Locale.ROOT);
        if (value.length() > MAX_LENGTH || value.indexOf('@') > 64 || !FORMAT.matcher(value).matches()) {
            throw new IllegalArgumentException("E-mail inválido.");
        }
    }
}
