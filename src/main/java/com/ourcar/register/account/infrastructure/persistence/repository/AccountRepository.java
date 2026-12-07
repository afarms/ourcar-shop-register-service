package com.ourcar.register.account.infrastructure.persistence.repository;

import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.infrastructure.persistence.entity.AccountJpaEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface AccountRepository extends Repository<AccountJpaEntity, UUID> {

    @Query("select a.role from AccountJpaEntity a where a.email = :email")
    Optional<AccountRole> findRoleByEmail(String email);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO account (id, name, email, document_type, document_number, password_hash, role)
            VALUES (:id, :name, :email, :documentType, :documentNumber, :passwordHash, :role)
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insert(UUID id, String name, String email, String documentType, String documentNumber,
               String passwordHash, String role);
}
