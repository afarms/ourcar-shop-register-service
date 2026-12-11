package com.ourcar.register.account.core.usecase.inputport;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import java.util.UUID;

public interface BuyerAccess {
    Account read(UUID id, Actor actor);
    Account update(UUID id, Actor actor, String name, BuyerProfile profile);

    record Actor(String subject, boolean customer, boolean admin) {
    }
}
