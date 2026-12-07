package com.ourcar.register.account.core.usecase;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.exception.AccountConflictException;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.PasswordHasher;
import com.ourcar.register.account.core.usecase.inputport.RegisterBuyer;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.core.valueobject.Password;

import java.util.UUID;

public final class RegisterBuyerUseCase implements RegisterBuyer {

    private final AccountGateway accounts;
    private final PasswordHasher passwords;
    private final DocumentFactory documents;

    public RegisterBuyerUseCase(AccountGateway accounts, PasswordHasher passwords, DocumentFactory documents) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.documents = documents;
    }

    @Override
    public Account execute(String name, String email, String password, DocumentType documentType, String documentNumber) {
        var account = new Account(UUID.randomUUID(), name, new Email(email),
                documents.create(documentType, documentNumber), AccountRole.BUYER);
        Password.validate(password);
        if (!accounts.insert(account, passwords.hash(password))) {
            throw new AccountConflictException();
        }
        return account;
    }
}
