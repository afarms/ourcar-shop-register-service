package com.ourcar.register.account.core.valueobject;

import com.ourcar.register.account.core.exception.BuyerFieldValidationException;

import java.util.Locale;

public record BuyerProfile(String phone, BillingAddress billingAddress, PickupDocument pickupDocument) {

    public BuyerProfile {
        var normalizedPhone = phone == null ? "" : phone.strip();
        if (!normalizedPhone.matches("\\+[1-9][0-9]{7,14}")) {
            throw new BuyerFieldValidationException("phone",
                    "Informe o telefone com +, código do país, DDD e número, sem espaços. Exemplo: +5511999999999.");
        }
        phone = required(phone, 16);
        if (billingAddress == null) {
            throw new BuyerFieldValidationException("billingAddress", "Informe o endereço de faturamento.");
        }
        if (pickupDocument == null) {
            throw new BuyerFieldValidationException("pickupDocument", "Informe o documento de retirada.");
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
            state = state == null ? "" : state.strip().toUpperCase(Locale.ROOT);
            if (!state.matches("AC|AL|AP|AM|BA|CE|DF|ES|GO|MA|MT|MS|MG|PA|PB|PR|PE|PI|RJ|RN|RS|RO|RR|SC|SP|SE|TO")) {
                throw new BuyerFieldValidationException("billingAddress.state", "Informe uma UF válida, como ES ou SP.");
            }
            postalCode = postalCode == null ? "" : postalCode.strip();
            if (!postalCode.matches("[0-9]{5}-?[0-9]{3}")) {
                throw new BuyerFieldValidationException("billingAddress.postalCode",
                        "Informe o CEP com 8 dígitos, no formato XXXXXXXX ou XXXXX-XXX.");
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
