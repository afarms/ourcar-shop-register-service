package com.ourcar.register.account.core.entity;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.valueobject.Document;
import com.ourcar.register.account.core.valueobject.Email;

import java.util.UUID;

public record Account(UUID id, String name, Email email, Document document, AccountRole role) {

    public Account {
        if (name == null || name.isBlank() || name.strip().length() > 100) {
            throw new IllegalArgumentException("Nome deve ter entre 1 e 100 caracteres.");
        }
        name = name.strip();
    }
}
