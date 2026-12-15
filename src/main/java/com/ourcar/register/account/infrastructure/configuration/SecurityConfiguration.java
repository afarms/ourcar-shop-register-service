package com.ourcar.register.account.infrastructure.configuration;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import com.ourcar.register.account.infrastructure.security.DatabaseIdentityGateway;
import com.ourcar.register.account.infrastructure.security.RegisterSigningKey;
import com.ourcar.register.account.infrastructure.security.LocalIdentityGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.secretsmanager.SecretsManagerClient;
import com.ourcar.register.account.infrastructure.security.ResetMailer;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Configuration
class SecurityConfiguration {
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    @Value("${register.local.jwt-secret:}")
    private String localSecret = "";
    @Bean
    SecurityFilterChain registerSecurity(HttpSecurity http) throws Exception {
        var jwt = new JwtAuthenticationConverter();
        var roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        jwt.setJwtGrantedAuthoritiesConverter(roles);
        var unauthorized = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);

        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers(HttpMethod.POST, "/api/v1/buyers", "/api/v1/auth/login").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/password-reset/request", "/api/v1/auth/password-reset/confirm").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/auth/.well-known/openid-configuration",
                                "/api/v1/auth/.well-known/jwks.json").permitAll()
                        .requestMatchers(HttpMethod.GET, "/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/docs/register/swagger-ui.html",
                                "/docs/register/swagger-ui/**", "/docs/register/v3/api-docs/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/buyers/*").hasAnyRole("CUSTOMER", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/v1/buyers/*").hasAnyRole("CUSTOMER", "ADMIN")
                        .requestMatchers(HttpMethod.GET, "/actuator/health/liveness", "/actuator/health/readiness").permitAll()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors.authenticationEntryPoint(unauthorized))
                .oauth2ResourceServer(server -> server.authenticationEntryPoint(unauthorized)
                        .jwt(configurer -> configurer.jwtAuthenticationConverter(jwt)))
                .build();
    }

    @Bean
    @Profile("prod")
    SecretsManagerClient smtpSecrets(@Value("${register.auth.region}") String region) {
        return SecretsManagerClient.builder().region(Region.of(region))
                .overrideConfiguration(config -> config.apiCallTimeout(Duration.ofSeconds(12))
                        .apiCallAttemptTimeout(Duration.ofSeconds(5)))
                .build();
    }

    @Bean
    @Profile("prod")
    RSAKey registerSigningKey(@Value("${register.auth.private-key}") String privateKey) {
        return RegisterSigningKey.fromPkcs8(privateKey);
    }

    @Bean
    @Profile("prod")
    DatabaseIdentityGateway productionIdentity(AccountGateway accounts, Argon2PasswordHasher passwords, RSAKey key,
                                       JdbcTemplate jdbc, ResetMailer mailer, PlatformTransactionManager transactions,
                                       @Value("${register.auth.issuer}") String issuer,
                                       @Value("${register.auth.audience}") String audience) {
        var encoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(key)));
        return new DatabaseIdentityGateway(accounts, passwords, encoder, jdbc, mailer, new TransactionTemplate(transactions),
                issuer, audience, key.getKeyID());
    }

    @Bean
    @Profile("prod")
    JwtDecoder productionJwtDecoder(RSAKey key,
                                     @Value("${register.auth.issuer}") String issuer,
                                     @Value("${register.auth.audience}") String audience) throws com.nimbusds.jose.JOSEException {
        return validate(NimbusJwtDecoder.withPublicKey(key.toRSAPublicKey()).build(), issuer, audience);
    }

    @Bean
    @Profile("local")
    SecretKey localSigningKey() {
        var bytes = localSecret.getBytes(java.nio.charset.StandardCharsets.UTF_8);
        if (bytes.length == 0) {
            bytes = new byte[32];
            SECURE_RANDOM.nextBytes(bytes);
        } else if (bytes.length < 32) {
            throw new IllegalArgumentException("AUTH_LOCAL_JWT_SECRET must contain at least 32 bytes");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    @Profile("local")
    IdentityGateway localIdentity(AccountGateway accounts, Argon2PasswordHasher passwords, SecretKey key) {
        return new LocalIdentityGateway(accounts, passwords, new NimbusJwtEncoder(new ImmutableSecret<>(key)));
    }

    @Bean
    @Profile("local")
    JwtDecoder localJwtDecoder(SecretKey key) {
        return validate(NimbusJwtDecoder.withSecretKey(key).build(), LocalIdentityGateway.ISSUER,
                LocalIdentityGateway.CLIENT_ID);
    }

    private JwtDecoder validate(NimbusJwtDecoder decoder, String issuer, String clientId) {
        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<Jwt>(
                JwtValidators.createDefaultWithIssuer(issuer),
                new JwtClaimValidator<String>("token_use", "access"::equals),
                new JwtClaimValidator<String>("client_id", clientId::equals),
                new JwtClaimValidator<java.util.List<String>>("aud",
                        audience -> audience != null && audience.contains(clientId)),
                new JwtClaimValidator<String>("sub", sub -> sub != null && !sub.isBlank()),
                new JwtClaimValidator<Instant>("exp", expiration -> expiration != null)));
        return decoder;
    }
}
