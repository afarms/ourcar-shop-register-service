package com.ourcar.register.account.core.entity;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.Document;
import com.ourcar.register.account.core.valueobject.Email;

import java.util.UUID;

public record Account(UUID id, String name, Email email, Document document, AccountRole role,
                      String subject, BuyerProfile profile) {
    public Account(UUID id, String name, Email email, Document document, AccountRole role) {
        this(id, name, email, document, role, null, null);
    }

    public Account {
        if (name == null || name.isBlank() || name.strip().length() > 100
                || name.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Nome inválido.");
        }
        name = name.strip();
    }

    @Override
    public String toString() {
        return "Account[id=" + id + ", role=" + role + ", personalData=REDACTED]";
    }
}
