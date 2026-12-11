package com.ourcar.register.account.interfaceadapter.dto;

import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentType;

import java.util.UUID;

public record BuyerData(UUID id, String name, String email, DocumentType documentType, String documentNumber,
                        BuyerProfile profile) {
    @Override
    public String toString() {
        return "BuyerData[id=" + id + ", personalData=REDACTED]";
    }
}
