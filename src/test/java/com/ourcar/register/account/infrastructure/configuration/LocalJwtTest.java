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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class LocalJwtTest {
    @Test
    void localLoginIssuesJwtOnlyItsOwnKeyCanVerify() {
        var configuration = new SecurityConfiguration();
        var signingKey = configuration.localSigningKey();
        var accounts = mock(AccountGateway.class);
        var passwords = new Argon2PasswordHasher();
        var email = new Email("ana@example.com");
        when(accounts.findLocalCredentials(email)).thenReturn(Optional.of(new AccountGateway.LocalCredentials(
                UUID.randomUUID(), "local-sub", AccountRole.BUYER, passwords.hash("Example#123"))));
        var identity = configuration.localIdentity(accounts, passwords, signingKey);
        assertThatThrownBy(() -> identity.signIn(email, "invalid")).isInstanceOf(IdentityException.class);
        var tokens = identity.signIn(email, "Example#123");
        var token = configuration.localJwtDecoder(signingKey).decode(tokens.accessToken());
        assertThat(token.getSubject()).isEqualTo("local-sub");
        assertThat(token.getClaimAsStringList("cognito:groups")).containsExactly("CUSTOMER");
        var otherDecoder = configuration.localJwtDecoder(configuration.localSigningKey());
        assertThatThrownBy(() -> otherDecoder.decode(tokens.accessToken())).isInstanceOf(JwtException.class);
    }
}
