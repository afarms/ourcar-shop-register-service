package com.ourcar.register.account.presenter;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.interfaceadapter.dto.BuyerData;

public final class BuyerPresenter {
    public BuyerData present(Account account) {
        return new BuyerData(account.id(), account.name(), account.email().value(),
                account.document().type(), account.document().number(), account.profile());
    }
}
