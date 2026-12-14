package com.ourcar.register.account.infrastructure.security;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.core.valueobject.Password;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class LocalIdentityGateway implements IdentityGateway {
    public static final String ISSUER = "http://localhost/ourcar-register-local";
    public static final String CLIENT_ID = "ourcar-register-local";
    private static final int TOKEN_LIFETIME_SECONDS = 3600;

    private final AccountGateway accounts;
    private final Argon2PasswordHasher passwords;
    private final JwtEncoder encoder;
    private final String dummyHash;

    public LocalIdentityGateway(AccountGateway accounts, Argon2PasswordHasher passwords, JwtEncoder encoder) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.encoder = encoder;
        this.dummyHash = passwords.hash(UUID.randomUUID().toString());
    }

    @Override
    public Registration signUp(Account buyer, String password) {
        Password.validate(password);
        return new Registration(buyer.id().toString(), passwords.hash(password));
    }

    @Override
    public void confirm(Account buyer, String code) {
        // The local adapter confirms immediately and does not send email.
    }

    @Override
    public Tokens signIn(Email email, String password) {
        var credentials = accounts.findLocalCredentials(email).orElse(null);
        String hash = credentials == null || credentials.passwordHash() == null ? dummyHash : credentials.passwordHash();
        if (!passwords.matches(password, hash) || credentials == null || credentials.passwordHash() == null) {
            throw new IdentityException(IdentityException.Kind.UNAUTHENTICATED);
        }
        String subject = credentials.subject();
        if (subject == null) {
            subject = credentials.id().toString();
            if (credentials.role() == AccountRole.BUYER) {
                accounts.linkIdentity(credentials.id(), subject, credentials.passwordHash());
            }
        }
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(ISSUER).audience(List.of(CLIENT_ID)).subject(subject).issuedAt(now)
                .expiresAt(now.plusSeconds(TOKEN_LIFETIME_SECONDS))
                .claim("token_use", "access").claim("client_id", CLIENT_ID)
                .claim("email", email.value()).claim("email_verified", credentials.role() == AccountRole.BUYER)
                .claim("roles", List.of(credentials.role() == AccountRole.ADMIN ? "ADMIN" : "CUSTOMER"))
                .build();
        var token = encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims));
        return new Tokens(token.getTokenValue(), null, null, TOKEN_LIFETIME_SECONDS, "Bearer");
    }
}
