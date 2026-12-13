package com.ourcar.register.account.infrastructure.configuration;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import com.ourcar.register.account.infrastructure.security.CognitoIdentityGateway;
import com.ourcar.register.account.infrastructure.security.LocalIdentityGateway;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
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
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.cognitoidentityprovider.CognitoIdentityProviderClient;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;

@Configuration
class SecurityConfiguration {
    @Bean
    SecurityFilterChain registerSecurity(HttpSecurity http) throws Exception {
        var authorities = new JwtGrantedAuthoritiesConverter();
        authorities.setAuthoritiesClaimName("cognito:groups");
        authorities.setAuthorityPrefix("ROLE_");
        var jwt = new JwtAuthenticationConverter();
        jwt.setJwtGrantedAuthoritiesConverter(authorities);
        var unauthorized = new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED);

        return http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(routes -> routes
                        .requestMatchers(HttpMethod.POST, "/api/v1/buyers", "/api/v1/auth/confirm", "/api/v1/auth/login").permitAll()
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
    CognitoIdentityProviderClient cognitoClient(@Value("${register.cognito.region}") String region) {
        return CognitoIdentityProviderClient.builder().region(Region.of(region))
                .overrideConfiguration(config -> config.apiCallTimeout(Duration.ofSeconds(12))
                        .apiCallAttemptTimeout(Duration.ofSeconds(5)))
                .build();
    }

    @Bean
    @Profile("prod")
    IdentityGateway cognitoIdentity(CognitoIdentityProviderClient client,
                                    @Value("${register.cognito.pool-id}") String poolId,
                                    @Value("${register.cognito.client-id}") String clientId) {
        return new CognitoIdentityGateway(client, poolId, clientId);
    }

    @Bean
    @Profile("prod")
    JwtDecoder cognitoJwtDecoder(@Value("${register.cognito.issuer}") String issuer,
                                 @Value("${register.cognito.client-id}") String clientId) {
        return validate(NimbusJwtDecoder.withJwkSetUri(issuer + "/.well-known/jwks.json").build(), issuer, clientId);
    }

    @Bean
    @Profile("local")
    SecretKey localSigningKey() {
        var bytes = new byte[32];
        new SecureRandom().nextBytes(bytes);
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
                new JwtClaimValidator<String>("sub", sub -> sub != null && !sub.isBlank()),
                new JwtClaimValidator<Instant>("exp", expiration -> expiration != null)));
        return decoder;
    }
}
