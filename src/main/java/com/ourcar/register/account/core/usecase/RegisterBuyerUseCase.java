package com.ourcar.register.account.core.usecase;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.AccountConflictException;
import com.ourcar.register.account.core.exception.IdentityException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.IdentityGateway;
import com.ourcar.register.account.core.usecase.inputport.RegisterBuyer;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.Email;
import java.util.UUID;

public final class RegisterBuyerUseCase implements RegisterBuyer {
    private final AccountGateway accounts;
    private final IdentityGateway identities;
    private final DocumentFactory documents;

    public RegisterBuyerUseCase(AccountGateway accounts, IdentityGateway identities, DocumentFactory documents) {
        this.accounts = accounts;
        this.identities = identities;
        this.documents = documents;
    }

    @Override
    public Account execute(String name, String email, String password, DocumentType type, String number, BuyerProfile profile) {
        if (profile == null || password == null || password.isBlank() || password.length() > 256) {
            throw new IllegalArgumentException("Dados de cadastro inválidos.");
        }
        var buyer = new Account(UUID.randomUUID(), name, new Email(email), documents.create(type, number),
                AccountRole.BUYER, null, profile);
        if (!accounts.insert(buyer, null)) {
            throw new AccountConflictException();
        }
        var registration = identities.signUp(buyer, password);
        if (registration.subject() == null || registration.subject().isBlank()) {
            throw new IdentityException(IdentityException.Kind.UNAVAILABLE);
        }
        accounts.linkIdentity(buyer.id(), registration.subject(), registration.passwordHash());
        return new Account(buyer.id(), buyer.name(), buyer.email(), buyer.document(), buyer.role(),
                registration.subject(), buyer.profile());
    }
}
