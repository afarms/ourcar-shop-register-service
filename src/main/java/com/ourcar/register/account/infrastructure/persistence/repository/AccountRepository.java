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
    Optional<AccountJpaEntity> findById(UUID id);
    Optional<AccountJpaEntity> findByEmail(String email);

    @Query("select a.role from AccountJpaEntity a where a.email = :email")
    Optional<AccountRole> findRoleByEmail(String email);

    @Modifying
    @Transactional
    @Query(value = """
            INSERT INTO account (id, name, email, document_type, document_number, password_hash, role, buyer_profile)
            VALUES (:id, :name, :email, :documentType, :documentNumber, :passwordHash, :role, CAST(:profile AS jsonb))
            ON CONFLICT DO NOTHING
            """, nativeQuery = true)
    int insert(UUID id, String name, String email, String documentType, String documentNumber,
               String passwordHash, String role, String profile);

    @Modifying
    @Transactional
    @Query(value = """
            UPDATE account SET cognito_sub = :subject, password_hash = :hash
            WHERE id = :id AND (cognito_sub IS NULL OR cognito_sub = :subject) AND role = 'BUYER'
            """, nativeQuery = true)
    int linkIdentity(UUID id, String subject, String hash);

    @Modifying
    @Transactional
    @Query(value = """
            UPDATE account SET name = :name, buyer_profile = CAST(:profile AS jsonb)
            WHERE id = :id AND role = 'BUYER' AND cognito_sub IS NOT DISTINCT FROM :subject
            """, nativeQuery = true)
    int updateProfile(UUID id, String subject, String name, String profile);

    @Query(value = "SELECT customer_group_assigned FROM account WHERE id = :id", nativeQuery = true)
    Optional<Boolean> isCustomerGroupAssigned(UUID id);

    @Modifying
    @Transactional
    @Query(value = "UPDATE account SET customer_group_assigned = TRUE WHERE id = :id AND role = 'BUYER'",
            nativeQuery = true)
    int markCustomerGroupAssigned(UUID id);
}
