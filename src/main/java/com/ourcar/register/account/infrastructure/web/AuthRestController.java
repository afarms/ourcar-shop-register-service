package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.gateway.IdentityGateway.Tokens;
import com.ourcar.register.account.core.usecase.inputport.AuthenticateAccount;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthRestController {
    private final AuthenticateAccount authentication;

    public AuthRestController(AuthenticateAccount authentication) {
        this.authentication = authentication;
    }

    @PostMapping("/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void confirm(@RequestBody ConfirmRequest request) {
        authentication.confirm(request.email(), request.code());
    }

    @PostMapping("/login")
    public Tokens signIn(@RequestBody LoginRequest request) {
        return authentication.signIn(request.email(), request.password());
    }

    public record ConfirmRequest(String email, String code) {
        @Override
        public String toString() {
            return "ConfirmRequest[REDACTED]";
        }
    }

    public record LoginRequest(String email, String password) {
        @Override
        public String toString() {
            return "LoginRequest[REDACTED]";
        }
    }
}
