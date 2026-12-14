package com.ourcar.register.account.infrastructure.configuration;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import com.ourcar.register.account.infrastructure.security.RegisterSigningKey;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import software.amazon.awssdk.services.ses.SesClient;

import java.security.KeyPairGenerator;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ProductionIdentityTest {
    @Test
    void signsOnlyForConfirmedBuyersAndPreservesTheExistingSubject() throws Exception {
        //arrange
        var generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        var signingKey = RegisterSigningKey.fromPkcs8(Base64.getEncoder().encodeToString(
                generator.generateKeyPair().getPrivate().getEncoded()));
        var configuration = new SecurityConfiguration();
        var accounts = mock(AccountGateway.class);
        var passwords = new Argon2PasswordHasher();
        var id = UUID.randomUUID();
        var email = new Email("buyer@example.com");
        var password = "test-only-long-password";
        var issuer = "https://example.com/api/v1/auth";
        var audience = "ourcar-shop-api";
        when(accounts.findLocalCredentials(email)).thenReturn(Optional.of(new AccountGateway.LocalCredentials(
                id, "existing-sub", AccountRole.BUYER, passwords.hash(password))));
        when(accounts.isEmailVerified(id)).thenReturn(false, true);
        var gateway = configuration.productionIdentity(accounts, passwords, signingKey, mock(JdbcTemplate.class),
                mock(SesClient.class), mock(PlatformTransactionManager.class), issuer, audience, "sender@example.com");

        //act
        var denied = catchThrowable(() -> gateway.signIn(email, password));
        var tokens = gateway.signIn(email, password);
        var jwt = configuration.productionJwtDecoder(signingKey, issuer, audience).decode(tokens.accessToken());

        //assert
        assertThat(denied).isInstanceOfSatisfying(IdentityException.class,
                error -> assertThat(error.kind()).isEqualTo(IdentityException.Kind.CONFIRMATION_REQUIRED));
        assertThat(jwt.getSubject()).isEqualTo("existing-sub");
        assertThat(jwt.getClaimAsStringList("roles")).containsExactly("CUSTOMER");
        assertThat(jwt.getClaimAsBoolean("email_verified")).isTrue();
        assertThat(jwt.getHeaders().get("kid")).isEqualTo(signingKey.getKeyID());
        assertThat(signingKey.toPublicJWK().toJSONObject()).doesNotContainKeys("d", "p", "q");
        assertThat(tokens.refreshToken()).isNull();
    }
}
