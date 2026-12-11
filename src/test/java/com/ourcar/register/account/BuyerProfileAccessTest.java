package com.ourcar.register.account;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.BuyerNotFoundException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.usecase.BuyerAccessUseCase;
import com.ourcar.register.account.core.usecase.inputport.BuyerAccess.Actor;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.Document;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.validation.CpfDocumentValidator;
import com.ourcar.register.account.infrastructure.web.AuthRestController.LoginRequest;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class BuyerProfileAccessTest {
    private final BuyerProfile.BillingAddress billing = new BuyerProfile.BillingAddress("Rua Privada", "10", null,
            "Centro", "São Paulo", "sp", "01310-100");
    private final BuyerProfile.PickupDocument pickup = new BuyerProfile.PickupDocument(
            BuyerProfile.PickupDocument.Type.CNH, "123456789");
    private final BuyerProfile profile = new BuyerProfile("+5511999999999", billing, pickup);
    private final Account buyer = new Account(UUID.randomUUID(), "Ana Silva", new Email("ana@example.com"),
            Document.create("52998224725", new CpfDocumentValidator()), AccountRole.BUYER, "owner-sub", profile);
    private final AccountGateway gateway = mock(AccountGateway.class);
    private final BuyerAccessUseCase access = new BuyerAccessUseCase(gateway);

    @Test
    void validatesBillingPhoneAndPickupFields() {
        //arrange
        var invalidPhone = "11999999999";
        var validPhone = "+5511999999999";
        var documentNumber = "123456789";

        //act
        var state = billing.state();
        var postalCode = billing.postalCode();
        var phoneError = catchThrowable(() -> new BuyerProfile(invalidPhone, billing, pickup));
        var billingError = catchThrowable(() -> new BuyerProfile(validPhone, null, pickup));
        var pickupError = catchThrowable(() -> new BuyerProfile.PickupDocument(null, documentNumber));

        //assert
        assertThat(state).isEqualTo("SP");
        assertThat(postalCode).isEqualTo("01310100");
        assertThat(phoneError).isInstanceOf(IllegalArgumentException.class);
        assertThat(billingError).isInstanceOf(IllegalArgumentException.class);
        assertThat(pickupError).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void masksSensitiveDataInLoggableRepresentations() {
        //arrange
        var loginRequest = new LoginRequest("ana@example.com", "password-example");

        //act
        var representations = String.join(" ", buyer.toString(), buyer.email().toString(), buyer.profile().toString(),
                billing.toString(), pickup.toString(), loginRequest.toString());
        //assert
        assertThat(representations).contains("REDACTED").doesNotContain("Ana Silva", "ana@example.com", "password-example",
                "Rua Privada", "+5511999999999", "52998224725", "123456789");
    }

    @Test
    void ownerAndAdminCanReadAndOwnerCanEdit() {
        //arrange
        when(gateway.findById(buyer.id())).thenReturn(Optional.of(buyer));
        when(gateway.updateProfile(any())).thenReturn(true);
        var owner = new Actor("owner-sub", true, false);
        var admin = new Actor("admin-sub", false, true);

        //act
        var ownerRead = access.read(buyer.id(), owner);
        var adminRead = access.read(buyer.id(), admin);
        var updated = access.update(buyer.id(), owner, "Novo Nome", profile);

        //assert
        assertThat(ownerRead).isEqualTo(buyer);
        assertThat(adminRead).isEqualTo(buyer);
        assertThat(updated.name()).isEqualTo("Novo Nome");
        assertThat(updated.subject()).isEqualTo(buyer.subject());
        assertThat(updated.document()).isEqualTo(buyer.document());
    }

    @Test
    void forbidsAnotherSubjectAndTokenWithoutGroup() {
        //arrange
        when(gateway.findById(buyer.id())).thenReturn(Optional.of(buyer));
        var otherBuyer = new Actor("other-sub", true, false);
        var ownerWithoutGroup = new Actor("owner-sub", false, false);

        //act
        var updateError = catchThrowable(() -> access.update(buyer.id(), otherBuyer, buyer.name(), profile));
        var readError = catchThrowable(() -> access.read(buyer.id(), ownerWithoutGroup));

        //assert
        assertThat(updateError).isInstanceOf(BuyerNotFoundException.class);
        assertThat(readError).isInstanceOf(BuyerNotFoundException.class);
        //verify
        verify(gateway, never()).updateProfile(any());
    }
}
