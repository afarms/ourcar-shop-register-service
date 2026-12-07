package com.ourcar.register.account.core.valueobject;

public interface DocumentValidator {

    DocumentType type();

    String validateAndNormalize(String number);
}
