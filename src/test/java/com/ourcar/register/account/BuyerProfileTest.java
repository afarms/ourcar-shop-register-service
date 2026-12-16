package com.ourcar.register.account;

import com.ourcar.register.account.core.exception.BuyerFieldValidationException;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.BuyerProfile.BillingAddress;
import com.ourcar.register.account.core.valueobject.BuyerProfile.PickupDocument;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BuyerProfileTest {
    private static final String PHONE = "+5511999999999";
    private static final PickupDocument DOCUMENT = new PickupDocument(PickupDocument.Type.CNH, "123456789");

    private BillingAddress address(String state, String postalCode) {
        return new BillingAddress("Rua A", "10", "  ", "Centro", "Sao Paulo", state, postalCode);
    }

    @Test
    void normalizesBillingAndContactDetailsWithoutExposingPersonalDataInLogs() {
        var address = address(" sp ", " 01310-100 ");
        var profile = new BuyerProfile(" " + PHONE + " ", address, DOCUMENT);
        assertThat(profile.phone()).isEqualTo(PHONE);
        assertThat(address.state()).isEqualTo("SP");
        assertThat(address.postalCode()).isEqualTo("01310100");
        assertThat(address.complement()).isNull();
        assertThat(profile.toString()).doesNotContain(PHONE, DOCUMENT.number(), address.street());
        assertThat(DOCUMENT.toString()).doesNotContain(DOCUMENT.number());
        assertThat(address.toString()).doesNotContain(address.postalCode(), address.street());
    }

    @Test
    void identifiesTheMissingPartOfTheBuyerProfile() {
        var address = address("SP", "01310100");
        var missingBilling = assertThrows(BuyerFieldValidationException.class,
                () -> new BuyerProfile(PHONE, null, DOCUMENT));
        assertThat(missingBilling.field()).isEqualTo("billingAddress");
        var missingPickup = assertThrows(BuyerFieldValidationException.class,
                () -> new BuyerProfile(PHONE, address, null));
        assertThat(missingPickup.field()).isEqualTo("pickupDocument");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"XX", "1234567", "12345-67A"})
    void reportsInvalidStateAndPostalCodeSeparately(String invalid) {
        var state = assertThrows(BuyerFieldValidationException.class, () -> address(invalid, "01310100"));
        assertThat(state.field()).isEqualTo("billingAddress.state");
        var postalCode = assertThrows(BuyerFieldValidationException.class, () -> address("SP", invalid));
        assertThat(postalCode.field()).isEqualTo("billingAddress.postalCode");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"11999999999", "+0123456789", "+55 11999999999"})
    void requiresInternationalPhoneFormat(String invalid) {
        var address = address("SP", "01310100");
        var error = assertThrows(BuyerFieldValidationException.class,
                () -> new BuyerProfile(invalid, address, DOCUMENT));
        assertThat(error.field()).isEqualTo("phone");
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "AB", "123@456", "AB\nCD", "123456789012345678901234567890123"})
    void rejectsInvalidPickupDocumentNumbers(String invalid) {
        assertThrows(IllegalArgumentException.class, () -> new PickupDocument(PickupDocument.Type.RG, invalid));
    }

    @Test
    void requiresPickupDocumentType() {
        assertThrows(IllegalArgumentException.class, () -> new PickupDocument(null, DOCUMENT.number()));
    }
}
