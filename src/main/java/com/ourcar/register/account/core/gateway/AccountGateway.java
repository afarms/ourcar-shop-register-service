package com.ourcar.register.account.core.gateway;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.valueobject.Email;
import java.util.Optional;
import java.util.UUID;

public interface AccountGateway {
    Optional<AccountRole> findRoleByEmail(Email email);
    Optional<Account> findById(UUID id);
    Optional<Account> findByEmail(Email email);
    Optional<LocalCredentials> findLocalCredentials(Email email);
    boolean insert(Account account, String passwordHash);
    void linkIdentity(UUID id, String subject, String passwordHash);
    boolean updateProfile(Account account);
    boolean isCustomerGroupAssigned(UUID id);
    void markCustomerGroupAssigned(UUID id);

    record LocalCredentials(UUID id, String subject, AccountRole role, String passwordHash) {
        @Override
        public String toString() {
            return "LocalCredentials[REDACTED]";
        }
    }
}
