package com.ourcar.register.account.infrastructure.web;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Hidden
@Profile("prod")
@RestController
class IssuerRestController {
    private final String issuer;
    private final JWKSet publicKeys;

    IssuerRestController(@Value("${register.auth.issuer}") String issuer, RSAKey signingKey) {
        this.issuer = issuer;
        this.publicKeys = new JWKSet(signingKey.toPublicJWK());
    }

    @GetMapping(path = "/api/v1/auth/.well-known/openid-configuration", produces = "application/json")
    Map<String, Object> metadata() {
        return Map.of("issuer", issuer,
                "jwks_uri", issuer + "/.well-known/jwks.json",
                "id_token_signing_alg_values_supported", List.of("RS256"));
    }

    @GetMapping(path = "/api/v1/auth/.well-known/jwks.json", produces = "application/json")
    Map<String, Object> keys() {
        return publicKeys.toJSONObject();
    }
}
