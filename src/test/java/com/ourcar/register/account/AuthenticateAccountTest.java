package com.ourcar.register.account;

import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.AuthenticateAccountUseCase;
import com.ourcar.register.account.core.valueobject.Email;
import org.junit.jupiter.api.Test;


import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class AuthenticateAccountTest {
    private final IdentityGateway identity = mock(IdentityGateway.class);
    private final AuthenticateAccountUseCase authentication = new AuthenticateAccountUseCase(identity);

    @Test
    void normalizesEmailForLogin() {
        authentication.signIn("ANA@example.com", "test-password");

        verify(identity).signIn(new Email("ana@example.com"), "test-password");
    }

    @Test
    void rejectsBlankPassword() {
        //arrange
        var blankPassword = " ";

        //act
        var error = catchThrowable(() -> authentication.signIn("ana@example.com", blankPassword));

        //assert
        assertThat(error)
                .isInstanceOf(IdentityException.class).hasMessage("UNAUTHENTICATED");
        //verify
        verifyNoInteractions(identity);
    }
}
