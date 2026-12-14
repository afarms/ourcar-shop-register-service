package com.ourcar.register.account.core.usecase.inputport;

public interface RecoverAccount {
    void resendConfirmation(String email);
    void requestPasswordReset(String email);
    void resetPassword(String email, String code, String password);
}
