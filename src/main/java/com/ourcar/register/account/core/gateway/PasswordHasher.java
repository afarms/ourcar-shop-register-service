package com.ourcar.register.account.core.gateway;

public interface PasswordHasher {

    String hash(String password);
}
