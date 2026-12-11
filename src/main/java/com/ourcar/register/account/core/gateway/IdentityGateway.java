package com.ourcar.register.account.core.gateway;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.valueobject.Email;

public interface IdentityGateway {
    Registration signUp(Account buyer, String password);
    void confirm(Account buyer, String code);
    Tokens signIn(Email email, String password);

    record Registration(String subject, String passwordHash) {
        @Override
        public String toString() {
            return "Registration[REDACTED]";
        }
    }

    record Tokens(String accessToken, String idToken, String refreshToken, int expiresIn, String tokenType) {
        @Override
        public String toString() {
            return "Tokens[REDACTED]";
        }
    }
}
