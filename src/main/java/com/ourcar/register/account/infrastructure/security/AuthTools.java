package com.ourcar.register.account.infrastructure.security;

import com.ourcar.register.account.core.valueobject.Password;

import java.security.KeyPairGenerator;
import java.util.Arrays;
import java.util.Base64;

public final class AuthTools {
    private AuthTools() {}

    public static void main(String[] args) throws Exception {
        if (args.length != 1) {
            throw new IllegalArgumentException("Use jwt-key ou password-hash.");
        }
        switch (args[0]) {
            case "jwt-key" -> {
                var generator = KeyPairGenerator.getInstance("RSA");
                generator.initialize(3072);
                System.out.println(Base64.getEncoder().encodeToString(generator.generateKeyPair().getPrivate().getEncoded()));
            }
            case "password-hash" -> {
                var console = System.console();
                if (console == null) {
                    throw new IllegalStateException("Execute em um terminal interativo.");
                }
                var input = console.readPassword("Nova senha: ");
                var confirmation = console.readPassword("Repita a senha: ");
                try {
                    if (input == null || !Arrays.equals(input, confirmation)) {
                        throw new IllegalArgumentException("As senhas não conferem.");
                    }
                    var password = new String(input);
                    Password.validateProduction(password);
                    System.out.println(new Argon2PasswordHasher().hash(password));
                } finally {
                    if (input != null) Arrays.fill(input, '\0');
                    if (confirmation != null) Arrays.fill(confirmation, '\0');
                }
            }
            default -> throw new IllegalArgumentException("Use jwt-key ou password-hash.");
        }
    }
}
