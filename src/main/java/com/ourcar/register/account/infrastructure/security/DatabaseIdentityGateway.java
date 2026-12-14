package com.ourcar.register.account.infrastructure.security;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.inputport.RecoverAccount;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.core.valueobject.Password;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.services.ses.SesClient;
import software.amazon.awssdk.services.ses.model.Body;
import software.amazon.awssdk.services.ses.model.Content;
import software.amazon.awssdk.services.ses.model.Destination;
import software.amazon.awssdk.services.ses.model.Message;
import software.amazon.awssdk.services.ses.model.SendEmailRequest;
import software.amazon.awssdk.services.ses.model.SesException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;

public final class DatabaseIdentityGateway implements IdentityGateway, RecoverAccount {
    private static final Logger LOG = LoggerFactory.getLogger(DatabaseIdentityGateway.class);
    private static final int TOKEN_LIFETIME_SECONDS = 900;
    private static final SecureRandom RANDOM = new SecureRandom();
    private final AccountGateway accounts;
    private final Argon2PasswordHasher passwords;
    private final JwtEncoder encoder;
    private final JdbcTemplate jdbc;
    private final SesClient ses;
    private final TransactionTemplate transaction;
    private final String issuer;
    private final String audience;
    private final String keyId;
    private final String sender;
    private final String dummyHash;

    public DatabaseIdentityGateway(AccountGateway accounts, Argon2PasswordHasher passwords,
                                   JwtEncoder encoder, JdbcTemplate jdbc, SesClient ses, TransactionTemplate transaction,
                                   String issuer, String audience, String keyId, String sender) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.encoder = encoder;
        this.jdbc = jdbc;
        this.ses = ses;
        this.transaction = transaction;
        this.issuer = issuer;
        this.audience = audience;
        this.keyId = keyId;
        this.sender = sender;
        this.dummyHash = passwords.hash(newConfirmationCode());
    }

    @Override
    public Registration signUp(Account buyer, String password) {
        Password.validateProduction(password);
        var hash = passwords.hash(password);
        issueChallenge(buyer, Challenge.CONFIRM);
        return new Registration(buyer.id().toString(), hash);
    }

    @Override
    public void resendConfirmation(String email) {
        requestChallenge(email, Challenge.CONFIRM, false);
    }

    @Override
    public void requestPasswordReset(String email) {
        requestChallenge(email, Challenge.RESET, true);
    }

    private void requestChallenge(String email, Challenge purpose, boolean verified) {
        transaction.executeWithoutResult(status -> accounts.findByEmail(new Email(email))
                .filter(buyer -> buyer.role() == AccountRole.BUYER)
                .filter(buyer -> accounts.isEmailVerified(buyer.id()) == verified)
                .ifPresent(buyer -> issueChallenge(buyer, purpose)));
    }

    private void issueChallenge(Account buyer, Challenge purpose) {
        var code = newConfirmationCode();
        int issued = jdbc.update("""
                INSERT INTO account_email_confirmation (account_id, purpose, code_hash, expires_at)
                VALUES (?, ?, ?, CURRENT_TIMESTAMP + make_interval(mins => ?))
                ON CONFLICT (account_id, purpose) DO UPDATE
                SET code_hash = EXCLUDED.code_hash, expires_at = EXCLUDED.expires_at, sent_at = CURRENT_TIMESTAMP
                WHERE account_email_confirmation.sent_at <= CURRENT_TIMESTAMP - INTERVAL '60 seconds'
                """, buyer.id(), purpose.name(), digest(code), purpose.minutes);
        if (issued == 0) {
            return;
        }
        try {
            ses.sendEmail(SendEmailRequest.builder().source(sender)
                    .destination(Destination.builder().toAddresses(buyer.email().value()).build())
                    .message(Message.builder().subject(Content.builder().data(purpose.subject).build())
                            .body(Body.builder().text(Content.builder().charset("UTF-8")
                                    .data("Código OurCar válido por " + purpose.minutes + " minutos: " + code)
                                    .build()).build()).build()).build());
        } catch (SesException exception) {
            var details = exception.awsErrorDetails();
            LOG.warn("Falha no envio pelo SES: finalidade={}, statusHttp={}, codigoAws={}, requestId={}",
                    purpose, exception.statusCode(), details == null ? null : details.errorCode(), exception.requestId());
            throw new IdentityException(IdentityException.Kind.UNAVAILABLE);
        } catch (SdkException exception) {
            var cause = exception.getCause();
            LOG.warn("Falha no cliente SES: finalidade={}, excecao={}, causa={}",
                    purpose, exception.getClass().getSimpleName(),
                    cause == null ? null : cause.getClass().getSimpleName());
            throw new IdentityException(IdentityException.Kind.UNAVAILABLE);
        }
    }

    @Override
    public void confirm(Account buyer, String code) {
        int confirmed = jdbc.update("""
                WITH confirmation AS (
                    DELETE FROM account_email_confirmation
                    WHERE account_id = ? AND purpose = 'CONFIRM' AND code_hash = ? AND expires_at > CURRENT_TIMESTAMP
                    RETURNING account_id
                )
                UPDATE account SET email_verified = TRUE
                WHERE id IN (SELECT account_id FROM confirmation) AND role = 'BUYER'
                """, buyer.id(), digest(code));
        if (confirmed != 1 && !accounts.isEmailVerified(buyer.id())) {
            throw new IdentityException(IdentityException.Kind.INVALID_REQUEST);
        }
    }

    @Override
    public void resetPassword(String email, String code, String password) {
        if (code == null || !code.matches("[A-Za-z0-9_-]{43}")) {
            throw new IdentityException(IdentityException.Kind.INVALID_REQUEST);
        }
        Password.validateProduction(password);
        var buyer = accounts.findByEmail(new Email(email)).filter(account -> account.role() == AccountRole.BUYER)
                .orElseThrow(() -> new IdentityException(IdentityException.Kind.INVALID_REQUEST));
        var hash = passwords.hash(password);
        int reset = jdbc.update("""
                WITH confirmation AS (
                    DELETE FROM account_email_confirmation
                    WHERE account_id = ? AND purpose = 'RESET' AND code_hash = ? AND expires_at > CURRENT_TIMESTAMP
                    RETURNING account_id
                )
                UPDATE account SET password_hash = ?
                WHERE id IN (SELECT account_id FROM confirmation) AND role = 'BUYER' AND email_verified
                """, buyer.id(), digest(code), hash);
        if (reset != 1) {
            throw new IdentityException(IdentityException.Kind.INVALID_REQUEST);
        }
    }

    @Override
    public Tokens signIn(Email email, String password) {
        var credentials = accounts.findLocalCredentials(email).orElse(null);
        var hash = credentials == null || credentials.passwordHash() == null ? dummyHash : credentials.passwordHash();
        if (!passwords.matches(password, hash) || credentials == null || credentials.passwordHash() == null) {
            throw new IdentityException(IdentityException.Kind.UNAUTHENTICATED);
        }
        boolean buyer = credentials.role() == AccountRole.BUYER;
        if (buyer && !accounts.isEmailVerified(credentials.id())) {
            throw new IdentityException(IdentityException.Kind.CONFIRMATION_REQUIRED);
        }
        // The subject is stable for the lifetime of an account.
        var subject = credentials.subject() == null ? credentials.id().toString() : credentials.subject();
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(issuer).audience(List.of(audience))
                .subject(subject).issuedAt(now).expiresAt(now.plusSeconds(TOKEN_LIFETIME_SECONDS))
                .claim("token_use", "access").claim("client_id", audience)
                .claim("email", email.value()).claim("email_verified", buyer)
                .claim("roles", List.of(buyer ? "CUSTOMER" : "ADMIN")).build();
        var header = JwsHeader.with(SignatureAlgorithm.RS256).keyId(keyId).build();
        var token = encoder.encode(JwtEncoderParameters.from(header, claims));
        return new Tokens(token.getTokenValue(), null, null, TOKEN_LIFETIME_SECONDS, "Bearer");
    }

    private static String newConfirmationCode() {
        var bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String digest(String code) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(code.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 unavailable", exception);
        }
    }

    private enum Challenge {
        CONFIRM("Confirme sua conta OurCar", 1440),
        RESET("Redefina sua senha OurCar", 15);

        private final String subject;
        private final int minutes;

        Challenge(String subject, int minutes) {
            this.subject = subject;
            this.minutes = minutes;
        }
    }
}
