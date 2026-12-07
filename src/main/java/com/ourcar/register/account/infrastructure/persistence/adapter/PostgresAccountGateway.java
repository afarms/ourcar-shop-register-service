package com.ourcar.register.account.infrastructure.persistence.adapter;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.persistence.repository.AccountRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class PostgresAccountGateway implements AccountGateway {

    private final AccountRepository repository;

    public PostgresAccountGateway(AccountRepository repository) {
        this.repository = repository;
    }

    @Override
    public Optional<AccountRole> findRoleByEmail(Email email) {
        return repository.findRoleByEmail(email.value());
    }

    @Override
    public boolean insert(Account account, String passwordHash) {
        return repository.insert(account.id(), account.name(), account.email().value(),
                account.document().type().name(), account.document().number(), passwordHash, account.role().name()) == 1;
    }
}
