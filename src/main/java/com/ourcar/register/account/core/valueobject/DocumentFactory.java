package com.ourcar.register.account.core.valueobject;

import java.util.Collection;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class DocumentFactory {

    private final Map<DocumentType, DocumentValidator> validators;

    public DocumentFactory(Collection<DocumentValidator> validators) {
        this.validators = validators.stream().collect(
                Collectors.toUnmodifiableMap(DocumentValidator::type, Function.identity()));
    }

    public Document create(DocumentType type, String number) {
        if (type == null || !validators.containsKey(type)) {
            throw new IllegalArgumentException("Tipo de documento inválido.");
        }
        return Document.create(number, validators.get(type));
    }
}
