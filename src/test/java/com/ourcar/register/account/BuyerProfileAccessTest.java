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
import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
        assertThat(billing.state()).isEqualTo("SP");
        assertThat(billing.postalCode()).isEqualTo("01310100");
        assertThatThrownBy(() -> new BuyerProfile("11999999999", billing, pickup)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BuyerProfile("+5511999999999", null, pickup)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new BuyerProfile.PickupDocument(null, "123456789")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void masksSensitiveDataInLoggableRepresentations() {
        var representations = String.join(" ", buyer.toString(), buyer.email().toString(), buyer.profile().toString(),
                billing.toString(), pickup.toString(), new LoginRequest("ana@example.com", "password-example").toString());
        assertThat(representations).contains("REDACTED").doesNotContain("Ana Silva", "ana@example.com", "password-example",
                "Rua Privada", "+5511999999999", "52998224725", "123456789");
    }

    @Test
    void ownerAndAdminCanReadAndOwnerCanEdit() {
        when(gateway.findById(buyer.id())).thenReturn(Optional.of(buyer));
        when(gateway.updateProfile(any())).thenReturn(true);
        var owner = new Actor("owner-sub", true, false);
        assertThat(access.read(buyer.id(), owner)).isEqualTo(buyer);
        assertThat(access.read(buyer.id(), new Actor("admin-sub", false, true))).isEqualTo(buyer);
        var updated = access.update(buyer.id(), owner, "Novo Nome", profile);
        assertThat(updated.name()).isEqualTo("Novo Nome");
        assertThat(updated.subject()).isEqualTo(buyer.subject());
        assertThat(updated.document()).isEqualTo(buyer.document());
    }

    @Test
    void forbidsAnotherSubjectAndTokenWithoutGroup() {
        when(gateway.findById(buyer.id())).thenReturn(Optional.of(buyer));
        assertThatThrownBy(() -> access.update(buyer.id(), new Actor("other-sub", true, false), buyer.name(), profile))
                .isInstanceOf(BuyerNotFoundException.class);
        assertThatThrownBy(() -> access.read(buyer.id(), new Actor("owner-sub", false, false)))
                .isInstanceOf(BuyerNotFoundException.class);
        verify(gateway, never()).updateProfile(any());
    }
}
