package com.ourcar.register.account.core.usecase.inputport;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentType;

public interface RegisterBuyer {
    Account execute(String name, String email, String password, DocumentType type, String number, BuyerProfile profile);
}
