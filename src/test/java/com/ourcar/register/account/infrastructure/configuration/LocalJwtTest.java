package com.ourcar.register.account.infrastructure.configuration;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.security.oauth2.jwt.JwtException;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LocalJwtTest {
    @ParameterizedTest
    @EnumSource(AccountRole.class)
    void missingSubjectUsesAccountIdAndLinksOnlyBuyers(AccountRole role) {
        var config = new SecurityConfiguration();
        var key = config.localSigningKey();
        var accounts = mock(AccountGateway.class);
        var passwords = new Argon2PasswordHasher();
        var id = UUID.randomUUID();
        var email = new Email("account@example.com");
        var hash = passwords.hash("Example#123");
        when(accounts.findLocalCredentials(email)).thenReturn(Optional.of(
                new AccountGateway.LocalCredentials(id, null, role, hash)));

        var login = config.localIdentity(accounts, passwords, key).signIn(email, "Example#123");
        var jwt = config.localJwtDecoder(key).decode(login.accessToken());

        assertThat(jwt.getSubject()).isEqualTo(id.toString());
        if (role == AccountRole.BUYER) {
            assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
            verify(accounts).linkIdentity(id, id.toString(), hash);
        } else {
            assertThat(jwt.getClaimAsStringList("roles")).containsExactly("ADMIN");
            verify(accounts, never()).linkIdentity(id, id.toString(), hash);
        }
    }

    @Test
    void unknownAccountAndMissingHashReturnTheSameAuthenticationFailure() {
        var config = new SecurityConfiguration();
        var accounts = mock(AccountGateway.class);
        var identity = config.localIdentity(accounts, new Argon2PasswordHasher(), config.localSigningKey());
        var email = new Email("unknown@example.com");
        when(accounts.findLocalCredentials(email)).thenReturn(Optional.empty()).thenReturn(Optional.of(
                new AccountGateway.LocalCredentials(UUID.randomUUID(), null, AccountRole.BUYER, null)));

        for (int attempt = 0; attempt < 2; attempt++) {
            var error = org.junit.jupiter.api.Assertions.assertThrows(IdentityException.class,
                    () -> identity.signIn(email, "Example#123"));
            assertThat(error.kind()).isEqualTo(IdentityException.Kind.UNAUTHENTICATED);
        }
    }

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
        assertThat(token.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
        assertThat(decodingError).isInstanceOf(JwtException.class);
    }
}
