package com.ourcar.register.account;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.AuthenticateAccountUseCase;
import com.ourcar.register.account.core.valueobject.Email;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AuthenticateAccountTest {
    private final AccountGateway accounts = mock(AccountGateway.class);
    private final IdentityGateway identity = mock(IdentityGateway.class);
    private final AuthenticateAccountUseCase authentication = new AuthenticateAccountUseCase(accounts, identity);
    private final Account buyer = new Account(UUID.randomUUID(), "Ana", new Email("ana@example.com"),
            null, AccountRole.BUYER, "bound-sub", null);

    @Test
    void confirmationActivatesTheBoundBuyer() {
        //arrange
        when(accounts.findByEmail(buyer.email())).thenReturn(Optional.of(buyer));
        //act
        authentication.confirm("ANA@example.com", "123456");
        //verify
        verify(identity).confirm(buyer, "123456");
        verify(accounts).markCustomerGroupAssigned(buyer.id());
    }

    @Test
    void repeatedConfirmationDoesNotRegrantGroup() {
        //arrange
        when(accounts.findByEmail(buyer.email())).thenReturn(Optional.of(buyer));
        when(accounts.isCustomerGroupAssigned(buyer.id())).thenReturn(true);
        //act
        authentication.confirm("ana@example.com", "123456");
        //verify
        verifyNoInteractions(identity);
    }

    @Test
    void rejectsNonCodeBeforeCognito() {
        //arrange
        var invalidCode = "some-secret";

        //act
        var error = catchThrowable(() -> authentication.confirm("ana@example.com", invalidCode));

        //assert
        assertThat(error)
                .isInstanceOf(IdentityException.class).hasMessage("INVALID_REQUEST");
        //verify
        verifyNoInteractions(identity, accounts);
    }
}
