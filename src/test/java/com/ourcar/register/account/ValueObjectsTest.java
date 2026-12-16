package com.ourcar.register.account;

import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.core.valueobject.Password;
import com.ourcar.register.account.infrastructure.validation.CpfDocumentValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.catchThrowable;

class ValueObjectsTest {

    @Test
    void normalizesEmail() {
        //arrange
        var input = "  Nome+Compra@Example.COM ";

        //act
        var email = new Email(input);

        //assert
        assertThat(email.value()).isEqualTo("nome+compra@example.com");
    }

    @Test
    void rejectsInvalidEmail() {
        //arrange
        var input = "nome..compra@example.com";

        //act
        var error = catchThrowable(() -> new Email(input));

        //assert
        assertThat(error).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void rejectsMissingEmailAndLocalPartOver64Characters() {
        assertThat(catchThrowable(() -> new Email(null))).isInstanceOf(IllegalArgumentException.class);
        var tooLong = "a".repeat(65) + "@example.com";
        assertThat(catchThrowable(() -> new Email(tooLong))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void enforcesMaximumLengthAfterNormalizingEmail() {
        var atLimit = "a".repeat(64) + "@" + "b".repeat(63) + "." + "c".repeat(63) + "." + "d".repeat(61);

        assertThat(new Email(" " + atLimit + " ").value()).isEqualTo(atLimit);
        assertThat(catchThrowable(() -> new Email(atLimit + "d"))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void treatsMaskedAndUnmaskedDocumentsAsEqual() {
        //arrange
        var documents = new DocumentFactory(List.of(new CpfDocumentValidator()));

        //act
        var masked = documents.create(DocumentType.CPF, "012.345.678-90");
        var unmasked = documents.create(DocumentType.CPF, "01234567890");

        //assert
        assertThat(masked).isEqualTo(unmasked);
        assertThat(masked.number()).isEqualTo("01234567890");
    }

    @Test
    void rejectsCpfWithWrongCheckDigits() {
        //arrange
        var validator = new CpfDocumentValidator();

        //act
        var error = catchThrowable(() -> validator.validateAndNormalize("01234567891"));

        //assert
        assertThat(error).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void appliesPasswordLengthLimits() {
        //arrange
        var minimum = "abc123";
        var maximum = "a".repeat(20);

        //act
        var minimumError = catchThrowable(() -> Password.validate(minimum));
        var maximumError = catchThrowable(() -> Password.validate(maximum));
        var tooShort = catchThrowable(() -> Password.validate("abc12"));
        var tooLong = catchThrowable(() -> Password.validate(maximum + "a"));

        //assert
        assertThat(minimumError).isNull();
        assertThat(maximumError).isNull();
        assertThat(tooShort).isInstanceOf(IllegalArgumentException.class);
        assertThat(tooLong).isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"        "})
    void rejectsMissingPasswordsInBothProfiles(String value) {
        assertThat(catchThrowable(() -> Password.validate(value))).isInstanceOf(IllegalArgumentException.class);
        assertThat(catchThrowable(() -> Password.validateProduction(value))).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void appliesProductionPasswordLengthLimits() {
        //arrange
        var minimum = "a".repeat(8);
        var maximum = "a".repeat(128);

        //act
        var minimumError = catchThrowable(() -> Password.validateProduction(minimum));
        var maximumError = catchThrowable(() -> Password.validateProduction(maximum));
        var tooShort = catchThrowable(() -> Password.validateProduction("a".repeat(7)));
        var tooLong = catchThrowable(() -> Password.validateProduction(maximum + "a"));

        //assert
        assertThat(minimumError).isNull();
        assertThat(maximumError).isNull();
        assertThat(tooShort).isInstanceOf(IllegalArgumentException.class);
        assertThat(tooLong).isInstanceOf(IllegalArgumentException.class);
    }
}
