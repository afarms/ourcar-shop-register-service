package com.ourcar.register.account.core.usecase;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.inputport.AuthenticateAccount;
import com.ourcar.register.account.core.valueobject.Email;

public final class AuthenticateAccountUseCase implements AuthenticateAccount {
    private final AccountGateway accounts;
    private final IdentityGateway identities;

    public AuthenticateAccountUseCase(AccountGateway accounts, IdentityGateway identities) {
        this.accounts = accounts;
        this.identities = identities;
    }

    @Override
    public void confirm(String email, String code) {
        if (code == null || !code.matches("[0-9]{6}|[A-Za-z0-9_-]{43}")) {
            throw new IdentityException(IdentityException.Kind.INVALID_REQUEST);
        }
        var buyer = accounts.findByEmail(new Email(email))
                .filter(account -> account.role() == AccountRole.BUYER && account.subject() != null)
                .orElseThrow(() -> new IdentityException(IdentityException.Kind.INVALID_REQUEST));
        if (!accounts.isEmailVerified(buyer.id())) {
            identities.confirm(buyer, code);
            accounts.markEmailVerified(buyer.id());
        }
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
