package com.ourcar.register.account.core.usecase.inputport;

public interface InitializeAdmin {

    void execute(String email, String password, String documentNumber);
}
