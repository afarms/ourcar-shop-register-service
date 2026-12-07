package com.ourcar.register.account.core.valueobject;

public final class Document {

    private final DocumentType type;
    private final String number;

    private Document(DocumentType type, String number) {
        this.type = type;
        this.number = number;
    }

    public static Document create(String number, DocumentValidator validator) {
        return new Document(validator.type(), validator.validateAndNormalize(number));
    }

    public DocumentType type() {
        return type;
    }

    public String number() {
        return number;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof Document document
                && type == document.type && number.equals(document.number);
    }

    @Override
    public int hashCode() {
        return 31 * type.hashCode() + number.hashCode();
    }
}
