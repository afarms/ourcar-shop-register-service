package com.ourcar.register.account;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.AccountConflictException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.PasswordHasher;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.usecase.InitializeAdminUseCase;
import com.ourcar.register.account.core.usecase.RegisterBuyerUseCase;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.validation.CpfDocumentValidator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AccountUseCasesTest {

    private final AccountGateway accounts = mock(AccountGateway.class);
    private final PasswordHasher passwords = mock(PasswordHasher.class);
    private final DocumentFactory documents = new DocumentFactory(List.of(new CpfDocumentValidator()));
    private final InitializeAdminUseCase initializeAdmin = new InitializeAdminUseCase(accounts, passwords, documents);
    private final IdentityGateway identities = mock(IdentityGateway.class);
    private final RegisterBuyerUseCase registerBuyer = new RegisterBuyerUseCase(accounts, identities, documents);
    private final BuyerProfile profile = new BuyerProfile("+5511999999999",
            new BuyerProfile.BillingAddress("Rua Exemplo", "10", null, "Centro", "São Paulo", "SP", "01310-100"),
            new BuyerProfile.PickupDocument(BuyerProfile.PickupDocument.Type.CNH, "123456789"));

    @Test
    void registersBuyerWithCognitoSubjectAndNormalizedDocument() {
        //arrange
        when(accounts.insert(any(Account.class), org.mockito.ArgumentMatchers.isNull())).thenReturn(true);
        when(identities.signUp(any(Account.class), eq(" abc123 ")))
                .thenReturn(new IdentityGateway.Registration("cognito-sub", null));

        //act
        var account = registerBuyer.execute(" Ana ", "ANA@example.com", " abc123 ", DocumentType.CPF, "529.982.247-25", profile);

        //assert
        assertThat(account.role()).isEqualTo(AccountRole.BUYER);
        assertThat(account.name()).isEqualTo("Ana");
        assertThat(account.email().value()).isEqualTo("ana@example.com");
        assertThat(account.document().number()).isEqualTo("52998224725");

        assertThat(account.subject()).isEqualTo("cognito-sub");
        assertThat(account.profile().billingAddress().postalCode()).isEqualTo("01310100");
        //verify
        verify(accounts).linkIdentity(account.id(), "cognito-sub", null);
    }

    @Test
    void rejectsDuplicateBuyer() {
        //arrange
        when(accounts.insert(any(Account.class), org.mockito.ArgumentMatchers.isNull())).thenReturn(false);

        //act
        var error = catchThrowable(() ->
                registerBuyer.execute("Ana", "ana@example.com", "abc123", DocumentType.CPF, "52998224725", profile));

        //assert
        assertThat(error).isInstanceOf(AccountConflictException.class);
        //verify
        verifyNoInteractions(identities);
    }

    @Test
    void createsInitialAdmin() {
        //arrange
        when(passwords.hash("admin12345")).thenReturn("example-hash");
        when(accounts.insert(any(Account.class), eq("example-hash"))).thenReturn(true);

        //act
        var error = catchThrowable(() -> initializeAdmin.execute("admin@ourcar.local", "admin12345", "01234567890"));

        //assert
        assertThat(error).isNull();

        //verify
        verify(accounts).insert(argThat(account -> account.role() == AccountRole.ADMIN
                && account.document().number().equals("01234567890")), eq("example-hash"));
    }

    @Test
    void preservesExistingAdminCredentials() {
        //arrange
        when(accounts.findRoleByEmail(new Email("admin@ourcar.local"))).thenReturn(Optional.of(AccountRole.ADMIN));

        //act
        var error = catchThrowable(() -> initializeAdmin.execute("admin@ourcar.local", "newpassword", "01234567890"));

        //assert
        assertThat(error).isNull();

        //verify
        verifyNoInteractions(passwords);
    }

    @Test
    void rejectsBootstrapWhenEmailBelongsToBuyer() {
        //arrange
        when(accounts.findRoleByEmail(new Email("admin@ourcar.local"))).thenReturn(Optional.of(AccountRole.BUYER));

        //act
        var error = catchThrowable(() -> initializeAdmin.execute("admin@ourcar.local", "admin12345", "01234567890"));

        //assert
        assertThat(error).isInstanceOf(IllegalStateException.class);

        //verify
        verifyNoInteractions(passwords);
    }
}
