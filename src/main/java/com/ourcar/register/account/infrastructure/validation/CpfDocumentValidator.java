package com.ourcar.register.account.infrastructure.validation;

import br.com.caelum.stella.validation.CPFValidator;
import br.com.caelum.stella.validation.InvalidStateException;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.DocumentValidator;

import java.util.regex.Pattern;

public final class CpfDocumentValidator implements DocumentValidator {

    private static final Pattern FORMAT = Pattern.compile("(?:[0-9]{11}|[0-9]{3}\\.[0-9]{3}\\.[0-9]{3}-[0-9]{2})");

    private final CPFValidator validator = new CPFValidator();

    @Override
    public DocumentType type() {
        return DocumentType.CPF;
    }

    @Override
    public String validateAndNormalize(String number) {
        if (number == null || !FORMAT.matcher(number.strip()).matches()) {
            throw new IllegalArgumentException("CPF inválido.");
        }

        String digits = number.strip().replace(".", "").replace("-", "");
        try {
            validator.assertValid(digits);
            return digits;
        } catch (InvalidStateException exception) {
            throw new IllegalArgumentException("CPF inválido.");
        }
    }
}
