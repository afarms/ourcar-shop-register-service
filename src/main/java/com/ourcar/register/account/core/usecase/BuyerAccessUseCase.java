package com.ourcar.register.account.core.usecase;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.BuyerNotFoundException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.usecase.inputport.BuyerAccess;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import java.util.UUID;

public final class BuyerAccessUseCase implements BuyerAccess {
    private final AccountGateway accounts;

    public BuyerAccessUseCase(AccountGateway accounts) {
        this.accounts = accounts;
    }

    @Override
    public Account read(UUID id, Actor actor) {
        return accounts.findById(id)
                .filter(buyer -> buyer.role() == AccountRole.BUYER)
                .filter(buyer -> actor.admin() || (actor.customer() && actor.subject() != null
                        && actor.subject().equals(buyer.subject())))
                .orElseThrow(BuyerNotFoundException::new);
    }

    @Override
    public Account update(UUID id, Actor actor, String name, BuyerProfile profile) {
        var buyer = read(id, actor);
        if (profile == null) {
            throw new IllegalArgumentException("Dados do comprador são obrigatórios.");
        }
        var updated = new Account(id, name, buyer.email(), buyer.document(), buyer.role(), buyer.subject(), profile);
        if (!accounts.updateProfile(updated)) {
            throw new BuyerNotFoundException();
        }
        return updated;
    }
}
