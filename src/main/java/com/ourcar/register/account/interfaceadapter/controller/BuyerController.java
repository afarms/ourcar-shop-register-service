package com.ourcar.register.account.interfaceadapter.controller;

import com.ourcar.register.account.core.usecase.inputport.RegisterBuyer;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.interfaceadapter.dto.BuyerData;
import com.ourcar.register.account.presenter.BuyerPresenter;

public final class BuyerController {

    private final RegisterBuyer registerBuyer;
    private final BuyerPresenter presenter;

    public BuyerController(RegisterBuyer registerBuyer, BuyerPresenter presenter) {
        this.registerBuyer = registerBuyer;
        this.presenter = presenter;
    }

    public BuyerData register(String name, String email, String password, DocumentType type, String number) {
        return presenter.present(registerBuyer.execute(name, email, password, type, number));
    }
}
