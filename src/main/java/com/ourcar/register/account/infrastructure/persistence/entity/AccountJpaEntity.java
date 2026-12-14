package com.ourcar.register.account.infrastructure.persistence.entity;

import com.ourcar.register.account.core.entity.Account;
import com.ourcar.register.account.core.enums.AccountRole;
import com.ourcar.register.account.core.gateway.AccountGateway.LocalCredentials;
import com.ourcar.register.account.core.valueobject.BuyerProfile;
import com.ourcar.register.account.core.valueobject.DocumentFactory;
import com.ourcar.register.account.core.valueobject.DocumentType;
import com.ourcar.register.account.core.valueobject.Email;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.util.UUID;

@Entity
@Table(name = "account")
public class AccountJpaEntity {
    @Id
    private UUID id;
    @Column(nullable = false, length = 100)
    private String name;
    @Column(nullable = false, length = 254)
    private String email;
    @Column(name = "document_type", nullable = false, length = 20)
    private String documentType;
    @Column(name = "document_number", nullable = false, length = 32)
    private String documentNumber;
    @Column(name = "password_hash", columnDefinition = "text")
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private AccountRole role;
    @Column(name = "auth_subject", length = 128)
    private String subject;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "buyer_profile", columnDefinition = "jsonb")
    private BuyerProfile profile;

    protected AccountJpaEntity() {
    }

    public Account toAccount(DocumentFactory documents) {
        return new Account(id, name, new Email(email),
                documents.create(DocumentType.valueOf(documentType), documentNumber), role, subject, profile);
    }

    public LocalCredentials toLocalCredentials() {
        return new LocalCredentials(id, subject, role, passwordHash);
    }
}
