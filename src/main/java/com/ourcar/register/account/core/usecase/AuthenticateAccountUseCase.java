package com.ourcar.register.account.core.usecase;

import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.inputport.AuthenticateAccount;
import com.ourcar.register.account.core.valueobject.Email;

public final class AuthenticateAccountUseCase implements AuthenticateAccount {
    private final IdentityGateway identities;

    public AuthenticateAccountUseCase(IdentityGateway identities) {
        this.identities = identities;
    }

    @Override
    public IdentityGateway.Tokens signIn(String email, String password) {
        if (password == null || password.isBlank() || password.length() > 256) {
            throw new IdentityException(IdentityException.Kind.UNAUTHENTICATED);
        }
        Email normalized;
        try {
            normalized = new Email(email);
        } catch (IllegalArgumentException invalidEmail) {
            throw new IdentityException(IdentityException.Kind.UNAUTHENTICATED);
        }
        return identities.signIn(normalized, password);
    }
}
