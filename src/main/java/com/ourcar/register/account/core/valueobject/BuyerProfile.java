package com.ourcar.register.account.core.valueobject;

import java.util.Locale;

public record BuyerProfile(String phone, BillingAddress billingAddress, PickupDocument pickupDocument) {

    public BuyerProfile {
        phone = required(phone, 16);
        if (!phone.matches("\\+[1-9][0-9]{7,14}") || billingAddress == null || pickupDocument == null) {
            throw new IllegalArgumentException("Dados de contato, faturamento ou retirada inválidos.");
        }
    }

    public record BillingAddress(String street, String number, String complement, String district,
                                 String city, String state, String postalCode) {
        public BillingAddress {
            street = required(street, 120);
            number = required(number, 20);
            complement = complement == null || complement.isBlank() ? null : required(complement, 80);
            district = required(district, 80);
            city = required(city, 80);
            state = required(state, 2).toUpperCase(Locale.ROOT);
            postalCode = required(postalCode, 9);
            if (!state.matches("AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO")
                    || !postalCode.matches("[0-9]{5}-?[0-9]{3}")) {
                throw new IllegalArgumentException("UF ou CEP inválido.");
            }
            postalCode = postalCode.replace("-", "");
        }

        @Override
        public String toString() {
            return "BillingAddress[REDACTED]";
        }
    }

    public record PickupDocument(Type type, String number) {
        public enum Type { RG, CNH, CIN }

        public PickupDocument {
            number = required(number, 32);
            if (type == null || !number.matches("[A-Za-z0-9][A-Za-z0-9. /-]{2,31}")) {
                throw new IllegalArgumentException("Documento de retirada inválido.");
            }
        }

        @Override
        public String toString() {
            return "PickupDocument[REDACTED]";
        }
    }

    private static String required(String value, int max) {
        if (value == null || value.isBlank() || value.strip().length() > max
                || value.chars().anyMatch(Character::isISOControl)) {
            throw new IllegalArgumentException("Campo obrigatório ou inválido.");
        }
        return value.strip();
    }

    @Override
    public String toString() {
        return "BuyerProfile[REDACTED]";
    }
}
