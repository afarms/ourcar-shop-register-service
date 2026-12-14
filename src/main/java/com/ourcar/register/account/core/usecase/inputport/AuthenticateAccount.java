package com.ourcar.register.account.core.usecase.inputport;

import com.ourcar.register.account.core.gateway.IdentityGateway.Tokens;

public interface AuthenticateAccount {
    Tokens signIn(String email, String password);
}
