package com.ourcar.register.account.interfaceadapter.controller;

import com.ourcar.register.account.core.usecase.inputport.BuyerAccess;
import com.ourcar.register.account.core.usecase.inputport.BuyerAccess.Actor;
import com.ourcar.register.account.core.usecase.inputport.RegisterBuyer;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.interfaceadapter.dto.BuyerData;
import com.ourcar.register.account.presenter.BuyerPresenter;

import java.util.UUID;

public final class BuyerController {
    private final RegisterBuyer registerBuyer;
    private final BuyerAccess access;
    private final BuyerPresenter presenter;

    public BuyerController(RegisterBuyer registerBuyer, BuyerAccess access, BuyerPresenter presenter) {
        this.registerBuyer = registerBuyer;
        this.access = access;
        this.presenter = presenter;
    }

    public BuyerData register(String name, String email, String password, DocumentType type, String number,
                              BuyerProfile profile) {
        return presenter.present(registerBuyer.execute(name, email, password, type, number, profile));
    }

    public BuyerData read(UUID id, Actor actor) {
        return presenter.present(access.read(id, actor));
    }

    public BuyerData update(UUID id, Actor actor, String name, BuyerProfile profile) {
        return presenter.present(access.update(id, actor, name, profile));
    }
}
