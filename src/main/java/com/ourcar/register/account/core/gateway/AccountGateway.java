package com.ourcar.register.account.core.gateway;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.valueobject.Email;

import java.util.Optional;

public interface AccountGateway {

    Optional<AccountRole> findRoleByEmail(Email email);

    boolean insert(Account account, String passwordHash);
}
