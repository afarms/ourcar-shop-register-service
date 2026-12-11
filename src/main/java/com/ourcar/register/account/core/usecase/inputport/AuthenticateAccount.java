package com.ourcar.register.account.core.usecase.inputport;

import com.ourcar.register.account.core.gateway.IdentityGateway.Tokens;

public interface AuthenticateAccount {
    void confirm(String email, String code);
    Tokens signIn(String email, String password);
}
