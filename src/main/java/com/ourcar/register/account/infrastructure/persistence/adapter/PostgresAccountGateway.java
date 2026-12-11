package com.ourcar.register.account.infrastructure.persistence.adapter;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.gateway.AccountGateway;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.Email;
import com.ourcar.register.account.infrastructure.persistence.entity.AccountJpaEntity;
import com.ourcar.register.account.infrastructure.persistence.repository.AccountRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.UUID;

@Component
public class PostgresAccountGateway implements AccountGateway {
    private final AccountRepository repository;
    private final DocumentFactory documents;
    private final ObjectMapper json;

    public PostgresAccountGateway(AccountRepository repository, DocumentFactory documents, ObjectMapper json) {
        this.repository = repository;
        this.documents = documents;
        this.json = json;
    }

    @Override
    public Optional<AccountRole> findRoleByEmail(Email email) {
        return repository.findRoleByEmail(email.value());
    }

    @Override
    public Optional<Account> findById(UUID id) {
        return repository.findById(id).map(entity -> entity.toAccount(documents));
    }

    @Override
    public Optional<Account> findByEmail(Email email) {
        return repository.findByEmail(email.value()).map(entity -> entity.toAccount(documents));
    }

    @Override
    public Optional<LocalCredentials> findLocalCredentials(Email email) {
        return repository.findByEmail(email.value()).map(AccountJpaEntity::toLocalCredentials);
    }

    @Override
    public boolean insert(Account account, String passwordHash) {
        return repository.insert(account.id(), account.name(), account.email().value(), account.document().type().name(),
                account.document().number(), passwordHash, account.role().name(), serialize(account.profile())) == 1;
    }

    @Override
    public void linkIdentity(UUID id, String subject, String passwordHash) {
        if (repository.linkIdentity(id, subject, passwordHash) != 1) {
            throw new IllegalStateException("Identidade não vinculada.");
        }
    }

    @Override
    public boolean updateProfile(Account account) {
        return repository.updateProfile(account.id(), account.subject(), account.name(), serialize(account.profile())) == 1;
    }

    @Override
    public boolean isCustomerGroupAssigned(UUID id) {
        return repository.isCustomerGroupAssigned(id).orElse(false);
    }

    @Override
    public void markCustomerGroupAssigned(UUID id) {
        if (repository.markCustomerGroupAssigned(id) != 1) {
            throw new IllegalStateException("Confirmação não persistida.");
        }
    }

    private String serialize(BuyerProfile profile) {
        if (profile == null) {
            return null;
        }
        try {
            return json.writeValueAsString(profile);
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Falha ao persistir perfil.");
        }
    }
}
