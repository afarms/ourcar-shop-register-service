package com.ourcar.register.account.infrastructure.configuration;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocalJwtTest {
    @Test
    void localLoginIssuesJwtOnlyItsOwnKeyCanVerify() {
        //arrange
        var configuration = new SecurityConfiguration();
        var signingKey = configuration.localSigningKey();
        var accounts = mock(AccountGateway.class);
        var passwords = new Argon2PasswordHasher();
        var email = new Email("ana@example.com");
        when(accounts.findLocalCredentials(email)).thenReturn(Optional.of(new AccountGateway.LocalCredentials(
                UUID.randomUUID(), "local-sub", AccountRole.BUYER, passwords.hash("Example#123"))));
        var identity = configuration.localIdentity(accounts, passwords, signingKey);
        var decoder = configuration.localJwtDecoder(signingKey);
        var otherDecoder = configuration.localJwtDecoder(configuration.localSigningKey());

        //act
        var loginError = catchThrowable(() -> identity.signIn(email, "invalid"));
        var tokens = identity.signIn(email, "Example#123");
        var token = decoder.decode(tokens.accessToken());
        var decodingError = catchThrowable(() -> otherDecoder.decode(tokens.accessToken()));

        //assert
        assertThat(loginError).isInstanceOf(IdentityException.class);
        assertThat(token.getSubject()).isEqualTo("local-sub");
        assertThat(token.getClaimAsStringList("cognito:groups")).containsExactly("CUSTOMER");
        assertThat(decodingError).isInstanceOf(JwtException.class);
    }
}
