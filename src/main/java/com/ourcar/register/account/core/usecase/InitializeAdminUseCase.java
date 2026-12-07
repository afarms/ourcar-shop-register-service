package com.ourcar.register.account.core.usecase;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.gateway.PasswordHasher;
import com.ourcar.register.account.core.usecase.inputport.InitializeAdmin;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.core.valueobject.Password;

import java.util.UUID;

public final class InitializeAdminUseCase implements InitializeAdmin {

    private final AccountGateway accounts;
    private final PasswordHasher passwords;
    private final DocumentFactory documents;

    public InitializeAdminUseCase(AccountGateway accounts, PasswordHasher passwords, DocumentFactory documents) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.documents = documents;
    }

    @Override
    public void execute(String email, String password, String documentNumber) {
        var adminEmail = new Email(email);
        var existingRole = accounts.findRoleByEmail(adminEmail);
        if (existingRole.isPresent()) {
            requireAdmin(existingRole.get());
            return;
        }

        Password.validate(password);
        var admin = new Account(UUID.randomUUID(), "Administrador", adminEmail,
                documents.create(DocumentType.CPF, documentNumber), AccountRole.ADMIN);
        if (!accounts.insert(admin, passwords.hash(password))) {
            requireAdmin(accounts.findRoleByEmail(adminEmail).orElse(null));
        }
    }

    private void requireAdmin(AccountRole role) {
        if (role != AccountRole.ADMIN) {
            throw new IllegalStateException("E-mail ou documento do administrador inicial já pertence a outra conta.");
        }
    }
}
