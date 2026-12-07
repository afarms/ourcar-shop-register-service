package com.ourcar.register.account;

import com.ourcar.register.account.infrastructure.security.Argon2PasswordHasher;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;

class Argon2PasswordHasherTest {

    @Test
    void generatesVerifiableArgon2idHashesWithDifferentSalts() {
        //arrange
        var hasher = new Argon2PasswordHasher();
        var verifier = Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8();
        var password = " abc123 ";

        //act
        var first = hasher.hash(password);
        var second = hasher.hash(password);

        //assert
        assertThat(first).startsWith("$argon2id$v=19$m=19456,t=2,p=1$").isNotEqualTo(second);
        assertThat(verifier.matches(password, first)).isTrue();
        assertThat(verifier.matches(password.strip(), first)).isFalse();
    }
}
