package com.ourcar.register.account.infrastructure.web;

import com.ourcar.register.account.core.usecase.inputport.RecoverAccount;
import org.springframework.context.annotation.Profile;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@Profile("prod")
@RestController
@RequestMapping("/api/v1/auth")
class AccountRecoveryRestController {
    private final RecoverAccount accounts;

    AccountRecoveryRestController(RecoverAccount accounts) {
        this.accounts = accounts;
    }

    @PostMapping("/resend-confirmation")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void resend(@RequestBody EmailRequest request) {
        accounts.resendConfirmation(request.email());
    }

    @PostMapping("/password-reset/request")
    @ResponseStatus(HttpStatus.ACCEPTED)
    void requestReset(@RequestBody EmailRequest request) {
        accounts.requestPasswordReset(request.email());
    }

    @PostMapping("/password-reset/confirm")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void reset(@RequestBody PasswordResetRequest request) {
        accounts.resetPassword(request.email(), request.code(), request.password());
    }

    record EmailRequest(String email) {}

    record PasswordResetRequest(String email, String code, String password) {
        @Override
        public String toString() {
            return "PasswordResetRequest[REDACTED]";
        }
    }
}
